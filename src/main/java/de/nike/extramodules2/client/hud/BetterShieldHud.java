package de.nike.extramodules2.client.hud;

import codechicken.lib.gui.modular.lib.GuiRender;
import codechicken.lib.gui.modular.sprite.Material;
import com.brandon3055.brandonscore.api.TechLevel;
import com.brandon3055.brandonscore.api.power.IOPStorage;
import com.brandon3055.brandonscore.capability.CapabilityOP;
import com.brandon3055.brandonscore.client.render.RenderUtils;
import com.brandon3055.draconicevolution.api.capability.DECapabilities;
import com.brandon3055.draconicevolution.api.capability.ModuleHost;
import com.brandon3055.draconicevolution.api.modules.ModuleTypes;
import com.brandon3055.draconicevolution.api.modules.entities.ShieldControlEntity;
import com.brandon3055.draconicevolution.client.DEGuiTextures;
import com.brandon3055.draconicevolution.client.render.hud.ShieldHudElement;
import com.brandon3055.draconicevolution.items.equipment.IModularArmor;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.nike.extramodules2.client.EMRenderTypes;
import de.nike.extramodules2.client.shaders.EMShaders;
import de.nike.extramodules2.mixin.client.ShieldHudAccessor;
import de.nike.extramodules2.modules.EMModuleTypes;
import de.nike.extramodules2.modules.entities.defensebrain.DefenseBrainEntity;
import de.nike.extramodules2.utils.FormatUtils;
import de.nike.extramodules2.utils.NikesMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.apache.http.util.TextUtils;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.Random;

@OnlyIn(Dist.CLIENT)
public class BetterShieldHud {

    private static final long SHADER_START_NANOS = System.nanoTime();

    private static final int SHIELD_BG_COLOR_CHAOTIC = new Color(255, 9, 100, 50).getRGB();
    private static final int SHIELD_BG_COLOR_DRACONIC = new Color(255, 135, 0, 150).getRGB();
    private static final int SHIELD_BG_COLOR_WYVERN = new Color(255, 0, 255, 80).getRGB();

    private static final int SHIELD_BAR_INTERPOLATION_COLOR = new Color(255, 255, 255, 150).getRGB();

    private final Minecraft mc = Minecraft.getInstance();
    private final Random totemRandom = new Random();

    private float currentShield;
    private float currentEnergy;
    private float currentCooldown;

    private float displayedShield;
    private float displayedEnergy;
    private float displayedShieldFade;
    private float displayedCooldown;

    private float previousCooldown;
    private float previousDisplayedShield;
    private float previousDisplayedShieldFade;
    private float previousDisplayedCooldown;
    private float previousDisplayedEnergy;

    private String roundedShieldText = "NULL";

    // Defense Brain Hud
    private DefenseBrainEntity brainEntity;

    // SETTINGS
    public boolean useOriginalShieldBar = false;
    public boolean showDefenseBrain = true;
    public boolean roundShieldNumbers = true;


    private TechLevel techLevel = TechLevel.WYVERN;

    private boolean initialized = false;

    private ExplosionParticle[] explosionParticles;
    private Material[] cachedEffectTextures;
    private long cachedExplosionSeed = Long.MIN_VALUE;

