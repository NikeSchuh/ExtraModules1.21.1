
package de.nike.extramodules2.entities.astralguardian.attacks;

import com.brandon3055.brandonscore.network.BCoreNetwork;
import de.nike.extramodules2.entities.EMEntities;
import de.nike.extramodules2.entities.astralguardian.ArenaAttck;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import de.nike.extramodules2.entities.projectiles.AstralGuardianProjectile;
import de.nike.extramodules2.entities.projectiles.AstralLightning;

import de.nike.extramodules2.utils.NikesMath;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

public class LightningZoneAttack extends ArenaAttck {

    // --------------------------------------------------
    // Configuration
    // --------------------------------------------------

    // 6 strikes per second. Change to 10.0 for a faster barrage.
    private static final double STRIKES_PER_SECOND = 15.0;

    private static final int STRIKE_TICKS = 30;

    private static final float LIGHTNING_SIZE = 4F;
    private static final float LIGHTNING_DAMAGE = 6000.0F;

    private static final Vector3f LIGHTNING_PINK =
            new Vector3f(1.0F, 0.02F, 0.65F);

    // Distance between strikes along a line.
    private static final double LINE_SPACING = 1.0;

    private static final int MAX_STRIKES_PER_PATTERN = 64;

    private static final double WALL_MARGIN = 1.5;

    private static final int MIN_BOUNCES = 3;
    private static final int MAX_BOUNCES = 4;

    private static final double TRIANGLE_RADIUS = 0.82;

    // --------------------------------------------------
    // Pattern storage
    // --------------------------------------------------

    private final double[] pathX = new double[8];
    private final double[] pathZ = new double[8];

    // Pending lightning positions.
    private final double[] pendingX =
            new double[MAX_STRIKES_PER_PATTERN];

    private final double[] pendingZ =
            new double[MAX_STRIKES_PER_PATTERN];

    private int pendingCount = 0;
    private int pendingIndex = 0;

    // Fractional tick accumulator for precise strike timing.
    private double spawnAccumulator = 0.0;

    // Pattern sequence counter.
    private int patternIndex = 0;

    public LightningZoneAttack(
            AstralGuardianEntity entity,
            Vec3 arenaCenter,
            float radius
    ) {
        super(entity, arenaCenter, radius);
    }

    // --------------------------------------------------
    // Attack lifecycle
    // --------------------------------------------------

    private AstralGuardianProjectile shootProjectile(float damage, boolean trueDamage, int liveTime, int chaseStart, int chaseTime, float minSpeed, float maxSpeed, Vector3f color, Vector3f trailColor) {
        AstralGuardianProjectile projectile = new AstralGuardianProjectile(EMEntities.ASTRAL_PROJECTILE.get(), guardian.level());

        projectile.setColor(color);
        projectile.setTrailColor(trailColor);
        projectile.setPos(guardian.position());
        projectile.setDamage(damage);
        projectile.setOwner(guardian);
        projectile.setTarget(guardian.getTarget());
        projectile.setSpeed(NikesMath.randomVec3(minSpeed, maxSpeed));
        projectile.setTrueDamage(trueDamage);
        projectile.setLiveTime(liveTime);
        projectile.setChaseCooldown(chaseStart);
        projectile.setChaseTime(chaseTime);

        guardian.level().addFreshEntity(projectile);
        return projectile;
    }

    @Override
    public void start() {
        super.start();

        guardian.triggerAnim(
                "main_controller",
                "spam_attack"
        );

        guardian.setDamageReduction(0.8F);
    }

    @Override
    public void end() {
        super.end();

        guardian.stopTriggeredAnim(
                "main_controller",
                "spam_attack"
        );

        guardian.setDamageReduction(0.0F);

        pendingCount = 0;
        pendingIndex = 0;
    }

