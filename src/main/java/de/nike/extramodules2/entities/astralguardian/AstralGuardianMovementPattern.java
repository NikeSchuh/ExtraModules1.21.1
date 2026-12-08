package de.nike.extramodules2.entities.astralguardian;

public class AstralGuardianMovementPattern {

    private boolean started = false;

    protected final AstralGuardianEntity guardian;


    public AstralGuardianMovementPattern(AstralGuardianEntity guardian) {
        this.guardian = guardian;
    }

    public void start() {

    }

    public void end() {

    }

    public void serverTick() {
        if(!started) {
            start();
            started = true;
        }
    }
}
