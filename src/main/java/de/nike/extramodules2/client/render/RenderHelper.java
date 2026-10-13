package de.nike.extramodules2.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import java.util.List;

@OnlyIn(Dist.CLIENT)
public class RenderHelper {

    public static void renderSprite(GuiGraphics graphics, ResourceLocation sprite, int posX, int posY, int width, int height) {
        graphics.blit(sprite, posX, posY, 10, 0F, 0F, width, height, width, height);
    }

    public static void renderScaledText(String text, float x, float y, MultiBufferSource.BufferSource source, int color, float scale, Font font, PoseStack stack, boolean shadow) {
        float scaleFactor =(1F / scale);
        stack.pushPose();
        stack.scale(scale, scale, scale);
        font.drawInBatch(text, x * scaleFactor, y * scaleFactor, color, shadow, stack.last().pose(), source, Font.DisplayMode.NORMAL, 0, 15728880);
        stack.popPose();
    }

    public static float renderScaledTextCentered(String text, float x, float y, MultiBufferSource.BufferSource source, int color, float scale, Font font, PoseStack stack, boolean shadow) {
        float width = getScaledWidth(text, font, scale);
        float height = getScaledHeight(font, scale);
        renderScaledText(text, x-width/2F, y-height/2F, source, color, scale, font, stack, shadow);
        return height;
    }

    public static void renderText(String text, float x, float y, MultiBufferSource.BufferSource source, int color, Font font, PoseStack stack, boolean shadow) {
        font.drawInBatch(text, x, y, color, shadow, stack.last().pose(), source, Font.DisplayMode.NORMAL, 0, 15728880);
    }

    public static float getScaledWidth(String text, Font font, float scale) {
        float scaleFactor =(1F / scale);
        return font.width(text) / scaleFactor;
    }

    public static float getScaledHeightB(Font font, float scale) {
        float scaleFactor =(1F / scale);
        return font.lineHeight * scaleFactor;
    }

    public static float getScaledHeight(Font font, float scale) {
        float scaleFactor =(1F / scale);
        return font.lineHeight / scaleFactor;
    }

    public static int getTooltipWidthI(Font font, List<Component> components) {
        int maxWidth = 0;
        for(Component component : components) {
            maxWidth = Math.max(font.width(component.getString()), maxWidth);
        }
        return maxWidth;
    }

    public static void endText(MultiBufferSource.BufferSource source) {
        source.endBatch();
    }

    public static BufferBuilder setupRectangle() {
        BufferBuilder bufferbuilder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        return bufferbuilder;
    }


    public static void rectangle(BufferBuilder builder, Matrix4f matrix, int x1, int y1, int x2, int y2, int color) {
        if (x1 < x2) {
            int i = x1;
            x1 = x2;
            x2 = i;
        }
        if (y1 < y2) {
            int j = y1;
            y1 = y2;
            y2 = j;
        }
        float f3 = (float)(color >> 24 & 255) / 255.0F;
        float f = (float)(color >> 16 & 255) / 255.0F;
        float f1 = (float)(color >> 8 & 255) / 255.0F;
        float f2 = (float)(color & 255) / 255.0F;

        builder.addVertex(matrix, (float)x1, (float)y2, 0.0F).setColor(f, f1, f2, f3);
        builder.addVertex(matrix, (float)x2, (float)y2, 0.0F).setColor(f, f1, f2, f3);
        builder.addVertex(matrix, (float)x2, (float)y1, 0.0F).setColor(f, f1, f2, f3);
        builder.addVertex(matrix, (float)x1, (float)y1, 0.0F).setColor(f, f1, f2, f3);

    }

    public static void centeredRect(BufferBuilder builder, Matrix4f matrix, float x, float y, float width, float height, int color) {
        rectangleWH(builder, matrix, x - width / 2F, y, width, height, color);
    }

    public static void rectangleWH(BufferBuilder builder, Matrix4f matrix, float x, float y, float width, float height, int color) {
        rectangle(builder, matrix, x,y, x+width, y+height, color);
    }