    @Override
    public void serverTick() {
        super.serverTick();

        if(tickCount > 800) {
            guardian.setGuardianAttack(null);
            return;
        }

        if (!(guardian.level() instanceof ServerLevel level)) return;
        if (arenaCenter == null || radius <= WALL_MARGIN) return;

        if(tickCount % 8 == 0) {
            AstralGuardianProjectile projectile = shootProjectile(50, true, 200, 100, 110, 5.0F, 7.0F, new Vector3f(0.9F, 0.6F, 0.1F), new Vector3f(0.1F, 0.6F, 0.9F));
            projectile.setDeltaMovement(NikesMath.randomFloat(-0.1f, 0.1f), 0.8F, NikesMath.randomFloat(-0.1f, 0.1f));
            projectile.setBlockCollisions(true);
            projectile.setGriefing(false);
            BCoreNetwork.sendSound(guardian.level(), guardian, SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 32.0F, 0.5F, false);
        }

        if(tickCount % 70 == 0) {
            for (int i = 0; i < 16; i++) {

                // Uniform random distribution within the arena radius.
                double angle = level.random.nextDouble() * Math.PI * 2.0;
                double distance = Math.sqrt(level.random.nextDouble()) * radius;

                double x = arenaCenter.x + Math.cos(angle) * distance;
                double z = arenaCenter.z + Math.sin(angle) * distance;

                // Find the ground beneath the generated position.
                int groundY = level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Mth.floor(x),
                        Mth.floor(z)
                );

                AstralLightning lightning = new AstralLightning(
                        EMEntities.ASTRAL_LIGHTNING.get(),
                        level
                );

                lightning.setPos(x, groundY, z);
                lightning.setOwner(guardian);

                lightning.configure(
                        50,
                        5.0F,
                        8000.0F
                );

                lightning.setTrueDamage(false);
                lightning.setGriefing(false);
                lightning.setColor(new Vector3f(0.15F, 0.35F, 1.0F));

                level.addFreshEntity(lightning);
            }
        }

        if (pendingIndex >= pendingCount) {

            pendingCount = 0;
            pendingIndex = 0;

            // Two ricochets followed by one triangle.
            if (patternIndex % 3 == 2) {
                drawTrianglePattern(level);
            } else {
                drawRicochetPattern(level);
            }

            patternIndex++;
        }

        // Add the desired number of strikes per game tick.
        spawnAccumulator += STRIKES_PER_SECOND / 20.0;

