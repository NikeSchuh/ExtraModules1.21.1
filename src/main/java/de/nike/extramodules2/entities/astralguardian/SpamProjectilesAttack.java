package de.nike.extramodules2.entities.astralguardian;

import com.brandon3055.brandonscore.network.BCoreNetwork;
import de.nike.extramodules2.entities.EMEntities;
import de.nike.extramodules2.entities.projectiles.GuardianChaserProjectileEntity;
import de.nike.extramodules2.utils.NikesMath;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public class SpamProjectilesAttack extends AstralGuardianAttack{

    private int ticks = 0;

    public SpamProjectilesAttack(AstralGuardianEntity entity) {
        super(entity);
    }

    @Override
    public void serverTick() {
        super.serverTick();

        ticks++;

        if(ticks > 20) {
            if(guardian.getTarget() != null) {
                GuardianChaserProjectileEntity projectile = new GuardianChaserProjectileEntity(EMEntities.GUARDIAN_CHASER.get(), guardian.level());

                projectile.setPos(guardian.position());
                projectile.setDamage(100F);
                projectile.setOwner(guardian);
                projectile.setTarget(guardian.getTarget());
                projectile.setSpeed(NikesMath.randomVec3(0.8F, 3.0F));

                guardian.level().addFreshEntity(projectile);

                BCoreNetwork.sendSound(guardian.level(), guardian, SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 32.0F, 1.2F, false);
            }
        }

        if(ticks >= 200) {
            guardian.setGuardianAttack(null);
        }

    }
}
