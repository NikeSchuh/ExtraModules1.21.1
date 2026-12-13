package de.nike.extramodules2.entities.astralguardian;

public class AstralGuardianAttack {

    protected final AstralGuardianEntity guardian;
    protected int tickCount = 0;

    public AstralGuardianAttack(AstralGuardianEntity entity) {
        this.guardian = entity;
    }

    public void start() {

    }

    public void end() {

    }

    public void serverTick() {
        tickCount++;
    }

    public void clientTick() {

    }
}
