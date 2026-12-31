package dev.bobbyboss.core.combat;

import dev.bobbyboss.core.model.Variant;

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
    LASSO(3, 300, 0, 14, 1),
    TREMOR(3, 340, 0, 20, 2),
    NOOSE(2, 360, 0, 20, 2),
    ECHO(3, 300, 0, 24, 3),
    STALKER(2, 380, 0, 40, 3),
    HALVES(3, 320, 0, 22, 4),
    SPREAD(2, 340, 0, 40, 5),
    NOVA(2, 420, 0, 14, 5),
    STATUE(2, 480, 0, 40, 6),
    BOMB(2, 460, 0, 40, 6),
    PENDULUM(2, 480, 0, 40, 6),
    LOOK_AWAY(2, 440, 0, 40, 7),
    HAVENS(2, 420, 0, 40, 7),
    PYLONS(2, 700, 0, 40, 7),
    SUMMON(0, 0, 0, 64, 2),

    /* elite clones only, three each */
    BLADE_DASH(3, 200, 0, 18, 4),
    WIND_CROSS(3, 180, 0, 20, 4),
    REBOUND(3, 220, 3, 24, 4),
    BOULDER(3, 140, 3, 24, 4),
    QUAKE_PILLARS(3, 180, 0, 16, 4),
    BELLY_FLOP(3, 240, 0, 16, 4),
    SHIELD_DOME(3, 200, 0, 9, 4),
    SHIELD_WALL(3, 260, 0, 13, 4),
    TETHER(2, 400, 0, 40, 4),
    DECOYS(3, 240, 0, 22, 4),
    SWAP_STRIKE(3, 140, 0, 30, 4),
    HOOF_TRAPS(3, 220, 0, 30, 4);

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

    /** The elite that owns this attack, or ORIGINAL for Bobby's own. */
    public Variant owner() {
        return switch (this) {
            case BLADE_DASH, WIND_CROSS, REBOUND -> Variant.SWIFT;
            case BOULDER, QUAKE_PILLARS, BELLY_FLOP -> Variant.HEAVY;
            case SHIELD_DOME, SHIELD_WALL, TETHER -> Variant.GUARDIAN;
            case DECOYS, SWAP_STRIKE, HOOF_TRAPS -> Variant.TRICKSTER;
            default -> Variant.ORIGINAL;
        };
    }

    public static java.util.Set<AttackType> of(Variant variant) {
        var out = java.util.EnumSet.noneOf(AttackType.class);
        for (AttackType t : values()) {
            if (t.owner() == variant) out.add(t);
        }
        return out;
    }

    public String key() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