        // Spawn the queued strikes gradually.
        while (spawnAccumulator >= 1.0
                && pendingIndex < pendingCount) {

            spawnQueuedLightning(level);

            pendingIndex++;
            spawnAccumulator -= 1.0;
        }
    }

    // --------------------------------------------------
    // Spawn next queued lightning
    // --------------------------------------------------

    private void spawnQueuedLightning(ServerLevel level) {

        double x = pendingX[pendingIndex];
        double z = pendingZ[pendingIndex];

        int groundY = level.getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mth.floor(x),
                Mth.floor(z)
        );

        strikeLightning(
                level,
                x,
                groundY,
                z,
                STRIKE_TICKS,
                LIGHTNING_SIZE,
                LIGHTNING_DAMAGE,
                true,
                false,
                LIGHTNING_PINK
        );
    }

    // --------------------------------------------------
    // Lightning creation
    // --------------------------------------------------

    private void strikeLightning(
            ServerLevel level,
            double x,
            double y,
            double z,
            int ticks,
            float size,
            float damage,
            boolean trueDamage,
            boolean griefing,
            Vector3f color
    ) {

        AstralLightning lightning = new AstralLightning(
                EMEntities.ASTRAL_LIGHTNING.get(),
                level
        );

        lightning.setPos(x, y, z);
        lightning.setOwner(guardian);

        lightning.configure(
                ticks,
                size,
                damage
        );

        lightning.setTrueDamage(trueDamage);
        lightning.setGriefing(griefing);
        lightning.setColor(color);

        level.addFreshEntity(lightning);
    }

    // --------------------------------------------------
    // Ricochet pattern
    // --------------------------------------------------

    private void drawRicochetPattern(ServerLevel level) {

        double safeRadius = radius - WALL_MARGIN;

        // Random starting position.
        double startAngle =
                level.random.nextDouble() * Math.PI * 2.0;

        double startDistance =
                safeRadius * (
                        0.25 + level.random.nextDouble() * 0.25
                );

        double px = Math.cos(startAngle) * startDistance;
        double pz = Math.sin(startAngle) * startDistance;

        // Initial direction.
        double directionAngle =
                level.random.nextDouble() * Math.PI * 2.0;

        double dx = Math.cos(directionAngle);
        double dz = Math.sin(directionAngle);

        pathX[0] = arenaCenter.x + px;
        pathZ[0] = arenaCenter.z + pz;

        int bounceCount =
                MIN_BOUNCES + level.random.nextInt(
                        MAX_BOUNCES - MIN_BOUNCES + 1
                );

        int pointCount = 1;

        // Calculate wall collisions and reflections.
        for (int i = 0; i < bounceCount; i++) {

            double b = px * dx + pz * dz;

            double c =
                    px * px + pz * pz
                            - safeRadius * safeRadius;

            double discriminant = b * b - c;

            if (discriminant < 0.0) break;

            double distance =
                    -b + Math.sqrt(discriminant);

            if (distance <= 0.0) break;

            // Collision position relative to arena center.
            double hitX = px + dx * distance;
            double hitZ = pz + dz * distance;

            pathX[pointCount] = arenaCenter.x + hitX;
            pathZ[pointCount] = arenaCenter.z + hitZ;

            pointCount++;

            // Wall normal.
            double nx = hitX / safeRadius;
            double nz = hitZ / safeRadius;

            // Reflect direction.
            double dot = dx * nx + dz * nz;

            dx -= 2.0 * dot * nx;
            dz -= 2.0 * dot * nz;

            // Normalize.
            double directionLength = Math.sqrt(dx * dx + dz * dz);

            if (directionLength < 0.0001) break;

            dx /= directionLength;
            dz /= directionLength;

            // Move slightly inside the arena.
            px = hitX - nx * 0.001;
            pz = hitZ - nz * 0.001;
        }

        if (pointCount >= 2) {
            drawPolyline(pointCount);
        }
    }

    // --------------------------------------------------
    // Triangle pattern
    // --------------------------------------------------

    private void drawTrianglePattern(ServerLevel level) {

        double safeRadius =
                (radius - WALL_MARGIN) * TRIANGLE_RADIUS;

        double rotation =
                level.random.nextDouble() * Math.PI * 2.0;

        // Three equidistant points.
        for (int i = 0; i < 3; i++) {

            double angle =
                    rotation + i * (Math.PI * 2.0 / 3.0);

            pathX[i] =
                    arenaCenter.x + Math.cos(angle) * safeRadius;

            pathZ[i] =
                    arenaCenter.z + Math.sin(angle) * safeRadius;
        }

        // Close triangle.
        pathX[3] = pathX[0];
        pathZ[3] = pathZ[0];

        drawPolyline(4);
    }

    // --------------------------------------------------
    // Convert path into sequential strike positions
    // --------------------------------------------------

    private void drawPolyline(int pointCount) {

        if (pointCount < 2) return;

        double totalLength = 0.0;

        // Calculate total path length.
        for (int i = 0; i < pointCount - 1; i++) {

            double dx = pathX[i + 1] - pathX[i];
            double dz = pathZ[i + 1] - pathZ[i];

            totalLength += Math.sqrt(dx * dx + dz * dz);
        }

        if (totalLength < 0.01) return;

        // Adapt spacing to the maximum strike budget.
        int sampleCount = Math.min(
                MAX_STRIKES_PER_PATTERN,
                Math.max(
                        2,
                        (int) Math.ceil(totalLength / LINE_SPACING) + 1
                )
        );

        // Sample evenly across the entire polyline.
        for (int sample = 0; sample < sampleCount; sample++) {

            double targetDistance =
                    totalLength * sample / (sampleCount - 1.0);

            double traversed = 0.0;

            for (int segment = 0;
                 segment < pointCount - 1;
                 segment++) {

                double x1 = pathX[segment];
                double z1 = pathZ[segment];

                double x2 = pathX[segment + 1];
                double z2 = pathZ[segment + 1];

                double dx = x2 - x1;
                double dz = z2 - z1;

                double segmentLength =
                        Math.sqrt(dx * dx + dz * dz);

                if (targetDistance <= traversed + segmentLength
                        || segment == pointCount - 2) {

                    double progress = segmentLength < 0.0001
                            ? 0.0
                            : Mth.clamp(
                            (float) (
                                    (targetDistance - traversed)
                                            / segmentLength
                            ),
                            0.0F,
                            1.0F
                    );

                    pendingX[sample] =
                            x1 + dx * progress;

                    pendingZ[sample] =
                            z1 + dz * progress;

                    break;
                }

                traversed += segmentLength;
            }
        }

        pendingCount = sampleCount;
        pendingIndex = 0;
    }
}
