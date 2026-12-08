package de.nike.extramodules2.entities.astralguardian;

import com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity;
import com.brandon3055.draconicevolution.entity.guardian.control.PhaseType;
import com.brandon3055.draconicevolution.handlers.DESounds;
import com.brandon3055.draconicevolution.world.ShieldedServerBossInfo;
import de.nike.extramodules2.utils.EntityHitUtils;
import de.nike.extramodules2.utils.NikesMath;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.util.thread.EffectiveSide;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class AstralGuardianEntity extends Mob implements GeoEntity {

    private static final float DAMAGE_CAP = 1024;

    // Animations
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // Synced Data
    public static final EntityDataAccessor<Float> CURRENT_SHIELD = SynchedEntityData.defineId(AstralGuardianEntity.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> MAXIMUM_SHIELD = SynchedEntityData.defineId(AstralGuardianEntity.class, EntityDataSerializers.FLOAT);;
    public static final EntityDataAccessor<Float> BODY_YAW =
            SynchedEntityData.defineId(
                    AstralGuardianEntity.class,
                    EntityDataSerializers.FLOAT
            );

    private AstralGuardianAttack guardianAttack;
    private AstralGuardianMovementPattern guardianMovementPattern;
    private ShieldedServerBossInfo serverBossInfo;

    public AstralGuardianEntity(EntityType<? extends AstralGuardianEntity> entityType, Level level) {
        super(entityType, level);
        noPhysics = true;
        setNoGravity(true);
        serverBossInfo = new ShieldedServerBossInfo(Component.literal("Astral Guardian"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
        serverBossInfo.setShieldPower(1.0F);

        guardianMovementPattern = new RandomLocationFollow(this);
    }

    private void clientAiStep() {


    }

    @Override
    public void aiStep() {
        if (isClient()) {
            super.aiStep();
            float yaw = entityData.get(BODY_YAW);

            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);

            return;
        }

        ServerLevel level = (ServerLevel) level();

        if (getTarget() == null && tickCount % 20 == 0) {
            ServerPlayer player = (ServerPlayer) level.getNearestPlayer(this, 100F);

            if (player != null) {
                setTarget(player);
            }
        }

    }

    private void updateShieldBar() {

        serverBossInfo.setShieldPower(NikesMath.saveTotalPercentage(getShield() / getMaximumShield()));
        serverBossInfo.setProgress(NikesMath.saveTotalPercentage(getHealth() / getMaxHealth()));


        if(tickCount % 50 == 0) {

            double radius = 150.0D;

            List<ServerPlayer> nearbyPlayers = level().getNearbyPlayers(
                            TargetingConditions.forNonCombat().range(radius),
                            this,
                            getBoundingBox().inflate(radius)
                    ).stream()
                    .map(ServerPlayer.class::cast)
                    .toList();


            Set<ServerPlayer> currentPlayers =
                    new HashSet<>(serverBossInfo.getPlayers());

            Set<ServerPlayer> desiredPlayers =
                    new HashSet<>(nearbyPlayers);

            for (ServerPlayer player : currentPlayers) {
                if (!desiredPlayers.contains(player)) {
                    serverBossInfo.removePlayer(player);
                }
            }

            for (ServerPlayer player : desiredPlayers) {
                if (!currentPlayers.contains(player)) {
                    serverBossInfo.addPlayer(player);
                }
            }


        }

    }

    private static final DustParticleOptions CLIENT_POSITION =
            new DustParticleOptions(new Vector3f(0.0F, 0.3F, 1.0F), 1.5F);

    private static final DustParticleOptions SERVER_POSITION =
            new DustParticleOptions(new Vector3f(1.0F, 0.05F, 0.05F), 1.5F);

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) {
            return;
        }

        // Calculate movement first
        if (guardianMovementPattern != null) {
            guardianMovementPattern.serverTick();
        }

        if (guardianAttack != null) {
            guardianAttack.serverTick();
        }

        // Apply the newly calculated movement
        move(MoverType.SELF, getDeltaMovement());

        updateShieldBar();

        if (guardianAttack == null && tickCount % 1000 == 0) {
            setGuardianAttack(new SpamProjectilesAttack(this));
        }
    }

    @Override
    public void checkDespawn() {

    }

    public void faceLocation(Vec3 location) {
        double dx = location.x - getX();
        double dz = location.z - getZ();

        float targetYaw = (float) (
                Mth.atan2(dz, dx) * (180.0 / Math.PI)
        ) - 90.0F;

        setYRot(targetYaw);
        setYBodyRot(targetYaw);
        setYHeadRot(targetYaw);

        entityData.set(BODY_YAW, targetYaw);
    }

    private boolean isClient() {
        return level().isClientSide;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if(source.is(DamageTypes.GENERIC_KILL)) {
            setHealth(getHealth()-amount);
            return true;
        }
        if(isClient()) return false;
        if(isInvulnerable()) return false;

        amount = Math.min(DAMAGE_CAP, amount);

        float currentShield = getShield();
        float maximumShield = getMaximumShield();

        float remainingDamage = currentShield - amount <= 0 ? Math.abs(currentShield - amount) : 0;

        adjustShield(-amount);

        if(remainingDamage > 0) {
            setHealth(Math.max(0, getHealth() - remainingDamage));
            return true;
        }

        playSound(DESounds.SHIELD_STRIKE.get(), 1.0F, 1.0F);

        return false;
    }


    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return DESounds.CHAOS_CHAMBER_AMBIENT.get();
    }

    public void adjustShield(float adjuster) {
        float currentShield = getShield();
        float maximumShield = getMaximumShield();

        setShield(Math.max(0, Math.min(maximumShield, currentShield + adjuster)));
    }

    public float getShield() {
        return this.entityData.get(CURRENT_SHIELD);
    }

    public void setShield(float shield) {
        this.entityData.set(CURRENT_SHIELD, shield);
    }

    public float getMaximumShield() {
        return this.entityData.get(MAXIMUM_SHIELD);
    }

    public void setMaximumShield(float shield) {
        this.entityData.set(MAXIMUM_SHIELD, shield);
    }

    public void setGuardianMovementPattern(AstralGuardianMovementPattern guardianMovementPattern) {
        if(this.guardianMovementPattern != null) {
            this.guardianMovementPattern.end();
        }
        this.guardianMovementPattern = guardianMovementPattern;
        if(guardianMovementPattern != null) guardianMovementPattern.start();
    }

    public void setGuardianAttack(AstralGuardianAttack guardianAttack) {
        if(this.guardianAttack != null) this.guardianAttack.end();
        this.guardianAttack = guardianAttack;
        if(guardianAttack != null) guardianAttack.start();
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);

        builder.define(CURRENT_SHIELD, 50000.0F);
        builder.define(MAXIMUM_SHIELD, 50000.0F);
        builder.define(BODY_YAW, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
                new AnimationController<>(this, "main_controller", 5,
                        state -> state.setAndContinue(IDLE))
        );
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        serverBossInfo.removeAllPlayers();
    }

    @Override
    public boolean shouldDropExperience() {
        return true;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