    public void tick(ShieldHudElement element) {
        ShieldHudAccessor accessor = (ShieldHudAccessor) element;

        if(this.mc.player == null) return;

        ItemStack chestStack = IModularArmor.getArmor(this.mc.player);
            try (ModuleHost host = DECapabilities.getHost(chestStack)) {
                IOPStorage opStorage = (IOPStorage) chestStack.getCapability(CapabilityOP.ITEM);
                if (!chestStack.isEmpty() && host != null && opStorage != null) {
                    ShieldControlEntity shieldControl = host.getEntitiesByType(ModuleTypes.SHIELD_CONTROLLER).map((e) -> (ShieldControlEntity) e).findAny().orElse(null);

                    if (shieldControl != null) {
                        techLevel = shieldControl.getModule().getModuleTechLevel();

                        boolean round = shieldControl.getShieldPoints() > 10000 || shieldControl.getShieldCapacity() > 10000;

                        String leftSide = round ? FormatUtils.formatE(shieldControl.getShieldPoints()) : "" + (int) shieldControl.getShieldPoints();
                        String rightSide = round ? FormatUtils.formatE(shieldControl.getShieldCapacity()) : "" +(int) shieldControl.getShieldCapacity();

                        roundedShieldText = leftSide + "/" + rightSide;

                    }

                    DefenseBrainEntity defenseBrain = host.getEntitiesByType(EMModuleTypes.DEFENSE_BRAIN).map((e) -> (DefenseBrainEntity) e).findAny().orElse(null);
                    if(defenseBrain != null) {
                        brainEntity = defenseBrain;
                    } else brainEntity = null;
                }
            }

            currentShield = (float) accessor.getShieldCharge();
            currentCooldown = (float) accessor.getCoolDown();
            currentEnergy = (float) accessor.getEnergyBar();

            // Reset particle cache when no explosion is active.
            if (accessor.getTotemEffect() <= 0) {
                resetExplosion();
            }

            if (!initialized) {
                displayedShield = currentShield;
                displayedShieldFade = currentShield;
                displayedCooldown = currentCooldown;
                displayedEnergy = currentEnergy;
                previousCooldown = currentCooldown;

                previousDisplayedShield = displayedShield;
                previousDisplayedShieldFade = displayedShieldFade;
                previousDisplayedCooldown = displayedCooldown;
                previousDisplayedEnergy = displayedEnergy;

                initialized = true;
                return;
            }

            // Store previous tick values.
            previousDisplayedShield = displayedShield;
            previousDisplayedShieldFade = displayedShieldFade;
            previousDisplayedCooldown = displayedCooldown;
            previousDisplayedEnergy = displayedEnergy;

            // Main shield animation.
            displayedShield = NikesMath.lerp(displayedShield, currentShield, 0.35F);

            // Slower trailing shield animation.
            displayedShieldFade = NikesMath.lerp(displayedShieldFade, currentShield, 0.15F);

            // Cooldown animation.
            if (currentCooldown > previousCooldown) {
                displayedCooldown = currentCooldown;
                previousDisplayedCooldown = currentCooldown;
            }

            previousCooldown = currentCooldown;

            displayedCooldown = NikesMath.lerp(displayedCooldown, currentCooldown, 0.35F);

            // Energy animation.
            displayedEnergy = NikesMath.lerp(displayedEnergy, currentEnergy, 0.40F);
        }

    // --------------------------------------------------
    // Main render
    // --------------------------------------------------

    public void render(ShieldHudElement element, GuiRender renderer, float partialTicks, boolean configuring) {
        ShieldHudAccessor accessor = (ShieldHudAccessor) element;

        if (!accessor.shouldRenderHud()) return;

        // Interpolate between ticks.
        float renderShield = interpolate(previousDisplayedShield, displayedShield, partialTicks);

        float renderShieldFade = interpolate(previousDisplayedShieldFade, displayedShieldFade, partialTicks);

        float renderCooldown = interpolate(previousDisplayedCooldown, displayedCooldown, partialTicks);

        float renderEnergy = interpolate(previousDisplayedEnergy, displayedEnergy, partialTicks);

        renderer.pose().pushPose();
        renderer.pose().translate(element.xPos(), element.yPos(), 0);

        float scale = accessor.getScale();
        renderer.pose().scale(scale, scale, scale);

        double width = element.width() - 16.0F * scale;
        double height = element.height() - (hasExtendedHud(accessor) ? 10.0F * scale : 0.0F);

        // Individual rendering steps.
        renderShieldBar(renderer, renderShield, renderShieldFade, width, height, partialTicks);
        renderCooldownBar(renderer, renderCooldown, width, height);
        renderEnergyBar(renderer, renderEnergy, width, height);
        renderShieldText(renderer, accessor, width);
        renderEnergyText(renderer, accessor, height);
        renderTotems(renderer, element, accessor, width, height);
      //  renderDefenseBrain(renderer, brainEntity, width, height);

        // Totem explosion.
        float totemEffect = accessor.getTotemEffect();

        if (totemEffect > 0) {
            float progress = 1.0F - (totemEffect - partialTicks) / 32.0F;

            particleExplosion(element, renderer, width - 4.0, height + 5.0, progress);
        } else {
            resetExplosion();
        }

        renderer.flush();
        renderer.pose().popPose();
    }

    // --------------------------------------------------
    // Shield Bar
    // --------------------------------------------------

