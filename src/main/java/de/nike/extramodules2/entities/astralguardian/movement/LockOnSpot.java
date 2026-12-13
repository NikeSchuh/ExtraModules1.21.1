package de.nike.extramodules2.entities.astralguardian.movement;

import de.nike.extramodules2.entities.astralguardian.AstralGuardianEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class LockOnSpot extends AstralGuardianMovementPattern{

    private Vec3 position;

    public LockOnSpot(AstralGuardianEntity guardian, Vec3 position) {
        super(guardian);
        this.position = position;
    }

    public void setPosition(Vec3 position) {
        this.position = position;
    }

    @Override
    public void serverTick() {
        super.serverTick();

        if(position == null) return;

        double distance = position.distanceTo(guardian.position());
        if(distance < 0.5F) {
            guardian.setDeltaMovement(0,0,0);
            return;
        }

        guardian.setDeltaMovement(position.subtract(guardian.position()).normalize().scale(0.25F));
    }
}
