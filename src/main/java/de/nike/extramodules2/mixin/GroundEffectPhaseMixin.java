package de.nike.extramodules2.mixin;

import codechicken.lib.vec.Vector3;
import com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity;
import com.brandon3055.draconicevolution.entity.guardian.GuardianFightManager;
import com.brandon3055.draconicevolution.entity.guardian.control.GroundEffectPhase;
import com.brandon3055.draconicevolution.entity.guardian.control.PhaseType;
import de.nike.extramodules2.entities.EMEntities;
import de.nike.extramodules2.entities.projectiles.DraconicLightning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Mixin(GroundEffectPhase.class)
public abstract class GroundEffectPhaseMixin {

    @Unique
    private static final int EM_LINE_COUNT = 5;
    @Unique
    private static final int EM_LIGHTNINGS_PER_TICK = 4;
    @Unique
    private static final double EM_LINE_SPACING = 4.0;
    @Unique
    private final Random em$random = new Random();
    @Unique
    private final Map<UUID, Double> em$radialVelocities = new HashMap<>();
    @Unique
    private final Map<UUID, Double> em$angularVelocities = new HashMap<>();
    @Unique
    private final List<Vec3> em$lineQueue = new ArrayList<>();
    @Unique
    private int em$lightnings = 350;
    @Unique
    private int em$lineQueueIndex = 0;
    @Unique
    private boolean em$lineQueueInitialized = false;

    @Inject(method = "initPhase", at = @At("HEAD"))
    private void em$resetLines(CallbackInfo ci) {
        em$lineQueue.clear();
        em$lineQueueIndex = 0;
        em$lineQueueInitialized = false;
        em$lightnings = 350;
    }

    @Unique
    private void em$initializeArenaLines(DraconicGuardianEntity guardian) {
        BlockPos origin = guardian.getArenaOrigin();
        if (origin == null) return;

        lineCoolDown = 250;

        double centerX = origin.getX() + 0.5;
        double centerZ = origin.getZ() + 0.5;

        double radius = GuardianFightManager.CRYSTAL_DIST_FROM_CENTER * 0.97;

        List<List<Vec3>> lines = new ArrayList<>();

        for (int line = 0; line < EM_LINE_COUNT; line++) {

            // Random line direction.
            double angle = em$random.nextDouble() * Math.PI * 2;

            double dirX = Math.cos(angle);
            double dirZ = Math.sin(angle);

            // Perpendicular direction.
            double normalX = -dirZ;
            double normalZ = dirX;

            // Random distance from arena center.
            double offset = (em$random.nextDouble() * 2 - 1) * radius * 0.45;

            // Calculate chord length inside the circular arena.
            double halfLength = Math.sqrt(radius * radius - offset * offset);

            double startX = centerX + normalX * offset - dirX * halfLength;
            double startZ = centerZ + normalZ * offset - dirZ * halfLength;

            double endX = centerX + normalX * offset + dirX * halfLength;
            double endZ = centerZ + normalZ * offset + dirZ * halfLength;

            // Randomize drawing direction.
            if (em$random.nextBoolean()) {
                double tempX = startX;
                double tempZ = startZ;

                startX = endX;
                startZ = endZ;

                endX = tempX;
                endZ = tempZ;
            }

            double length = Math.hypot(endX - startX, endZ - startZ);

            int intervals = Math.max(1, (int) Math.ceil(length / EM_LINE_SPACING));

            List<Vec3> points = new ArrayList<>();

            for (int i = 0; i <= intervals; i++) {

                double t = (double) i / intervals;

                double x = startX + (endX - startX) * t;
                double z = startZ + (endZ - startZ) * t;

                points.add(new Vec3(x, 0, z));
            }

            lines.add(points);
        }

        int maxPoints = lines.stream().mapToInt(List::size).max().orElse(0);

        for (int i = 0; i < maxPoints; i++) {
            for (List<Vec3> line : lines) {

                if (i < line.size()) {
                    em$lineQueue.add(line.get(i));
                }
            }
        }

        em$lineQueueIndex = 0;
        em$lineQueueInitialized = true;
    }

