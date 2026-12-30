package dev.bobbyboss.core.config;

/**
 * Raid tuning. A preset supplies every value; config.yml may override single ones.
 * Health is linear in participants, incoming damage is capped, healing is limited.
 */
public record Difficulty(double health, double healthPerPlayer, double maxHit, double maxDps,
                         double healPerKill, double healCap, int enrageSeconds, double damageMultiplier,
                         double maxPlayerDamage, double recoveryFactor, double cooldownFactor,
                         double eliteHealthPerPlayer, int dodgeCooldownTicks, double sprintChance) {
    public enum Preset {
        NORMAL(new Difficulty(600, 360, 80, 40, .01, .05, 0, 1.2, 14, 1.2, 1.1, .3, 160, .25)),
        RAID(new Difficulty(1200, 4000, 35, 12, .02, .12, 1080, 3.5, 15, .75, .8, .9, 90, .45)),
        NIGHTMARE(new Difficulty(1800, 5500, 25, 9, .025, .2, 960, 5, 18, .6, .65, 1.2, 70, .6));

        public final Difficulty values;

        Preset(Difficulty values) {
            this.values = values;
        }
    }
}
