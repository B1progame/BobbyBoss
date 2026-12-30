package dev.bobbyboss.core.combat;

/** Bobby's attacks with their default weight, cooldown (ticks), range band and earliest phase. */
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
