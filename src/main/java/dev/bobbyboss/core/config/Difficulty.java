package dev.bobbyboss.core.config;

/**
 * Raid tuning. A preset supplies every value; config.yml may override single ones.
 * Health grows with participants (a square term up to twenty of them), incoming damage is capped, healing is limited.
 * Regeneration is a fraction of max health per second and never undoes a phase.
 */
public record Difficulty(double health, double healthPerPlayer, double healthGrowth, double maxHit, double maxDps,
                         double healPerKill, double healCap, int enrageSeconds, double damageMultiplier,
                         double maxPlayerDamage, double recoveryFactor, double cooldownFactor,
                         double eliteHealthPerPlayer, int dodgeCooldownTicks, double sprintChance,
                         double regenIdle, double regenCombat, double smashFactor) {
    public enum Preset {
        NORMAL(new Difficulty(3000, 1350, 0, 300, 300, .01, .05, 0, 2.5, 15, 1.3, 1, .3, 160, .25, .001, 0, .5)),
        RAID(new Difficulty(8000, 11700, 850, 200, 200, .003, .05, 4500, 6, 17, .7, .6, 1.6, 70, .5, .001, .00003, .35)),
        NIGHTMARE(new Difficulty(10000, 12600, 900, 200, 200, .004, .07, 4800, 8, 18, .55, .5, 2, 55, .65, .0015, .00004, .25));

        public final Difficulty values;

        Preset(Difficulty values) {
            this.values = values;
        }
    }
}
