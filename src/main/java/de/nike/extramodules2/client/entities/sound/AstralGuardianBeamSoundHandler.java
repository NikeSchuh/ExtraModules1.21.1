
package de.nike.extramodules2.client.entities.render;

import com.brandon3055.draconicevolution.client.sound.SimpleSoundImpl;
import com.brandon3055.draconicevolution.handlers.DESounds;

import de.nike.extramodules2.ExtraModules2;
import de.nike.extramodules2.entities.projectiles.AstralGuardianBeamEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Comparator;
import java.util.List;

@EventBusSubscriber(
        modid = ExtraModules2.MODID,
        value = Dist.CLIENT
)
public final class AstralGuardianBeamSoundHandler {

    private static final double SOUND_SEARCH_RANGE = 256.0D;

    private static SimpleSoundImpl beamSound;
    private static AstralGuardianBeamEntity soundAnchor;

    private AstralGuardianBeamSoundHandler() {}

    // --------------------------------------------------
    // Client tick
    // --------------------------------------------------

    private static int searchCooldown = 0;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {


        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;

        if (level == null || minecraft.player == null) {
            stopBeamSound();
            searchCooldown = 0;
            return;
        }

        // Already playing: only validate and update position.
        if (beamSound != null && soundAnchor != null) {

            if (soundAnchor.isRemoved()
                    || !soundAnchor.isBeamActive()) {
                stopBeamSound();
                searchCooldown = 0;
                return;
            }

            beamSound.setPos(soundAnchor);
            return;
        }

        // Only search every 5 ticks.
        if (searchCooldown-- > 0) {
            return;
        }
        Vec3 cameraPosition =
                minecraft.gameRenderer.getMainCamera().getPosition();

        AABB searchBounds = new AABB(
                cameraPosition.x - SOUND_SEARCH_RANGE,
                cameraPosition.y - SOUND_SEARCH_RANGE,
                cameraPosition.z - SOUND_SEARCH_RANGE,
                cameraPosition.x + SOUND_SEARCH_RANGE,
                cameraPosition.y + SOUND_SEARCH_RANGE,
                cameraPosition.z + SOUND_SEARCH_RANGE
        );

        List<AstralGuardianBeamEntity> beams =
                level.getEntitiesOfClass(
                        AstralGuardianBeamEntity.class,
                        searchBounds,
                        entity -> entity.isAlive()
                                && entity.isBeamActive()
                );

        if (beams.isEmpty()) {
            stopBeamSound();
            return;
        }

        AstralGuardianBeamEntity closestBeam =
                beams.stream()
                        .min(Comparator.comparingDouble(
                                beam -> beam.position()
                                        .distanceToSqr(cameraPosition)
                        ))
                        .orElse(null);

        if (closestBeam == null) {
            stopBeamSound();
            return;
        }

        // Start the loop if necessary.
        if (beamSound == null
                || beamSound.isStopped()
                || soundAnchor == null
                || soundAnchor.isRemoved()) {

            stopBeamSound();

            startBeamSound(
                    minecraft,
                    level,
                    closestBeam
            );
        }

        // Follow the Guardian.
        if (beamSound != null && soundAnchor != null) {
            beamSound.setPos(soundAnchor);
        }
    }

    // --------------------------------------------------
    // Start loop
    // --------------------------------------------------

    private static void startBeamSound(
            Minecraft minecraft,
            ClientLevel level,
            AstralGuardianBeamEntity anchor
    ) {

        soundAnchor = anchor;

        // Capture this particular entity in the stop condition.
        AstralGuardianBeamEntity capturedAnchor = anchor;

        beamSound = SimpleSoundImpl.create(
                        DESounds.BEAM.get(),
                        SoundSource.HOSTILE,
                        level.random
                )
                .setPos(capturedAnchor)
                .setPitch(1.0F)
                .setVolume(100.0F)
                .setStoppedSupplier(
                        () -> capturedAnchor.isRemoved()
                                || !capturedAnchor.isBeamActive()
                )
                .loop()
                .play(minecraft);
    }

    // --------------------------------------------------
    // Stop loop
    // --------------------------------------------------

    private static void stopBeamSound() {

        if (beamSound != null) {
            beamSound.stop();
            beamSound = null;
        }

        soundAnchor = null;
    }
}
