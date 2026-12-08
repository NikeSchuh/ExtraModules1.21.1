package de.nike.extramodules2.mixin;

import com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity;
import com.brandon3055.draconicevolution.entity.guardian.control.PhaseManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DraconicGuardianEntity.class)
public class ChaosGuardianMixin {

    @Shadow
    @Final
    private PhaseManager phaseManager;

    @Inject(method = "tick", at = @At("HEAD"))
    public void tick(CallbackInfo info) {
       // System.out.println(phaseManager.getCurrentPhase().getType());
    }

}
