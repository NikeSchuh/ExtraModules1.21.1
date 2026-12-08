package de.nike.extramodules2.client.render;

import codechicken.lib.gui.modular.lib.GuiRender;
import codechicken.lib.gui.modular.sprite.Material;
import codechicken.lib.render.buffer.TransformingVertexConsumer;
import com.brandon3055.brandonscore.client.render.RenderUtils;
import com.brandon3055.draconicevolution.api.modules.Module;
import com.brandon3055.draconicevolution.api.modules.lib.ModuleEntity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.nike.extramodules2.client.ClientTickHandler;
import de.nike.extramodules2.client.EMRenderTypes;
import de.nike.extramodules2.client.shaders.EMShaders;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;

@OnlyIn(Dist.CLIENT)
public class AstralModuleRenderer implements EMCustomRenderer{

    @Override
    public void render(ModuleEntity<?> entity, GuiRender render, int x, int y, int width, int height, double mouseX, double mouseY, boolean stackRender, float partialTicks) {
        Module<?> module = entity.getModule();
        Material texture = module.getTexture();

        int colour = getModuleColour(module);
        render.rect((double)x, (double)y, (double)width, (double)height, colour);
        render.borderRect((double)x, (double)y, (double)width, (double)height, (double)1.0F, colour, GuiRender.mixColours(colour, 538976256, true));

        ShaderInstance shader = EMShaders.astralShader;

        shader.getUniform("Aspect").set((float) width / height);
        shader.getUniform("Time").set(ClientTickHandler.time);
        shader.getUniform("ModuleWidth").set((float)module.getProperties().getWidth());
        shader.getUniform("Color").set(1.0F, 0.0F, 1.0F, 1.0F);

        VertexConsumer builder = new TransformingVertexConsumer(render.buffers().getBuffer(EMRenderTypes.ASTRAL_GLINT), render.pose());
        builder.addVertex((float)x, (float)(y + height), 0.0F).setUv(0.0F, (float)height / (float)width / 64.0F);
        builder.addVertex((float)(x + width), (float)(y + height), 0.0F).setUv((float)width / (float)height / 64.0F, (float)height / (float)width / 64.0F);
        builder.addVertex((float)(x + width), (float)y, 0.0F).setUv((float)width / (float)height / 64.0F, 0.0F);
        builder.addVertex((float)x, (float)y, 0.0F).setUv(0.0F, 0.0F);
        RenderUtils.endBatch(render.buffers());

        TextureAtlasSprite sprite = texture.sprite();
        float ar = (float)sprite.contents().width() / (float)sprite.contents().height();
        float iar = (float)sprite.contents().height() / (float)sprite.contents().width();
        if (iar * (float)width <= (float)height) {
            double h = (double)((float)width * iar);
            render.texRect(texture, (double)x, (double)y + (double)height / (double)2.0F - h / (double)2.0F, (double)width, h);
        } else {
            double w = (double)((float)height * ar);
            render.texRect(texture, (double)x + (double)width / (double)2.0F - w / (double)2.0F, (double)y, w, (double)height);
        }

        if (!stackRender && GuiRender.isInRect(x, y, width, height, mouseX, mouseY)) {
            render.rect((double)x, (double)y, (double)width, (double)height, 1358954495);
        }
    }


}
