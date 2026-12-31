package dev.bobbyboss.core.combat;

/** Healing for each player Bobby kills, limited over the whole fight. Fractions of max health. */
public final class HealBudget {
    private final double perKill;
    private double remaining;
    private double used;

    public HealBudget(double perKill, double cap) {
        this.perKill = perKill;
        this.remaining = cap;
    }

    public double used() {
        return used;
    }

    /** Healing already spent before a restart. */
    public void restore(double spent) {
        used = Math.max(0, spent);
        remaining = Math.max(0, remaining - used);
    }

    public double claim() {
        double heal = Math.min(perKill, remaining);
        remaining -= heal;
        used += Math.max(0, heal);
        return Math.max(0, heal);
    }
}
