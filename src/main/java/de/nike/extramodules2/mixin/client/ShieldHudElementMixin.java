package de.nike.extramodules2.mixin.client;

import codechicken.lib.gui.modular.elements.GuiContextMenu;
import codechicken.lib.gui.modular.lib.GuiRender;
import com.brandon3055.draconicevolution.client.render.hud.ShieldHudElement;
import de.nike.extramodules2.client.hud.BetterShieldHud;
import de.nike.extramodules2.utils.NBTUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShieldHudElement.class)
public abstract class ShieldHudElementMixin {

    @Unique
    private BetterShieldHud extramodules2$hud;

    @Unique
    private BetterShieldHud extramodules2$getHud() {
        if (extramodules2$hud == null) {
            extramodules2$hud = new BetterShieldHud();
        }

        return extramodules2$hud;
    }

    @Inject(method = "readNBT", at = @At(("TAIL")))
    private void extramodules2$readNBT(CompoundTag nbt, CallbackInfo callbackInfo) {
        extramodules2$getHud().useOriginalShieldBar = nbt.getBoolean("use_original_shieldbar");
        extramodules2$getHud().showDefenseBrain = nbt.getBoolean("show_defense_brain");
        extramodules2$getHud().roundShieldNumbers = NBTUtil.getBooleanOrDefault(nbt, "round_shield_numbers", true);
    }

    @Inject(method = "writeNBT", at = @At(("TAIL")))
    private void extramodules2$writeNBT(CompoundTag nbt, CallbackInfo callbackInfo) {
        nbt.putBoolean("use_original_shieldbar", extramodules2$getHud().useOriginalShieldBar);
        nbt.putBoolean("show_defense_brain", extramodules2$getHud().showDefenseBrain);
        nbt.putBoolean(" round_shield_numbers", extramodules2$getHud().roundShieldNumbers);

    }

    @Inject(method = "addConfigElements", at = @At("TAIL"))
    private void extramodules2$addConfigElements(GuiContextMenu menu, CallbackInfo callbackInfo) {
        menu.addOption(() -> Component.translatable("hud_armor.extramodules2.use_original_shieldbar." + extramodules2$hud.useOriginalShieldBar), () -> extramodules2$hud.useOriginalShieldBar = !extramodules2$hud.useOriginalShieldBar, new Component[]{Component.translatable("hud_armor.extramodules2.oldshieldbar.info")});
        menu.addOption(() -> Component.translatable("hud_armor.extramodules2.show_defense_brain." + extramodules2$hud.showDefenseBrain), () -> extramodules2$hud.showDefenseBrain = !extramodules2$hud.showDefenseBrain, new Component[]{Component.translatable("hud_armor.extramodules2.show_defense_brain.info")});
        menu.addOption(() -> Component.translatable("hud_armor.extramodules2.round_shield_numbers." + extramodules2$hud.roundShieldNumbers), () -> extramodules2$hud.roundShieldNumbers = !extramodules2$hud.roundShieldNumbers, new Component[]{Component.translatable("hud_armor.extramodules2.round_shield_numbers.info")});

    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void extramodules2$tick(boolean configuring, CallbackInfo ci) {
        extramodules2$getHud().tick((ShieldHudElement)(Object)this);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void extramodules2$render(
            GuiRender render,
            float partialTicks,
            boolean configuring,
            CallbackInfo ci
    ) {
        extramodules2$getHud().render(
                (ShieldHudElement)(Object)this,
                render,
                partialTicks,
                configuring
        );

        ci.cancel();
    }
}
