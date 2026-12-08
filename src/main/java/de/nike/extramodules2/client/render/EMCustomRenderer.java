package de.nike.extramodules2.client.render;

import codechicken.lib.gui.modular.lib.GuiRender;
import com.brandon3055.draconicevolution.api.modules.Module;
import com.brandon3055.draconicevolution.api.modules.lib.ModuleEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public interface EMCustomRenderer {

    void render(ModuleEntity<?> entity, GuiRender render, int x, int y, int width, int height, double mouseX, double mouseY, boolean stackRender, float partialTicks);


    default int getModuleColour(Module<?> module) {
        int var10000;
        switch (module.getProperties().getTechLevel()) {
            case DRACONIUM -> var10000 = -14793322;
            case WYVERN -> var10000 = -12839599;
            case DRACONIC -> var10000 = -3462656;
            case CHAOTIC -> var10000 = -15658735;
            default -> throw new MatchException((String)null, (Throwable)null);
        }

        return var10000;
    }

}