    private void renderShieldBar(GuiRender renderer, float charge, float fadeCharge, double width, double height, float partialTicks) {
        double iconSize = height - 2.0F;

        renderer.tex(DEGuiTextures.get("hud/shield_icon"), 0, height / 2.0 - iconSize / 2.0, iconSize, iconSize, 1, 1, 1, 1);
        renderer.pose().translate(iconSize, 0, 0);

        renderBackground(renderer, width, height);

        int barHeight = 7;

        charge = clamp(charge);
        fadeCharge = clamp(fadeCharge);

        double barWidth = width - 4.0F;
        final double filledWidth = barWidth * charge;

        if(useOriginalShieldBar) {
            Material material = DEGuiTextures.get("hud/ryg_bar");
            renderer.partialSprite(material.renderType(GuiRender::texColType), 2, 2, 2 + barWidth * charge, 2 + barHeight, material.sprite(), 0, 0, charge, 1, 1, 1, 1, 1);
            return;
        }

        // Empty portion.
        renderer.rect(2 + barWidth * charge, 2, barWidth * (1.0F - charge), barHeight, 0xFF00001B);
        renderer.rect(2 + barWidth * charge, 2, barWidth * fadeCharge - (barWidth * charge), barHeight, SHIELD_BAR_INTERPOLATION_COLOR);


        switch (techLevel) {
            case WYVERN -> renderer.rect(2, 2, barWidth * charge, barHeight, SHIELD_BG_COLOR_WYVERN);
            case DRACONIC -> renderer.rect(2, 2, barWidth * charge, barHeight, SHIELD_BG_COLOR_DRACONIC);
            case CHAOTIC -> renderer.rect(2, 2, barWidth * charge, barHeight, SHIELD_BG_COLOR_CHAOTIC);
        }

        if (charge <= 0.0F || EMShaders.shieldShader == null) {
            return;
        }

        final float time = (System.nanoTime() - SHADER_START_NANOS) / 1_000_000_000.0F / 2.5F;
        /*/final float time = (
                (mc.level != null ? mc.level.getGameTime() : 0L)
                        + partialTicks
        ) / 20.0F;/*/

        float finalCharge = charge;
        renderer.batchDraw(() -> {

            // Update uniforms before applying the shader
            EMShaders.shieldShader.getUniform("Time").set(time);

            EMShaders.shieldShader.getUniform("ShieldColor").set(1.0F, 0.1F, 0.6F, 0.95F);
            switch (techLevel) {
                case WYVERN -> EMShaders.shieldShader.getUniform("ShieldColor").set(1.0F, 0.1F, 0.6F, 0.95F);
                case DRACONIC -> EMShaders.shieldShader.getUniform("ShieldColor").set(1.0F, 0.6F, 0.1F, 0.95F);
                case CHAOTIC -> EMShaders.shieldShader.getUniform("ShieldColor").set(1.0F, 0.1F, 0.1F, 0.95F);
            }

            EMShaders.shieldShader.getUniform("Aspect").set(
                    (float) (barWidth / barHeight)
            );


            VertexConsumer buffer = renderer.buffers()
                    .getBuffer(EMRenderTypes.SHIELD);

            Matrix4f matrix = renderer.pose().last().pose();

            float left = 2.0F;
            float right = (float) (2.0F + filledWidth);
            float top = 2.0F;
            float bottom = 2.0F + barHeight;

            // UV coordinates match the original shield fill.
            float uvRight = finalCharge;

            buffer.addVertex(matrix, right, bottom, 0.0F)
                    .setUv(uvRight, 1.0F);

            buffer.addVertex(matrix, right, top, 0.0F)
                    .setUv(uvRight, 0.0F);

            buffer.addVertex(matrix, left, top, 0.0F)
                    .setUv(0.0F, 0.0F);

            buffer.addVertex(matrix, left, bottom, 0.0F)
                    .setUv(0.0F, 1.0F);
        });

    }

    private void renderBackground(GuiRender renderer, double width, double height) {
        int backgroundColor = 0xFF01001B;
        int borderColor = 0xFF450F57;
        int borderColorEnd = (borderColor & 16711422) >> 1 | borderColor & -16777216;

        renderer.toolTipBackground(0, 0, width, height, backgroundColor, borderColor, borderColorEnd);
    }


