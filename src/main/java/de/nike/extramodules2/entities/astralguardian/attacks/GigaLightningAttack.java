
package de.nike.extramodules2.entities.astralguardian.attacks;

import com.brandon3055.brandonscore.network.BCoreNetwork;

import de.nike.extramodules2.entities.EMEntities;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianAttack;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import de.nike.extramodules2.entities.projectiles.AstralLightning;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class GigaLightningAttack extends AstralGuardianAttack {

    // --------------------------------------------------
    // Timing
    // --------------------------------------------------

    private static final int FIRST_WAVE_TICK = 8;
    private static final int WAVE_INTERVAL = 34;

    private static final int WAVE_COUNT = 8;
    private static final int WARNING_TICKS = 30;
    private static final int END_TICK = 300;

    // --------------------------------------------------
    // Target prediction
    // --------------------------------------------------

    private static final double PREDICTION_TICKS = 18.0D;
    private static final double MAX_PREDICTION_SPEED = 0.35D;

    // Distance between the two strike zones.
    private static final double SECOND_ZONE_DISTANCE = 14.0D;

    // --------------------------------------------------
    // Lightning configuration
    // --------------------------------------------------

    private static final float LIGHTNING_SIZE = 6.0F;
    private static final float LIGHTNING_DAMAGE = 8500.0F;

    private static final double MARKER_RADIUS = 7.2D;
    private static final int MARKER_POINTS = 6;

    private static final Vector3f LIGHTNING_COLOR =
            new Vector3f(0.18F, 0.9F, 0.1F);

    // --------------------------------------------------
    // State
    // --------------------------------------------------

    private int nextWave;

    private final List<WarningMarker> warningMarkers =
            new ArrayList<>();

    private record WarningMarker(
            double x,
            double z,
            int startTick
    ) {}

    // --------------------------------------------------
    // Constructor
    // --------------------------------------------------

    public GigaLightningAttack(AstralGuardianEntity entity) {
        super(entity);
    }

    // --------------------------------------------------
    // Start
    // --------------------------------------------------

    @Override
    public void start() {
        super.start();

        nextWave = 0;
        warningMarkers.clear();

        guardian.triggerAnim(
                "main_controller",
                "spam_attack"
        );

        BCoreNetwork.sendSound(
                guardian.level(),
                guardian,
                SoundEvents.GUARDIAN_DEATH,
                SoundSource.HOSTILE,
                40.0F,
                0.65F,
                false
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
                "spam_attack"
        );

        warningMarkers.clear();
    }

    // --------------------------------------------------
    // Server tick
    // --------------------------------------------------

    @Override
    public void serverTick() {
        super.serverTick();

        if (tickCount >= END_TICK) {
            guardian.setGuardianAttack(null);
            return;
        }

        if (!(guardian.level() instanceof ServerLevel level)) {
            return;
        }

        LivingEntity target = guardian.getTarget();

        if (target == null || !target.isAlive()) {
            guardian.setGuardianAttack(null);
            return;
        }

        // --------------------------------------------------
        // Spawn next wave
        // --------------------------------------------------

        if (nextWave < WAVE_COUNT) {

            int scheduledTick =
                    FIRST_WAVE_TICK + nextWave * WAVE_INTERVAL;

            if (tickCount >= scheduledTick) {

                spawnWave(
                        level,
                        target,
                        nextWave
                );

                nextWave++;
            }
        }

        // --------------------------------------------------
        // Refresh warning markers
        // --------------------------------------------------

        if (tickCount % 6 == 0) {
            renderWarningMarkers(level);
        }
    }

    // --------------------------------------------------
    // Predict target position
    // --------------------------------------------------

    private Vec3 predictTargetPosition(LivingEntity target) {

        Vec3 velocity = target.getDeltaMovement();

        Vec3 horizontalVelocity = new Vec3(
                velocity.x,
                0.0D,
                velocity.z
        );

        double speed = horizontalVelocity.length();

        if (speed > MAX_PREDICTION_SPEED) {
            horizontalVelocity = horizontalVelocity.scale(
                    MAX_PREDICTION_SPEED / speed
            );
        }

        return target.position().add(
                horizontalVelocity.scale(PREDICTION_TICKS)
        );
    }

    // --------------------------------------------------
    // Second strike zone
    // --------------------------------------------------

    private Vec3 getSecondStrikeCenter(
            LivingEntity target,
            Vec3 primaryCenter,
            int waveIndex
    ) {

        Vec3 velocity = target.getDeltaMovement();

        Vec3 direction = new Vec3(
                velocity.x,
                0.0D,
                velocity.z
        );

        // Follow the player's movement direction.
        if (direction.lengthSqr() > 0.0025D) {

            direction = direction.normalize();

        } else {

            // If stationary, place the second zone
            // further away from the Guardian.

            direction = new Vec3(
                    primaryCenter.x - guardian.getX(),
                    0.0D,
                    primaryCenter.z - guardian.getZ()
            );

            if (direction.lengthSqr() < 0.0001D) {
                direction = new Vec3(1.0D, 0.0D, 0.0D);
            }

            direction = direction.normalize();
        }

        // Slightly vary separation between waves.
        double separation = SECOND_ZONE_DISTANCE
                + (waveIndex % 2) * 2.0D;

        return primaryCenter.add(
                direction.scale(separation)
        );
    }

    // --------------------------------------------------
    // Spawn wave
    // --------------------------------------------------

    private void spawnWave(
            ServerLevel level,
            LivingEntity target,
            int waveIndex
    ) {

        Vec3 primaryCenter =
                predictTargetPosition(target);

        Vec3 secondaryCenter =
                getSecondStrikeCenter(
                        target,
                        primaryCenter,
                        waveIndex
                );

        List<Vec3> pattern =
                createWavePattern(waveIndex);

        // Both zones are created during this same tick.
        spawnStrikeZone(
                level,
                primaryCenter,
                pattern,
                waveIndex,
                0
        );

        spawnStrikeZone(
                level,
                secondaryCenter,
                pattern,
                waveIndex,
                1
        );

        // One warning sound per simultaneous wave.
        float pitch = 0.75F + waveIndex * 0.055F;

        BCoreNetwork.sendSound(
                level,
                guardian,
                SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.HOSTILE,
                40.0F,
                pitch,
                false
        );
    }

    // --------------------------------------------------
    // Spawn one strike zone
    // --------------------------------------------------

    private void spawnStrikeZone(
            ServerLevel level,
            Vec3 center,
            List<Vec3> pattern,
            int waveIndex,
            int zoneIndex
    ) {

        double rotation =
                level.random.nextDouble() * Math.PI * 2.0D;

        // Give the two formations different orientations.
        rotation += zoneIndex * Math.PI * 0.37D;

        double cos = Math.cos(rotation);
        double sin = Math.sin(rotation);

        for (Vec3 offset : pattern) {

            double rotatedX =
                    offset.x * cos - offset.z * sin;

            double rotatedZ =
                    offset.x * sin + offset.z * cos;

            double jitterX =
                    (level.random.nextDouble() - 0.5D) * 0.8D;

            double jitterZ =
                    (level.random.nextDouble() - 0.5D) * 0.8D;

            double x = center.x + rotatedX + jitterX;
            double z = center.z + rotatedZ + jitterZ;

            spawnLightning(level, x, z);
        }
    }

    // --------------------------------------------------
    // Wave patterns
    // --------------------------------------------------

    private List<Vec3> createWavePattern(int wave) {

        List<Vec3> offsets = new ArrayList<>();

        switch (wave) {

            // Wave 1: Expanded 3x3 grid.
            case 0 -> {
                addGrid(offsets, 3, 3, 6.5D, 0, 0, false);
            }

            // Wave 2: Expanded ring and cross.
            case 1 -> {
                addRing(offsets, 10, 8.5D);
                addCross(offsets, 12.0D);
            }

            // Wave 3: Staggered grid.
            case 2 -> {
                addGrid(offsets, 4, 3, 5.8D, 0, 2.9D, true);
            }

            // Wave 4: Double ring.
            case 3 -> {
                addRing(offsets, 10, 7.5D);
                addRing(offsets, 14, 13.0D);
            }

            // Wave 5: Grid and outer ring.
            case 4 -> {
                addGrid(offsets, 4, 3, 5.5D, 2.75D, 0, true);
                addRing(offsets, 8, 13.0D);
            }

            // Wave 6: Wide grid.
            case 5 -> {
                addGrid(offsets, 5, 3, 5.2D, 0, 0, false);
            }

            // Wave 7: Wide perimeter bombardment.
            case 6 -> {
                addRing(offsets, 14, 14.0D);
                addCross(offsets, 10.0D);
            }

            // Wave 8: Final dense staggered formation.
            case 7 -> {
                addGrid(offsets, 5, 3, 5.4D, 0, 0, true);
                addRing(offsets, 8, 15.0D);
            }
        }

        return offsets;
    }

    // --------------------------------------------------
    // Grid generation
    // --------------------------------------------------

    private void addGrid(
            List<Vec3> offsets,
            int columns,
            int rows,
            double spacing,
            double offsetX,
            double offsetZ,
            boolean staggered
    ) {

        double startX =
                -(columns - 1) * spacing * 0.5D;

        double startZ =
                -(rows - 1) * spacing * 0.5D;

        for (int row = 0; row < rows; row++) {

            for (int column = 0; column < columns; column++) {

                double x = startX + column * spacing;
                double z = startZ + row * spacing;

                if (staggered && row % 2 == 1) {
                    x += spacing * 0.5D;
                }

                offsets.add(
                        new Vec3(
                                x + offsetX,
                                0.0D,
                                z + offsetZ
                        )
                );
            }
        }
    }

    // --------------------------------------------------
    // Ring generation
    // --------------------------------------------------

    private void addRing(
            List<Vec3> offsets,
            int count,
            double radius
    ) {

        for (int i = 0; i < count; i++) {

            double angle =
                    i * Math.PI * 2.0D / count;

            offsets.add(
                    new Vec3(
                            Math.cos(angle) * radius,
                            0.0D,
                            Math.sin(angle) * radius
                    )
            );
        }
    }

    // --------------------------------------------------
    // Cross generation
    // --------------------------------------------------

    private void addCross(
            List<Vec3> offsets,
            double radius
    ) {

        offsets.add(new Vec3(radius, 0, 0));
        offsets.add(new Vec3(-radius, 0, 0));
        offsets.add(new Vec3(0, 0, radius));
        offsets.add(new Vec3(0, 0, -radius));
    }

    // --------------------------------------------------
    // Spawn lightning
    // --------------------------------------------------

    private void spawnLightning(
            ServerLevel level,
            double x,
            double z
    ) {

        int groundY = level.getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mth.floor(x),
                Mth.floor(z)
        );

        AstralLightning lightning =
                new AstralLightning(
                        EMEntities.ASTRAL_LIGHTNING.get(),
                        level
                );

        lightning.setPos(x, groundY, z);
        lightning.setOwner(guardian);

        lightning.configure(
                WARNING_TICKS,
                LIGHTNING_SIZE,
                LIGHTNING_DAMAGE
        );

        lightning.setTrueDamage(true);
        lightning.setGriefing(false);

        lightning.setColor(
                new Vector3f(LIGHTNING_COLOR)
        );

        level.addFreshEntity(lightning);

        warningMarkers.add(
                new WarningMarker(
                        x,
                        z,
                        tickCount
                )
        );
    }

    // --------------------------------------------------
    // Warning markers
    // --------------------------------------------------

    private void renderWarningMarkers(ServerLevel level) {

        warningMarkers.removeIf(
                marker -> tickCount - marker.startTick()
                        >= WARNING_TICKS
        );

        for (WarningMarker warning : warningMarkers) {

            for (int i = 0; i < MARKER_POINTS; i++) {

                double angle =
                        i * (Math.PI * 2.0D / MARKER_POINTS);

                double markerX =
                        warning.x() + Math.cos(angle) * MARKER_RADIUS;

                double markerZ =
                        warning.z() + Math.sin(angle) * MARKER_RADIUS;

                int markerY = level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Mth.floor(markerX),
                        Mth.floor(markerZ)
                );

                level.sendParticles(
                        ParticleTypes.END_ROD,
                        markerX,
                        markerY + 0.18D,
                        markerZ,
                        1,
                        0.025D,
                        0.10D,
                        0.025D,
                        0.002D
                );
            }
        }
    }
}
