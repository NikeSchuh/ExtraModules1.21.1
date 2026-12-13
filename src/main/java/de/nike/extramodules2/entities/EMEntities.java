package de.nike.extramodules2.entities;

import com.brandon3055.draconicevolution.init.DEContent;
import de.nike.extramodules2.ExtraModules2;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import de.nike.extramodules2.entities.projectiles.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class EMEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, ExtraModules2.MODID);


    public static Supplier<EntityType<DraconicLightningChain>> DRACONIC_LIGHTNING_CHAIN =
            ENTITY_TYPES.register("draconic_lightning_chain", () -> EntityType.Builder.of(DraconicLightningChain::new, MobCategory.MISC)
                    .sized(0F, 0F)
                    .clientTrackingRange(16)
                    .noSave()
                    .updateInterval(1)
                    .build("draconic_lightning_chain")
            );

    public static Supplier<EntityType<DraconicLightning>> DRACONIC_LIGHTNING=
            ENTITY_TYPES.register("draconic_lightning", () -> EntityType.Builder.of(DraconicLightning::new, MobCategory.MISC)
                    .sized(0F, 0F)
                    .clientTrackingRange(16)
                    .noSave()
                    .updateInterval(1)
                    .build("draconic_lightning")
            );

    public static Supplier<EntityType<DraconicBulletEntity>> DRACONIC_BULLET =
            ENTITY_TYPES.register("draconic_bullet", () -> EntityType.Builder.of(DraconicBulletEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .noSave()
                    .build("draconic_bullet")
            );

    public static Supplier<EntityType<GuardianChaserProjectileEntity>> GUARDIAN_CHASER = ENTITY_TYPES.register("guardian_chaser", () -> EntityType.Builder.of(GuardianChaserProjectileEntity::new, MobCategory.MISC)
            .fireImmune()
            .sized(2.0F, 2.0F)
            .clientTrackingRange(20)
            .noSave()
            .build("guardian_chaser")
    );

    public static Supplier<EntityType<AstralGuardianProjectile>> ASTRAL_PROJECTILE = ENTITY_TYPES.register("astral_projectile", () -> EntityType.Builder.of(AstralGuardianProjectile::new, MobCategory.MISC)
            .fireImmune()
            .sized(2.0F, 2.0F)
            .clientTrackingRange(20)
            .noSave()
            .build("astral_projectile")
    );

    public static DeferredHolder<EntityType<?>, EntityType<AstralGuardianEntity>> ASTRAL_GUARDIAN =
            ENTITY_TYPES.register("astral_guardian",
                    () -> EntityType.Builder
                            .of(AstralGuardianEntity::new, MobCategory.MONSTER)
                            .sized(1, 2.0F)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .build("astral_guardian"));

    public static Supplier<EntityType<AstralLightning>> ASTRAL_LIGHTNING =
            ENTITY_TYPES.register("astral_lightning",
                    () -> EntityType.Builder.of(
                                    AstralLightning::new,
                                    MobCategory.MISC
                            )
                            .sized(0F, 0F)
                            .clientTrackingRange(16)
                            .noSave()
                            .updateInterval(1)
                            .build("astral_lightning")
            );

    public static final DeferredHolder<EntityType<?>, EntityType<AstralGuardianBeamEntity>> ASTRAL_GUARDIAN_BEAM =
            ENTITY_TYPES.register("astral_guardian_beam", () ->
                    EntityType.Builder.<AstralGuardianBeamEntity>of(
                                    AstralGuardianBeamEntity::new,
                                    MobCategory.MISC
                            )
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(128)
                            .updateInterval(1)
                            .noSummon()
                            .noSave()
                            .build("astral_guardian_beam")
            );

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);

    }

}
