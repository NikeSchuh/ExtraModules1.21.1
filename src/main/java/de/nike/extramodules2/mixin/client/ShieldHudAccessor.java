package de.nike.extramodules2.mixin.client;

import codechicken.lib.gui.modular.sprite.Material;
import com.brandon3055.draconicevolution.client.render.hud.ShieldHudElement;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ShieldHudElement.class)
public interface ShieldHudAccessor {

    @Accessor("shieldCharge")
    double getShieldCharge();

    @Accessor("energyBar")
    double getEnergyBar();

    @Accessor("coolDown")
    double getCoolDown();

    @Accessor("totemEffect")
    int getTotemEffect();

    @Accessor("totemEffectIndex")
    int getTotemEffectIndex();

    @Accessor("totemStatus")
    double[] getTotemStatus();

    @Accessor("shieldText")
    Component getShieldText();

    @Accessor("energyText")
    Component getEnergyText();

    @Accessor("numericEnergy")
    boolean isNumericEnergy();

    @Accessor("renderHud")
    boolean shouldRenderHud();

    @Invoker("getEffectMats")
    Material[] invokeGetEffectMats();

    @Accessor("scale")
    float getScale();

    @Accessor("totemEffectSeed")
    long getTotemEffectSeed();
}
