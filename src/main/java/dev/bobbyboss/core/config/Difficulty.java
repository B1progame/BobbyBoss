package dev.bobbyboss.core.config;

/**
 * Raid tuning. A preset supplies every value; config.yml may override single ones.
 * Health is linear in participants, incoming damage is capped, healing is limited.
 * Regeneration is a fraction of max health per second and never undoes a phase.
 */
public record Difficulty(double health, double healthPerPlayer, double maxHit, double maxDps,
                         double healPerKill, double healCap, int enrageSeconds, double damageMultiplier,
                         double maxPlayerDamage, double recoveryFactor, double cooldownFactor,
                         double eliteHealthPerPlayer, int dodgeCooldownTicks, double sprintChance,
                         double regenIdle, double regenCombat, double smashFactor) {
    public enum Preset {
        NORMAL(new Difficulty(2000, 900, 80, 40, .01, .05, 0, 2.5, 15, 1.3, 1, .3, 160, .25, .002, 0, .5)),
        RAID(new Difficulty(4000, 3600, 30, 12, .02, .15, 1500, 6, 17, .7, .6, .9, 70, .5, .004, .0002, .15)),
        NIGHTMARE(new Difficulty(5000, 4500, 25, 10, .025, .2, 1320, 8, 18, .55, .5, 1.2, 55, .65, .006, .0003, .1));

        public final Difficulty values;

        Preset(Difficulty values) {
            this.values = values;
        }
    }
}
