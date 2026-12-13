
package de.nike.extramodules2.utils;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;

public class ParticleEffectUtils {

    private static final double GOLDEN_ANGLE =
            Math.PI * (3.0 - Math.sqrt(5.0));

    private static final int MAX_PARTICLES = 10000;

    public static void particleGlobe(
            ClientLevel level,
            Vec3 center,
            float radius,
            float density,
            ParticleOptions particleOptions
    ) {
        if (level == null || center == null || particleOptions == null)
            return;

        if (!Float.isFinite(radius) || !Float.isFinite(density))
            return;

        if (radius <= 0 || density <= 0)
            return;

        // Calculate particle count based on sphere surface area.
        double surfaceArea = 4.0 * Math.PI * radius * radius;

        int particleCount = (int) Math.min(
                MAX_PARTICLES,
                Math.ceil(surfaceArea * density)
        );

        for (int i = 0; i < particleCount; i++) {

            // Uniform vertical distribution.
            double y = 1.0 - 2.0 * ((i + 0.5) / particleCount);

            // Calculate horizontal distance from sphere axis.
            double horizontalRadius = Math.sqrt(
                    Math.max(0.0, 1.0 - y * y)
            );

            // Golden angle rotation.
            double theta = GOLDEN_ANGLE * i;

            double x = Math.cos(theta) * horizontalRadius;
            double z = Math.sin(theta) * horizontalRadius;

            // Convert normalized coordinates into world coordinates.
            double px = center.x + x * radius;
            double py = center.y + y * radius;
            double pz = center.z + z * radius;

            level.addParticle(
                    particleOptions,
                    px, py, pz,
                    0.0, 0.0, 0.0
            );
        }
    }
}
