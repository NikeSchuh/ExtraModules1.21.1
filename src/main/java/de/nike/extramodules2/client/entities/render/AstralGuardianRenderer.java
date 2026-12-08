
package de.nike.extramodules2.client.entities.render;

import com.brandon3055.draconicevolution.client.DEShaders;
import com.brandon3055.draconicevolution.client.render.entity.DraconicGuardianRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import com.mojang.math.Axis;
import de.nike.extramodules2.client.model.AstralGuardianModel;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class AstralGuardianRenderer extends GeoEntityRenderer<AstralGuardianEntity> {

    public AstralGuardianRenderer(EntityRendererProvider.Context context) {
        super(context, new AstralGuardianModel());

        this.shadowRadius = 0.0F;

        addRenderLayer(new AstralGuardianShaderLayer(this));
    }


    @Override
    protected void applyRotations(
            AstralGuardianEntity entity,
            PoseStack poseStack,
            float bob,
            float yBodyRot,
            float partialTick,
            float scale
    ) {
        super.applyRotations(entity, poseStack, bob, yBodyRot, partialTick, scale);

        Vec3 velocity = entity.getDeltaMovement();

        // Horizontal movement speed
        double horizontalSpeed = Math.sqrt(
                velocity.x * velocity.x + velocity.z * velocity.z
        );

        if (horizontalSpeed < 0.01) return;

        // Convert entity yaw to radians.
        double yaw = Math.toRadians(yBodyRot);

        // Entity's local forward and right directions.
        Vec3 forward = new Vec3(
                -Math.sin(yaw),
                0,
                Math.cos(yaw)
        );

        Vec3 right = new Vec3(
                Math.cos(yaw),
                0,
                Math.sin(yaw)
        );

        // Movement relative to the direction the guardian faces.
        double forwardSpeed = velocity.dot(forward);
        double sidewaysSpeed = velocity.dot(right);

        // Normalize speed into a 0-1 intensity.
        float speedFactor = Mth.clamp(
                (float) ((horizontalSpeed - 0.05) / 1.2),
                0.0F,
                1.0F
        );

        // Smooth transition.
        speedFactor = speedFactor * speedFactor * (3.0F - 2.0F * speedFactor);

        // Maximum tilt angles.
        float maxPitch = (float) Math.toRadians(14);
        float maxRoll = (float) Math.toRadians(12);

        // Tilt forward/backward depending on movement direction.
        float pitch = (float) (forwardSpeed / horizontalSpeed)
                * maxPitch * speedFactor;

        // Bank sideways when moving laterally.
        float roll = (float) (sidewaysSpeed / horizontalSpeed)
                * maxRoll * speedFactor;

        // Rotate around the guardian's center.
        float pivotY = entity.getBbHeight() * 0.5F;

        poseStack.translate(0, pivotY, 0);

        poseStack.mulPose(Axis.XP.rotation(pitch));
        poseStack.mulPose(Axis.ZP.rotation(roll));

        poseStack.translate(0, -pivotY, 0);
    }


    private static class AstralGuardianShaderLayer extends GeoRenderLayer<AstralGuardianEntity> {

        public AstralGuardianShaderLayer(GeoRenderer<AstralGuardianEntity> renderer) {
            super(renderer);
        }

        @Override
        public void render(
                PoseStack poseStack,
                AstralGuardianEntity animatable,
                BakedGeoModel bakedModel,
                RenderType renderType,
                MultiBufferSource bufferSource,
                VertexConsumer buffer,
                float partialTick,
                int packedLight,
                int packedOverlay
        ) {


            DEShaders.shieldColour.glUniform4f(
                    1.0f, 0.0f, 0.498f, 2.0F
            );

            DEShaders.shieldBarMode.glUniform1i(0);
            DEShaders.shieldActivation.glUniform1f(1.0F);

            RenderType shaderType = DraconicGuardianRenderer.SHIELD_TYPE;

            VertexConsumer shaderBuffer = bufferSource.getBuffer(shaderType);

            getRenderer().reRender(
                    bakedModel,
                    poseStack,
                    bufferSource,
                    animatable,
                    shaderType,
                    shaderBuffer,
                    partialTick,
                    packedLight,
                    packedOverlay,
                    -1
            );
        }
    }
}
