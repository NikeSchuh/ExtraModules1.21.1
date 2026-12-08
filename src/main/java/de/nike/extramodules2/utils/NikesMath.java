package de.nike.extramodules2.utils;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.awt.*;
import java.util.concurrent.ThreadLocalRandom;

public class NikesMath {

    public static float lerp(float start, float end, float smoothSpeed) {
        return (end - start) * smoothSpeed + start;
    }
    public static double lerp(double start, double end, double smoothSpeed) {
        return (end - start) * smoothSpeed + start;
    }

    public static float randomFloat(float min, float max) {
        return min + ThreadLocalRandom.current().nextFloat() * (max - min);
    }

    public static Vec3 randomVec3(float min, float max) {
        return new Vec3(randomFloat(min, max),randomFloat(min, max),randomFloat(min, max));
    }

    public static int randomInt(int min, int max) {
        return ThreadLocalRandom.current().nextInt((max - min) + 1) + min;
    }

    public static long randomLong(long min, long max) {
        return ThreadLocalRandom.current().nextLong((max - min) + 1) + min;
    }


    public static int hsvToRgb(float p_181758_0_, float p_181758_1_, float p_181758_2_) {
        int i = (int)(p_181758_0_ * 6.0F) % 6;
        float f = p_181758_0_ * 6.0F - (float)i;
        float f1 = p_181758_2_ * (1.0F - p_181758_1_);
        float f2 = p_181758_2_ * (1.0F - f * p_181758_1_);
        float f3 = p_181758_2_ * (1.0F - (1.0F - f) * p_181758_1_);
        float f4;
        float f5;
        float f6;
        switch(i) {
            case 0:
                f4 = p_181758_2_;
                f5 = f3;
                f6 = f1;
                break;
            case 1:
                f4 = f2;
                f5 = p_181758_2_;
                f6 = f1;
                break;
            case 2:
                f4 = f1;
                f5 = p_181758_2_;
                f6 = f3;
                break;
            case 3:
                f4 = f1;
                f5 = f2;
                f6 = p_181758_2_;
                break;
            case 4:
                f4 = f3;
                f5 = f1;
                f6 = p_181758_2_;
                break;
            case 5:
                f4 = p_181758_2_;
                f5 = f1;
                f6 = f2;
                break;
            default:
                throw new RuntimeException("Something went wrong when converting from HSV to RGB. Input was " + p_181758_0_ + ", " + p_181758_1_ + ", " + p_181758_2_);
        }


        int j = clamp((int)(f4 * 255.0F), 0, 255);
        int k = clamp((int)(f5 * 255.0F), 0, 255);
        int l = clamp((int)(f6 * 255.0F), 0, 255);
        return j << 16 | k << 8 | l;
    }

    public static int clamp(int p_76125_0_, int p_76125_1_, int p_76125_2_) {
        if (p_76125_0_ < p_76125_1_) {
            return p_76125_1_;
        } else {
            return p_76125_0_ > p_76125_2_ ? p_76125_2_ : p_76125_0_;
        }
    }

    public static int minutesToTicks(float minutes) {
        int seconds = Math.round(minutes * 60);
        return seconds * 20;
    }

    public static org.joml.Vector3d lerp(Vector3d start, Vector3d end, float smoothSpeed) {
        return new Vector3d(lerp(start.x, end.x, smoothSpeed), lerp(start.y, end.y, smoothSpeed), lerp(start.z, end.z, smoothSpeed));
    }

    public static int fade(Color from, Color to, int alpha, double ratio) {
        int red = (int)Math.abs((ratio * to.getRed()) + ((1 - ratio) * from.getRed()));
        int green = (int)Math.abs((ratio * to.getGreen()) + ((1 - ratio) * from.getGreen()));
        int blue = (int)Math.abs((ratio * to.getBlue()) + ((1 - ratio) * from.getBlue()));
        return new Color(red, green, blue, alpha).getRGB();
    }

    public static float saveTotalPercentage(float number) {
        return Math.max(0.0F, Math.min(number, 1.0F));
    }
}
