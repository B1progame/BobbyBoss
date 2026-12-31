package dev.bobbyboss.core.combat;

import java.util.Arrays;

/**
 * The single authoritative boss health, split into phases. No hit passes more than one phase
 * boundary, and the elite phase cannot be left while elites live.
 */
public final class HealthPool {
    private double max;
    /** Fraction of max at which phase i+2 begins, descending. */
    private final double[] starts;
    private final int elitePhase;
    private final double eliteReduction;
    private final double guardianReduction;
    private double health;
    private int phase = 1;
    private int elitesAlive;
    private boolean guardianAlive;
    private boolean invulnerable;
    private boolean held;

    public HealthPool(double max, double[] starts, int elitePhase, double eliteReduction, double guardianReduction) {
        this.max = max;
        this.health = max;
        this.starts = starts.clone();
        this.elitePhase = elitePhase;
        this.eliteReduction = eliteReduction;
        this.guardianReduction = guardianReduction;
    }

    public int phases() {
        return starts.length + 1;
    }

    private double start(int p) {
        return p <= 1 ? max : max * starts[p - 2];
    }

    public void hold(boolean value) {
        held = value;
    }

    /** Returns the damage actually dealt. */
    public double damage(double amount) {
        if (invulnerable || amount <= 0 || Double.isNaN(amount) || health <= 0) return 0;
        // held: the next threshold cannot be crossed yet
        double floor = phase < phases() ? start(phase + 1) + (held ? 1 : 0) : 0;
        if (phase == elitePhase) amount *= 1 - reduction();
        double dealt = Math.min(amount, Math.max(0, health - floor));
        health -= dealt;
        advance();
        return dealt;
    }

    public double reduction() {
        if (phase != elitePhase || elitesAlive == 0) return 0;
        return Math.min(.95, eliteReduction + (guardianAlive ? guardianReduction : 0));
    }

    public void elites(int alive, boolean guardian) {
        elitesAlive = Math.max(0, alive);
        guardianAlive = guardian && alive > 0;
        advance();
    }

    private void advance() {
        if (phase >= phases() || health > start(phase + 1) + 1e-6) return;
        if (phase == elitePhase && elitesAlive != 0) return;
        phase++;
        if (phase == elitePhase) elitesAlive = -1; // summon pending: protected until reported
    }

    /** More participants: a bigger pool at the same fraction. It never shrinks. */
    public void grow(double newMax) {
        if (newMax <= max) return;
        health *= newMax / max;
        max = newMax;
    }

    /** Heals a fraction of max, never back past a phase that has already begun. */
    public double heal(double fraction) {
        if (dead() || fraction <= 0) return 0;
        double healed = Math.max(0, Math.min(max * fraction, start(phase) - health));
        health += healed;
        return healed;
    }

    /** Puts a saved fight back: the same phase and fraction, whatever the pool size is now. */
    public void restore(int savedPhase, double fraction, boolean elitesDefeated) {
        forcePhase(savedPhase);
        double floor = phase < phases() ? start(phase + 1) : 0;
        health = Math.clamp(fraction * max, Math.min(max, floor + 1), start(phase));
        if (phase == elitePhase && elitesDefeated) {
            elitesAlive = 0;
            advance();
        }
    }

    /** Admin testing only. */
    public void forcePhase(int target) {
        phase = Math.clamp(target, 1, phases());
        elitesAlive = phase == elitePhase ? -1 : 0;
        guardianAlive = false;
        health = start(phase);
    }

    public void invulnerable(boolean value) {
        invulnerable = value;
    }

    public boolean summonPending() {
        return phase == elitePhase && elitesAlive < 0;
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

    @Override
    public String toString() {
        return Math.round(health) + "/" + Math.round(max) + " phase " + phase + " " + Arrays.toString(starts);
    }
}
