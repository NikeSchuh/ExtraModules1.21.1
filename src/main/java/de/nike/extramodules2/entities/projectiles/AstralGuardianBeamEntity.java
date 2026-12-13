package de.nike.extramodules2.entities.projectiles;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;


public class AstralGuardianBeamEntity extends Entity {

    private static final EntityDataAccessor<Float> END_X =
            SynchedEntityData.defineId(
                    AstralGuardianBeamEntity.class,
                    EntityDataSerializers.FLOAT
            );

    private static final EntityDataAccessor<Float> END_Y =
            SynchedEntityData.defineId(
                    AstralGuardianBeamEntity.class,
                    EntityDataSerializers.FLOAT
            );

    private static final EntityDataAccessor<Float> END_Z =
            SynchedEntityData.defineId(
                    AstralGuardianBeamEntity.class,
                    EntityDataSerializers.FLOAT
            );

    private static final EntityDataAccessor<Float> WIDTH =
            SynchedEntityData.defineId(
                    AstralGuardianBeamEntity.class,
                    EntityDataSerializers.FLOAT
            );

    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(
                    AstralGuardianBeamEntity.class,
                    EntityDataSerializers.INT
            );

    private static final EntityDataAccessor<Boolean> ACTIVE =
            SynchedEntityData.defineId(
                    AstralGuardianBeamEntity.class,
                    EntityDataSerializers.BOOLEAN
            );


    private static final int ORPHAN_TIMEOUT_TICKS = 4;

    private Vec3 previousBeamEnd = Vec3.ZERO;
    private Vec3 currentBeamEnd = Vec3.ZERO;
    private boolean hasBeamSnapshot = false;

    private int serverLife = ORPHAN_TIMEOUT_TICKS;

    public AstralGuardianBeamEntity(
            EntityType<? extends AstralGuardianBeamEntity> entityType,
            Level level
    ) {
        super(entityType, level);

        noPhysics = true;
        setNoGravity(true);
    }

    public void setBeam(
            Vec3 start,
            Vec3 end,
            float width,
            int color
    ) {

        setPos(
                start.x,
                start.y,
                start.z
        );

        Vec3 offset = end.subtract(start);

        entityData.set(END_X, (float) offset.x);
        entityData.set(END_Y, (float) offset.y);
        entityData.set(END_Z, (float) offset.z);

        entityData.set(
                WIDTH,
                Math.max(0.01F, width)
        );

        entityData.set(
                COLOR,
                color & 0xFFFFFF
        );

        entityData.set(ACTIVE, true);

        serverLife = ORPHAN_TIMEOUT_TICKS;
    }

    public Vec3 getBeamEnd() {

        return new Vec3(
                entityData.get(END_X),
                entityData.get(END_Y),
                entityData.get(END_Z)
        );
    }

    public Vec3 getInterpolatedBeamEnd(float partialTick) {

        if (!level().isClientSide || !hasBeamSnapshot) {
            return getBeamEnd();
        }

        float progress = Mth.clamp(
                partialTick,
                0.0F,
                1.0F
        );

        return previousBeamEnd.lerp(
                currentBeamEnd,
                progress
        );
    }


    public float getBeamWidth() {
        return entityData.get(WIDTH);
    }

    public int getBeamColor() {
        return entityData.get(COLOR);
    }

    public boolean isBeamActive() {
        return entityData.get(ACTIVE);
    }


    @Override
    public void tick() {

        super.tick();

        if (level().isClientSide) {

            // Read the latest synchronized endpoint.
            Vec3 syncedEnd = getBeamEnd();

            if (!hasBeamSnapshot) {

                // Initialize both snapshots identically.
                // Prevents the beam from growing out of ZERO
                // during its first rendered frame.

                previousBeamEnd = syncedEnd;
                currentBeamEnd = syncedEnd;

                hasBeamSnapshot = true;

            } else {

                // Move current snapshot into previous.
                previousBeamEnd = currentBeamEnd;

                // Capture the newest synchronized endpoint.
                currentBeamEnd = syncedEnd;
            }

        } else {

            // Automatically discard if the attack stops
            // updating this beam.

            if (--serverLife <= 0) {
                discard();
            }
        }
    }

    // --------------------------------------------------
    // Rendering bounds
    // --------------------------------------------------

    @Override
    public AABB getBoundingBoxForCulling() {

        Vec3 start = position();

        Vec3 end = start.add(getBeamEnd());

        return new AABB(start, end)
                .inflate(
                        getBeamWidth() * 4.0D + 1.0D
                );
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {

        return distance < 512.0D * 512.0D;
    }

    // --------------------------------------------------
    // Entity behavior
    // --------------------------------------------------

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {

        return EntityDimensions.scalable(
                0.1F,
                0.1F
        );
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    // --------------------------------------------------
    // Synced data registration
    // --------------------------------------------------

    @Override
    protected void defineSynchedData(
            SynchedEntityData.Builder builder
    ) {


        builder.define(END_X, 0.0F);
        builder.define(END_Y, 0.0F);
        builder.define(END_Z, 0.0F);

        builder.define(WIDTH, 0.18F);

        builder.define(COLOR, 0x40DFFF);

        builder.define(ACTIVE, true);
    }

    // --------------------------------------------------
    // NBT (transient entity)
    // --------------------------------------------------

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        // Never persisted.
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        // Never persisted.
    }

    // --------------------------------------------------
    // Network
    // --------------------------------------------------

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(
            ServerEntity serverEntity
    ) {

        return new ClientboundAddEntityPacket(
                this,
                serverEntity
        );
    }
}