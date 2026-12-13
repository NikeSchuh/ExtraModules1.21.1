package de.nike.extramodules2.client.entities.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import de.nike.extramodules2.entities.projectiles.AstralLightning;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;

import org.joml.Matrix4f;
import org.joml.Vector3f;

public class AstralLightningRenderer
        extends EntityRenderer<AstralLightning> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    "extramodules2",
                    "textures/entity/draconic_lightning_circle.png"
            );

    private static final RenderType CIRCLE_RENDER_TYPE =
            RenderType.entityTranslucentEmissive(TEXTURE);

    // --------------------------------------------------
    // General configuration
    // --------------------------------------------------

    private static final float ROTATION_SPEED = 4.0F;

    private static final float LIGHTNING_HEIGHT = 70.0F;
    private static final float LIGHTNING_SCALE = 36.0F;
    private static final float LIGHTNING_DEFLECTION = 6.0F;

    private static final float RELATIVE_SCALE = 0.05F;

    private static final float REFERENCE_SIZE = 2.0F;
    private static final float MEGA_THRESHOLD = 20.0F;

    // Normal lightning scaling.
    private static final float WIDTH_GROWTH_MULTIPLIER = 1.25F;
    private static final float HEIGHT_GROWTH_MULTIPLIER = 0.80F;

    // --------------------------------------------------
    // Normal configuration
    // --------------------------------------------------

    private static final int NORMAL_SEGMENTS = 22;

    private static final int NORMAL_MIN_BRANCHES = 3;
    private static final int NORMAL_MAX_BRANCHES = 4;

    private static final float NORMAL_BRANCH_CHANCE = 0.45F;

    private static final float NORMAL_BRANCH_SCALE = 0.48F;
    private static final float NORMAL_SECONDARY_SCALE = 0.65F;

    // Keep small normal bolts visible instead of letting their thickness
    // collapse with the square root of the entity's horizontal scale.
    private static final float NORMAL_MIN_THICKNESS_SCALE = 1.0F;
    private static final float NORMAL_THICKNESS_MULTIPLIER = 1.5F;

    // --------------------------------------------------
    // Mega configuration
    // --------------------------------------------------

    private static final int MEGA_MIN_SEGMENTS = 58;
    private static final int MEGA_MAX_SEGMENTS = 80;

    private static final int MEGA_MIN_BRANCHES = 6;
    private static final int MEGA_MAX_BRANCHES = 9;

    private static final float MEGA_BRANCH_CHANCE = 0.65F;

    private static final float MEGA_WIDTH_MULTIPLIER = 1.25F;

    private static final float MEGA_BRANCH_SCALE = 0.34F;
    private static final float MEGA_SECONDARY_SCALE = 0.22F;

    // --------------------------------------------------
    // Reusable rendering scratch data
    // --------------------------------------------------

    private final RenderScratch scratch = new RenderScratch();

    public AstralLightningRenderer(
            EntityRendererProvider.Context context
    ) {
        super(context);
    }

    // --------------------------------------------------
    // Main rendering
    // --------------------------------------------------

    @Override
    public void render(
            AstralLightning entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {

        float age = entity.tickCount + partialTick;

        float duration = Math.max(
                1.0F,
                entity.getMaxTicks()
        );

        float progress = Mth.clamp(
                age / duration,
                0.0F,
                1.0F
        );

        float easedProgress =
                progress * progress * (3.0F - 2.0F * progress);

        // --------------------------------------------------
        // Size calculation
        // --------------------------------------------------

        float size = Mth.clamp(
                entity.getSize(),
                0.1F,
                128.0F
        );

        boolean megaMode = size > MEGA_THRESHOLD;

        float horizontalScale;
        float verticalScale;

        if (!megaMode) {

            float visualScale = Mth.clamp(
                    size / REFERENCE_SIZE,
                    0.05F,
                    8.0F
            );

            float extraScale = Math.max(
                    0.0F,
                    visualScale - 1.0F
            );

            horizontalScale =
                    visualScale +
                            extraScale * (WIDTH_GROWTH_MULTIPLIER - 1.0F);

            verticalScale =
                    visualScale -
                            extraScale * (1.0F - HEIGHT_GROWTH_MULTIPLIER);

        } else {

            float sizeRatio = size / MEGA_THRESHOLD;

            // Preserve the existing ground-circle scaling.
            float baseHorizontalScale =
                    8.0F + 7.0F * WIDTH_GROWTH_MULTIPLIER;

            float baseVerticalScale =
                    8.0F - 7.0F * (1.0F - HEIGHT_GROWTH_MULTIPLIER);

            horizontalScale = baseHorizontalScale *
                    (float) Math.pow(sizeRatio, 1.35);

            verticalScale = baseVerticalScale *
                    (float) Math.pow(sizeRatio, 0.65);

            horizontalScale = Math.min(horizontalScale, 64.0F);
            verticalScale = Math.min(verticalScale, 24.0F);
        }

        // Initial circle radius.
        float radius = REFERENCE_SIZE * horizontalScale
                * (1.0F - easedProgress);

        if (radius <= 0.001F) return;

        // --------------------------------------------------
        // Color
        // --------------------------------------------------

        Vector3f rgb = entity.getColor();

        int red = Mth.floor(
                Mth.clamp(rgb.x, 0.0F, 1.0F) * 255.0F
        );

        int green = Mth.floor(
                Mth.clamp(rgb.y, 0.0F, 1.0F) * 255.0F
        );

        int blue = Mth.floor(
                Mth.clamp(rgb.z, 0.0F, 1.0F) * 255.0F
        );

        int lightningColor =
                (red << 16) | (green << 8) | blue;

        // --------------------------------------------------
        // Ground circle
        // --------------------------------------------------

        renderGroundCircle(
                entity,
                poseStack,
                buffer,
                radius,
                age,
                red,
                green,
                blue
        );

        // --------------------------------------------------
        // Lightning
        // --------------------------------------------------

        if (entity.tickCount >= entity.getMaxTicks() - 10) {

            long seed =
                    ((long) entity.getId() * 0x9E3779B97F4A7C15L)
                            ^ (entity.tickCount / 2L);

            renderBranchingLightning(
                    poseStack,
                    buffer,
                    seed,
                    lightningColor,
                    horizontalScale,
                    verticalScale,
                    megaMode,
                    size
            );
        }
    }

    // --------------------------------------------------
    // Branching lightning generator
    // --------------------------------------------------

    private void renderBranchingLightning(
            PoseStack poseStack,
            MultiBufferSource buffer,
            long seed,
            int color,
            float horizontalScale,
            float verticalScale,
            boolean megaMode,
            float size
    ) {

        FastRandom random = scratch.random;
        random.setSeed(seed);

        Matrix4f matrix = poseStack.last().pose();

        VertexConsumer builder =
                buffer.getBuffer(RenderType.lightning());

        // --------------------------------------------------
        // Separate geometric scales
        // --------------------------------------------------

        // Keep path spread independent from the normal bolt thickness boost.
        float spreadScale = (float) Math.sqrt(horizontalScale);

        // Preserve the original mega width behavior for its branches and
        // start spread. Normal bolts get a minimum thickness scale instead.
        float widthScale = megaMode
                ? spreadScale * MEGA_WIDTH_MULTIPLIER
                : spreadScale;

        float thicknessScale = megaMode
                ? widthScale
                : Math.max(NORMAL_MIN_THICKNESS_SCALE, spreadScale);

        float thickness = LIGHTNING_SCALE * thicknessScale;

        if (!megaMode) {
            thickness *= NORMAL_THICKNESS_MULTIPLIER;
        }

        // Deflection keeps its original size-dependent behavior.
        float deflection = LIGHTNING_DEFLECTION * spreadScale;

        // Height remains independently configurable.
        float height = LIGHTNING_HEIGHT * verticalScale;

        // Branches spread less aggressively than the ground circle.
        float branchSpan = widthScale;

        // --------------------------------------------------
        // Quality configuration
        // --------------------------------------------------

        int mainSegments;
        int minBranches;
        int maxBranches;

        float branchChance;

        int mainLayers;
        int branchLayers;
        int secondaryLayers;

        float branchScale;
        float secondaryScale;

        if (megaMode) {

            mainSegments = Mth.clamp(
                    58 + Mth.floor((size - MEGA_THRESHOLD) * 1.2F),
                    MEGA_MIN_SEGMENTS,
                    MEGA_MAX_SEGMENTS
            );

            minBranches = MEGA_MIN_BRANCHES;
            maxBranches = MEGA_MAX_BRANCHES;

            branchChance = MEGA_BRANCH_CHANCE;

            // White core, colored inner layer, subtle outer glow.
            mainLayers = 3;

            // White core and colored shell.
            branchLayers = 2;

            // Colored secondary forks.
            secondaryLayers = 1;

            branchScale = MEGA_BRANCH_SCALE;
            secondaryScale = MEGA_SECONDARY_SCALE;

        } else {

            mainSegments = NORMAL_SEGMENTS;

            minBranches = NORMAL_MIN_BRANCHES;
            maxBranches = NORMAL_MAX_BRANCHES;

            branchChance = NORMAL_BRANCH_CHANCE;

            mainLayers = 3;
            branchLayers = 2;
            secondaryLayers = 1;

            branchScale = NORMAL_BRANCH_SCALE;
            secondaryScale = NORMAL_SECONDARY_SCALE;
        }

        // --------------------------------------------------
        // Main bolt
        // --------------------------------------------------

        // Keep the start close to the center.
        // Previously this was multiplied by horizontalScale,
        // causing huge diagonal ribbons.
        double startSpread = Math.min(
                10.0,
                4.0 * widthScale
        );

        double startX =
                (random.nextDouble() - random.nextDouble())
                        * startSpread;

        double startZ =
                (random.nextDouble() - random.nextDouble())
                        * startSpread;

        BoltPath main = scratch.mainPath;

        buildBoltPath(
                main,
                mainSegments,
                startX,
                height,
                startZ,
                0.0,
                0.0,
                0.0,
                RELATIVE_SCALE,
                deflection,
                random
        );

        drawBoltPath(
                matrix,
                builder,
                main,
                RELATIVE_SCALE,
                thickness,
                mainLayers,
                true,
                megaMode ? 0.72F : 0.78F,
                color
        );

        // --------------------------------------------------
        // Primary branches
        // --------------------------------------------------

        int branchCount =
                minBranches + random.nextInt(
                        maxBranches - minBranches + 1
                );

        BoltPath branch = scratch.branchPath;
        BoltPath twig = scratch.twigPath;

        PathPoint point = scratch.point;

        for (int i = 0; i < branchCount; i++) {

            double progress = 0.12 +
                    ((i + random.nextDouble()) / branchCount) * 0.72;

            samplePath(main, progress, point);

            double branchAngle =
                    random.nextDouble() * Math.PI * 2.0;

            double branchLength;
            double branchDrop;

            if (megaMode) {

                branchLength =
                        (2.5 + random.nextDouble() * 3.0)
                                * branchSpan;

                branchDrop =
                        (3.0 + random.nextDouble() * 6.0)
                                * verticalScale;

            } else {

                branchLength =
                        (2.5 + random.nextDouble() * 4.0)
                                * branchSpan;

                branchDrop =
                        (2.5 + random.nextDouble() * 5.5)
                                * verticalScale;
            }

            double endX =
                    point.x + Math.cos(branchAngle) * branchLength;

            double endY = point.y - branchDrop;

            double endZ =
                    point.z + Math.sin(branchAngle) * branchLength;

            int branchSegments = megaMode
                    ? 8 + random.nextInt(5)
                    : 5 + random.nextInt(3);

            buildBoltPath(
                    branch,
                    branchSegments,
                    point.x,
                    point.y,
                    point.z,
                    endX,
                    endY,
                    endZ,
                    RELATIVE_SCALE,
                    deflection * 0.55F,
                    random
            );

            drawBoltPath(
                    matrix,
                    builder,
                    branch,
                    RELATIVE_SCALE,
                    thickness * branchScale,
                    branchLayers,
                    true,
                    0.85F,
                    color
            );

            // --------------------------------------------------
            // Secondary branches
            // --------------------------------------------------

            if (random.nextFloat() < branchChance) {

                double twigProgress =
                        0.35 + random.nextDouble() * 0.4;

                samplePath(branch, twigProgress, point);

                double twigAngle =
                        random.nextDouble() * Math.PI * 2.0;

                double twigLength;
                double twigDrop;

                if (megaMode) {

                    twigLength =
                            (1.2 + random.nextDouble() * 1.8)
                                    * branchSpan;

                    twigDrop =
                            (1.0 + random.nextDouble() * 2.5)
                                    * verticalScale;

                } else {

                    twigLength =
                            (1.2 + random.nextDouble() * 2.2)
                                    * branchSpan;

                    twigDrop =
                            (0.8 + random.nextDouble() * 2.4)
                                    * verticalScale;
                }

                double twigEndX =
                        point.x + Math.cos(twigAngle) * twigLength;

                double twigEndY = point.y - twigDrop;

                double twigEndZ =
                        point.z + Math.sin(twigAngle) * twigLength;

                int twigSegments = megaMode
                        ? 5 + random.nextInt(3)
                        : 3 + random.nextInt(2);

                buildBoltPath(
                        twig,
                        twigSegments,
                        point.x,
                        point.y,
                        point.z,
                        twigEndX,
                        twigEndY,
                        twigEndZ,
                        RELATIVE_SCALE,
                        deflection * 0.35F,
                        random
                );

                drawBoltPath(
                        matrix,
                        builder,
                        twig,
                        RELATIVE_SCALE,
                        thickness * secondaryScale,
                        secondaryLayers,
                        false,
                        0.9F,
                        color
                );
            }
        }
    }

    // --------------------------------------------------
    // Build lightning path
    // --------------------------------------------------

    private static void buildBoltPath(
            BoltPath path,
            int segments,
            double startX,
            double startY,
            double startZ,
            double endX,
            double endY,
            double endZ,
            float relativeScale,
            float deflection,
            FastRandom random
    ) {

        segments = Mth.clamp(
                segments,
                1,
                path.x.length - 1
        );

        double accumulatedX = 0.0;
        double accumulatedZ = 0.0;

        for (int i = 0; i <= segments; i++) {

            path.x[i] = accumulatedX;
            path.z[i] = accumulatedZ;

            if (i < segments) {

                accumulatedX +=
                        (random.nextDouble() * 10.0 - 5.0)
                                * relativeScale * deflection;

                accumulatedZ +=
                        (random.nextDouble() * 10.0 - 5.0)
                                * relativeScale * deflection;
            }
        }

        double correctionX =
                accumulatedX - (endX - startX);

        double correctionZ =
                accumulatedZ - (endZ - startZ);

        for (int i = 0; i <= segments; i++) {

            double progress = i / (double) segments;

            path.x[i] =
                    startX + path.x[i] - correctionX * progress;

            path.y[i] =
                    startY + (endY - startY) * progress;

            path.z[i] =
                    startZ + path.z[i] - correctionZ * progress;
        }

        path.count = segments + 1;
    }

    // --------------------------------------------------
    // Sample existing path
    // --------------------------------------------------

    private static void samplePath(
            BoltPath path,
            double progress,
            PathPoint result
    ) {

        progress = Math.max(
                0.0,
                Math.min(1.0, progress)
        );

        double position =
                progress * (path.count - 1);

        int index = Math.min(
                (int) position,
                path.count - 2
        );

        double partial = position - index;

        result.x = lerp(
                path.x[index],
                path.x[index + 1],
                partial
        );

        result.y = lerp(
                path.y[index],
                path.y[index + 1],
                partial
        );

        result.z = lerp(
                path.z[index],
                path.z[index + 1],
                partial
        );
    }

    private static double lerp(
            double start,
            double end,
            double progress
    ) {
        return start + (end - start) * progress;
    }

    // --------------------------------------------------
    // Render layered bolt path
    // --------------------------------------------------

    private static void drawBoltPath(
            Matrix4f matrix,
            VertexConsumer builder,
            BoltPath path,
            float relativeScale,
            float scaleMod,
            int layerCount,
            boolean whiteCore,
            float taper,
            int color
    ) {

        if (path.count < 2) return;

        int segments = path.count - 1;

        float baseY = (float) path.y[0];

        float segHeight = (float) (
                (path.y[segments] - path.y[0]) / segments
        );

        float red = ((color >> 16) & 0xFF) / 255.0F;
        float green = ((color >> 8) & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;

        int firstLayer = whiteCore ? 0 : 1;

        for (int layer = 0; layer < layerCount; layer++) {

            int logicalLayer = firstLayer + layer;

            float layerRed = red;
            float layerGreen = green;
            float layerBlue = blue;

            float alpha;

            if (logicalLayer == 0) {

                layerRed = 1.0F;
                layerGreen = 1.0F;
                layerBlue = 1.0F;
                alpha = 1.0F;

            } else if (logicalLayer == 1) {

                alpha = 0.78F;

            } else {

                alpha = 0.22F;
            }

            float baseWidth =
                    (0.1F + logicalLayer * 0.2F)
                            * relativeScale * scaleMod;

            for (int seg = 0; seg < segments; seg++) {

                float progressStart =
                        seg / (float) segments;

                float progressEnd =
                        (seg + 1.0F) / segments;

                float startTaper = Math.max(
                        0.12F,
                        1.0F - taper * progressStart
                );

                float endTaper = Math.max(
                        0.08F,
                        1.0F - taper * progressEnd
                );

                float offsetB = baseWidth * startTaper;
                float offsetA = baseWidth * endTaper;

                float x = (float) path.x[seg];
                float z = (float) path.z[seg];

                float nextX = (float) path.x[seg + 1];
                float nextZ = (float) path.z[seg + 1];

                // North.
                addSegmentQuad(
                        matrix, builder,
                        x, baseY, z,
                        seg, nextX, nextZ,
                        layerRed, layerGreen, layerBlue, alpha,
                        offsetA, offsetB,
                        false, false, true, false,
                        segHeight
                );

                // East.
                addSegmentQuad(
                        matrix, builder,
                        x, baseY, z,
                        seg, nextX, nextZ,
                        layerRed, layerGreen, layerBlue, alpha,
                        offsetA, offsetB,
                        true, false, true, true,
                        segHeight
                );

                // South.
                addSegmentQuad(
                        matrix, builder,
                        x, baseY, z,
                        seg, nextX, nextZ,
                        layerRed, layerGreen, layerBlue, alpha,
                        offsetA, offsetB,
                        true, true, false, true,
                        segHeight
                );

                // West.
                addSegmentQuad(
                        matrix, builder,
                        x, baseY, z,
                        seg, nextX, nextZ,
                        layerRed, layerGreen, layerBlue, alpha,
                        offsetA, offsetB,
                        false, true, false, false,
                        segHeight
                );
            }
        }
    }

    // --------------------------------------------------
    // Lightning geometry
    // --------------------------------------------------

    private static void addSegmentQuad(
            Matrix4f matrix,
            VertexConsumer builder,
            float x1,
            float yOffset,
            float z1,
            int segIndex,
            float x2,
            float z2,
            float red,
            float green,
            float blue,
            float alpha,
            float offsetA,
            float offsetB,
            boolean invA,
            boolean invB,
            boolean invC,
            boolean invD,
            float segHeight
    ) {

        float y1 = yOffset + segIndex * segHeight;
        float y2 = yOffset + (segIndex + 1F) * segHeight;

        builder.addVertex(
                matrix,
                x1 + (invA ? offsetB : -offsetB),
                y1,
                z1 + (invB ? offsetB : -offsetB)
        ).setColor(red, green, blue, alpha);

        builder.addVertex(
                matrix,
                x2 + (invA ? offsetA : -offsetA),
                y2,
                z2 + (invB ? offsetA : -offsetA)
        ).setColor(red, green, blue, alpha);

        builder.addVertex(
                matrix,
                x2 + (invC ? offsetA : -offsetA),
                y2,
                z2 + (invD ? offsetA : -offsetA)
        ).setColor(red, green, blue, alpha);

        builder.addVertex(
                matrix,
                x1 + (invC ? offsetB : -offsetB),
                y1,
                z1 + (invD ? offsetB : -offsetB)
        ).setColor(red, green, blue, alpha);
    }

    // --------------------------------------------------
    // Terrain-conforming ground warning circle
    // --------------------------------------------------

    private static final int CIRCLE_SEGMENTS = 48;
    private static final int CIRCLE_RINGS = 4;

    /**
     * Renders the warning decal as a small terrain-conforming mesh instead of
     * one large flat quad. Each ring vertex samples the local heightmap, so the
     * decal follows hills and block steps rather than floating above most of it.
     */
    private static void renderGroundCircle(
            AstralLightning entity,
            PoseStack poseStack,
            MultiBufferSource buffer,
            float radius,
            float age,
            int red,
            int green,
            int blue
    ) {
        float rotation = (float) Math.toRadians(age * ROTATION_SPEED);
        float cosRotation = (float) Math.cos(rotation);
        float sinRotation = (float) Math.sin(rotation);
        float[][] heights = new float[CIRCLE_RINGS + 1][CIRCLE_SEGMENTS];

        int minBuildHeight = entity.level().getMinBuildHeight();

        // The centre is shared by all triangles in the innermost ring.
        int centerGround = entity.level().getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mth.floor(entity.getX()),
                Mth.floor(entity.getZ())
        );
        if (centerGround <= minBuildHeight + 1) {
            centerGround = Mth.floor(entity.getY());
        }
        float centerHeight = centerGround - (float) entity.getY() + 0.06F;
        for (int segment = 0; segment < CIRCLE_SEGMENTS; segment++) {
            heights[0][segment] = centerHeight;
        }

        // Sample each outer ring at its rotated world position.
        for (int ring = 1; ring <= CIRCLE_RINGS; ring++) {
            float radial = ring / (float) CIRCLE_RINGS;

            for (int segment = 0; segment < CIRCLE_SEGMENTS; segment++) {
                double angle = segment * (Math.PI * 2.0D / CIRCLE_SEGMENTS);
                float localX = (float) Math.cos(angle) * radial;
                float localZ = (float) Math.sin(angle) * radial;

                float rotatedX = localX * cosRotation + localZ * sinRotation;
                float rotatedZ = -localX * sinRotation + localZ * cosRotation;

                int worldX = Mth.floor(entity.getX() + rotatedX * radius);
                int worldZ = Mth.floor(entity.getZ() + rotatedZ * radius);
                int groundY = entity.level().getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        worldX,
                        worldZ
                );

                if (groundY <= minBuildHeight + 1) {
                    groundY = centerGround;
                }

                heights[ring][segment] = groundY - (float) entity.getY() + 0.06F;
            }
        }

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(age * ROTATION_SPEED));
        poseStack.scale(radius, 1.0F, radius);

        VertexConsumer consumer = buffer.getBuffer(CIRCLE_RENDER_TYPE);
        PoseStack.Pose pose = poseStack.last();
        int light = 0xF000F0;

        for (int ring = 0; ring < CIRCLE_RINGS; ring++) {
            float innerRadius = ring / (float) CIRCLE_RINGS;
            float outerRadius = (ring + 1.0F) / CIRCLE_RINGS;

            for (int segment = 0; segment < CIRCLE_SEGMENTS; segment++) {
                int next = (segment + 1) % CIRCLE_SEGMENTS;
                double angleA = segment * (Math.PI * 2.0D / CIRCLE_SEGMENTS);
                double angleB = next * (Math.PI * 2.0D / CIRCLE_SEGMENTS);

                float ax = (float) Math.cos(angleA) * innerRadius;
                float az = (float) Math.sin(angleA) * innerRadius;
                float bx = (float) Math.cos(angleB) * innerRadius;
                float bz = (float) Math.sin(angleB) * innerRadius;
                float cx = (float) Math.cos(angleB) * outerRadius;
                float cz = (float) Math.sin(angleB) * outerRadius;
                float dx = (float) Math.cos(angleA) * outerRadius;
                float dz = (float) Math.sin(angleA) * outerRadius;

                // Winding is kept upward-facing, matching the original quad.
                vertex(consumer, pose, ax, heights[ring][segment], az,
                        0.5F + ax * 0.5F, 0.5F + az * 0.5F, red, green, blue, light);
                vertex(consumer, pose, bx, heights[ring][next], bz,
                        0.5F + bx * 0.5F, 0.5F + bz * 0.5F, red, green, blue, light);
                vertex(consumer, pose, cx, heights[ring + 1][next], cz,
                        0.5F + cx * 0.5F, 0.5F + cz * 0.5F, red, green, blue, light);
                vertex(consumer, pose, dx, heights[ring + 1][segment], dz,
                        0.5F + dx * 0.5F, 0.5F + dz * 0.5F, red, green, blue, light);
            }
        }

        poseStack.popPose();
    }

    // --------------------------------------------------
    // Ground circle vertex
    // --------------------------------------------------

    private static void vertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x,
            float y,
            float z,
            float u,
            float v,
            int red,
            int green,
            int blue,
            int light
    ) {

        consumer.addVertex(pose, x, y, z)
                .setColor(red, green, blue, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0, 1, 0);
    }

    // --------------------------------------------------
    // Reusable path data
    // --------------------------------------------------

    private static final class BoltPath {

        final double[] x;
        final double[] y;
        final double[] z;

        int count;

        BoltPath(int capacity) {
            x = new double[capacity];
            y = new double[capacity];
            z = new double[capacity];
        }
    }

    private static final class PathPoint {

        double x;
        double y;
        double z;
    }

    private static final class RenderScratch {

        final BoltPath mainPath = new BoltPath(96);
        final BoltPath branchPath = new BoltPath(16);
        final BoltPath twigPath = new BoltPath(10);

        final PathPoint point = new PathPoint();

        final FastRandom random = new FastRandom();
    }

    // --------------------------------------------------
    // Lightweight deterministic random generator
    // --------------------------------------------------

    private static final class FastRandom {

        private long state;

        void setSeed(long seed) {
            state = seed;
        }

        private long nextLong() {

            long z = (state += 0x9E3779B97F4A7C15L);

            z = (z ^ (z >>> 30))
                    * 0xBF58476D1CE4E5B9L;

            z = (z ^ (z >>> 27))
                    * 0x94D049BB133111EBL;

            return z ^ (z >>> 31);
        }

        double nextDouble() {
            return (nextLong() >>> 11) * 0x1.0p-53;
        }

        float nextFloat() {
            return (nextLong() >>> 40) * 0x1.0p-24F;
        }

        int nextInt(int bound) {
            return (int) (nextDouble() * bound);
        }
    }

    // --------------------------------------------------
    // Texture
    // --------------------------------------------------

    @Override
    public ResourceLocation getTextureLocation(
            AstralLightning entity
    ) {
        return TEXTURE;
    }
}