    private void renderCooldownBar(GuiRender renderer, float cooldown, double width, double height) {
        double barWidth = width - 4.0F;

        cooldown = clamp(cooldown);

        renderer.rect(2, 9, width - 4, 1, 0xFF222222);

        renderer.rect(2, 10, barWidth * cooldown, 2, -8126464);

        renderer.rect(2 + barWidth * cooldown, 10, barWidth * (1.0F - cooldown), 2, 0xFF008A1C);

        renderer.rect(2, 12, width - 4, 1, 0xFF222222);
    }


    private void renderEnergyBar(GuiRender renderer, float energy, double width, double height) {
        double barWidth = width - 4.0F;

        energy = clamp(energy);

        renderer.rect(2, 13, barWidth * energy, 2, -16265512);
        renderer.rect(2 + barWidth * energy, 13, barWidth * (1.0F - energy), 2, 0xFF00001B);
    }

    private void renderShieldText(GuiRender renderer, ShieldHudAccessor accessor, double width) {


        Component text = (roundShieldNumbers && currentShield > 0F) ? Component.literal(roundedShieldText) : accessor.getShieldText();

        float textScale = 1F;
        double barHeight = 7.0;

        renderer.pose().pushPose();
        renderer.pose().translate(width / 2.0, 3.0 + barHeight / 2.0, 0);
        renderer.pose().scale(textScale, textScale, 1.0F);

        renderer.drawCenteredString(text, 0, -mc.font.lineHeight / 2.0, useOriginalShieldBar ? Color.BLUE.getRGB() : 0xFFA6FFB0, false);

        renderer.pose().popPose();
    }
    // --------------------------------------------------
    // Energy Text
    // --------------------------------------------------

    private void renderEnergyText(GuiRender renderer, ShieldHudAccessor accessor, double height) {
        if (!accessor.isNumericEnergy()) {
            return;
        }

        Component text = accessor.getEnergyText();

        if (text.getString().isEmpty()) {
            return;
        }

        renderer.drawString(text, 2, height + 1, 0xFFFFFFFF, true);
    }


    private void renderTotems(GuiRender renderer, ShieldHudElement element, ShieldHudAccessor accessor, double width, double height) {
        double[] totems = accessor.getTotemStatus();
        if (totems.length == 0) return;

        double x = width - 8;
        boolean allTotemsUsed = true;
        double biggestCharge = 0F;
        int chargedTotems = 0;

        for (double state : totems) {
            boolean totemCharging = state != -1;
            if(!totemCharging) {
                allTotemsUsed = false;
                chargedTotems++;
            }
            if(state > biggestCharge) biggestCharge = state;
        }

        renderer.texRect(DEGuiTextures.get("hud/undying"), x, height + 1, 8, 8, allTotemsUsed ? 0xFFFF0000 : 0xFFFFFFFF);

        if(biggestCharge > 0.0F) {
            RenderUtils.drawPieProgress(renderer, x, height + 1, 8, biggestCharge, 0, 0x80FFFFFF);
        }

        if(chargedTotems > 1) {
            float textScale = 0.5F;
            renderer.pose().pushPose();
            renderer.pose().translate(x + 4.0,height + 6.0,0);

            renderer.pose().scale(textScale, textScale, 1.0F);

            renderer.drawCenteredString(chargedTotems + "x",0,0, Color.WHITE.getRGB());

            renderer.pose().popPose();

        }
    }

    private void renderDefenseBrain(GuiRender render, DefenseBrainEntity entity, double width, double height) {
        if(!showDefenseBrain || entity == null) return;

        double x = width - 8 - 8;

        Material texture = entity.getModule().getTexture();

        render.texRect(texture, x, height + 1, 8, 8);
    }


