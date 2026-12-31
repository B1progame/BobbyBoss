package dev.bobbyboss.core.combat;

import dev.bobbyboss.core.config.Difficulty;

/** How the fight grows with the number of participants. */
public final class Scaling {
    public static final int MAX_COUNTED = 60;
    /** The raid size the square term is tuned for. */
    private static final int GROWTH_PLAYERS = 20;

    private Scaling() {
    }

    private static int clamp(int players) {
        return Math.clamp(players, 1, MAX_COUNTED);
    }

    public static double health(Difficulty d, int players) {
        int extra = clamp(players) - 1;
        int curve = Math.min(extra, GROWTH_PLAYERS - 1);
        return d.health() + d.healthPerPlayer() * extra + d.healthGrowth() * curve * curve;
    }

    public static double eliteHealth(Difficulty d, double base, int players) {
        return base * (1 + d.eliteHealthPerPlayer() * (clamp(players) - 1));
    }

    /** Marked circles per meteor wave; capped so there is always room to stand. */
    public static int meteors(int players) {
        return Math.clamp(2 + (clamp(players) + 1) / 2, 3, 8);
    }

    /** Cracks of Fractured Earth; at most 8 keeps a wedge of safety between each pair. */
    public static int cracks(int players) {
        return Math.min(8, 5 + clamp(players) / 6);
    }

    public static int dashes(int players, int phase) {
        return Math.min(6, 3 + (phase >= 3 ? 1 : 0) + clamp(players) / 8);
    }

    /** Elites that may attack at the same time. */
    public static int eliteTokens(int players) {
        return Math.min(4, 2 + clamp(players) / 8);
    }

    /** Soft enrage: +10 % per 30 s past the timer, at most double. A timer of 0 never enrages. */
    public static double enrage(int fightSeconds, int enrageSeconds) {
        if (enrageSeconds <= 0 || fightSeconds < enrageSeconds) return 1;
        return Math.min(2, 1 + .1 * (1 + (fightSeconds - enrageSeconds) / 30));
    }
}
