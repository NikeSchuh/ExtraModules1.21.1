
package de.nike.extramodules2.entities.projectiles;

import de.nike.extramodules2.entities.EMDamageTypes;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import de.nike.extramodules2.utils.EntityHitUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class AstralLightning extends Entity {

    private static final EntityDataAccessor<Integer> MAX_TICKS =
            SynchedEntityData.defineId(
                    AstralLightning.class,
                    EntityDataSerializers.INT
            );

    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(
                    AstralLightning.class,
                    EntityDataSerializers.FLOAT
            );

    private static final EntityDataAccessor<Vector3f> COLOR =
            SynchedEntityData.defineId(
                    AstralLightning.class,
                    EntityDataSerializers.VECTOR3
            );

    private static final float DAMAGE_RADIUS = 3.0F;

    @Nullable
    private AstralGuardianEntity owner;

    private int ticksLeft = 50;
    private float strikeDamage = 18.0F;

    private boolean trueDamage = false;
    private boolean griefing = false;

    public AstralLightning(
            EntityType<? extends AstralLightning> entityType,
            Level level
    ) {
        super(entityType, level);

        noCulling = true;
        noPhysics = true;
        setNoGravity(true);
    }

    // --------------------------------------------------
    // Configuration
    // --------------------------------------------------

    public void configure(int ticks, float size, float damage) {
        if (level().isClientSide) return;

        int safeTicks = Math.max(1, ticks);

        ticksLeft = safeTicks;

        entityData.set(MAX_TICKS, safeTicks);
        setSize(size);

        strikeDamage = Math.max(0.0F, damage);
    }

    public void setOwner(@Nullable AstralGuardianEntity owner) {
        this.owner = owner;
    }

    public void setTrueDamage(boolean trueDamage) {
        this.trueDamage = trueDamage;
    }

    public boolean isTrueDamage() {
        return trueDamage;
    }

    public void setGriefing(boolean griefing) {
        this.griefing = griefing;
    }

    public boolean isGriefing() {
        return griefing;
    }

    public void setSize(float size) {
        if (level().isClientSide) return;

        if (!Float.isFinite(size)) return;

        entityData.set(SIZE, Math.max(0.1F, size));
    }

    public float getSize() {
        return entityData.get(SIZE);
    }

    public void setColor(Vector3f color) {
        if (level().isClientSide || color == null) return;

        entityData.set(COLOR, new Vector3f(color));
    }

    public Vector3f getColor() {
        return new Vector3f(entityData.get(COLOR));
    }

    public int getMaxTicks() {
        return entityData.get(MAX_TICKS);
    }

    public int getTicksLeft() {
        return ticksLeft;
    }

    // --------------------------------------------------
    // Entity ticking
    // --------------------------------------------------

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) return;

        if (ticksLeft == Math.min(10, getMaxTicks())) {
            performStrike();


            if (griefing) {
                createProportionalExplosion((ServerLevel) level());
            } else{
                level().explode(
                        this,
                        getX(),
                        getY(),
                        getZ(),
                        4F,
                        Level.ExplosionInteraction.NONE
                );
        }
        }

        if (ticksLeft <= 1) {
            discard();
            return;
        }

        ticksLeft--;
    }

    private void createProportionalExplosion(ServerLevel level) {
        float explosionPower = getSize() * 0.5F;

        level.explode(
                this,
                getX(),
                getY(),
                getZ(),
                explosionPower,
                griefing
                        ? Level.ExplosionInteraction.MOB
                        : Level.ExplosionInteraction.NONE
        );
    }

    // --------------------------------------------------
    // Damage handling
    // --------------------------------------------------

    private void performStrike() {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        if (owner == null) return;

        double radius = getRadius();
        double radiusSquared = radius * radius;

        AABB area = new AABB(
                getX() - radius,
                getY() - 15,
                getZ() - radius,
                getX() + radius,
                getY() + 80,
                getZ() + radius
        );

        for (LivingEntity target :
                serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {

            if (target == owner || !target.isAlive()) continue;

            // Closest point on the entity's bounding box.
            AABB bounds = target.getBoundingBox();

            double closestX = Math.max(
                    bounds.minX,
                    Math.min(getX(), bounds.maxX)
            );

            double closestZ = Math.max(
                    bounds.minZ,
                    Math.min(getZ(), bounds.maxZ)
            );

            double dx = closestX - getX();
            double dz = closestZ - getZ();

            // Circular collision check.
            if (dx * dx + dz * dz > radiusSquared) continue;

            damageTarget(target, strikeDamage);
        }
    }

    private double getRadius() {
        float size = Math.max(0.1F, Math.min(128.0F, getSize()));

        float visualScale = Math.max(
                0.05F,
                Math.min(8.0F, size / 2.0F)
        );

        float extraScale = Math.max(0.0F, visualScale - 1.0F);

        float horizontalScale;

        if (size <= 20.0F) {

            horizontalScale = visualScale + extraScale * 0.25F;

        } else {

            float baseScale = 8.0F + 7.0F * 1.25F;

            horizontalScale = Math.min(
                    64.0F,
                    baseScale * (float) Math.pow(size / 20.0F, 1.35)
            );
        }

        return 2.0 * horizontalScale;
    }


    private void destroyBlocksProportionally(ServerLevel level) {

        double radius = Mth.clamp(
                getSize() * 0.5,
                0.5,
                32.0
        );

        double radiusSquared = radius * radius;

        double centerX = getX();
        double centerY = getY() + 0.5;
        double centerZ = getZ();

        int minX = Mth.floor(centerX - radius);
        int maxX = Mth.floor(centerX + radius);

        int minY = Math.max(
                level.getMinBuildHeight(),
                Mth.floor(centerY - radius)
        );

        int maxY = Math.min(
                level.getMaxBuildHeight() - 1,
                Mth.floor(centerY + radius)
        );

        int minZ = Mth.floor(centerZ - radius);
        int maxZ = Mth.floor(centerZ + radius);

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = minX; x <= maxX; x++) {

            double dx = (x + 0.5) - centerX;
            double dxSquared = dx * dx;

            for (int y = minY; y <= maxY; y++) {

                double dy = (y + 0.5) - centerY;
                double dySquared = dy * dy;

                // Skip entire columns outside the spherical radius.
                if (dxSquared + dySquared > radiusSquared) continue;

                for (int z = minZ; z <= maxZ; z++) {

                    double dz = (z + 0.5) - centerZ;

                    double distanceSquared =
                            dxSquared + dySquared + dz * dz;

                    // True spherical destruction boundary.
                    if (distanceSquared > radiusSquared) continue;

                    pos.set(x, y, z);

                    BlockState state = level.getBlockState(pos);

                    if (state.isAir()) continue;

                    // Preserve fluids.
                    if (!state.getFluidState().isEmpty()) continue;

                    // Preserve unbreakable blocks.
                    if (state.getDestroySpeed(level, pos) < 0) continue;

                    // Destroy without spawning thousands of item entities.
                    level.destroyBlock(pos, false, this);
                }
            }
        }
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    private void damageTarget(LivingEntity target, float amount) {
        if (owner == null || amount <= 0) return;
        if(target instanceof AstralGuardianEntity) return;

        DamageSource source = EMDamageTypes.entityAstralGuardian(
                level(),
                owner,
                target
        );

        if (trueDamage) {
            // True damage bypasses normal armor and damage reduction.
            EntityHitUtils.trueDamageEntity(target, source, amount, false);

        } else {
            target.hurt(source, amount);
        }
    }

    // --------------------------------------------------
    // Synced data
    // --------------------------------------------------

    @Override
    protected void defineSynchedData(
            SynchedEntityData.Builder builder
    ) {

        builder.define(MAX_TICKS, 50);
        builder.define(SIZE, 2.0F);
        builder.define(
                COLOR,
                new Vector3f(1.0F, 0.0F, 0.498F)
        );
    }

    // --------------------------------------------------
    // Rendering / persistence
    // --------------------------------------------------

    @Override
    public boolean shouldRender(
            double x,
            double y,
            double z
    ) {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
