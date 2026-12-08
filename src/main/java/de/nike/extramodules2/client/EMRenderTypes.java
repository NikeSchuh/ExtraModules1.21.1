package de.nike.extramodules2.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.nike.extramodules2.client.shaders.EMShaders;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class EMRenderTypes {

    public static final RenderType SHIELD = RenderType.create(
            "extramodules2_shield",
            DefaultVertexFormat.POSITION_TEX,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(
                            new RenderStateShard.ShaderStateShard(
                                    () -> EMShaders.shieldShader
                            )
                    )
                    .setTransparencyState(
                            RenderStateShard.TRANSLUCENT_TRANSPARENCY
                    )
                    .setTextureState(
                            RenderStateShard.NO_TEXTURE
                    )
                    .setDepthTestState(
                            RenderStateShard.NO_DEPTH_TEST
                    )
                    .setCullState(
                            RenderStateShard.NO_CULL
                    )
                    .setWriteMaskState(
                            RenderStateShard.COLOR_WRITE
                    )
                    .createCompositeState(false)
    );

    public static final RenderType ASTRAL_GLINT = RenderType.create(
            "extramodules2_astral_glint",
            DefaultVertexFormat.POSITION_TEX,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(
                            new RenderStateShard.ShaderStateShard(
                                    () -> EMShaders.astralShader
                            )
                    )
                    .setTransparencyState(
                            RenderStateShard.TRANSLUCENT_TRANSPARENCY
                    )
                    .setTextureState(
                            RenderStateShard.NO_TEXTURE
                    )
                    .setDepthTestState(
                            RenderStateShard.NO_DEPTH_TEST
                    )
                    .setCullState(
                            RenderStateShard.NO_CULL
                    )
                    .setWriteMaskState(
                            RenderStateShard.COLOR_WRITE
                    )
                    .createCompositeState(false)
    );
}