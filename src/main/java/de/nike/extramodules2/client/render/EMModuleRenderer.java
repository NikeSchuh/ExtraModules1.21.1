package de.nike.extramodules2.client.render;

import codechicken.lib.gui.modular.lib.GuiRender;
import com.brandon3055.draconicevolution.api.modules.Module;
import com.brandon3055.draconicevolution.api.modules.lib.ModuleEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.HashMap;

@OnlyIn(Dist.CLIENT)
public class EMModuleRenderer {

    private static HashMap<Module<?>, EMCustomRenderer> renderRegistry = new HashMap<>();

    public static boolean render(ModuleEntity<?> entity, GuiRender render, int x, int y, int width, int height, double mouseX, double mouseY, boolean stackRender, float partialTicks) {
        if(!renderRegistry.containsKey(entity.getModule())) return false;
        renderRegistry.get(entity.getModule()).render(entity, render, x, y, width ,height, mouseX, mouseY, stackRender, partialTicks);
        return true;
    }

    public static void registerCustomRenderer(Module<?> module, EMCustomRenderer renderer) {
        renderRegistry.put(module, renderer);
    }

}
