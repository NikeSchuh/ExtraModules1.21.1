
package de.nike.extramodules2.client.entities.render;

import de.nike.extramodules2.ExtraModules2;

import de.nike.extramodules2.client.shaders.EMShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(
        modid = ExtraModules2.MODID,
        value = Dist.CLIENT
)
public final class AstralGuardianBeamRenderHandler {

    private AstralGuardianBeamRenderHandler() {}

    @SubscribeEvent
    public static void onRenderLevelStage(
            RenderLevelStageEvent event
    ) {

        // Render after clouds and weather.
        if (event.getStage()
                != RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();

        ClientLevel level = minecraft.level;

        if (level == null
                || EMShaders.astralBeamShader == null) {
            return;
        }

        Vec3 cameraPosition =
                event.getCamera().getPosition();

        float partialTick = event.getPartialTick()
                .getGameTimeDeltaPartialTick(false);

        float time = (
                level.getGameTime() + partialTick
        ) * 0.05F;

        AstralGuardianBeamRenderer.renderAll(
                level,
                event.getPoseStack(),
                cameraPosition,
                partialTick,
                time,
                event.getFrustum()
        );
    }
}
