
package de.nike.extramodules2.client.entities.render;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import de.nike.extramodules2.client.shaders.EMShaders;
import de.nike.extramodules2.entities.projectiles.AstralGuardianBeamEntity;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;

import java.util.List;

public class AstralGuardianBeamRenderer
        extends EntityRenderer<AstralGuardianBeamEntity> {

    // --------------------------------------------------
    // Configuration
    // --------------------------------------------------

    private static final ResourceLocation DUMMY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    "minecraft",
                    "textures/misc/white.png"
            );

    // --------------------------------------------------
    // Geometry
    // --------------------------------------------------

    private static final int LONGITUDINAL_SEGMENTS = 96;
    private static final int RADIAL_SEGMENTS = 16;

    private static final int FILAMENT_SEGMENTS = 8;
    private static final int FILAMENT_COUNT = 4;

    private static final double TWO_PI = Math.PI * 2.0;

    // --------------------------------------------------
    // Main beam appearance
    // --------------------------------------------------

    private static final float OUTER_RADIUS_MULTIPLIER = 1.65F;
    private static final float PLASMA_RADIUS_MULTIPLIER = 0.58F;
    private static final float CORE_RADIUS_MULTIPLIER = 0.16F;

    private static final double WAVE_AMPLITUDE = 0.06D;
    private static final double WAVE_CYCLES = 3.5D;
    private static final double WAVE_SPEED = 12.0D;

    // --------------------------------------------------
    // Helical energy filaments
    // --------------------------------------------------

    private static final double HELIX_TURNS = 3.0D;
    private static final double HELIX_SPEED = 30.0D;

    // Independent of the actual beam width.
    private static final double HELIX_ORBIT_RADIUS = 0.10D;
    private static final float HELIX_RADIUS = 0.012F;

    // --------------------------------------------------
    // Rendering
    // --------------------------------------------------

    private static final double RENDER_RANGE = 512.0D;

    private static final ByteBufferBuilder BEAM_BUFFER =
            new ByteBufferBuilder(1024 * 1024);

    private static final MultiBufferSource.BufferSource BEAM_BUFFERS =
            MultiBufferSource.immediate(BEAM_BUFFER);

    private static final RenderType BEAM_RENDER_TYPE =
            BeamRenderType.create();

    public AstralGuardianBeamRenderer(
            EntityRendererProvider.Context context
    ) {
        super(context);
        shadowRadius = 0.0F;
    }

    // --------------------------------------------------
    // Normal entity rendering disabled
    // --------------------------------------------------

    @Override
    public void render(
            AstralGuardianBeamEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {
        // Rendered through AFTER_WEATHER.
    }

    // --------------------------------------------------
    // Render all beams
    // --------------------------------------------------

    public static void renderAll(
            ClientLevel level,
            PoseStack poseStack,
            Vec3 cameraPosition,
            float partialTick,
            float time,
            Frustum frustum
    ) {

        if (EMShaders.astralBeamShader == null) {
            return;
        }

        Uniform timeUniform =
                EMShaders.astralBeamShader.getUniform("Time");

        if (timeUniform != null) {
            timeUniform.set(time);
        }

        AABB searchBounds = new AABB(
                cameraPosition.x - RENDER_RANGE,
                cameraPosition.y - RENDER_RANGE,
                cameraPosition.z - RENDER_RANGE,
                cameraPosition.x + RENDER_RANGE,
                cameraPosition.y + RENDER_RANGE,
                cameraPosition.z + RENDER_RANGE
        );

        List<AstralGuardianBeamEntity> beams =
                level.getEntitiesOfClass(
                        AstralGuardianBeamEntity.class,
                        searchBounds,
                        entity -> entity.isAlive()
                                && entity.isBeamActive()
                );

        if (beams.isEmpty()) {
            return;
        }

        VertexConsumer consumer =
                BEAM_BUFFERS.getBuffer(BEAM_RENDER_TYPE);

        poseStack.pushPose();

        try {

            for (AstralGuardianBeamEntity beam : beams) {

                if (!frustum.isVisible(
                        beam.getBoundingBoxForCulling().inflate(1.0D)
                )) {
                    continue;
                }

                renderBeam(
                        beam,
                        consumer,
                        poseStack,
                        cameraPosition,
                        partialTick,
                        time
                );
            }

        } finally {

            BEAM_BUFFERS.endBatch(BEAM_RENDER_TYPE);

            poseStack.popPose();
        }
    }

    // --------------------------------------------------
    // Individual beam
    // --------------------------------------------------

    private static void renderBeam(
            AstralGuardianBeamEntity entity,
            VertexConsumer consumer,
            PoseStack poseStack,
            Vec3 cameraPosition,
            float partialTick,
            float time
    ) {

        Vec3 start = entity.getPosition(partialTick)
                .subtract(cameraPosition);

        Vec3 end = entity.getInterpolatedBeamEnd(partialTick);

        double length = end.length();

        if (length < 0.001D) {
            return;
        }

        float width = entity.getBeamWidth();

        int color = entity.getBeamColor();

        int red = (color >> 16) & 0xFF;
        int blue = color & 0xFF;

        int tintId = red > blue ? 1 : 0;

        poseStack.pushPose();

        poseStack.translate(
                start.x,
                start.y,
                start.z
        );

        Matrix4f matrix = poseStack.last().pose();

        // --------------------------------------------------
        // 1. Outer aura
        // --------------------------------------------------

        drawTube(
                consumer,
                matrix,
                end,
                width * OUTER_RADIUS_MULTIPLIER,
                time,
                0,
                tintId
        );

        // --------------------------------------------------
        // 2. Plasma body
        // --------------------------------------------------

        drawTube(
                consumer,
                matrix,
                end,
                width * PLASMA_RADIUS_MULTIPLIER,
                time,
                1,
                tintId
        );

        // --------------------------------------------------
        // 3. White-hot core
        // --------------------------------------------------

        drawTube(
                consumer,
                matrix,
                end,
                width * CORE_RADIUS_MULTIPLIER,
                time,
                2,
                tintId
        );

        // --------------------------------------------------
        // 4. Independent helical filaments
        // --------------------------------------------------

        for (int i = 0; i < FILAMENT_COUNT; i++) {

            drawHelicalFilament(
                    consumer,
                    matrix,
                    end,
                    time,
                    i,
                    tintId
            );
        }

        poseStack.popPose();
    }

    // --------------------------------------------------
    // Main tube
    // --------------------------------------------------

    private static void drawTube(
            VertexConsumer consumer,
            Matrix4f matrix,
            Vec3 end,
            float radius,
            float time,
            int layer,
            int tintId
    ) {

        double length = end.length();

        Vec3 direction = end.scale(1.0D / length);

        Vec3 reference = Math.abs(direction.y) < 0.92D
                ? new Vec3(0, 1, 0)
                : new Vec3(1, 0, 0);

        Vec3 axisU = direction.cross(reference).normalize();
        Vec3 axisV = direction.cross(axisU).normalize();

        float uvOffset = layer * 8.0F + tintId * 4.0F;

        for (int segment = 0;
             segment < LONGITUDINAL_SEGMENTS;
             segment++) {

            double t0 =
                    segment / (double) LONGITUDINAL_SEGMENTS;

            double t1 =
                    (segment + 1.0D) / LONGITUDINAL_SEGMENTS;

            Vec3 center0 = getCenter(
                    direction, axisU, axisV,
                    length, t0, time
            );

            Vec3 center1 = getCenter(
                    direction, axisU, axisV,
                    length, t1, time
            );

            Vec3 tangent0 = getTangent(
                    direction, axisU, axisV,
                    length, t0, time
            );

            Vec3 tangent1 = getTangent(
                    direction, axisU, axisV,
                    length, t1, time
            );

            Vec3 ref0 = Math.abs(tangent0.y) < 0.92D
                    ? new Vec3(0, 1, 0)
                    : new Vec3(1, 0, 0);

            Vec3 ref1 = Math.abs(tangent1.y) < 0.92D
                    ? new Vec3(0, 1, 0)
                    : new Vec3(1, 0, 0);

            Vec3 normalU0 = tangent0.cross(ref0).normalize();
            Vec3 normalV0 = tangent0.cross(normalU0).normalize();

            Vec3 normalU1 = tangent1.cross(ref1).normalize();
            Vec3 normalV1 = tangent1.cross(normalU1).normalize();

            float taper0 = getTaper(t0);
            float taper1 = getTaper(t1);

            for (int side = 0;
                 side < RADIAL_SEGMENTS;
                 side++) {

                double a0 = TWO_PI * side / RADIAL_SEGMENTS;
                double a1 = TWO_PI * (side + 1.0D) / RADIAL_SEGMENTS;

                Vec3 p00 = getSurfacePoint(
                        center0, normalU0, normalV0,
                        radius * taper0, a0
                );

                Vec3 p01 = getSurfacePoint(
                        center0, normalU0, normalV0,
                        radius * taper0, a1
                );

                Vec3 p10 = getSurfacePoint(
                        center1, normalU1, normalV1,
                        radius * taper1, a0
                );

                Vec3 p11 = getSurfacePoint(
                        center1, normalU1, normalV1,
                        radius * taper1, a1
                );

                float u0 = (float) (t0 * 8.0D);
                float u1 = (float) (t1 * 8.0D);

                float v0 = (float) side / RADIAL_SEGMENTS + uvOffset;
                float v1 = (float) (side + 1.0D)
                        / RADIAL_SEGMENTS + uvOffset;

                vertex(consumer, matrix, p00, u0, v0);
                vertex(consumer, matrix, p01, u0, v1);
                vertex(consumer, matrix, p11, u1, v1);
                vertex(consumer, matrix, p10, u1, v0);
            }
        }
    }

    // --------------------------------------------------
    // Helical filaments
    // --------------------------------------------------

    private static void drawHelicalFilament(
            VertexConsumer consumer,
            Matrix4f matrix,
            Vec3 end,
            float time,
            int strand,
            int tintId
    ) {

        double length = end.length();

        Vec3 direction = end.scale(1.0D / length);

        Vec3 reference = Math.abs(direction.y) < 0.92D
                ? new Vec3(0, 1, 0)
                : new Vec3(1, 0, 0);

        Vec3 axisU = direction.cross(reference).normalize();
        Vec3 axisV = direction.cross(axisU).normalize();

        float uvOffset = 24.0F + tintId * 4.0F;

        for (int segment = 0;
             segment < LONGITUDINAL_SEGMENTS;
             segment++) {

            double t0 = segment / (double) LONGITUDINAL_SEGMENTS;
            double t1 = (segment + 1.0D)
                    / LONGITUDINAL_SEGMENTS;

            Vec3 center0 = getHelixCenter(
                    direction, axisU, axisV,
                    length, t0, time, strand
            );

            Vec3 center1 = getHelixCenter(
                    direction, axisU, axisV,
                    length, t1, time, strand
            );

            Vec3 tangent0 = getHelixTangent(
                    direction, axisU, axisV,
                    length, t0, time, strand
            );

            Vec3 tangent1 = getHelixTangent(
                    direction, axisU, axisV,
                    length, t1, time, strand
            );

            Vec3 ref0 = Math.abs(tangent0.y) < 0.92D
                    ? new Vec3(0, 1, 0)
                    : new Vec3(1, 0, 0);

            Vec3 ref1 = Math.abs(tangent1.y) < 0.92D
                    ? new Vec3(0, 1, 0)
                    : new Vec3(1, 0, 0);

            Vec3 normalU0 = tangent0.cross(ref0).normalize();
            Vec3 normalV0 = tangent0.cross(normalU0).normalize();

            Vec3 normalU1 = tangent1.cross(ref1).normalize();
            Vec3 normalV1 = tangent1.cross(normalU1).normalize();

            float taper0 = getTaper(t0);
            float taper1 = getTaper(t1);

            for (int side = 0;
                 side < FILAMENT_SEGMENTS;
                 side++) {

                double a0 = TWO_PI * side / FILAMENT_SEGMENTS;
                double a1 = TWO_PI * (side + 1.0D) / FILAMENT_SEGMENTS;

                Vec3 p00 = getSurfacePoint(
                        center0, normalU0, normalV0,
                        HELIX_RADIUS * taper0, a0
                );

                Vec3 p01 = getSurfacePoint(
                        center0, normalU0, normalV0,
                        HELIX_RADIUS * taper0, a1
                );

                Vec3 p10 = getSurfacePoint(
                        center1, normalU1, normalV1,
                        HELIX_RADIUS * taper1, a0
                );

                Vec3 p11 = getSurfacePoint(
                        center1, normalU1, normalV1,
                        HELIX_RADIUS * taper1, a1
                );

                float u0 = (float) (t0 * 8.0D);
                float u1 = (float) (t1 * 8.0D);

                float v0 = (float) side
                        / FILAMENT_SEGMENTS + uvOffset;

                float v1 = (float) (side + 1.0D)
                        / FILAMENT_SEGMENTS + uvOffset;

                vertex(consumer, matrix, p00, u0, v0);
                vertex(consumer, matrix, p01, u0, v1);
                vertex(consumer, matrix, p11, u1, v1);
                vertex(consumer, matrix, p10, u1, v0);
            }
        }
    }

    // --------------------------------------------------
    // Helix center
    // --------------------------------------------------

    private static Vec3 getHelixCenter(
            Vec3 direction,
            Vec3 axisU,
            Vec3 axisV,
            double length,
            double progress,
            double time,
            int strand
    ) {

        Vec3 base = getCenter(
                direction, axisU, axisV,
                length, progress, time
        );

        double envelope = Math.sin(Math.PI * progress);

        double angle =
                progress * TWO_PI * HELIX_TURNS
                        - time * HELIX_SPEED
                        + strand * TWO_PI / FILAMENT_COUNT;

        Vec3 offset = axisU.scale(Math.cos(angle))
                .add(axisV.scale(Math.sin(angle)));

        return base.add(
                offset.scale(HELIX_ORBIT_RADIUS * envelope)
        );
    }

    // --------------------------------------------------
    // Helix tangent
    // --------------------------------------------------

    private static Vec3 getHelixTangent(
            Vec3 direction,
            Vec3 axisU,
            Vec3 axisV,
            double length,
            double progress,
            double time,
            int strand
    ) {

        double epsilon = 0.001D;

        double before = Math.max(0.0D, progress - epsilon);
        double after = Math.min(1.0D, progress + epsilon);

        Vec3 a = getHelixCenter(
                direction, axisU, axisV,
                length, before, time, strand
        );

        Vec3 b = getHelixCenter(
                direction, axisU, axisV,
                length, after, time, strand
        );

        Vec3 tangent = b.subtract(a);

        return tangent.lengthSqr() < 1.0E-8D
                ? direction
                : tangent.normalize();
    }

    // --------------------------------------------------
    // Main centerline
    // --------------------------------------------------

    private static Vec3 getCenter(
            Vec3 direction,
            Vec3 axisU,
            Vec3 axisV,
            double length,
            double progress,
            double time
    ) {

        double envelope = Math.sin(Math.PI * progress);

        double phase =
                progress * TWO_PI * WAVE_CYCLES
                        - time * WAVE_SPEED;

        double waveU = Math.sin(phase);
        double waveV = Math.sin(phase * 0.83D + 1.1D);

        return direction.scale(length * progress)
                .add(axisU.scale(WAVE_AMPLITUDE * waveU * envelope))
                .add(axisV.scale(WAVE_AMPLITUDE * waveV * envelope * 0.55D));
    }

    // --------------------------------------------------
    // Main tangent
    // --------------------------------------------------

    private static Vec3 getTangent(
            Vec3 direction,
            Vec3 axisU,
            Vec3 axisV,
            double length,
            double progress,
            double time
    ) {

        double epsilon = 0.001D;

        Vec3 a = getCenter(
                direction, axisU, axisV,
                length, Math.max(0.0D, progress - epsilon), time
        );

        Vec3 b = getCenter(
                direction, axisU, axisV,
                length, Math.min(1.0D, progress + epsilon), time
        );

        Vec3 tangent = b.subtract(a);

        return tangent.lengthSqr() < 1.0E-8D
                ? direction
                : tangent.normalize();
    }

    // --------------------------------------------------
    // Surface point
    // --------------------------------------------------

    private static Vec3 getSurfacePoint(
            Vec3 center,
            Vec3 normalU,
            Vec3 normalV,
            double radius,
            double angle
    ) {

        return center.add(
                normalU.scale(Math.cos(angle) * radius)
                        .add(normalV.scale(Math.sin(angle) * radius))
        );
    }

    // --------------------------------------------------
    // Fast initial and final taper
    // --------------------------------------------------

    private static float getTaper(double progress) {

        double start = smoothstep(
                0.0D,
                0.006D,
                progress
        );

        double end = 1.0D - smoothstep(
                0.99D,
                1.0D,
                progress
        );

        return (float) (start * end);
    }

    private static double smoothstep(
            double edge0,
            double edge1,
            double value
    ) {

        double t = Math.max(
                0.0D,
                Math.min(
                        1.0D,
                        (value - edge0) / (edge1 - edge0)
                )
        );

        return t * t * (3.0D - 2.0D * t);
    }

    // --------------------------------------------------
    // Vertex helper
    // --------------------------------------------------

    private static void vertex(
            VertexConsumer consumer,
            Matrix4f matrix,
            Vec3 position,
            float u,
            float v
    ) {

        consumer.addVertex(
                matrix,
                (float) position.x,
                (float) position.y,
                (float) position.z
        ).setUv(u, v);
    }

    // --------------------------------------------------
    // Texture
    // --------------------------------------------------

    @Override
    public ResourceLocation getTextureLocation(
            AstralGuardianBeamEntity entity
    ) {
        return DUMMY_TEXTURE;
    }

    // --------------------------------------------------
    // Render type
    // --------------------------------------------------

    private static final class BeamRenderType
            extends RenderStateShard {

        private BeamRenderType() {
            super(
                    "astral_beam",
                    () -> {},
                    () -> {}
            );
        }

        private static RenderType create() {

            RenderType.CompositeState state =
                    RenderType.CompositeState.builder()

                            .setShaderState(
                                    new ShaderStateShard(
                                            () -> EMShaders.astralBeamShader
                                    )
                            )

                            .setTextureState(NO_TEXTURE)

                            .setTransparencyState(
                                    ADDITIVE_TRANSPARENCY
                            )

                            .setDepthTestState(
                                    LEQUAL_DEPTH_TEST
                            )

                            .setCullState(CULL)

                            .setWriteMaskState(
                                    COLOR_WRITE
                            )

                            .createCompositeState(false);

            return RenderType.create(
                    "extramodules2_astral_beam",
                    DefaultVertexFormat.POSITION_TEX,
                    VertexFormat.Mode.QUADS,
                    8192,
                    false,
                    false,
                    state
            );
        }
    }
}
