package de.nike.extramodules2.client.shaders;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import de.nike.extramodules2.ExtraModules2;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;

public class EMShaders {

    public static ShaderInstance galaxyShader;

    public static void loadShaders(RegisterShadersEvent event) {
        ResourceProvider provider = event.getResourceProvider();
        try {
            galaxyShader = new ShaderInstance(provider, ResourceLocation.fromNamespaceAndPath("minecraft", "galaxy"), DefaultVertexFormat.POSITION_COLOR);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
