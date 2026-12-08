
package de.nike.extramodules2.client.entities.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import de.nike.extramodules2.entities.projectiles.GuardianChaserProjectileEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class GuardianChaserProjectileRenderer
        extends EntityRenderer<GuardianChaserProjectileEntity> {

    // Textureless position-color rendering.
    private static final RenderType CUBE_RENDER_TYPE =
            RenderType.lightning();

    private static final RenderType TRAIL_RENDER_TYPE =
            RenderType.lightning();

    // ============================================================
    // CUBE CONFIGURATION
    // ============================================================

    private static final int CUBE_LAYERS = 5;

    private static final float BASE_CUBE_SIZE = 0.05F;
    private static final float CUBE_SIZE_STEP = 0.030F;

    private static final int BASE_ALPHA = 255;
    private static final int ALPHA_STEP = 45;

    // ============================================================
    // TRAIL CONFIGURATION
    // ============================================================

    private static final float TRAIL_WIDTH = 0.045F;
    private static final int TRAIL_ALPHA = 220;

    public GuardianChaserProjectileRenderer(
            EntityRendererProvider.Context context
    ) {
        super(context);
    }

    // ============================================================
    // MAIN RENDER
    // ============================================================

    @Override
    public void render(
            GuardianChaserProjectileEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        float age = entity.tickCount + partialTick;

        // Draw trail first.
        VertexConsumer trailConsumer =
                bufferSource.getBuffer(TRAIL_RENDER_TYPE);

        renderTrail(
                entity,
                partialTick,
                poseStack,
                trailConsumer
        );

        // Draw concentric cubes.
        VertexConsumer cubeConsumer =
                bufferSource.getBuffer(CUBE_RENDER_TYPE);

        Random random = new Random(
                entity.getUUID().getMostSignificantBits()
                        ^ entity.getUUID().getLeastSignificantBits()
        );

        for (int i = 0; i < CUBE_LAYERS; i++) {

            float size = BASE_CUBE_SIZE + i * CUBE_SIZE_STEP;

            int alpha = Math.max(
                    30,
                    BASE_ALPHA - i * ALPHA_STEP
            );

            float speedX = randomSpeed(random);
            float speedY = randomSpeed(random);
            float speedZ = randomSpeed(random);

            float phaseX = random.nextFloat() * 360.0F;
            float phaseY = random.nextFloat() * 360.0F;
            float phaseZ = random.nextFloat() * 360.0F;

            int red = 150 + i * 22;
            int green = 0;
            int blue = 0;

            poseStack.pushPose();

            // Every cube rotates around the SAME origin.
            poseStack.mulPose(
                    Axis.XP.rotationDegrees(
                            phaseX + age * speedX
                    )
            );

            poseStack.mulPose(
                    Axis.YP.rotationDegrees(
                            phaseY + age * speedY
                    )
            );

            poseStack.mulPose(
                    Axis.ZP.rotationDegrees(
                            phaseZ + age * speedZ
                    )
            );

            renderCube(
                    poseStack,
                    cubeConsumer,
                    size,
                    red,
                    green,
                    blue,
                    alpha
            );

            poseStack.popPose();
        }

        super.render(
                entity,
                entityYaw,
                partialTick,
                poseStack,
                bufferSource,
                packedLight
        );
    }

    // ============================================================
    // INTERPOLATED TRAIL
    // ============================================================

    private static void renderTrail(
            GuardianChaserProjectileEntity entity,
            float partialTick,
            PoseStack poseStack,
            VertexConsumer consumer
    ) {
        List<Vec3> history = entity.getTrailPositions();

        if (history.size() < 2) {
            return;
        }

        // This is the exact position Minecraft uses for
        // rendering the projectile between client ticks.
        Vec3 renderPosition = entity.getPosition(partialTick);

        // Camera position in world coordinates.
        Vec3 cameraPosition = Minecraft.getInstance()
                .gameRenderer
                .getMainCamera()
                .getPosition();

        // --------------------------------------------------------
        // INTERPOLATE EVERY TRAIL POINT
        // --------------------------------------------------------

        List<Vec3> points = new ArrayList<>(history.size());

        // The first point MUST match the rendered projectile.
        points.add(renderPosition);

        for (int i = 1; i < history.size(); i++) {

            Vec3 point;

            if (i == history.size() - 1) {

                // Oldest point: no older sample available.
                point = history.get(i);

            } else {

                // History is ordered newest -> oldest.
                // Interpolate between two adjacent client ticks.
                Vec3 newer = history.get(i);
                Vec3 older = history.get(i + 1);

                point = interpolate(
                        older,
                        newer,
                        partialTick
                );
            }

            points.add(point);
        }

        PoseStack.Pose pose = poseStack.last();

        // --------------------------------------------------------
        // BUILD THE TRAIL RIBBON
        // --------------------------------------------------------

        for (int i = 0; i < points.size() - 1; i++) {

            Vec3 worldStart = points.get(i);
            Vec3 worldEnd = points.get(i + 1);

            Vec3 direction = worldEnd.subtract(worldStart);

            if (direction.lengthSqr() < 1.0E-8) {
                continue;
            }

            direction = direction.normalize();

            float progress = i / (float) (points.size() - 1);

            // Strong near the projectile, fading behind it.
            float fade = 1.0F - progress;

            int alpha = (int) (
                    TRAIL_ALPHA * fade * fade
            );

            if (alpha < 2) {
                continue;
            }

            float width = TRAIL_WIDTH * fade;

            // ----------------------------------------------------
            // CAMERA-FACING ORIENTATION
            // ----------------------------------------------------

            Vec3 midpoint = worldStart.add(worldEnd).scale(0.5);

            Vec3 viewDirection = cameraPosition
                    .subtract(midpoint)
                    .normalize();

            // Cross product order matters:
            // view x direction produces a ribbon facing the camera.
            Vec3 side = viewDirection.cross(direction);

            if (side.lengthSqr() < 1.0E-6) {
                side = direction.cross(new Vec3(0, 1, 0));
            }

            if (side.lengthSqr() < 1.0E-6) {
                side = direction.cross(new Vec3(1, 0, 0));
            }

            if (side.lengthSqr() < 1.0E-6) {
                continue;
            }

            side = side.normalize();

            // ----------------------------------------------------
            // CONVERT WORLD POSITIONS TO ENTITY-LOCAL POSITIONS
            // ----------------------------------------------------

            Vec3 localStart = worldStart.subtract(renderPosition);
            Vec3 localEnd = worldEnd.subtract(renderPosition);

            // ----------------------------------------------------
            // OUTER BLUE TRAIL
            // ----------------------------------------------------

            drawRibbon(
                    consumer,
                    pose,
                    localStart,
                    localEnd,
                    side,
                    width,
                    40, 130, 255,
                    alpha
            );

            // ----------------------------------------------------
            // INNER BRIGHT TRAIL
            // ----------------------------------------------------

            drawRibbon(
                    consumer,
                    pose,
                    localStart,
                    localEnd,
                    side,
                    width * 0.30F,
                    190, 235, 255,
                    Math.min(255, alpha + 25)
            );
        }
    }

    // ============================================================
    // VECTOR INTERPOLATION
    // ============================================================

    private static Vec3 interpolate(
            Vec3 from,
            Vec3 to,
            float partialTick
    ) {
        return new Vec3(
                Mth.lerp(partialTick, from.x, to.x),
                Mth.lerp(partialTick, from.y, to.y),
                Mth.lerp(partialTick, from.z, to.z)
        );
    }

    // ============================================================
    // TRAIL RIBBON GEOMETRY
    // ============================================================

    private static void drawRibbon(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            Vec3 start,
            Vec3 end,
            Vec3 side,
            float width,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        Vec3 offset = side.scale(width);

        Vec3 startLeft = start.subtract(offset);
        Vec3 startRight = start.add(offset);

        Vec3 endLeft = end.subtract(offset);
        Vec3 endRight = end.add(offset);

        // One complete quad.
        trailVertex(consumer, pose, startLeft,
                red, green, blue, alpha);

        trailVertex(consumer, pose, endLeft,
                red, green, blue, alpha);

        trailVertex(consumer, pose, endRight,
                red, green, blue, alpha);

        trailVertex(consumer, pose, startRight,
                red, green, blue, alpha);
    }

    private static void trailVertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            Vec3 position,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        consumer.addVertex(
                pose,
                (float) position.x,
                (float) position.y,
                (float) position.z
        ).setColor(
                red, green, blue, alpha
        );
    }

    // ============================================================
    // CUBE GEOMETRY
    // ============================================================

    private static float randomSpeed(Random random) {
        float speed = 0.8F + random.nextFloat() * 2.5F;

        return random.nextBoolean() ? speed : -speed;
    }

    private static void renderCube(
            PoseStack poseStack,
            VertexConsumer consumer,
            float size,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        float h = size;

        PoseStack.Pose pose = poseStack.last();

        // Front (+Z)
        quad(consumer, pose, red, green, blue, alpha,
                -h, -h, h,
                h, -h, h,
                h,  h, h,
                -h,  h, h
        );

        // Back (-Z)
        quad(consumer, pose, red, green, blue, alpha,
                h, -h, -h,
                -h, -h, -h,
                -h,  h, -h,
                h,  h, -h
        );

        // Right (+X)
        quad(consumer, pose, red, green, blue, alpha,
                h, -h, h,
                h, -h, -h,
                h,  h, -h,
                h,  h, h
        );

        // Left (-X)
        quad(consumer, pose, red, green, blue, alpha,
                -h, -h, -h,
                -h, -h, h,
                -h,  h, h,
                -h,  h, -h
        );

        // Top (+Y)
        quad(consumer, pose, red, green, blue, alpha,
                -h, h, h,
                h, h, h,
                h, h, -h,
                -h, h, -h
        );

        // Bottom (-Y)
        quad(consumer, pose, red, green, blue, alpha,
                -h, -h, -h,
                h, -h, -h,
                h, -h, h,
                -h, -h, h
        );
    }

    private static void quad(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            int red,
            int green,
            int blue,
            int alpha,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4
    ) {
        vertex(consumer, pose, red, green, blue, alpha, x1, y1, z1);
        vertex(consumer, pose, red, green, blue, alpha, x2, y2, z2);
        vertex(consumer, pose, red, green, blue, alpha, x3, y3, z3);
        vertex(consumer, pose, red, green, blue, alpha, x4, y4, z4);
    }

    private static void vertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            int red,
            int green,
            int blue,
            int alpha,
            float x,
            float y,
            float z
    ) {
        consumer.addVertex(pose, x, y, z)
                .setColor(red, green, blue, alpha);
    }

    // ============================================================
    // ENTITY RENDERER
    // ============================================================

    @Override
    public ResourceLocation getTextureLocation(
            GuardianChaserProjectileEntity entity
    ) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
