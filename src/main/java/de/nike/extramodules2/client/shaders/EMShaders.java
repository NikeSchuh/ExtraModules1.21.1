package de.nike.extramodules2.client.shaders;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import de.nike.extramodules2.ExtraModules2;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;

import static de.nike.extramodules2.ExtraModules2.LOGGER;

@OnlyIn(Dist.CLIENT)
public class EMShaders {

    public static ShaderInstance galaxyShader;
    public static ShaderInstance shieldShader;
    public static ShaderInstance astralShader;
    public static ShaderInstance astralBeamShader;

    public static void loadShaders(RegisterShadersEvent event) {
        ResourceProvider provider = event.getResourceProvider();
        try {

            event.registerShader(
                    new ShaderInstance(
                            provider,
                            ResourceLocation.fromNamespaceAndPath("minecraft", "galaxy"),
                            DefaultVertexFormat.POSITION_COLOR
                    ),
                    shader -> {
                        galaxyShader = shader;
                        LOGGER.info("Successfully loaded Galaxy shader");
                    }
            );

            event.registerShader(
                    new ShaderInstance(
                            provider,
                            ResourceLocation.fromNamespaceAndPath("minecraft", "shield_plasma"),
                            DefaultVertexFormat.POSITION_TEX
                    ),
                    shader -> {
                        shieldShader = shader;
                    }
            );

            event.registerShader(
                    new ShaderInstance(
                            provider,
                            ResourceLocation.fromNamespaceAndPath("minecraft", "astral_glint"),
                            DefaultVertexFormat.POSITION_TEX
                    ),
                    shader -> {
                       astralShader = shader;
                    }
            );

            event.registerShader(
                    new ShaderInstance(
                            provider,
                            ResourceLocation.fromNamespaceAndPath("minecraft", "astral_beam"),
                            DefaultVertexFormat.POSITION_TEX
                    ),
                    shader -> {
                        astralBeamShader = shader;
                    }
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
