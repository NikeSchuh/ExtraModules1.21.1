package de.nike.extramodules2.client;

import de.nike.extramodules2.ExtraModules2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

@OnlyIn(Dist.CLIENT)
public class ClientTickHandler {

    public static float time;
    private static final long startTime = System.currentTimeMillis();

    @OnlyIn(Dist.CLIENT)
    public static void onRender(RenderFrameEvent.Pre event) {
        time = (System.currentTimeMillis() - startTime) / 1000F;
    }

}
