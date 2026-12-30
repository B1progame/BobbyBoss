package dev.bobbyboss.core.combat;

/** Healing for each player Bobby kills, limited over the whole fight. Fractions of max health. */
public final class HealBudget {
    private final double perKill;
    private double remaining;

    public HealBudget(double perKill, double cap) {
        this.perKill = perKill;
        this.remaining = cap;
    }

    public double claim() {
        double heal = Math.min(perKill, remaining);
        remaining -= heal;
        return Math.max(0, heal);
    }
}
