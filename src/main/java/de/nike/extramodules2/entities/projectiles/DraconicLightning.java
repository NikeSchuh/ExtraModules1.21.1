
package de.nike.extramodules2.entities.projectiles;

import javax.annotation.Nullable;

import com.brandon3055.draconicevolution.init.DEDamage;
import de.nike.extramodules2.client.sounds.EMSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class DraconicLightning extends Entity {

    private static final EntityDataAccessor<Integer> MAX_TICKS =
            SynchedEntityData.defineId(
                    DraconicLightning.class,
                    EntityDataSerializers.INT
            );

    private static final EntityDataAccessor<Float> START_RADIUS =
            SynchedEntityData.defineId(
                    DraconicLightning.class,
                    EntityDataSerializers.FLOAT
            );

    @Nullable
    private LivingEntity cause;
    private int ticksLeft;
    private float strikeDamage = 18.0F;
    private static final float DAMAGE_RADIUS = 3.0F;

    public Vec2 randomOffset = new Vec2((float) ((Math.random() - Math.random()) * 8F), (float) ((Math.random() - Math.random()) * 8F));

    public DraconicLightning(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noCulling = true;
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public void configure(int ticks, float radius, float damage) {
        if (level().isClientSide) return;

        int safeTicks = Math.max(1, ticks);

        this.ticksLeft = safeTicks;

        entityData.set(MAX_TICKS, safeTicks);
        entityData.set(START_RADIUS, Math.max(0.1F, radius));

        this.strikeDamage = damage;
    }

    public void setCause(@Nullable LivingEntity cause) {
        this.cause = cause;
    }

    @Nullable
    public LivingEntity getCause() {
        return cause;
    }

    public int getMaxTicks() {
        return entityData.get(MAX_TICKS);
    }

    public float getStartRadius() {
        return entityData.get(START_RADIUS);
    }

    @Override
    public void tick() {
        super.tick();
        if(level() == null) return;

        if (level().isClientSide) {
            return;
        }

        if (ticksLeft <= 1) {
            discard();
            return;
        }

        if(ticksLeft == 10 && !level().isClientSide) {
            performStrike();
            level().explode(this, position().x, position().y, position().z, 0.5F, Level.ExplosionInteraction.MOB);
        }


        ticksLeft--;
    }

    public int getTicksLeft() {
        return ticksLeft;
    }

    private void performStrike() {
        if (!(level() instanceof ServerLevel serverLevel)) return;

        AABB area = new AABB(
                getX() - DAMAGE_RADIUS,
                getY() - 2,
                getZ() - DAMAGE_RADIUS,
                getX() + DAMAGE_RADIUS,
                getY() + 25,
                getZ() + DAMAGE_RADIUS
        );

        for (LivingEntity target :
                serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {

            if (target == cause || !target.isAlive()) continue;

            double dx = target.getX() - getX();
            double dz = target.getZ() - getZ();

            if (dx * dx + dz * dz >
                    DAMAGE_RADIUS * DAMAGE_RADIUS) {
                continue;
            }

            DamageSource source = serverLevel.damageSources().magic();

            if(cause != null) {
               source =  DEDamage.guardianProjectile(level(), this, cause);
            }
            target.hurt(source, strikeDamage);
        }
    }

    @Override
    protected void defineSynchedData(
            SynchedEntityData.Builder builder) {

        builder.define(MAX_TICKS, 50);
        builder.define(START_RADIUS, 2.0F);
        this.ticksLeft = 100;
    }

    @Override
    public boolean shouldRender(double x, double y, double z) {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
