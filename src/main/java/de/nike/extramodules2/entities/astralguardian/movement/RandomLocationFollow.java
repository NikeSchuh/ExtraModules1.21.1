package de.nike.extramodules2.entities.astralguardian.movement;

import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Smooth orbital pursuit. Horizontal movement follows the target, but vertical
 * movement is based on the terrain height instead of the target's jump animation.
 */
public class RandomLocationFollow extends AstralGuardianMovementPattern {

    private static final double ORBIT_RADIUS = 14.0D;
    private static final double ORBIT_SPEED = 0.008D;
    private static final double ORBIT_RADIUS_WAVE = 0.65D;

    private static final double HORIZONTAL_GAIN = 0.13D;
    private static final double EMERGENCY_GAIN = 0.20D;
    private static final double MAX_HORIZONTAL_CORRECTION = 0.65D;
    private static final double MAX_TARGET_HORIZONTAL_SPEED = 0.85D;
    private static final double MAX_ORBIT_OFFSET_SPEED = 0.18D;

    private static final double HEIGHT_ABOVE_GROUND = 13.0D;
    private static final double MIN_CLEARANCE_ABOVE_GROUND = 9.0D;
    private static final double VERTICAL_GAIN = 0.065D;
    private static final double MAX_VERTICAL_SPEED = 0.32D;

    private double orbitAngle;
    private Vec3 lastTargetPosition;
    private Vec3 previousOrbitOffset;
    private double fallbackAltitude;
    private boolean initialized;

    public RandomLocationFollow(AstralGuardianEntity guardian) {
        super(guardian);
    }

    @Override
    public void start() {
        initialized = false;
        lastTargetPosition = null;
        previousOrbitOffset = null;
    }

    @Override
    public void end() {
        initialized = false;
        lastTargetPosition = null;
        previousOrbitOffset = null;
    }

    private void initialize(LivingEntity target) {
        Vec3 horizontalOffset = new Vec3(
                guardian.getX() - target.getX(),
                0.0D,
                guardian.getZ() - target.getZ()
        );

        if (horizontalOffset.lengthSqr() > 0.01D) {
            orbitAngle = Math.atan2(horizontalOffset.z, horizontalOffset.x);
        } else {
            orbitAngle = guardian.getRandom().nextDouble() * Math.PI * 2.0D;
        }

        lastTargetPosition = target.position();
        fallbackAltitude = guardian.getY();
        previousOrbitOffset = null;
        initialized = true;
    }

    private Vec3 limitLength(Vec3 vector, double maxLength) {
        double length = vector.length();
        if (length > maxLength && length > 0.0001D) {
            return vector.scale(maxLength / length);
        }
        return vector;
    }

    private int groundHeight(double x, double z) {
        return guardian.level().getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mth.floor(x),
                Mth.floor(z)
        );
    }

    @Override
    public void serverTick() {
        super.serverTick();

        LivingEntity target = guardian.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        if (!initialized) {
            initialize(target);
            return;
        }

        Vec3 targetPosition = target.position();

        // Track only X/Z displacement. Player jumping and falling do not pull the Guardian vertically.
        Vec3 targetHorizontalVelocity = new Vec3(
                targetPosition.x - lastTargetPosition.x,
                0.0D,
                targetPosition.z - lastTargetPosition.z
        );
        lastTargetPosition = targetPosition;
        targetHorizontalVelocity = limitLength(targetHorizontalVelocity, MAX_TARGET_HORIZONTAL_SPEED);

        orbitAngle += ORBIT_SPEED;
        double radius = ORBIT_RADIUS + Math.sin(orbitAngle * 1.7D) * ORBIT_RADIUS_WAVE;

        Vec3 desiredOrbitOffset = new Vec3(
                Math.cos(orbitAngle) * radius,
                0.0D,
                Math.sin(orbitAngle) * radius
        );

        Vec3 orbitOffsetVelocity = Vec3.ZERO;
        if (previousOrbitOffset != null) {
            orbitOffsetVelocity = limitLength(
                    desiredOrbitOffset.subtract(previousOrbitOffset),
                    MAX_ORBIT_OFFSET_SPEED
            );
        }
        previousOrbitOffset = desiredOrbitOffset;

        Vec3 desiredHorizontalPosition = new Vec3(
                targetPosition.x + desiredOrbitOffset.x,
                0.0D,
                targetPosition.z + desiredOrbitOffset.z
        );
        Vec3 currentHorizontalPosition = new Vec3(guardian.getX(), 0.0D, guardian.getZ());
        Vec3 horizontalError = desiredHorizontalPosition.subtract(currentHorizontalPosition);

        double distance = horizontalError.length();
        double gain = distance > 22.0D ? EMERGENCY_GAIN : HORIZONTAL_GAIN;
        Vec3 correctionVelocity = limitLength(
                horizontalError.scale(gain),
                MAX_HORIZONTAL_CORRECTION
        );

        Vec3 horizontalVelocity = targetHorizontalVelocity
                .add(orbitOffsetVelocity)
                .add(correctionVelocity);

        // Follow changes in terrain elevation, not the target's instantaneous Y coordinate.
        int targetGroundY = groundHeight(target.getX(), target.getZ());
        int guardianGroundY = groundHeight(guardian.getX(), guardian.getZ());
        int minBuildHeight = guardian.level().getMinBuildHeight();

        double desiredY;
        if (targetGroundY > minBuildHeight + 1) {
            desiredY = targetGroundY + HEIGHT_ABOVE_GROUND;
            fallbackAltitude = desiredY;
        } else {
            // In a void, retain the established altitude instead of bobbing with the player.
            desiredY = fallbackAltitude;
        }

        // Never allow the no-physics Guardian to settle inside the terrain beneath it.
        if (guardianGroundY > minBuildHeight + 1) {
            desiredY = Math.max(desiredY, guardianGroundY + MIN_CLEARANCE_ABOVE_GROUND);
        }

        desiredY = Math.min(desiredY, guardian.level().getMaxBuildHeight() - 8.0D);

        double verticalError = desiredY - guardian.getY();
        double verticalVelocity = Mth.clamp(
                verticalError * VERTICAL_GAIN,
                -MAX_VERTICAL_SPEED,
                MAX_VERTICAL_SPEED
        );

        // A final ground-clearance guard handles sudden terrain changes beneath the Guardian.
        if (guardianGroundY > minBuildHeight + 1
                && guardian.getY() < guardianGroundY + MIN_CLEARANCE_ABOVE_GROUND) {
            verticalVelocity = Math.max(verticalVelocity, 0.22D);
        }

        guardian.setDeltaMovement(horizontalVelocity.x, verticalVelocity, horizontalVelocity.z);
        guardian.faceLocation(target.position());
    }
}
