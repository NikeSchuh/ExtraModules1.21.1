package de.nike.extramodules2.client.model;

import de.nike.extramodules2.ExtraModules2;
import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AstralGuardianModel extends GeoModel<AstralGuardianEntity> {

    @Override
    public ResourceLocation getModelResource(AstralGuardianEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(
                ExtraModules2.MODID,
                "geo/entity/astral_guardian.geo.json"
        );
    }

    @Override
    public ResourceLocation getTextureResource(AstralGuardianEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(
                ExtraModules2.MODID,
                "textures/entity/astral_guardian.png"
        );
    }

    @Override
    public ResourceLocation getAnimationResource(AstralGuardianEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(
                ExtraModules2.MODID,
                "animations/astral_guardian.animation.json"
        );
    }
}
