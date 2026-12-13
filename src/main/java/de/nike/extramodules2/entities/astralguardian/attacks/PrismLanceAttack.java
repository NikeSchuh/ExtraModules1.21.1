package de.nike.extramodules2.entities.astralguardian.attacks;

import com.brandon3055.brandonscore.network.BCoreNetwork;
import de.nike.extramodules2.entities.EMEntities;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianAttack;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import de.nike.extramodules2.entities.projectiles.AstralGuardianProjectile;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Phase II/III attack: six heavy, seven-lance volleys aimed at the target.
 * The projectiles use true damage so high armor does not trivialize the attack;
 * the target's Draconic shield can still absorb it through the normal true-damage path.
 */
public class PrismLanceAttack extends AstralGuardianAttack {

    private static final float DAMAGE = 2200.0F;
    private static final double PROJECTILE_SPEED = 2.4D;
    private static final double[] SPREAD_DEGREES = {
            -30.0D, -20.0D, -10.0D, 0.0D, 10.0D, 20.0D, 30.0D
    };

    private static final int FIRST_VOLLEY_TICK = 22;
    private static final int VOLLEY_INTERVAL = 15;
    private static final int VOLLEY_COUNT = 8;
    private static final int END_TICK = 190;

    private static final Vector3f PROJECTILE_COLOR = new Vector3f(0.25F, 0.9F, 1.0F);
    private static final Vector3f TRAIL_COLOR = new Vector3f(0.95F, 0.15F, 1.0F);

    public PrismLanceAttack(AstralGuardianEntity entity) {
        super(entity);
    }

    @Override
    public void start() {
        super.start();
        guardian.triggerAnim("main_controller", "spam_attack");
    }

    @Override
    public void end() {
        super.end();
        guardian.stopTriggeredAnim("main_controller", "spam_attack");
    }

    @Override
    public void serverTick() {
        super.serverTick();

        if (tickCount >= END_TICK) {
            guardian.setGuardianAttack(null);
            return;
        }

        LivingEntity target = guardian.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        if (tickCount == 1) {
            BCoreNetwork.sendSound(
                    guardian.level(), guardian, SoundEvents.ALLAY_HURT,
                    SoundSource.HOSTILE, 32.0F, 1.1F, false
            );
        }

        int volleyOffset = tickCount - FIRST_VOLLEY_TICK;
        if (volleyOffset >= 0
                && volleyOffset % VOLLEY_INTERVAL == 0
                && volleyOffset / VOLLEY_INTERVAL < VOLLEY_COUNT) {
            fireVolley(target);
            BCoreNetwork.sendSound(
                    guardian.level(), guardian, SoundEvents.ENDER_DRAGON_SHOOT,
                    SoundSource.HOSTILE, 32.0F, 0.85F + (volleyOffset / VOLLEY_INTERVAL) * 0.04F, false
            );
        }
    }

    private void fireVolley(LivingEntity target) {
        Vec3 origin = guardian.position().add(0.0D, guardian.getBbHeight() * 0.5D, 0.0D);
        Vec3 targetPosition = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 baseDirection = targetPosition.subtract(origin);

        if (baseDirection.lengthSqr() < 1.0E-6D) {
            return;
        }
        baseDirection = baseDirection.normalize();

        for (double spread : SPREAD_DEGREES) {
            double angle = Math.toRadians(spread);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);

            Vec3 direction = new Vec3(
                    baseDirection.x * cos - baseDirection.z * sin,
                    baseDirection.y,
                    baseDirection.x * sin + baseDirection.z * cos
            ).normalize();

            AstralGuardianProjectile projectile = new AstralGuardianProjectile(
                    EMEntities.ASTRAL_PROJECTILE.get(), guardian.level()
            );

            projectile.setColor(new Vector3f(PROJECTILE_COLOR));
            projectile.setTrailColor(new Vector3f(TRAIL_COLOR));
            projectile.setPos(origin);
            projectile.setDamage(DAMAGE);
            projectile.setOwner(guardian);
            projectile.setTarget(target);
            projectile.setSpeed(new Vec3(
                    (float) PROJECTILE_SPEED,
                    (float) PROJECTILE_SPEED,
                    (float) PROJECTILE_SPEED
            ));
            projectile.setTrueDamage(true);
            projectile.setLiveTime(240);
            projectile.setChaseCooldown(28);
            projectile.setChaseTime(85);
            projectile.setDeltaMovement(direction.scale(PROJECTILE_SPEED));
            projectile.setBlockCollisions(true);
            projectile.setGriefing(false);

            guardian.level().addFreshEntity(projectile);
        }
    }
}
