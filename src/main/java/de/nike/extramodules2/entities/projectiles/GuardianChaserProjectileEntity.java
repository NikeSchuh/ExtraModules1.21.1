
package de.nike.extramodules2.entities.projectiles;

import com.brandon3055.draconicevolution.entity.GuardianCrystalEntity;
import com.brandon3055.draconicevolution.init.DEDamage;

import com.brandon3055.draconicevolution.network.DraconicNetwork;
import de.nike.extramodules2.utils.NikesMath;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class GuardianChaserProjectileEntity extends Projectile {

    private @Nullable LivingEntity target;
    private @Nullable LivingEntity owner;

    private Vec3 speed = Vec3.ZERO;
    private float damage;

    private static final int MAX_TRAIL_POSITIONS = 16;

    private final Deque<Vec3> trailPositions = new ArrayDeque<>();

    public List<Vec3> getTrailPositions() {
        return List.copyOf(trailPositions);
    }

    private void recordTrailPosition() {
        trailPositions.addFirst(position());

        while (trailPositions.size() > MAX_TRAIL_POSITIONS) {
            trailPositions.removeLast();
        }
    }

    public GuardianChaserProjectileEntity(
            EntityType<? extends Projectile> entityType,
            Level level
    ) {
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

        if (target == null || owner == null || !target.isAlive()) {
            remove(RemovalReason.DISCARDED);
            return;
        }

        if (tickCount % 2 == 0) {
            if (!level().getBlockState(blockPosition()).isAir()) {
                remove(RemovalReason.DISCARDED);
                playEffect();
                return;
            }
        }

        chaseEntity(target);

        if(checkCrystalCollision()) {

            return;
        }

        if (target.getEyePosition().distanceTo(position()) < 1.0F) {
            target.hurt(DEDamage.guardianProjectile(level(), this, owner), damage);
            playEffect();
            remove(RemovalReason.DISCARDED);
        }
    }

    public void onCrystalHit(GuardianCrystalEntity crystal) {
        crystal.hurt(DEDamage.guardianProjectile(level(), this, owner), damage);
        playEffect();
        remove(RemovalReason.DISCARDED);
    }

    private boolean checkCrystalCollision() {
        Vec3 start = position();
        Vec3 end = start.add(getDeltaMovement());

        AABB searchBox = getBoundingBox()
                .expandTowards(getDeltaMovement())
                .inflate(0.5);

        List<GuardianCrystalEntity> crystals =
                level().getEntitiesOfClass(
                        GuardianCrystalEntity.class,
                        searchBox,
                        Entity::isAlive
                );

        for (GuardianCrystalEntity crystal : crystals) {
            AABB crystalBox = crystal.getBoundingBox().inflate(0.1);

            if (crystalBox.clip(start, end).isPresent()
                    || crystalBox.intersects(getBoundingBox())) {
                onCrystalHit(crystal);
                return true;
            }
        }
        return false;
    }

    public void playEffect() {
        level().playSound(null, position().x, position().y, position().z, SoundEvents.BEE_STING, SoundSource.HOSTILE, 3F, NikesMath.randomFloat(0.8F, 1.2F));

        DraconicNetwork.sendImpactEffect(this.level(), this.blockPosition(), 0);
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

    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compoundTag) {

    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compoundTag) {

    }
}
