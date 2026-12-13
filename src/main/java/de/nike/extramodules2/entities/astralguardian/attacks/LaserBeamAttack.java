
package de.nike.extramodules2.entities.astralguardian.attacks;

import com.brandon3055.brandonscore.network.BCoreNetwork;
import com.brandon3055.draconicevolution.init.DEDamage;

import de.nike.extramodules2.entities.EMEntities;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianAttack;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import de.nike.extramodules2.entities.astralguardian.movement.LockOnSpot;
import de.nike.extramodules2.entities.astralguardian.movement.RandomLocationFollow;
import de.nike.extramodules2.entities.projectiles.AstralGuardianBeamEntity;

import de.nike.extramodules2.utils.EntityHitUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class LaserBeamAttack extends AstralGuardianAttack {

    // --------------------------------------------------
    // Configuration
    // --------------------------------------------------

    private static final int ATTACK_DURATION = 200;
    private static final int WINDUP_DURATION = 60;

    private static final float SPIN_ROTATIONS = 2.0F;

    private static final double BEAM_RANGE = 96.0D;
    private static final double BEAM_HIT_RADIUS = 1.35D;

    private static final float PHASE_TWO_DAMAGE = 1200.0F;
    private static final float PHASE_THREE_DAMAGE = 1800.0F;

    private static final int IMPACT_EXPLOSION_INTERVAL = 4;
    private static final float IMPACT_EXPLOSION_RADIUS = 2.5F;

    private static final float HAND_SPREAD_START = 0.20F;
    private static final float HAND_SPREAD_END = 0.42F;

    private static final double BEAM_ANGLE_DEGREES = 8.0D;
    private static final float BEAM_WIDTH = 0.055F;

    private static final int LEFT_BEAM_COLOR = 0x28DFFF;
    private static final int RIGHT_BEAM_COLOR = 0xFF35D6;

    // --------------------------------------------------
    // State
    // --------------------------------------------------

    private float initialYaw;

    private Vec3 initialAimDirection = new Vec3(0, 0, 1);

    private AstralGuardianBeamEntity leftBeam;
    private AstralGuardianBeamEntity rightBeam;

    private int lastLeftImpactExplosion = -1000;
    private int lastRightImpactExplosion = -1000;

    public LaserBeamAttack(AstralGuardianEntity entity) {
        super(entity);
    }

    // --------------------------------------------------
    // Start
    // --------------------------------------------------

    @Override
    public void start() {
        super.start();

        lastLeftImpactExplosion = -1000;
        lastRightImpactExplosion = -1000;

        leftBeam = null;
        rightBeam = null;

        LivingEntity target = guardian.getTarget();

        initialYaw = guardian.getYRot();

        if (target != null && target.isAlive()) {

            Vec3 targetCenter = target.position().add(
                    0.0D,
                    target.getBbHeight() * 0.5D,
                    0.0D
            );

            Vec3 aim = targetCenter.subtract(getBodyOrigin());

            if (aim.lengthSqr() > 1.0E-6D) {
                initialAimDirection = aim.normalize();
            }

            guardian.faceLocation(targetCenter);

            initialYaw = guardian.getYRot();

        } else {
            initialAimDirection = forwardFromYaw(initialYaw);
        }

        guardian.setGuardianMovementPattern(
                new LockOnSpot(guardian, guardian.position())
        );

        guardian.triggerAnim(
                "main_controller",
                "lazer_spin"
        );

        BCoreNetwork.sendSound(
                guardian.level(),
                guardian,
                SoundEvents.ENDER_DRAGON_GROWL,
                SoundSource.HOSTILE,
                40.0F,
                0.62F,
                false
        );
    }

    // --------------------------------------------------
    // Beam creation
    // --------------------------------------------------

    private AstralGuardianBeamEntity createBeam(
            ServerLevel level,
            int color
    ) {

        AstralGuardianBeamEntity beam =
                new AstralGuardianBeamEntity(
                        EMEntities.ASTRAL_GUARDIAN_BEAM.get(),
                        level
                );

        Vec3 origin = getBodyOrigin();

        beam.setBeam(
                origin,
                origin.add(0, 0.01D, 0),
                BEAM_WIDTH,
                color
        );

        level.addFreshEntity(beam);

        return beam;
    }

    private void ensureBeamEntities(ServerLevel level) {

        if (leftBeam == null || leftBeam.isRemoved()) {
            leftBeam = createBeam(level, LEFT_BEAM_COLOR);
        }

        if (rightBeam == null || rightBeam.isRemoved()) {
            rightBeam = createBeam(level, RIGHT_BEAM_COLOR);
        }
    }

    // --------------------------------------------------
    // Server tick
    // --------------------------------------------------

    @Override
    public void serverTick() {
        super.serverTick();

        if (tickCount >= ATTACK_DURATION) {
            guardian.setGuardianAttack(null);
            return;
        }

        if (!(guardian.level() instanceof ServerLevel level)) {
            return;
        }

        // ----------------------------------------------
        // Arm spreading
        // ----------------------------------------------

        float armProgress = Mth.clamp(
                tickCount / (float) WINDUP_DURATION,
                0.0F,
                1.0F
        );

        float easedProgress =
                armProgress * armProgress
                        * (3.0F - 2.0F * armProgress);

        float handSpread = Mth.lerp(
                easedProgress,
                HAND_SPREAD_START,
                HAND_SPREAD_END
        );

        // ----------------------------------------------
        // Rotation
        // ----------------------------------------------

        float spinDegrees = 0.0F;

        if (tickCount >= WINDUP_DURATION) {

            float spinProgress =
                    (tickCount - WINDUP_DURATION)
                            / (float) (
                            ATTACK_DURATION - WINDUP_DURATION - 1
                    );

            spinDegrees = 360.0F * SPIN_ROTATIONS
                    * Mth.clamp(spinProgress, 0.0F, 1.0F);
        }

        float currentYaw = initialYaw + spinDegrees;

        // Update actual server rotation AND synced body yaw.
        guardian.setYRot(currentYaw);
        guardian.setYBodyRot(currentYaw);
        guardian.setYHeadRot(currentYaw);
        guardian.setBodyYaw(currentYaw);

        // ----------------------------------------------
        // Laser activation
        // ----------------------------------------------

        if (tickCount == WINDUP_DURATION) {

            BCoreNetwork.sendSound(
                    level,
                    guardian,
                    SoundEvents.ENDER_DRAGON_SHOOT,
                    SoundSource.HOSTILE,
                    40.0F,
                    0.55F,
                    false
            );
        }

        if (tickCount < WINDUP_DURATION) {
            return;
        }

        ensureBeamEntities(level);

        DamageSource damageSource =
                DEDamage.guardianLaser(level, guardian);

        float damage = guardian.getAttackPhase() >= 3
                ? PHASE_THREE_DAMAGE
                : PHASE_TWO_DAMAGE;

        // ----------------------------------------------
        // Update and damage both beams
        // ----------------------------------------------

        updateBeam(
                level,
                leftBeam,
                -1.0D,
                handSpread,
                spinDegrees,
                LEFT_BEAM_COLOR,
                damageSource,
                damage,
                true
        );

        updateBeam(
                level,
                rightBeam,
                1.0D,
                handSpread,
                spinDegrees,
                RIGHT_BEAM_COLOR,
                damageSource,
                damage,
                false
        );

        // ----------------------------------------------
        // Mid-attack sound effect
        // ----------------------------------------------

        if (tickCount == 220) {

            BCoreNetwork.sendSound(
                    level,
                    guardian,
                    SoundEvents.LIGHTNING_BOLT_THUNDER,
                    SoundSource.HOSTILE,
                    40.0F,
                    0.82F,
                    false
            );
        }
    }

    // --------------------------------------------------
    // Beam update
    // --------------------------------------------------

    private void updateBeam(
            ServerLevel level,
            AstralGuardianBeamEntity beam,
            double side,
            float handSpread,
            float spinDegrees,
            int color,
            DamageSource damageSource,
            float damage,
            boolean left
    ) {

        if (beam == null || !beam.isAlive()) {
            return;
        }

        float yawRadians =
                guardian.getYRot() * Mth.DEG_TO_RAD;

        Vec3 right = new Vec3(
                Math.cos(yawRadians),
                0.0D,
                Math.sin(yawRadians)
        );

        Vec3 forward = new Vec3(
                -Math.sin(yawRadians),
                0.0D,
                Math.cos(yawRadians)
        );

        // ----------------------------------------------
        // Hand-relative beam origin
        // ----------------------------------------------

        double spreadDistance =
                guardian.getBbWidth() * handSpread;

        Vec3 beamOrigin = guardian.position()
                .add(
                        0.0D,
                        guardian.getBbHeight() * 0.58D,
                        0.0D
                )
                .add(right.scale(side * spreadDistance))
                .add(forward.scale(
                        guardian.getBbWidth() * 0.12D
                ));

        // ----------------------------------------------
        // Beam direction
        // ----------------------------------------------

        double spreadRadians =
                Math.toRadians(BEAM_ANGLE_DEGREES * side);

        Vec3 direction = rotateYaw(
                initialAimDirection,
                Math.toRadians(spinDegrees) + spreadRadians
        ).normalize();

        Vec3 requestedEnd =
                beamOrigin.add(direction.scale(BEAM_RANGE));

        // ----------------------------------------------
        // Block collision
        // ----------------------------------------------

        BlockHitResult blockHit = level.clip(
                new ClipContext(
                        beamOrigin,
                        requestedEnd,
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        guardian
                )
        );

        boolean blocked =
                blockHit.getType() != HitResult.Type.MISS;

        Vec3 beamEnd = blocked
                ? blockHit.getLocation()
                : requestedEnd;

        // ----------------------------------------------
        // Update synchronized beam geometry
        // ----------------------------------------------

        beam.setBeam(
                beamOrigin,
                beamEnd,
                BEAM_WIDTH,
                color
        );

        // ----------------------------------------------
        // Impact explosion
        // ----------------------------------------------

        if (blocked) {
            createImpactExplosion(
                    level,
                    beamEnd,
                    damageSource,
                    left
            );
        }

        // ----------------------------------------------
        // Entity damage
        // ----------------------------------------------

        damageEntitiesIntersectingBeam(
                level,
                beamOrigin,
                beamEnd,
                damageSource,
                damage
        );
    }

    // --------------------------------------------------
    // Impact explosion
    // --------------------------------------------------

    private void createImpactExplosion(
            ServerLevel level,
            Vec3 position,
            DamageSource source,
            boolean left
    ) {

        int lastExplosion = left
                ? lastLeftImpactExplosion
                : lastRightImpactExplosion;

        if (tickCount - lastExplosion
                < IMPACT_EXPLOSION_INTERVAL) {
            return;
        }

        level.explode(
                guardian,
                source,
                null,
                position.x,
                position.y,
                position.z,
                IMPACT_EXPLOSION_RADIUS,
                false,
                Level.ExplosionInteraction.NONE
        );

        if (left) {
            lastLeftImpactExplosion = tickCount;
        } else {
            lastRightImpactExplosion = tickCount;
        }
    }

    // --------------------------------------------------
    // Damage
    // --------------------------------------------------

    private void damageEntitiesIntersectingBeam(
            ServerLevel level,
            Vec3 start,
            Vec3 end,
            DamageSource source,
            float damage
    ) {

        AABB searchBounds = new AABB(start, end)
                .inflate(BEAM_HIT_RADIUS + 1.0D);

        for (LivingEntity victim : level.getEntitiesOfClass(
                LivingEntity.class,
                searchBounds,
                entity -> entity != guardian
                        && entity.isAlive()
                        && !entity.isSpectator()
        )) {

            // Test the actual hitbox rather than its center.
            if (victim.getBoundingBox()
                    .inflate(BEAM_HIT_RADIUS)
                    .clip(start, end)
                    .isEmpty()) {
                continue;
            }

            EntityHitUtils.trueDamageEntity(victim, source, damage, false);
        }
    }

    // --------------------------------------------------
    // Helpers
    // --------------------------------------------------

    private Vec3 getBodyOrigin() {
        return guardian.position().add(
                0.0D,
                guardian.getBbHeight() * 0.64D,
                0.0D
        );
    }

    private static Vec3 rotateYaw(
            Vec3 vector,
            double angle
    ) {

        double cos = Math.cos(angle);
        double sin = Math.sin(angle);

        return new Vec3(
                vector.x * cos - vector.z * sin,
                vector.y,
                vector.x * sin + vector.z * cos
        );
    }

    private static Vec3 forwardFromYaw(float yaw) {

        double radians = yaw * Mth.DEG_TO_RAD;

        return new Vec3(
                -Math.sin(radians),
                0.0D,
                Math.cos(radians)
        );
    }

    // --------------------------------------------------
    // End
    // --------------------------------------------------

    @Override
    public void end() {
        super.end();

        guardian.stopTriggeredAnim(
                "main_controller",
                "lazer_spin"
        );

        if (leftBeam != null) {
            leftBeam.discard();
            leftBeam = null;
        }

        if (rightBeam != null) {
            rightBeam.discard();
            rightBeam = null;
        }

        // Restore the Guardian's orientation.
        guardian.setYRot(initialYaw);
        guardian.setYBodyRot(initialYaw);
        guardian.setYHeadRot(initialYaw);
        guardian.setBodyYaw(initialYaw);

        guardian.setGuardianMovementPattern(
                new RandomLocationFollow(guardian)
        );

        LivingEntity target = guardian.getTarget();

        if (target != null && target.isAlive()) {
            guardian.faceLocation(target.position());
        }
    }
}
