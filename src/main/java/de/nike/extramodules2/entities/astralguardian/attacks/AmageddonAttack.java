package de.nike.extramodules2.entities.astralguardian.attacks;

import com.brandon3055.brandonscore.network.BCoreNetwork;
import de.nike.extramodules2.entities.EMEntities;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianAttack;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import de.nike.extramodules2.entities.astralguardian.movement.LockOnSpot;
import de.nike.extramodules2.entities.astralguardian.movement.RandomLocationFollow;
import de.nike.extramodules2.entities.projectiles.AstralGuardianProjectile;
import de.nike.extramodules2.utils.NikesMath;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.joml.Vector3f;

public class AmageddonAttack extends AstralGuardianAttack {


    public AmageddonAttack(AstralGuardianEntity entity) {
        super(entity);
    }

    @Override
    public void start() {
        super.start();
      //  guardian.setGuardianMovementPattern(new LockOnSpot(guardian, guardian.position().add(0, 10, 0)));
        guardian.triggerAnim("main_controller", "spam_attack");
    }

    @Override
    public void end() {
        super.end();
      //  guardian.setGuardianMovementPattern(new RandomLocationFollow(guardian));
        guardian.stopTriggeredAnim("main_controller", "spam_attack");
    }

    private AstralGuardianProjectile shootProjectile(float damage, boolean trueDamage, int liveTime, int chaseStart, int chaseTime, float minSpeed, float maxSpeed, Vector3f color, Vector3f trailColor) {
        AstralGuardianProjectile projectile = new AstralGuardianProjectile(EMEntities.ASTRAL_PROJECTILE.get(), guardian.level());

        projectile.setColor(color);
        projectile.setTrailColor(trailColor);
        projectile.setPos(guardian.position());
        projectile.setDamage(damage);
        projectile.setOwner(guardian);
        projectile.setTarget(guardian.getTarget());
        projectile.setSpeed(NikesMath.randomVec3(minSpeed, maxSpeed));
        projectile.setTrueDamage(trueDamage);
        projectile.setLiveTime(liveTime);
        projectile.setChaseCooldown(chaseStart);
        projectile.setChaseTime(chaseTime);

        guardian.level().addFreshEntity(projectile);
        return projectile;
    }

    @Override
    public void serverTick() {
        super.serverTick();

        if(tickCount > 200) {
            guardian.setGuardianAttack(null);
            return;
        }


        for(int i = 0; i < 1; i++) {
            AstralGuardianProjectile projectile = shootProjectile(1500, false, 70, 20 + NikesMath.randomInt(1, 5), 30+ NikesMath.randomInt(1, 3), 4.0F, 5.0F, new Vector3f(0.9F, 0.9F, 0.1F), new Vector3f(0.1F, 0.1F, 0.9F));
            double angle = guardian.level().random.nextDouble() * Math.PI * 2.0;
            double distance = Math.sqrt(guardian.level().random.nextDouble()) * 0.7;

            double velocityX = Math.cos(angle) * distance;
            double velocityZ = Math.sin(angle) * distance;

            projectile.setDeltaMovement(
                    velocityX,
                    1.5F,
                    velocityZ
            );

            projectile.setBlockCollisions(true);
            projectile.setGriefing(false);
        }
            BCoreNetwork.sendSound(guardian.level(), guardian, SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 32.0F, 1.4F, true);

    }
}
