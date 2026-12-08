package de.nike.extramodules2.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.nike.extramodules2.utils.ModuleHostFinder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerAirSpeedFix {


    @ModifyReturnValue(
            method = "getFlyingSpeed",
            at = @At("RETURN")
    )
    private float extramodules2$modifyAirSpeed(float original) {
        Player player = (Player) (Object) this;

        if (player.getAbilities().flying && !player.isPassenger()) {
            return original;
        }

        if(!ModuleHostFinder.hasAirSpeedInstalled(player)) return original;

        return (float) (player.getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.2F);
    }

}
