package de.nike.extramodules2.mixin.client;

import codechicken.lib.gui.modular.elements.GuiElement;
import codechicken.lib.gui.modular.lib.GuiRender;
import codechicken.lib.render.buffer.TransformingVertexConsumer;
import com.brandon3055.brandonscore.client.render.RenderUtils;
import com.brandon3055.draconicevolution.api.modules.data.UndyingData;
import com.brandon3055.draconicevolution.api.modules.entities.UndyingEntity;
import com.brandon3055.draconicevolution.api.modules.lib.ModuleEntity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@OnlyIn(Dist.CLIENT)
@Mixin(ModuleEntity.class)
public abstract class ModuleEntityMixin {

        @Redirect(
                method = "drawChargeProgress",
                at = @At(
                        value = "INVOKE",
                        target = "Lcom/brandon3055/draconicevolution/api/modules/lib/ModuleEntity;drawBackgroundString(Lcodechicken/lib/gui/modular/lib/GuiRender;Lnet/minecraft/network/chat/Component;FFIIIZZ)V"
                )
        )
        private void extramodules2$scaleUndyingText(GuiRender render, Component text, float x, float y, int colour, int background, int padding, boolean shadow, boolean centered) {
            if ((Object) this instanceof UndyingEntity entity && entity.getWidth() == 1) {
                float yOffset = text.getString().endsWith("%") ? 2.0F : 0.0F;

                render.pose().pushPose();
                render.pose().translate(x, y + yOffset, 0);
                render.pose().scale(0.5F, 0.5F, 1.0F);
                ModuleEntity.drawBackgroundString(render, text, 0, 0, colour, background, padding, shadow, centered);
                render.pose().popPose();
            } else {
                ModuleEntity.drawBackgroundString(render, text, x, y, colour, background, padding, shadow, centered);
            }
        }
    }
