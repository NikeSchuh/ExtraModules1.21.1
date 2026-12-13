package de.nike.extramodules2.entities.astralguardian;

import codechicken.lib.packet.PacketCustom;
import de.nike.extramodules2.entities.astralguardian.movement.LockOnSpot;
import de.nike.extramodules2.entities.astralguardian.movement.RandomLocationFollow;
import de.nike.extramodules2.network.ModuleNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.util.thread.EffectiveSide;

public class ArenaAttck extends AstralGuardianAttack {

    protected float radius;
    protected Vec3 arenaCenter;

    public ArenaAttck(AstralGuardianEntity entity, Vec3 arenaCenter, float radius) {
        super(entity);
        this.arenaCenter = arenaCenter;
        this.radius = radius;
    }

    @Override
    public void start() {
        super.start();
        guardian.setGuardianMovementPattern(new LockOnSpot(guardian, arenaCenter));
    }

    @Override
    public void end() {
        super.end();
        guardian.setGuardianMovementPattern(new RandomLocationFollow(guardian));
    }

    @Override
    public void clientTick() {
        super.clientTick();


    }

    @Override
    public void serverTick() {
        super.serverTick();

        if(tickCount % 8 == 0) {
            ModuleNetwork.sendParticleGlobe((ServerLevel) guardian.level(), arenaCenter, radius, 0.1F);
        }

        for(ServerPlayer player : guardian.getTargets()) {
            double distance = player.position().distanceTo(arenaCenter);
            if(distance > radius && distance < radius * 1.25F) {
                player.setDeltaMovement(arenaCenter.subtract(player.position()).normalize().scale(2F));
                player.hurtMarked = true;
            }
        }

        if(guardian.getTarget() != null) {
            guardian.faceLocation(guardian.getTarget().position());
        }

        if(tickCount > 800) {
            guardian.setGuardianAttack(null);
        }

    }

}
