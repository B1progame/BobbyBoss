package dev.bobbyboss.core.combat;

/**
 * The single authoritative boss health. Phase 1 cannot be damaged below the summon threshold and
 * phase 2 cannot be damaged below the enrage threshold while elites live, so no hit skips a phase.
 */
public final class HealthPool {
    private double max;
    private double summonAt;
    private double enrageAt;
    private final double eliteReduction;
    private final double guardianReduction;
    private double health;
    private int phase = 1;
    private int elitesAlive;
    private boolean guardianAlive;
    private boolean invulnerable;

    public HealthPool(double max, double summonFraction, double enrageFraction,
                      double eliteReduction, double guardianReduction) {
        this.max = max;
        this.health = max;
        this.summonAt = max * summonFraction;
        this.enrageAt = max * Math.min(enrageFraction, summonFraction);
        this.eliteReduction = eliteReduction;
        this.guardianReduction = guardianReduction;
    }

    /** Returns the damage actually dealt. */
    public double damage(double amount) {
        if (invulnerable || amount <= 0 || Double.isNaN(amount) || health <= 0) return 0;
        double floor = 0;
        if (phase == 1) floor = summonAt;
        if (phase == 2) {
            floor = enrageAt;
            amount *= 1 - reduction();
        }
        double dealt = Math.min(amount, Math.max(0, health - floor));
        health -= dealt;
        if (phase == 1 && health <= summonAt + 1e-9) {
            phase = 2;
            elitesAlive = -1; // summon pending: stays protected until elites are reported
        }
        advance();
        return dealt;
    }

    public double reduction() {
        if (phase != 2 || elitesAlive == 0) return 0;
        return Math.min(.95, eliteReduction + (guardianAlive ? guardianReduction : 0));
    }

    public void elites(int alive, boolean guardian) {
        elitesAlive = Math.max(0, alive);
        guardianAlive = guardian && alive > 0;
        advance();
    }

    private void advance() {
        if (phase == 2 && elitesAlive == 0 && health <= enrageAt + 1e-9) phase = 3;
    }

    /** More participants: a bigger pool at the same fraction. It never shrinks. */
    public void grow(double newMax) {
        if (newMax <= max) return;
        double factor = newMax / max;
        max = newMax;
        health *= factor;
        summonAt *= factor;
        enrageAt *= factor;
    }

    /** Heals a fraction of max, never back past a phase that has already begun. */
    public double heal(double fraction) {
        if (dead() || fraction <= 0) return 0;
        double ceiling = phase == 1 ? max : phase == 2 ? summonAt : enrageAt;
        double healed = Math.max(0, Math.min(max * fraction, ceiling - health));
        health += healed;
        return healed;
    }

    /** Admin testing only. */
    public void forcePhase(int target) {
        phase = Math.clamp(target, 1, 3);
        elitesAlive = phase == 2 ? -1 : 0;
        guardianAlive = false;
        health = phase == 1 ? max : phase == 2 ? summonAt : enrageAt;
    }

    public void invulnerable(boolean value) {
        invulnerable = value;
    }

    public boolean summonPending() {
        return phase == 2 && elitesAlive < 0;
    }

    public double health() {
        return health;
    }

    public double max() {
        return max;
    }

    public float fraction() {
        return (float) Math.clamp(health / max, 0, 1);
    }

    public int phase() {
        return phase;
    }

    public boolean dead() {
        return health <= 0;
    }
}