    private void initializeExplosion(ShieldHudElement element) {
        ShieldHudAccessor accessor = (ShieldHudAccessor) element;

        long seed = accessor.getTotemEffectSeed();

        if (explosionParticles != null && cachedEffectTextures != null && cachedExplosionSeed == seed) {
            return;
        }

        Material[] textures = accessor.invokeGetEffectMats();

        if (textures == null || textures.length < 8) {
            resetExplosion();
            return;
        }

        totemRandom.setSeed(seed);

        cachedEffectTextures = textures;

        final int particleCount = 128;
        final double particleSpread = 100.0;
        final double maxGaussian = 2.5;

        explosionParticles = new ExplosionParticle[particleCount];

        for (int i = 0; i < particleCount; i++) {

            // Lifetime.
            float lifetime = 0.5F + totemRandom.nextFloat() * 0.5F;

            // Color.
            boolean alternativeColor = totemRandom.nextInt(4) == 0;

            float red = (alternativeColor ? 0.6F : 0.1F) + totemRandom.nextFloat() * 0.2F;
            float green = (alternativeColor ? 0.6F : 0.4F) + totemRandom.nextFloat() * 0.3F;
            float blue = totemRandom.nextFloat() * 0.2F;

            // Direction and distance.
            double direction = totemRandom.nextDouble() * Math.PI * 1.25;

            double gaussian = totemRandom.nextGaussian();
            gaussian = Math.max(-maxGaussian, Math.min(maxGaussian, gaussian));

            double distance = gaussian * particleSpread;

            double directionX = Math.sin(direction);
            double directionY = Math.cos(direction);

            // Size.
            double size = 5.0 * (0.75 + totemRandom.nextDouble() * 0.5);

            // Initial rotation and spin speed.
            double initialRotation = totemRandom.nextDouble() * 360.0;

            double spinDegrees = (totemRandom.nextDouble() * 2.0 - 1.0) * 360.0;

            explosionParticles[i] = new ExplosionParticle(lifetime, red, green, blue, directionX, directionY, distance, size, initialRotation, spinDegrees);
        }

        cachedExplosionSeed = seed;
    }


    private void particleExplosion(ShieldHudElement element, GuiRender renderer, double x, double y, float progress) {
        initializeExplosion(element);

        if (explosionParticles == null || cachedEffectTextures == null) {
            return;
        }

        progress = clamp(progress);
        float finalProgress = progress;

        renderer.batchDraw(() -> {
            for (ExplosionParticle particle : explosionParticles) {

                // Particle lifetime.
                float age = clamp(finalProgress / particle.lifetime);

                if (age >= 1.0F) {
                    continue;
                }

                // Fade out near the end of the particle's lifetime.
                float fadeOut = Math.min(1.0F, (1.0F - age) * 10.0F);

                // Position.
                double particleX = x + particle.directionX * particle.distance * finalProgress;

                double particleY = y + particle.directionY * particle.distance * finalProgress;

                // Shrink as the particle fades.
                double size = particle.size * fadeOut;

                if (size <= 0.0) {
                    continue;
                }

                // Texture animation.
                int textureIndex = Math.min((int) (age * 8.0F), 7);

                // Spin over the particle's lifetime.
                float rotation = (float) (particle.initialRotation + particle.spinDegrees * age);

                // Draw around the particle center.
                renderer.pose().pushPose();

                renderer.pose().translate(particleX, particleY, 0.0);

                renderer.pose().mulPose(Axis.ZP.rotationDegrees(rotation));

                double halfSize = size / 2.0;

                renderer.tex(cachedEffectTextures[textureIndex],

                        -halfSize, -halfSize,

                        halfSize, halfSize,

                        particle.red, particle.green, particle.blue, fadeOut);

                renderer.pose().popPose();
            }
        });
    }

    private void resetExplosion() {
        explosionParticles = null;
        cachedEffectTextures = null;
        cachedExplosionSeed = Long.MIN_VALUE;
    }


    private boolean hasExtendedHud(ShieldHudAccessor accessor) {
        return accessor.isNumericEnergy() || accessor.getTotemStatus().length > 0;
    }

    private float interpolate(float previous, float current, float partialTicks) {
        return previous + (current - previous) * partialTicks;
    }

    private float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static class ExplosionParticle {

        final float lifetime;

        final float red;
        final float green;
        final float blue;

        final double directionX;
        final double directionY;
        final double distance;
        final double size;

        final double initialRotation;
        final double spinDegrees;

        ExplosionParticle(float lifetime, float red, float green, float blue, double directionX, double directionY, double distance, double size, double initialRotation, double spinDegrees) {
            this.lifetime = lifetime;

            this.red = red;
            this.green = green;
            this.blue = blue;

            this.directionX = directionX;
            this.directionY = directionY;
            this.distance = distance;
            this.size = size;

            this.initialRotation = initialRotation;
            this.spinDegrees = spinDegrees;
        }
    }
}
