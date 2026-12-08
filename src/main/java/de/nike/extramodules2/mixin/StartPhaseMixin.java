package de.nike.extramodules2.mixin;

import com.brandon3055.brandonscore.network.BCoreNetwork;
import com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity;
import com.brandon3055.draconicevolution.entity.guardian.GuardianFightManager;
import com.brandon3055.draconicevolution.entity.guardian.control.StartPhase;
import de.nike.extramodules2.entities.EMEntities;
import de.nike.extramodules2.entities.projectiles.GuardianChaserProjectileEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

@Mixin(StartPhase.class)
public class StartPhaseMixin {


    @Unique
    private Random random = new Random();

    @Inject(method = "serverTick", at = @At("TAIL"))
    public void serverTick(CallbackInfo callbackInfo) {

        DraconicGuardianEntity guardian = ((PhaseAccessor) this).getGuardian();

        if(guardian != null) {

            GuardianFightManager fightManager = guardian.getFightManager();

            if(guardian.tickCount % 100 == 0) {
                fightManager.getTrackedPlayers().forEach(player -> {

                    GuardianChaserProjectileEntity projectile = new GuardianChaserProjectileEntity(EMEntities.GUARDIAN_CHASER.get(), guardian.level());

                    projectile.setPos(guardian.position());
                    projectile.setDamage(100F);
                    projectile.setOwner(guardian);
                    projectile.setTarget(player);
                    projectile.setSpeed(new Vec3(0.3 + random.nextDouble(0.2), 0.3+ random.nextDouble(0.2), 0.3+ random.nextDouble(0.2)));

                    guardian.level().addFreshEntity(projectile);

                    BCoreNetwork.sendSound(guardian.level(), guardian, SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 32.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F, false);

                });

            }
        }


    }

}