    @Unique
    private void em$spawnLineLightning(DraconicGuardianEntity cause, double x, double z) {
        Level level = cause.level();
        Vec3 start = new Vec3(x, level.getMaxBuildHeight() - 1, z);
        Vec3 end = new Vec3(x, level.getMinBuildHeight(), z);

        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, cause));

        if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection() != Direction.UP) {
            return;
        }

        Vec3 groundPos = hit.getLocation();

        DraconicLightning lightning = new DraconicLightning(EMEntities.DRACONIC_LIGHTNING.get(), level);

        lightning.configure(40, 1.0F, 600);
        lightning.setCause(cause);

        lightning.setPos(groundPos.x, groundPos.y, groundPos.z);
        level.addFreshEntity(lightning);
    }

    @Unique
    private int lineCoolDown = 250;

    @Unique
    private void em$drawArenaLines(DraconicGuardianEntity guardian) {

        if (!em$lineQueueInitialized) {
            em$initializeArenaLines(guardian);
        }

        if (!em$lineQueueInitialized) return;

        boolean lineDone = false;

        for (int i = 0; i < EM_LIGHTNINGS_PER_TICK; i++) {

            if (em$lineQueueIndex >= em$lineQueue.size()) {
                lineDone = true;
                break;
            }

            Vec3 point = em$lineQueue.get(em$lineQueueIndex++);

            em$spawnLineLightning(guardian, point.x, point.z);
        }
        if(lineDone) {
            lineCoolDown--;
            if(lineCoolDown <= 0) {
                em$initializeArenaLines(guardian);
            }
        }
    }

    @Inject(method = "serverTick", at = @At("HEAD"))
    private void em$serverTick(CallbackInfo info) {

        GroundEffectPhase phase = (GroundEffectPhase) (Object) this;

        if (!phase.isCharged()) {
            return;
        }


        DraconicGuardianEntity guardian = ((PhaseAccessor) this).getGuardian();

        if (guardian == null || guardian.getFightManager() == null) {
            return;
        }

        em$drawArenaLines(guardian);

        guardian.getFightManager().getTrackedPlayers().stream().findFirst().ifPresent(player -> {
            em$strikeLightning(guardian, player);
        });

        // Count attack ticks, not individual strikes.
        em$lightnings--;

        if (em$lightnings <= 0) {
            guardian.getPhaseManager().setPhase(PhaseType.START);
        }

        updateSpinFire();

        guardian.getFightManager().getTrackedPlayers().stream().findFirst().ifPresent(player -> {
           lookAtPlayer(guardian, player);
        });


    }

    @Unique
    private void lookAtPlayer(DraconicGuardianEntity guardian, ServerPlayer target) {
        Vector3 targetPos = Vector3.fromEntity(target);
        Vector3 dirVec = targetPos.copy();
        dirVec.subtract(guardian.position());
        dirVec.normalize();
        double dirVecXZDist = Math.sqrt(dirVec.x * dirVec.x + dirVec.z * dirVec.z);
        float targetYaw = (float)(Mth.atan2(dirVec.x, dirVec.z) * (double)(180F / (float)Math.PI));
        float targetPitch = (float)(Mth.atan2(dirVec.y, dirVecXZDist) * (double)(180F / (float)Math.PI));
        guardian.setYRot(guardian.getYRot() + (-targetYaw - 180.0F));
        guardian.setXRot(guardian.getXRot() + targetPitch + 180.0F);
    }

    @Shadow
    protected abstract void updateSpinFire();

    // --------------------------------------------------
    // DISABLE WITHERS
    // --------------------------------------------------

    @Inject(method = "summonWither", at = @At("HEAD"), cancellable = true)
    private void em$cancelSummonWither(boolean loot, CallbackInfo info) {
        info.cancel();
    }

    @Inject(method = "updateWithers", at = @At("HEAD"), cancellable = true)
    private void em$cancelUpdateWithers(CallbackInfo info) {
        info.cancel();
    }


    @Unique
    private void em$strikeLightning(DraconicGuardianEntity cause, ServerPlayer target) {

        Level level = cause.level();
        BlockPos arenaOrigin = cause.getArenaOrigin();

        if (arenaOrigin == null) {
            return;
        }

        // Arena center.
        double centerX = arenaOrigin.getX() + 0.5;
        double centerZ = arenaOrigin.getZ() + 0.5;

        // Actual crystal ring radius.
        double arenaRadius = GuardianFightManager.CRYSTAL_DIST_FROM_CENTER;

        // Keep strikes slightly inside the outer boundary.
        double maxRadius = arenaRadius * 0.97;

        // Outer 50% of the arena.
        double outerRingInnerRadius = arenaRadius * 0.50;


        double relativeX = target.getX() - centerX;
        double relativeZ = target.getZ() - centerZ;

        double playerRadius = Math.hypot(relativeX, relativeZ);
        double playerAngle = Math.atan2(relativeZ, relativeX);

        Vec3 movement = target.getDeltaMovement();

        double velocityX = movement.x;
        double velocityZ = movement.z;

        double speed = Math.hypot(velocityX, velocityZ);


        double measuredRadialVelocity = 0;
        double measuredAngularVelocity = 0;

        if (playerRadius > 1.0) {
            measuredRadialVelocity = (relativeX * velocityX + relativeZ * velocityZ) / playerRadius;
            measuredAngularVelocity = (relativeX * velocityZ - relativeZ * velocityX) / (playerRadius * playerRadius);
        }

        UUID playerId = target.getUUID();

        // Smooth the measurements to avoid unstable predictions.

        double radialVelocity = em$smoothVelocity(em$radialVelocities, playerId, measuredRadialVelocity, 0.35);
        double angularVelocity = em$smoothVelocity(em$angularVelocities, playerId, measuredAngularVelocity, 0.35);


        // Time we go in the future
        double leadTicks = 30.0;

        double predictedRadius = playerRadius + radialVelocity * leadTicks * 0.75;
        double predictedAngle = playerAngle + angularVelocity * leadTicks * 0.85;

        // Keep prediction inside the arena.
        predictedRadius = Math.max(0, Math.min(maxRadius, predictedRadius));

        // Fast = wider spread
        double radialSpread = 10.0 + Math.min(8.0, speed * 30.0);

        // Angular spread corresponds to roughly 20-30 blocks
        // of tangential uncertainty at normal arena distances.
        double angularSpread = 0.28 + Math.min(0.18, speed * 0.5);


        for (int attempt = 0; attempt < 4; attempt++) {

            double targetRadius;

            /*
             * 70%: Focus around the predicted player radius.
             * 30%: Spread throughout the outer 50% of the arena.
             */
            if (em$random.nextDouble() < 0.70) {
                double radialOffset = em$random.nextGaussian() * radialSpread;

                targetRadius = em$reflectIntoRange(predictedRadius + radialOffset, 0, maxRadius);

            } else {
                double minSquared = outerRingInnerRadius * outerRingInnerRadius;
                double maxSquared = maxRadius * maxRadius;

                targetRadius = Math.sqrt(minSquared + em$random.nextDouble() * (maxSquared - minSquared));
            }

            double angleOffset = em$random.nextGaussian() * angularSpread;

            if (em$random.nextDouble() < 0.20) {
                angleOffset += (em$random.nextDouble() * 2.0 - 1.0) * 0.9;
            }

            double targetAngle = predictedAngle + angleOffset;

            double targetX = centerX + Math.cos(targetAngle) * targetRadius;
            double targetZ = centerZ + Math.sin(targetAngle) * targetRadius;

            Vec3 start = new Vec3(targetX, level.getMaxBuildHeight() - 1, targetZ);
            Vec3 end = new Vec3(targetX, level.getMinBuildHeight(), targetZ);

            BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, cause));

            if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection() != Direction.UP) {
                continue;
            }


            Vec3 groundPos = hit.getLocation();

            DraconicLightning lightning = new DraconicLightning(EMEntities.DRACONIC_LIGHTNING.get(), level);

            lightning.configure(40, 1.0F, 350);
            lightning.setCause(cause);

            lightning.setPos(groundPos.x, groundPos.y, groundPos.z);

            level.addFreshEntity(lightning);

            return;
        }
    }

    // --------------------------------------------------
    // VELOCITY SMOOTHING
    // --------------------------------------------------

    @Unique
    private double em$smoothVelocity(Map<UUID, Double> history, UUID playerId, double measured, double smoothing) {

        Double previous = history.get(playerId);

        double result = previous == null ? measured : previous + (measured - previous) * smoothing;

        history.put(playerId, result);

        return result;
    }

    // --------------------------------------------------
    // RADIAL REFLECTION
    // --------------------------------------------------

    @Unique
    private double em$reflectIntoRange(double value, double min, double max) {

        double range = max - min;

        if (range <= 0) {
            return min;
        }

        double offset = (value - min) % (range * 2.0);

        if (offset < 0) {
            offset += range * 2.0;
        }

        if (offset > range) {
            offset = range * 2.0 - offset;
        }

        return min + offset;
    }
}
