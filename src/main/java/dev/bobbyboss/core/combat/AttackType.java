package dev.bobbyboss.core.combat;

/** Bobby's attacks with their default weight, cooldown (ticks), range band and earliest phase for the test command; PhasePlan says which phase uses what. */
public enum AttackType {
    HOOF_SLAM(5, 140, 0, 11, 1),
    STAMPEDE(4, 180, 7, 30, 1),
    REAR_KICK(3, 100, 0, 7, 1),
    FRACTURE(2, 240, 4, 22, 1),
    LEAP(3, 220, 6, 24, 3),
    CYCLONE(3, 220, 0, 8, 1),
    METEORS(3, 260, 0, 40, 1),
    CHAIN_DASH(3, 300, 5, 40, 1),
    NEIGH(2, 340, 0, 26, 1),
    CORRAL(2, 440, 0, 26, 3),
    BEAM(3, 200, 4, 40, 1),
    SWEEP_BEAM(2, 360, 0, 30, 1),
    MINES(2, 320, 0, 40, 1),
    CHECKERBOARD(2, 340, 0, 40, 1),
    DONUT(3, 260, 0, 14, 1),
    RINGS(2, 300, 0, 24, 1),
    CHAIN_SPARK(3, 240, 0, 40, 1),
    MAGNET(2, 320, 5, 28, 1),
    TAIL_WHIP(3, 120, 0, 9, 1),
    BITE(4, 90, 0, 9, 1),
    TRIPLE_STOMP(3, 280, 0, 18, 1),
    BOOMERANG(3, 220, 3, 30, 1),
    PILLARS(3, 220, 3, 32, 1),
    HAY_BARRAGE(3, 240, 6, 40, 1),
    DUST_STORM(2, 500, 0, 40, 1),
    STACK(2, 340, 0, 40, 1),
    GHOST_HERD(2, 420, 0, 40, 1),
    SPIKES(3, 260, 0, 40, 1),
    ORBS(2, 360, 0, 16, 1),
    WALL_WAVE(2, 380, 0, 40, 1),
    CROWN_RAIN(2, 340, 0, 40, 1),
    EMBER_TRAIL(2, 360, 0, 40, 1),
    /** Anti-air and anti-pillar: only used when somebody is high up. */
    SKY_KICK(3, 70, 0, 40, 1),
    SUMMON(0, 0, 0, 64, 2);

    public final int weight;
    public final int cooldown;
    public final double minRange;
    public final double maxRange;
    public final int minPhase;

    AttackType(int weight, int cooldown, double minRange, double maxRange, int minPhase) {
        this.weight = weight;
        this.cooldown = cooldown;
        this.minRange = minRange;
        this.maxRange = maxRange;
        this.minPhase = minPhase;
    }

    public String key() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
