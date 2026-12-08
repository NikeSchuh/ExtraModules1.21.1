
package de.nike.extramodules2.entities.astralguardian;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class RandomLocationFollow extends AstralGuardianMovementPattern {

    // Preferred distance from the player.
    private static final double ORBIT_RADIUS = 14.0;

    // Distance boundaries.
    private static final double MIN_SAFE_DISTANCE = 11.5;
    private static final double LEASH_START = 22.0;
    private static final double MAX_DISTANCE = 30.0;

    // Position correction strength.
    private static final double NORMAL_GAIN = 0.16;
    private static final double EMERGENCY_GAIN = 0.24;

    // Orbital movement.
    private static final double ORBIT_SPEED = 0.008;

    // Prevent sudden movement of the desired orbital position.
    private static final double MAX_OFFSET_SPEED = 0.25;

    private double orbitAngle;

    private Vec3 lastTargetPosition = null;
    private Vec3 previousDesiredOffset = null;

    private boolean initialized;

    public RandomLocationFollow(AstralGuardianEntity guardian) {
        super(guardian);
    }

    @Override
    public void start() {
        initialized = false;
        lastTargetPosition = null;
        previousDesiredOffset = null;
    }

    @Override
    public void end() {
        initialized = false;
        lastTargetPosition = null;
        previousDesiredOffset = null;
    }

    private void initialize(LivingEntity target) {
        Vec3 offset = guardian.position().subtract(target.position());

        if (offset.x * offset.x + offset.z * offset.z > 0.01) {
            orbitAngle = Math.atan2(offset.z, offset.x);
        } else {
            orbitAngle = guardian.getRandom().nextDouble() * Math.PI * 2.0;
        }

        lastTargetPosition = target.position();

        initialized = true;
    }

    private double smoothStep(double min, double max, double value) {
        double t = Math.max(0.0, Math.min(1.0,
                (value - min) / (max - min)));

        return t * t * (3.0 - 2.0 * t);
    }

    private Vec3 limitLength(Vec3 vector, double maxLength) {
        double length = vector.length();

        if (length > maxLength && length > 0.0001) {
            return vector.scale(maxLength / length);
        }

        return vector;
    }

    @Override
    public void serverTick() {
        super.serverTick();

        LivingEntity target = guardian.getTarget();

        if (target == null) return;

        if (!initialized) {
            initialize(target);
            return;
        }

        /*
         * 1. MEASURE PLAYER MOVEMENT
         *
         * Do not use getDeltaMovement().
         * Measure the actual positional displacement instead.
         */

        Vec3 targetPosition = target.position();

        Vec3 targetVelocity = targetPosition.subtract(
                lastTargetPosition
        );

        lastTargetPosition = targetPosition;

        /*
         * 2. CALCULATE RELATIVE POSITION
         */

        Vec3 playerCenter = targetPosition.add(
                0, target.getBbHeight() * 0.5, 0
        );

        Vec3 guardianCenter = guardian.position().add(
                0, guardian.getBbHeight() * 0.5, 0
        );

        Vec3 separation = guardianCenter.subtract(playerCenter);

        double distance = separation.length();

        Vec3 radialDirection;

        if (distance > 0.0001) {
            radialDirection = separation.scale(1.0 / distance);
        } else {
            radialDirection = new Vec3(
                    Math.cos(orbitAngle),
                    0,
                    Math.sin(orbitAngle)
            );
        }

        /*
         * 3. ORBIT POSITION
         *
         * Continuously move around the player.
         * No random destination changes.
         */

        orbitAngle += ORBIT_SPEED;

        double radius = ORBIT_RADIUS
                + Math.sin(orbitAngle * 1.7) * 0.75;

        double height = 2.5
                + Math.sin(orbitAngle * 2.3) * 0.8;

        Vec3 orbitOffset = new Vec3(
                Math.cos(orbitAngle) * radius,
                height,
                Math.sin(orbitAngle) * radius
        );

        /*
         * 4. DIRECT PURSUIT POSITION
         *
         * Position the guardian 14 blocks away from the player,
         * on the side where the guardian currently is.
         */

        Vec3 pursuitOffset = radialDirection.scale(ORBIT_RADIUS);

        /*
         * 5. LEASH BLENDING
         *
         * Gradually transition from orbiting to direct pursuit.
         */

        double leashBlend = smoothStep(
                LEASH_START,
                MAX_DISTANCE,
                distance
        );

        // Push the guardian away when it gets too close.
        double safetyBlend = 1.0 - smoothStep(
                MIN_SAFE_DISTANCE,
                ORBIT_RADIUS + 0.5,
                distance
        );

        double blend = Math.max(leashBlend, safetyBlend);

        Vec3 desiredOffset = orbitOffset.lerp(
                pursuitOffset,
                blend
        );

        /*
         * 6. MOVING DESTINATION VELOCITY
         *
         * Account for the orbital position changing over time.
         */

        Vec3 desiredOffsetVelocity = Vec3.ZERO;

        if (previousDesiredOffset != null) {
            desiredOffsetVelocity = limitLength(
                    desiredOffset.subtract(previousDesiredOffset),
                    MAX_OFFSET_SPEED
            );
        }

        previousDesiredOffset = desiredOffset;

        /*
         * 7. POSITION-BASED CONTROL
         *
         * The closer the guardian is to its desired position,
         * the less correction it applies.
         *
         * Gain below 1 prevents positional overshooting.
         */

        Vec3 positionError = desiredOffset.subtract(separation);

        double gain = NORMAL_GAIN
                + (EMERGENCY_GAIN - NORMAL_GAIN) * leashBlend;

        Vec3 correctionVelocity = positionError.scale(gain);

        /*
         * 8. FINAL VELOCITY
         *
         * Actual player displacement
         * + orbital destination movement
         * + positional correction.
         *
         * No maximum velocity.
         * No accumulated acceleration.
         */

        Vec3 nextVelocity = targetVelocity
                .add(desiredOffsetVelocity)
                .add(correctionVelocity);

        guardian.setDeltaMovement(nextVelocity);

        /*
         * 9. ROTATION
         */

        guardian.faceLocation(target.position());
    }
}
