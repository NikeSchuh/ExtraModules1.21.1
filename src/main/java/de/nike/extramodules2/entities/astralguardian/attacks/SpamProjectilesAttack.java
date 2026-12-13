package de.nike.extramodules2.entities.astralguardian.attacks;

import com.brandon3055.brandonscore.network.BCoreNetwork;
import de.nike.extramodules2.entities.EMEntities;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianAttack;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import de.nike.extramodules2.entities.projectiles.AstralGuardianProjectile;
import de.nike.extramodules2.utils.NikesMath;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.joml.Vector3f;

public class SpamProjectilesAttack extends AstralGuardianAttack {


    public SpamProjectilesAttack(AstralGuardianEntity entity) {
        super(entity);
    }

    public void start() {
        guardian.triggerAnim("main_controller", "spam_attack");
    }

    public void end() {
        guardian.stopTriggeredAnim("main_controller", "spam_attack");
    }

    private static final Vector3f NORMAL_COLOR = new Vector3f(1.0F, 0.0F, 0.5F);
    private static final Vector3f NORMAL_TRAIL_COLOR = new Vector3f(0.0F, 1.0F, 0.1F);

    private static final Vector3f CLIP_COLOR = new Vector3f(0.8F, 0.8F, 0.1F);
    private static final Vector3f CLIP_TRAIL_COLOR = new Vector3f(0.0F, 0.1F, 1.0F);

    private static final Vector3f KILL_COLOR = new Vector3f(0.1F, 1.0f, 0.1F);
    private static final Vector3f KILL_TRAIL_COLOR = new Vector3f(1.0F, 0.0F, 0.1F);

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


        if (guardian.getTarget() == null) return;

        if (tickCount % 2 == 0) {
            AstralGuardianProjectile projectile = shootProjectile(400F, false, 500, 50, 300, 2F, 3.5F, NORMAL_COLOR, NORMAL_TRAIL_COLOR);
            projectile.setDeltaMovement(0, 0.25, 0);
            BCoreNetwork.sendSound(guardian.level(), guardian, SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 32.0F, 1.2F, false);
        }

        if (tickCount % 70 == 0) {
            AstralGuardianProjectile projectile = shootProjectile(10000F, true, 2000, 100, 2000,0.8F, 1.0F, KILL_COLOR, KILL_TRAIL_COLOR);
            projectile.setDeltaMovement(0, 0.25, 0);
            BCoreNetwork.sendSound(guardian.level(), guardian, SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 32.0F, 0.5F, false);

        }


        if (tickCount % 50 == 0) {
            AstralGuardianProjectile projectile = shootProjectile(2500F, true, 1000, 100, 1000,0.8F, 1.0F, CLIP_COLOR, CLIP_TRAIL_COLOR);
            projectile.setDeltaMovement(0, -0.5, 0);
            projectile.setBlockCollisions(false);
            BCoreNetwork.sendSound(guardian.level(), guardian, SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 32.0F, 1.8F, false);
        }

        if (tickCount >= 200) {
            guardian.setGuardianAttack(null);
        }


    }
}
