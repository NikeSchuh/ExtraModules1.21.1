package de.nike.extramodules2;

import de.nike.extramodules2.client.ClientTickHandler;
import de.nike.extramodules2.client.entities.render.*;
import de.nike.extramodules2.client.render.AstralModuleRenderer;
import de.nike.extramodules2.client.render.EMModuleRenderer;
import de.nike.extramodules2.client.shaders.EMShaders;
import de.nike.extramodules2.entities.EMEntities;
import de.nike.extramodules2.modules.EMModules;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = ExtraModules2.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = ExtraModules2.MODID, value = Dist.CLIENT)
public class ExtraModules2Client {

    public ExtraModules2Client(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        NeoForge.EVENT_BUS.addListener(ClientTickHandler::onRender);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        EntityRenderers.register(EMEntities.DRACONIC_LIGHTNING_CHAIN.get(), DraconicLightningChainRenderer::new);
        EntityRenderers.register(EMEntities.DRACONIC_BULLET.get(), DraconicBulletRenderer::new);
        EntityRenderers.register(EMEntities.DRACONIC_LIGHTNING.get(), DraconicLightningRenderer::new);
        EntityRenderers.register(EMEntities.GUARDIAN_CHASER.get(), GuardianChaserProjectileRenderer::new);
        EntityRenderers.register(EMEntities.ASTRAL_GUARDIAN.get(), AstralGuardianRenderer::new);
        EntityRenderers.register(EMEntities.ASTRAL_PROJECTILE.get(), AstralProjectileRenderer::new);
        EntityRenderers.register(EMEntities.ASTRAL_LIGHTNING.get(), AstralLightningRenderer::new);
        EntityRenderers.register(EMEntities.ASTRAL_GUARDIAN_BEAM.get(), AstralGuardianBeamRenderer::new);

        AstralModuleRenderer astralModuleRenderer = new AstralModuleRenderer();

        EMModuleRenderer.registerCustomRenderer(EMModules.astralUndying.get(), astralModuleRenderer);
        EMModuleRenderer.registerCustomRenderer(EMModules.astralEnergy.get(), astralModuleRenderer);
        EMModuleRenderer.registerCustomRenderer(EMModules.astralEnergyLink.get(), astralModuleRenderer);
        EMModuleRenderer.registerCustomRenderer(EMModules.astralSpeed.get(), astralModuleRenderer);
        EMModuleRenderer.registerCustomRenderer(EMModules.astralAoe.get(), astralModuleRenderer);

        EMModuleRenderer.registerCustomRenderer(EMModules.astralShieldCapacity.get(), astralModuleRenderer);
        EMModuleRenderer.registerCustomRenderer(EMModules.astralLargeShieldCapacity.get(), astralModuleRenderer);
        EMModuleRenderer.registerCustomRenderer(EMModules.astralHugeShieldCapacity.get(), astralModuleRenderer);

    }

    @SubscribeEvent
    public static void onShadersLoad(RegisterShadersEvent event) {
        EMShaders.loadShaders(event);
    }


    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
    }
}
