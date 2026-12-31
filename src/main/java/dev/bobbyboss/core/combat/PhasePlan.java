package dev.bobbyboss.core.combat;

import static dev.bobbyboss.core.combat.AttackType.*;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The eight phases: where each begins and which attacks it uses. */
public final class PhasePlan {
    public static final int PHASES = 8;
    public static final int ELITE_PHASE = 4;
    /** Health fraction at which phases 2 to 8 begin. */
    public static final List<Double> THRESHOLDS = List.of(.875, .75, .625, .5, .375, .25, .125);

    private PhasePlan() {
    }

    public static Set<AttackType> defaults(int phase) {
        return switch (phase) {
            case 1 -> EnumSet.of(LASER_EYES, GOLD_BOLTS, SEEKERS, LASER_BURST, SHOE_VOLLEY, SNIPE, CROSSFIRE, LASSO, HOOF_SLAM, STAMPEDE, REAR_KICK, BITE, TAIL_WHIP, BEAM, PILLARS);
            case 2 -> EnumSet.of(LASER_EYES, GOLD_BOLTS, SEEKERS, LASER_BURST, SHOE_VOLLEY, SNIPE, CROSSFIRE, TREMOR, NOOSE, HOOF_SLAM, STAMPEDE, REAR_KICK, BITE, FRACTURE, TRIPLE_STOMP, BOOMERANG,
                    HAY_BARRAGE);
            case 3 -> EnumSet.of(LASER_EYES, GOLD_BOLTS, SEEKERS, LASER_BURST, SHOE_VOLLEY, SNIPE, CROSSFIRE, ECHO, STALKER, CYCLONE, DONUT, PILLARS, MINES, STAMPEDE, BITE, RINGS, BEAM);
            case 4 -> EnumSet.of(LASER_EYES, GOLD_BOLTS, SEEKERS, LASER_BURST, SHOE_VOLLEY, SNIPE, CROSSFIRE, HALVES, LASSO, HOOF_SLAM, REAR_KICK, NEIGH, CYCLONE, ORBS, TAIL_WHIP, SPIKES, DONUT);
            case 5 -> EnumSet.of(LASER_EYES, GOLD_BOLTS, SEEKERS, LASER_BURST, SHOE_VOLLEY, SNIPE, CROSSFIRE, SPREAD, NOVA, ECHO, METEORS, CHAIN_DASH, CHECKERBOARD, MAGNET, SWEEP_BEAM, BITE, STACK, HAY_BARRAGE);
            case 6 -> EnumSet.of(LASER_EYES, GOLD_BOLTS, SEEKERS, LASER_BURST, SHOE_VOLLEY, SNIPE, CROSSFIRE, STATUE, BOMB, PENDULUM, TREMOR, LEAP, CORRAL, CHAIN_SPARK, GHOST_HERD, DUST_STORM, EMBER_TRAIL, HOOF_SLAM, BEAM,
                    BITE);
            case 7 -> EnumSet.of(LASER_EYES, GOLD_BOLTS, SEEKERS, LASER_BURST, SHOE_VOLLEY, SNIPE, CROSSFIRE, LOOK_AWAY, HAVENS, PYLONS, NOOSE, WALL_WAVE, CROWN_RAIN, METEORS, RINGS, STAMPEDE, SPIKES, MAGNET, CHECKERBOARD,
                    ORBS, BITE, TRIPLE_STOMP);
            default -> {
                Set<AttackType> all = AttackType.of(dev.bobbyboss.core.model.Variant.ORIGINAL);
                all.remove(SUMMON);
                all.remove(SKY_KICK);
                yield all;
            }
        };
    }
}
