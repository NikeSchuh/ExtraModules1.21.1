package de.nike.extramodules2.entities.projectiles;

import com.brandon3055.draconicevolution.entity.GuardianCrystalEntity;
import com.brandon3055.draconicevolution.init.DEDamage;
import com.brandon3055.draconicevolution.network.DraconicNetwork;
import de.nike.extramodules2.entities.EMDamageTypes;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import de.nike.extramodules2.utils.EntityHitUtils;
import de.nike.extramodules2.utils.NikesMath;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class AstralGuardianProjectile extends Projectile {

    private @Nullable LivingEntity target;
    private @Nullable LivingEntity owner;
    private Vec3 speed = Vec3.ZERO;

    private float damage;
    private boolean trueDamage = false;
    private int chaseCooldown = 0;
    private boolean griefing = false;
    private boolean blockCollisions = true;
    private int liveTime = 2000;
    private int chaseTime = 2000;

    public static final EntityDataAccessor<Vector3f> COLOR = SynchedEntityData.defineId(AstralGuardianProjectile.class, EntityDataSerializers.VECTOR3);
    public static final EntityDataAccessor<Vector3f> TRAIL_COLOR = SynchedEntityData.defineId(AstralGuardianProjectile.class, EntityDataSerializers.VECTOR3);

    private static final int MAX_TRAIL_POSITIONS = 16;

    private final Deque<Vec3> trailPositions = new ArrayDeque<>();
    public List<Vec3> getTrailPositions() {
        return List.copyOf(trailPositions);
    }

    public void setTrueDamage(boolean trueDamage) {
        this.trueDamage = trueDamage;
    }

    public void setBlockCollisions(boolean blockCollisions) {
        this.blockCollisions = blockCollisions;
    }

    public boolean hasBlockCollisions() {
        return blockCollisions;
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

    public void setLiveTime(int liveTime) {
        this.liveTime = liveTime;
    }

    public void setChaseCooldown(int chaseCooldown) {
        this.chaseCooldown = chaseCooldown;
    }

    public void setChaseTime(int chaseTime) {
        this.chaseTime = chaseTime;
    }

    public Vector3f getTrailColor() {
        return entityData.get(TRAIL_COLOR);
    }

    public Vector3f getColor() {
        return entityData.get(COLOR);
    }

    public void setTrailColor(Vector3f trailColor) {
        entityData.set(TRAIL_COLOR, trailColor);
    }

    public void setColor(Vector3f color) {
        entityData.set(COLOR, color);
    }



    private void recordTrailPosition() {
        trailPositions.addFirst(position());

        while (trailPositions.size() > MAX_TRAIL_POSITIONS) {
            trailPositions.removeLast();
        }
    }

    public AstralGuardianProjectile(EntityType<? extends Projectile> entityType,
            Level level) {
        super(entityType, level);

        setNoGravity(true);
        this.noPhysics = true;
    }

    public void setOwner(@Nullable LivingEntity owner) {
        this.owner = owner;
    }

    public void setSpeed(Vec3 speed) {
        this.speed = speed;
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    public void setTarget(LivingEntity target) {
        this.target = target;
    }

    @Override
    public void tick() {
        super.tick();

        setPos(position().add(getDeltaMovement()));

        if (level().isClientSide) {
            recordTrailPosition();
            return;
        }

        ServerLevel serverLevel = (ServerLevel) level();

        if(tickCount > liveTime) {
            explode(serverLevel);
            return;
        }


        if (target == null || owner == null || !target.isAlive()) {
            remove(RemovalReason.DISCARDED);
            return;
        }

        if(blockCollisions) {
            if (tickCount % 2 == 0) {
                if (!level().getBlockState(blockPosition()).isAir()) {
                    explode(serverLevel);
                    return;
                }
            }
        }

        if(chaseCooldown > 0) {
            chaseCooldown--;
            return;
        }

        if(tickCount <= chaseTime) {
            chaseEntity(target);
        }

        if (target.getEyePosition().distanceTo(position()) < 1.0F) {
            explode(serverLevel);
        }
    }

    public void explode(ServerLevel serverLevel) {
        playEffect();

        serverLevel.getNearbyEntities(LivingEntity.class, TargetingConditions.forNonCombat(), owner, getBoundingBox().inflate(5F)).forEach(entity -> {
            float distance = entity.distanceTo(this);
            float falloff = Math.max(2, distance * 2.0F);
            damageTarget(entity, damage / (falloff - 1.0F));
        });

        if(griefing) {
            serverLevel.explode(this, position().x, position().y, position().z, 5.0F, Level.ExplosionInteraction.BLOCK);
        }

        remove(RemovalReason.DISCARDED);
    }

    private void damageTarget(LivingEntity target, float amount) {
        if(target instanceof AstralGuardianEntity) return;
        if(trueDamage) {
            DamageSource source ;
            if(owner instanceof AstralGuardianEntity guardian) {
                source = EMDamageTypes.entityAstralGuardian(level(), guardian, target);
            } else {
                source = EMDamageTypes.playerDraconicLightning(level(), owner, target);
            }

            EntityHitUtils.trueDamageEntity(target, source, amount, false);

        } else {
            if(owner instanceof AstralGuardianEntity guardian) {
                target.hurt(EMDamageTypes.entityAstralGuardian(level(), guardian, target), amount);
                return;
            }
            target.hurt(EMDamageTypes.playerDraconicLightning(level(), owner, target), amount);
        }
    }

    public void playEffect() {
        level().playSound(null, position().x, position().y, position().z, SoundEvents.BEE_STING, SoundSource.HOSTILE, 3F, NikesMath.randomFloat(0.8F, 1.2F));
        DraconicNetwork.sendImpactEffect(this.level(), this.blockPosition(), 0);
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    private void chaseEntity(LivingEntity target) {
        Vec3 direction = target.getEyePosition().subtract(position());

        double distance = direction.length();

        if (distance < 0.001) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }

        direction = direction.normalize();

        setDeltaMovement(
                direction.x * speed.x,
                direction.y * speed.y,
                direction.z * speed.z
        );
    }



    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(COLOR, new Vector3f(1.0f, 0.0f, 0.4980f));
        builder.define(TRAIL_COLOR, new Vector3f(1.0f, 0.0f, 0.80f));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compoundTag) {

    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compoundTag) {

    }

}
