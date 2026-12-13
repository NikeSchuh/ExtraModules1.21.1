
package de.nike.extramodules2.entities.astralguardian;

import com.brandon3055.draconicevolution.handlers.DESounds;
import com.brandon3055.draconicevolution.world.ShieldedServerBossInfo;

import de.nike.extramodules2.entities.astralguardian.attacks.AmageddonAttack;
import de.nike.extramodules2.entities.astralguardian.attacks.GigaLightningAttack;
import de.nike.extramodules2.entities.astralguardian.attacks.LaserBeamAttack;
import de.nike.extramodules2.entities.astralguardian.attacks.LightningZoneAttack;
import de.nike.extramodules2.entities.astralguardian.attacks.PrismLanceAttack;
import de.nike.extramodules2.entities.astralguardian.attacks.SpamProjectilesAttack;
import de.nike.extramodules2.entities.astralguardian.movement.AstralGuardianMovementPattern;
import de.nike.extramodules2.entities.astralguardian.movement.RandomLocationFollow;
import de.nike.extramodules2.entities.projectiles.AstralGuardianProjectile;
import de.nike.extramodules2.utils.NikesMath;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public class AstralGuardianEntity extends Mob implements GeoEntity {

    // --------------------------------------------------
    // Combat configuration
    // --------------------------------------------------

    private static final float SHIELD_DAMAGE_CAP_PER_HIT = 2000.0F;
    private static final float CORE_DAMAGE_CAP_PER_HIT = 32.0F;
    private static final int CORE_DAMAGE_COOLDOWN_TICKS = 8;

    private static final float PHASE_TWO_SHIELD_REFILL = 30000.0F;
    private static final float PHASE_THREE_SHIELD_REFILL = 20000.0F;

    private static final int PHASE_TRANSITION_TICKS = 120;
    private static final int SHIELD_PRESSURE_WINDOW_TICKS = 50;

    private static final float PHASE_ONE_COMBAT_REGEN = 20.0F;
    private static final float PHASE_TWO_COMBAT_REGEN = 30.0F;
    private static final float PHASE_THREE_COMBAT_REGEN = 40.0F;

    private static final float PHASE_ONE_IDLE_REGEN = 40.0F;
    private static final float PHASE_TWO_IDLE_REGEN = 80.0F;
    private static final float PHASE_THREE_IDLE_REGEN = 120.0F;

    // --------------------------------------------------
    // Targeting configuration
    // --------------------------------------------------

    private static final double TARGET_RANGE = 150.0D;

    // Search for players every second.
    private static final int TARGET_SCAN_INTERVAL = 20;

    // Change targets every 10 seconds when idle.
    private static final int TARGET_SWAP_INTERVAL = 200;

    // --------------------------------------------------
    // Arena configuration
    // --------------------------------------------------

    private static final int LIGHTNING_ARENA_RADIUS = 40;
    private static final int ARENA_PLATFORM_RADIUS = 44;
    private static final int ARENA_GROUND_SAMPLE_STEP = 8;
    private static final int MAX_ARENA_HEIGHT_VARIATION = 12;

    // --------------------------------------------------
    // Attack scheduling
    // --------------------------------------------------

    private static final int POST_PROJECTILE_RECOVERY_TICKS = 140;
    private static final int ARENA_ATTACK_REUSE_COOLDOWN_TICKS = 300;
    private static final double ARENA_PROJECTILE_CLEANUP_RADIUS = 512.0D;

    // --------------------------------------------------
    // Loot table
    // --------------------------------------------------

    private static final ResourceKey<LootTable> ASTRAL_GUARDIAN_LOOT_TABLE =
            ResourceKey.create(
                    Registries.LOOT_TABLE,
                    ResourceLocation.fromNamespaceAndPath(
                            "extramodules2",
                            "entities/astral_guardian"
                    )
            );

    // --------------------------------------------------
    // Animations
    // --------------------------------------------------

    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("idle");

    private static final RawAnimation SPAM_ATTACK =
            RawAnimation.begin().thenLoop("spam_attack");

    private static final RawAnimation LAZER_SPIN =
            RawAnimation.begin().thenPlay("lazer_spin");

    private final AnimatableInstanceCache cache =
            GeckoLibUtil.createInstanceCache(this);

    // --------------------------------------------------
    // Synced data
    // --------------------------------------------------

    public static final EntityDataAccessor<Float> CURRENT_SHIELD =
            SynchedEntityData.defineId(
                    AstralGuardianEntity.class,
                    EntityDataSerializers.FLOAT
            );

    public static final EntityDataAccessor<Float> MAXIMUM_SHIELD =
            SynchedEntityData.defineId(
                    AstralGuardianEntity.class,
                    EntityDataSerializers.FLOAT
            );

    public static final EntityDataAccessor<Float> BODY_YAW =
            SynchedEntityData.defineId(
                    AstralGuardianEntity.class,
                    EntityDataSerializers.FLOAT
            );

    // --------------------------------------------------
    // State
    // --------------------------------------------------

    private AstralGuardianAttack guardianAttack;

    private AstralGuardianMovementPattern guardianMovementPattern;

    private ShieldedServerBossInfo serverBossInfo;

    private Collection<ServerPlayer> targets = List.of();

    private Phase phase = Phase.ONE;

    private int phaseTransitionTicks;

    private int attackCooldownTicks = 50;

    private int attackSequenceIndex;

    private AttackType lastAttackType;

    private int lastShieldDamageTick;

    private int lastCoreDamageTick = -CORE_DAMAGE_COOLDOWN_TICKS;

    private int lastShieldHitSoundTick = -100;

    private int postProjectileRecoveryTicks;

    private int arenaAttackCooldownTicks;

    private int targetSwapCooldownTicks = TARGET_SWAP_INTERVAL;

    private boolean coreExposed;

    private float damageReduction = 0.0F;

    // --------------------------------------------------
    // Phases
    // --------------------------------------------------

    private enum Phase {
        ONE,
        TWO,
        THREE
    }

    // --------------------------------------------------
    // Attack types
    // --------------------------------------------------

    private enum AttackType {

        SPAM_PROJECTILES,
        LIGHTNING_ZONE,
        GIGA_LIGHTNING,
        AMAGEDDON,
        PRISM_LANCE,
        LASER_BEAM;

        private boolean isHighPressureSweep() {
            return this == LIGHTNING_ZONE
                    || this == GIGA_LIGHTNING
                    || this == LASER_BEAM;
        }
    }

    // --------------------------------------------------
    // Constructor
    // --------------------------------------------------

    public AstralGuardianEntity(
            EntityType<? extends AstralGuardianEntity> entityType,
            Level level
    ) {

        super(entityType, level);

        noPhysics = true;
        setNoGravity(true);

        serverBossInfo = new ShieldedServerBossInfo(
                Component.literal("Astral Guardian - Phase I"),
                BossEvent.BossBarColor.BLUE,
                BossEvent.BossBarOverlay.PROGRESS
        );

        serverBossInfo.setShieldPower(1.0F);

        guardianMovementPattern = new RandomLocationFollow(this);

        lastShieldDamageTick = tickCount;
    }

    // --------------------------------------------------
    // Targeting
    // --------------------------------------------------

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

        // Scan every second instead of every five seconds.
        if (tickCount % TARGET_SCAN_INTERVAL == 0) {
            updatePlayerTargets((ServerLevel) level());
        }
    }

    /**
     * Updates eligible players and controls target selection.
     *
     * The current target is retained during attacks.
     * Invalid targets are replaced immediately.
     * Normal target rotation only happens between attacks.
     */
    private void updatePlayerTargets(ServerLevel level) {

        List<ServerPlayer> nearbyPlayers =
                level.getNearbyPlayers(
                                TargetingConditions.forNonCombat()
                                        .range(TARGET_RANGE),
                                this,
                                getBoundingBox().inflate(TARGET_RANGE)
                        )
                        .stream()
                        .filter(ServerPlayer.class::isInstance)
                        .map(ServerPlayer.class::cast)
                        .filter(ServerPlayer::isAlive)
                        .filter(player -> !player.isSpectator())
                        .filter(player -> !player.isCreative())
                        // Stable ordering for round-robin target selection.
                        .sorted(Comparator.comparing(ServerPlayer::getUUID))
                        .toList();

        targets = nearbyPlayers;

        // --------------------------------------------------
        // No eligible players
        // --------------------------------------------------

        if (nearbyPlayers.isEmpty()) {

            targets = List.of();

            // Clear target first.
            setTarget(null);

            // End active attacks properly, including beam cleanup.
            if (guardianAttack != null) {
                setGuardianAttack(null);
            }

            // No players remain in the encounter area.
            discard();

            return;
        }

        // --------------------------------------------------
        // Reduce target rotation cooldown
        // --------------------------------------------------

        if (targetSwapCooldownTicks > 0) {
            targetSwapCooldownTicks = Math.max(
                    0,
                    targetSwapCooldownTicks - TARGET_SCAN_INTERVAL
            );
        }

        ServerPlayer currentTarget =
                getTarget() instanceof ServerPlayer player
                        ? player
                        : null;

        // --------------------------------------------------
        // Select a new target if current target is invalid
        // --------------------------------------------------

        if (currentTarget == null
                || !nearbyPlayers.contains(currentTarget)) {

            ServerPlayer nearest = findNearestPlayer(nearbyPlayers);

            if (nearest != null) {
                setTarget(nearest);
            }

            targetSwapCooldownTicks = TARGET_SWAP_INTERVAL;

            return;
        }

        // --------------------------------------------------
        // Target rotation
        // --------------------------------------------------

        if (nearbyPlayers.size() <= 1) {
            return;
        }

        // Do not change targets during an attack or transition.
        if (guardianAttack != null || phaseTransitionTicks > 0) {
            return;
        }

        if (targetSwapCooldownTicks > 0) {
            return;
        }

        int currentIndex = nearbyPlayers.indexOf(currentTarget);

        if (currentIndex < 0) {
            return;
        }

        int nextIndex = (currentIndex + 1) % nearbyPlayers.size();

        ServerPlayer nextTarget = nearbyPlayers.get(nextIndex);

        if (nextTarget != currentTarget) {
            setTarget(nextTarget);
        }

        targetSwapCooldownTicks = TARGET_SWAP_INTERVAL;
    }

    private ServerPlayer findNearestPlayer(List<ServerPlayer> players) {

        return players.stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);
    }

    public void setDamageReduction(float damageReduction) {
        this.damageReduction = NikesMath.saveTotalPercentage(damageReduction);
    }

    public Collection<ServerPlayer> getTargets() {
        return targets;
    }

    // --------------------------------------------------
    // Loot table
    // --------------------------------------------------

    /**
     * Explicitly defines the Guardian's loot table.
     *
     * This makes the selected loot table independent of the entity's
     * registered EntityType name.
     */
    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return ASTRAL_GUARDIAN_LOOT_TABLE;
    }

    // --------------------------------------------------
    // Invulnerability
    // --------------------------------------------------

    @Override
    public void setInvulnerable(boolean invulnerable) {

        super.setInvulnerable(invulnerable);

        if (serverBossInfo != null) {
            serverBossInfo.setImmune(invulnerable);
        }
    }

    // --------------------------------------------------
    // Boss bar
    // --------------------------------------------------

    private void updateShieldBar() {

        float maxShield = getMaximumShield();

        float shieldProgress =
                maxShield <= 0.0F
                        ? 0.0F
                        : getShield() / maxShield;

        serverBossInfo.setShieldPower(
                NikesMath.saveTotalPercentage(shieldProgress)
        );

        serverBossInfo.setProgress(
                NikesMath.saveTotalPercentage(getHealth() / getMaxHealth())
        );
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {

        super.startSeenByPlayer(player);

        serverBossInfo.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {

        super.stopSeenByPlayer(player);

        serverBossInfo.removePlayer(player);
    }

    // --------------------------------------------------
    // Main tick
    // --------------------------------------------------

    @Override
    public void tick() {

        super.tick();

        // aiStep() may have discarded the Guardian.
        if (isRemoved()) {
            return;
        }

        if (level().isClientSide) {

            if (guardianAttack != null) {
                guardianAttack.clientTick();
            }

            return;
        }

        if (postProjectileRecoveryTicks > 0) {
            postProjectileRecoveryTicks--;
        }

        if (arenaAttackCooldownTicks > 0) {
            arenaAttackCooldownTicks--;
        }

        updatePhase();
        updatePhaseTransition();
        updateShieldRegeneration();

        if (guardianMovementPattern != null) {
            guardianMovementPattern.serverTick();
        }

        if (guardianAttack != null && phaseTransitionTicks <= 0) {
            guardianAttack.serverTick();
        }

        move(MoverType.SELF, getDeltaMovement());

        updateShieldBar();

        if (guardianAttack == null && phaseTransitionTicks <= 0) {

            if (attackCooldownTicks > 0) {
                attackCooldownTicks--;

            } else if (getTarget() != null) {
                startNextAttack();
            }
        }
    }

    // --------------------------------------------------
    // Phase management
    // --------------------------------------------------

    /**
     * The fight has three shield segments followed by an exposed core:
     * 50k -> 30k -> 20k -> health.
     *
     * A phase transition never spills damage into the next segment.
     */
    private void updatePhase() {

        if (phase == Phase.ONE && getShield() <= 0.0F) {

            enterPhase(Phase.TWO, PHASE_TWO_SHIELD_REFILL);

        } else if (phase == Phase.TWO && getShield() <= 0.0F) {

            enterPhase(Phase.THREE, PHASE_THREE_SHIELD_REFILL);

        } else if (phase == Phase.THREE
                && getShield() <= 0.0F
                && !coreExposed) {

            exposeCore();
        }
    }

    private void enterPhase(Phase newPhase, float shieldRefill) {

        if (newPhase.ordinal() <= phase.ordinal()) {
            return;
        }

        phase = newPhase;

        coreExposed = false;

        setShield(shieldRefill);

        lastShieldDamageTick = tickCount;

        attackSequenceIndex = 0;

        phaseTransitionTicks = PHASE_TRANSITION_TICKS;

        attackCooldownTicks = PHASE_TRANSITION_TICKS;

        // Cancel previous attack and give players a readable transition.
        setGuardianAttack(null);

        setInvulnerable(true);

        String phaseName = newPhase == Phase.TWO ? "II" : "III";

        serverBossInfo.setName(
                Component.literal("Astral Guardian - Phase " + phaseName)
        );
    }

    private void exposeCore() {

        coreExposed = true;

        phaseTransitionTicks = PHASE_TRANSITION_TICKS;

        attackCooldownTicks = PHASE_TRANSITION_TICKS;

        setInvulnerable(true);

        setGuardianAttack(null);

        serverBossInfo.setName(
                Component.literal("Astral Guardian - Core Exposed")
        );
    }

    private void updatePhaseTransition() {

        if (phaseTransitionTicks <= 0) {
            return;
        }

        phaseTransitionTicks--;

        if (phaseTransitionTicks == 0) {

            setInvulnerable(false);

            attackCooldownTicks = Math.max(
                    attackCooldownTicks,
                    25
            );
        }
    }

    // --------------------------------------------------
    // Shield regeneration
    // --------------------------------------------------

    private void updateShieldRegeneration() {

        if (phaseTransitionTicks > 0
                || coreExposed
                || getShield() <= 0.0F) {
            return;
        }

        float maximum = getMaximumShield();

        float current = getShield();

        if (maximum <= 0.0F || current >= maximum) {
            return;
        }

        boolean underPressure =
                tickCount - lastShieldDamageTick
                        <= SHIELD_PRESSURE_WINDOW_TICKS;

        float regeneration = switch (phase) {

            case ONE ->
                    underPressure
                            ? PHASE_ONE_COMBAT_REGEN
                            : PHASE_ONE_IDLE_REGEN;

            case TWO ->
                    underPressure
                            ? PHASE_TWO_COMBAT_REGEN
                            : PHASE_TWO_IDLE_REGEN;

            case THREE ->
                    underPressure
                            ? PHASE_THREE_COMBAT_REGEN
                            : PHASE_THREE_IDLE_REGEN;
        };

        setShield(Math.min(maximum, current + regeneration));
    }

    // --------------------------------------------------
    // Attack selection
    // --------------------------------------------------

    private void startNextAttack() {

        AttackType type = chooseNextAttack();

        if (type == null) {
            attackCooldownTicks = 50;
            return;
        }

        lastAttackType = type;

        AstralGuardianAttack nextAttack = switch (type) {

            case SPAM_PROJECTILES ->
                    new SpamProjectilesAttack(this);

            case LIGHTNING_ZONE ->
                    new LightningZoneAttack(
                            this,
                            findValidArenaCenter(),
                            LIGHTNING_ARENA_RADIUS
                    );

            case GIGA_LIGHTNING ->
                    new GigaLightningAttack(this);

            case AMAGEDDON ->
                    new AmageddonAttack(this);

            case PRISM_LANCE ->
                    new PrismLanceAttack(this);

            case LASER_BEAM ->
                    new LaserBeamAttack(this);
        };

        setGuardianAttack(nextAttack);
    }

    /**
     * Fixed phase-specific rotations.
     *
     * The schedule prevents immediate duplicates and separates
     * the two large lightning attacks.
     */
    @Nullable
    private AttackType chooseNextAttack() {

        AttackType[] schedule = switch (phase) {

            case ONE -> new AttackType[]{
                    AttackType.SPAM_PROJECTILES,
                    AttackType.GIGA_LIGHTNING,
                    AttackType.AMAGEDDON,
                    AttackType.LIGHTNING_ZONE
            };

            case TWO -> new AttackType[]{
                    AttackType.PRISM_LANCE,
                    AttackType.LIGHTNING_ZONE,
                    AttackType.GIGA_LIGHTNING,
                    AttackType.SPAM_PROJECTILES,
                    AttackType.AMAGEDDON,
                    AttackType.LASER_BEAM
            };

            case THREE -> new AttackType[]{
                    AttackType.GIGA_LIGHTNING,
                    AttackType.PRISM_LANCE,
                    AttackType.AMAGEDDON,
                    AttackType.LIGHTNING_ZONE,
                    AttackType.SPAM_PROJECTILES,
                    AttackType.LASER_BEAM
            };
        };

        for (int attempt = 0; attempt < schedule.length; attempt++) {

            AttackType candidate =
                    schedule[attackSequenceIndex % schedule.length];

            attackSequenceIndex++;

            if (candidate == lastAttackType) {
                continue;
            }

            if (candidate == AttackType.LIGHTNING_ZONE
                    && (postProjectileRecoveryTicks > 0
                    || arenaAttackCooldownTicks > 0
                    || lastAttackType == AttackType.SPAM_PROJECTILES)) {
                continue;
            }

            if (lastAttackType != null
                    && candidate.isHighPressureSweep()
                    && lastAttackType.isHighPressureSweep()) {
                continue;
            }

            return candidate;
        }

        // Never bypass safety exclusions through a fallback.
        return null;
    }

    // --------------------------------------------------
    // Arena selection
    // --------------------------------------------------

    /**
     * Finds an arena with solid ground across the attack radius.
     * If the area is void, water, or too uneven, it creates
     * a permanent obsidian disk for the encounter.
     */
    private Vec3 findValidArenaCenter() {

        ServerLevel serverLevel = (ServerLevel) level();

        int centerX = Mth.floor(getX());

        int centerZ = Mth.floor(getZ());

        int centerGroundY = serverLevel.getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                centerX,
                centerZ
        );

        if (hasUsableArenaGround(
                serverLevel,
                centerX,
                centerZ
        )) {
            return new Vec3(
                    getX(),
                    centerGroundY + 10.0D,
                    getZ()
            );
        }

        int platformY;

        if (centerGroundY > serverLevel.getMinBuildHeight() + 1) {

            platformY = centerGroundY - 1;

        } else {

            platformY = Mth.floor(getY()) - 12;
        }

        platformY = Mth.clamp(
                platformY,
                serverLevel.getMinBuildHeight() + 3,
                serverLevel.getMaxBuildHeight() - 8
        );

        createArenaPlatform(
                serverLevel,
                centerX,
                centerZ,
                platformY
        );

        return new Vec3(
                getX(),
                platformY + 11.0D,
                getZ()
        );
    }

    private boolean hasUsableArenaGround(
            ServerLevel level,
            int centerX,
            int centerZ
    ) {

        int minimumY = Integer.MAX_VALUE;

        int maximumY = Integer.MIN_VALUE;

        for (int dx = -LIGHTNING_ARENA_RADIUS;
             dx <= LIGHTNING_ARENA_RADIUS;
             dx += ARENA_GROUND_SAMPLE_STEP) {

            for (int dz = -LIGHTNING_ARENA_RADIUS;
                 dz <= LIGHTNING_ARENA_RADIUS;
                 dz += ARENA_GROUND_SAMPLE_STEP) {

                if (dx * dx + dz * dz
                        > LIGHTNING_ARENA_RADIUS * LIGHTNING_ARENA_RADIUS) {
                    continue;
                }

                int groundY = level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        centerX + dx,
                        centerZ + dz
                );

                if (groundY <= level.getMinBuildHeight() + 1) {
                    return false;
                }

                minimumY = Math.min(minimumY, groundY);

                maximumY = Math.max(maximumY, groundY);
            }
        }

        return minimumY != Integer.MAX_VALUE
                && maximumY - minimumY <= MAX_ARENA_HEIGHT_VARIATION;
    }

    private void createArenaPlatform(
            ServerLevel level,
            int centerX,
            int centerZ,
            int y
    ) {

        BlockState platformState = Blocks.OBSIDIAN.defaultBlockState();

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        int radiusSquared =
                ARENA_PLATFORM_RADIUS * ARENA_PLATFORM_RADIUS;

        for (int dx = -ARENA_PLATFORM_RADIUS;
             dx <= ARENA_PLATFORM_RADIUS;
             dx++) {

            for (int dz = -ARENA_PLATFORM_RADIUS;
                 dz <= ARENA_PLATFORM_RADIUS;
                 dz++) {

                if (dx * dx + dz * dz > radiusSquared) {
                    continue;
                }

                pos.set(centerX + dx, y, centerZ + dz);

                BlockState existing = level.getBlockState(pos);

                if (existing.isAir() || existing.canBeReplaced()) {
                    level.setBlock(pos, platformState, 3);
                }
            }
        }
    }

    // --------------------------------------------------
    // Despawn
    // --------------------------------------------------

    @Override
    public void checkDespawn() {
        // The Guardian is an encounter boss.
        // Player-presence handling is implemented in updatePlayerTargets().
    }

    // --------------------------------------------------
    // Public accessors
    // --------------------------------------------------

    /** Returns the current shield phase (1-3). */
    public int getAttackPhase() {
        return phase.ordinal() + 1;
    }

    /**
     * Sets body/head yaw and synchronizes it to clients.
     */
    public void setBodyYaw(float yaw) {

        setYRot(yaw);

        setYBodyRot(yaw);

        setYHeadRot(yaw);

        entityData.set(BODY_YAW, yaw);
    }

    public void faceLocation(Vec3 location) {

        double dx = location.x - getX();

        double dz = location.z - getZ();

        float targetYaw = (float) (
                Mth.atan2(dz, dx) * (180.0 / Math.PI)
        ) - 90.0F;

        setBodyYaw(targetYaw);
    }

    private boolean isClient() {
        return level().isClientSide;
    }

    // --------------------------------------------------
    // Damage handling
    // --------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {

        if (isClient() || amount <= 0.0F) {
            return false;
        }

        // --------------------------------------------------
        // Generic kill
        // --------------------------------------------------

        if (source.is(DamageTypes.GENERIC_KILL)) {

            setHealth(Math.max(
                    0.0F,
                    getHealth() - amount
            ));

            if (isDeadOrDying()) {
                die(source);
            }

            return true;
        }

        if (isInvulnerable()) {
            return false;
        }

        // --------------------------------------------------
        // Shield damage
        // --------------------------------------------------

        if (getShield() > 0.0F) {

            lastShieldDamageTick = tickCount;

            float shieldDamage = Math.min(
                    SHIELD_DAMAGE_CAP_PER_HIT,
                    amount * (1.0F - damageReduction)
            );

            float shieldBefore = getShield();

            adjustShield(-shieldDamage);

            if (getShield() <= 0.0F
                    || tickCount - lastShieldHitSoundTick >= 8) {

                playSound(
                        DESounds.SHIELD_STRIKE.get(),
                        1.0F,
                        1.0F
                );

                lastShieldHitSoundTick = tickCount;
            }

            return shieldBefore > 0.0F;
        }

        // --------------------------------------------------
        // Core protection
        // --------------------------------------------------

        if (phase != Phase.THREE || !coreExposed) {
            return false;
        }

        if (tickCount - lastCoreDamageTick
                < CORE_DAMAGE_COOLDOWN_TICKS) {
            return false;
        }

        lastCoreDamageTick = tickCount;

        float coreDamage = Math.min(
                CORE_DAMAGE_CAP_PER_HIT,
                amount * (1.0F - damageReduction)
        );

        setHealth(Math.max(
                0.0F,
                getHealth() - coreDamage
        ));

        // Explicitly invoke the death pipeline.
        // This is important for loot drops and death events.
        if (isDeadOrDying()) {
            die(source);
        }

        return true;
    }

    // --------------------------------------------------
    // Sounds
    // --------------------------------------------------

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return DESounds.CHAOS_CHAMBER_AMBIENT.get();
    }

    // --------------------------------------------------
    // Shield management
    // --------------------------------------------------

    public void adjustShield(float adjuster) {

        float currentShield = getShield();

        float maximumShield = getMaximumShield();

        setShield(
                Math.max(
                        0.0F,
                        Math.min(
                                maximumShield,
                                currentShield + adjuster
                        )
                )
        );
    }

    public float getShield() {
        return entityData.get(CURRENT_SHIELD);
    }

    public void setShield(float shield) {
        entityData.set(CURRENT_SHIELD, shield);
    }

    public float getMaximumShield() {
        return entityData.get(MAXIMUM_SHIELD);
    }

    public void setMaximumShield(float shield) {
        entityData.set(MAXIMUM_SHIELD, shield);
    }

    // --------------------------------------------------
    // Movement pattern
    // --------------------------------------------------

    public void setGuardianMovementPattern(
            AstralGuardianMovementPattern movementPattern
    ) {

        if (guardianMovementPattern != null) {
            guardianMovementPattern.end();
        }

        guardianMovementPattern = movementPattern;

        if (movementPattern != null) {
            movementPattern.start();
        }
    }

    // --------------------------------------------------
    // Attack management
    // --------------------------------------------------

    public void setGuardianAttack(AstralGuardianAttack attack) {

        AstralGuardianAttack previousAttack = guardianAttack;

        if (previousAttack != null) {
            previousAttack.end();
        }

        boolean endingAttack =
                previousAttack != null && attack == null;

        guardianAttack = attack;

        if (endingAttack) {

            attackCooldownTicks = switch (phase) {
                case ONE -> 45;
                case TWO -> 35;
                case THREE -> 28;
            };

            if (previousAttack instanceof SpamProjectilesAttack) {

                postProjectileRecoveryTicks =
                        POST_PROJECTILE_RECOVERY_TICKS;

                attackCooldownTicks = Math.max(
                        attackCooldownTicks,
                        80
                );
            }

            if (previousAttack instanceof LightningZoneAttack) {

                arenaAttackCooldownTicks =
                        ARENA_ATTACK_REUSE_COOLDOWN_TICKS;
            }
        }

        if (attack != null) {
            attack.start();
        }
    }

    // --------------------------------------------------
    // Projectile cleanup
    // --------------------------------------------------

    /**
     * Removes only projectiles owned by this Guardian before a
     * lockdown arena starts.
     */
    private void discardLingeringGuardianProjectiles() {

        double radius = ARENA_PROJECTILE_CLEANUP_RADIUS;

        AABB searchBounds = new AABB(
                getX() - radius,
                level().getMinBuildHeight(),
                getZ() - radius,
                getX() + radius,
                level().getMaxBuildHeight(),
                getZ() + radius
        );

        for (AstralGuardianProjectile projectile :
                level().getEntitiesOfClass(
                        AstralGuardianProjectile.class,
                        searchBounds,
                        candidate -> candidate.isAlive()
                                && candidate.getOwner() == this
                )) {

            projectile.discard();
        }
    }

    // --------------------------------------------------
    // Fire immunity
    // --------------------------------------------------

    @Override
    public boolean fireImmune() {
        return true;
    }

    // --------------------------------------------------
    // Synced data initialization
    // --------------------------------------------------

    @Override
    protected void defineSynchedData(
            SynchedEntityData.Builder builder
    ) {

        super.defineSynchedData(builder);

        builder.define(CURRENT_SHIELD, 50000.0F);

        builder.define(MAXIMUM_SHIELD, 50000.0F);

        builder.define(BODY_YAW, 0.0F);
    }

    // --------------------------------------------------
    // Attributes
    // --------------------------------------------------

    public static AttributeSupplier.Builder createAttributes() {

        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0D);
    }

    // --------------------------------------------------
    // GeckoLib
    // --------------------------------------------------

    @Override
    public void registerControllers(
            AnimatableManager.ControllerRegistrar controllers
    ) {

        controllers.add(
                new AnimationController<>(
                        this,
                        "main_controller",
                        5,
                        state -> state.setAndContinue(IDLE)
                )
                        .triggerableAnim("spam_attack", SPAM_ATTACK)
                        .triggerableAnim("lazer_spin", LAZER_SPIN)
        );
    }

    // --------------------------------------------------
    // Removal
    // --------------------------------------------------

    @Override
    public void remove(RemovalReason reason) {

        // Stop any active attack before removing the entity.
        if (guardianAttack != null) {
            setGuardianAttack(null);
        }

        super.remove(reason);

        if (serverBossInfo != null) {
            serverBossInfo.removeAllPlayers();
        }
    }

    // --------------------------------------------------
    // Drops and experience
    // --------------------------------------------------

    @Override
    public boolean shouldDropExperience() {
        return true;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