    public static void rectangleOutline(BufferBuilder builder, Matrix4f matrix, float x, float y, float width, float height, int color, float outlineWidth) {
        rectangleWH(builder, matrix, x, y, width, outlineWidth, color);
        rectangleWH(builder, matrix, x + width-outlineWidth, y, outlineWidth, height, color);
        rectangleWH(builder, matrix, x, y + height, width, -outlineWidth, color);
        rectangleWH(builder, matrix, x, y, outlineWidth, height, color);
    }

    public static void rectangle(BufferBuilder builder, Matrix4f matrix, float x1, float y1, float x2, float y2, int color) {
        if (x1 < x2) {
            float i = x1;
            x1 = x2;
            x2 = i;
        }
        if (y1 < y2) {
            float j = y1;
            y1 = y2;
            y2 = j;
        }
        float f3 = (float)(color >> 24 & 255) / 255.0F;
        float f = (float)(color >> 16 & 255) / 255.0F;
        float f1 = (float)(color >> 8 & 255) / 255.0F;
        float f2 = (float)(color & 255) / 255.0F;

        builder.addVertex(matrix, x1, y2, 0.0F).setColor(f, f1, f2, f3);
        builder.addVertex(matrix, x2, y2, 0.0F).setColor(f, f1, f2, f3);
        builder.addVertex(matrix, x2, y1, 0.0F).setColor(f, f1, f2, f3);
        builder.addVertex(matrix, x1, y1, 0.0F).setColor(f, f1, f2, f3);

    }

    public static BufferBuilder setupRectangle(ShaderInstance shaderInstance) {
        BufferBuilder bufferbuilder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(()-> shaderInstance);
        return bufferbuilder;
    }

    public static void endRectangle(BufferBuilder builder) {
        BufferUploader.drawWithShader(builder.build());
        RenderSystem.disableBlend();
    }

    public static void endRectangleShader(BufferBuilder builder) {
        BufferUploader.drawWithShader(builder.build());
        RenderSystem.disableBlend();
    }


    public static void rectangleFull(Matrix4f matrix, float x1, float y1, float x2, float y2, int color) {
        BufferBuilder builder = setupRectangle();
        rectangle(builder, matrix, x1, y1, x2, y2, color);
        endRectangle(builder);
    }

    public static void rectangleFull(Matrix4f matrix, float x1, float y1, float x2, float y2, int color, ShaderInstance shader) {
        BufferBuilder builder = setupRectangle(shader);
        rectangle(builder, matrix ,x1, y1, x2, y2, color);
        endRectangle(builder);
    }

    public static void rectangleFullFade(Matrix4f matrix, float x1, float y1, float x2, float y2, int color, int endColor) {
        BufferBuilder builder = setupRectangle();
        rectangle(builder, matrix, x1, y1, x2, y2, color, endColor);
        endRectangle(builder);
    }

    public static void rectangle(BufferBuilder builder, Matrix4f matrix, float x1, float y1, float x2, float y2, int color1, int color2) {
        if (x1 < x2) {
            float i = x1;
            x1 = x2;
            x2 = i;
        }
        if (y1 < y2) {
            float j = y1;
            y1 = y2;
            y2 = j;
        }
        float f3_1 = (float)(color1 >> 24 & 255) / 255.0F;
        float f_1 = (float)(color1 >> 16 & 255) / 255.0F;
        float f1_1 = (float)(color1 >> 8 & 255) / 255.0F;
        float f2_1 = (float)(color1 & 255) / 255.0F;

        float f3_2 = (float)(color2 >> 24 & 255) / 255.0F;
        float f_2 = (float)(color2 >> 16 & 255) / 255.0F;
        float f1_2 = (float)(color2 >> 8 & 255) / 255.0F;
        float f2_2 = (float)(color2 & 255) / 255.0F;

        builder.addVertex(matrix, x1, y2, 0.0F).setColor(f_1, f1_1, f2_1, f3_1);
        builder.addVertex(matrix, x2, y2, 0.0F).setColor(f_2, f1_2, f2_2, f3_2);
        builder.addVertex(matrix, x2, y1, 0.0F).setColor(f_2, f1_2, f2_2, f3_2);
        builder.addVertex(matrix, x1, y1, 0.0F).setColor(f_1, f1_1, f2_1, f3_1);
    }

    public static void rectangleSized(BufferBuilder builder, Matrix4f matrix, int x, int y, int width, int height, int color) {
        rectangle(builder, matrix, x, y, x + width, y + height, color);
    }
}