package de.nike.extramodules2.utils;

import codechicken.lib.vec.Vector3;
import com.brandon3055.draconicevolution.api.capability.DECapabilities;
import com.brandon3055.draconicevolution.api.capability.ModuleHost;
import com.brandon3055.draconicevolution.api.modules.ModuleTypes;
import com.brandon3055.draconicevolution.api.modules.entities.ShieldControlEntity;
import com.brandon3055.draconicevolution.handlers.DESounds;
import com.brandon3055.draconicevolution.items.equipment.IModularArmor;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

public class EntityHitUtils {

    public static EntityHitResult getFirstEntityHit(Level level, Entity origin, Vec3 start, Vec3 direction, int samples, AABB box, Predicate<Entity> filter) {
        Vector3 current = new Vector3(start.x, start.y, start.z);
        for(int i = 0; i < samples; i++) {
            current = current.add(direction);
            for(Entity entity : level.getEntities(origin, new AABB(current.x + box.maxX, current.y + box.maxY, current.z + box.maxZ, current.x + box.minX, current.y + box.minY, current.z + box.minZ))) {
                if(filter.test(entity)) {
                    return new EntityHitResult(entity);
                }
            }
        }
        return null;

    }

    public static void emptyShield(LivingEntity target) {
        ItemStack chestStack = IModularArmor.getArmor(target);

        try (ModuleHost host = DECapabilities.getHost(chestStack)) {
            if (!chestStack.isEmpty() && host != null) {

                ShieldControlEntity shieldControl = host
                        .getEntitiesByType(ModuleTypes.SHIELD_CONTROLLER)
                        .map(e -> (ShieldControlEntity) e)
                        .findAny()
                        .orElse(null);

                if (shieldControl != null && shieldControl.isShieldEnabled()) {
                    shieldControl.subtractShieldPoints(shieldControl.getShieldPoints());
                }

            }

        }
    }

    public static void trueDamageEntity(
            LivingEntity target,
            DamageSource source,
            float amount,
            boolean bypassShield
    ) {
        if (target.level().isClientSide
                || target.isDeadOrDying()
                || amount <= 0.0F) {
            return;
        }

        float remainingDamage = amount;

        // Shield handling
        if (!bypassShield) {

            ItemStack chestStack = IModularArmor.getArmor(target);

            try (ModuleHost host = DECapabilities.getHost(chestStack)) {

                if (!chestStack.isEmpty() && host != null) {

                    ShieldControlEntity shieldControl = host
                            .getEntitiesByType(ModuleTypes.SHIELD_CONTROLLER)
                            .map(e -> (ShieldControlEntity) e)
                            .findAny()
                            .orElse(null);

                    if (shieldControl != null && shieldControl.isShieldEnabled()) {

                        double currentShield = shieldControl.getShieldPoints();

                        if (currentShield > 0) {

                            double absorbedDamage = Math.min(
                                    currentShield,
                                    remainingDamage
                            );

                            shieldControl.subtractShieldPoints(absorbedDamage);

                            double totalShieldCapacity =
                                    shieldControl.getShieldCapacity()
                                            + shieldControl.getMaxShieldBoost();

                            if (totalShieldCapacity > 0) {

                                float hitPitch = 0.7F + (float) (
                                        Math.min(
                                                1.0D,
                                                shieldControl.getShieldPoints()
                                                        / (totalShieldCapacity * 0.1D)
                                        ) * 0.3D
                                );

                                target.level().playSound(
                                        null,
                                        target.blockPosition(),
                                        DESounds.SHIELD_STRIKE.get(),
                                        SoundSource.PLAYERS,
                                        1.0F,
                                        (0.95F + target.level().random.nextFloat() * 0.1F)
                                                * hitPitch
                                );
                            }


                            remainingDamage -= (float) absorbedDamage;
                        }
                    }
                }
            }
        }

        // IMPORTANT: ModuleHost is now closed.
        // Only now apply health damage.

        if (remainingDamage <= 0.0F) {
            return;
        }

        float appliedDamage = Math.min(
                target.getHealth(),
                remainingDamage
        );

        if (appliedDamage <= 0.0F) {
            return;
        }

        target.getCombatTracker().recordDamage(source, appliedDamage);

        target.setHealth(target.getHealth() - appliedDamage);

        target.gameEvent(GameEvent.ENTITY_DAMAGE, source.getEntity());

        if (target.isDeadOrDying()) {
            target.die(source);
        }

        EntityHitUtils.emptyShield(target);
    }
}
