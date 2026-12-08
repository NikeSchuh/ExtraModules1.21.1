
package de.nike.extramodules2.client.entities.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import de.nike.extramodules2.entities.projectiles.DraconicLightning;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.awt.*;

public class DraconicLightningRenderer
        extends EntityRenderer<DraconicLightning> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    "extramodules2",
                    "textures/entity/draconic_lightning_circle.png"
            );

    private static final RenderType RENDER_TYPE =
            RenderType.entityTranslucentEmissive(TEXTURE);

    // Degrees rotated per game tick.
    private static final float ROTATION_SPEED = 4.0F;

    public DraconicLightningRenderer(
            EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(
            DraconicLightning entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {

        // Client-side animation time.
        float age = entity.tickCount + partialTick;
        float duration = Math.max(1.0F, entity.getMaxTicks());

        // Normalized animation progress.
        float progress = Mth.clamp(
                age / duration,
                0.0F,
                1.0F
        );

        // Smoothstep easing.
        float easedProgress =
                progress * progress * (3.0F - 2.0F * progress);

        // Shrinking radius.
        float radius = entity.getStartRadius() *
                (1.0F - easedProgress);

        if (radius <= 0.001F) return;

        // Continuous rotation.
        float rotation = age * ROTATION_SPEED;

        poseStack.pushPose();

        // Position slightly above the ground.
        poseStack.translate(0.0D, 0.06D, 0.0D);

        // Rotate around vertical axis.
        poseStack.mulPose(
                Axis.YP.rotationDegrees(rotation)
        );

        // Scale the circle.
        poseStack.scale(radius, 1.0F, radius);

        VertexConsumer consumer =
                buffer.getBuffer(RENDER_TYPE);

        PoseStack.Pose pose = poseStack.last();

        int light = 0xF000F0;

        // Textured ground quad.
        vertex(consumer, pose, -1, 0, -1, 0, 0, light);
        vertex(consumer, pose, -1, 0,  1, 0, 1, light);
        vertex(consumer, pose,  1, 0,  1, 1, 1, light);
        vertex(consumer, pose,  1, 0, -1, 1, 0, light);

        poseStack.popPose();

        // Render lightning during the final 10 ticks.
        if (entity.tickCount >= entity.getMaxTicks() - 10) {

            float scaleMod = 16.0F;
            float deflectMod = 6.0F;

            boolean autoScale = false;
            float segTaper = 0.125F*3F;

            // Entity-relative coordinates!
            Vec3 start = new Vec3(entity.randomOffset.x, 70, entity.randomOffset.y);
            Vec3 end = Vec3.ZERO;

            long seed =  (entity.tickCount / 2);

            poseStack.pushPose();

            DraconicLightningChainRenderer.rendeArcP2P(
                    poseStack,
                    buffer,
                    start,
                    end,
                    25,
                    seed,
                    scaleMod,
                    deflectMod,
                    autoScale,
                    segTaper,
                    Color.RED.getRGB()
            );

            poseStack.popPose();
        }


    }

    private static void vertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x, float y, float z,
            float u, float v,
            int light
    ) {
        consumer.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(
            DraconicLightning entity) {
        return TEXTURE;
    }
}
