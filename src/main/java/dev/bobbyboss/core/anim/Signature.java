package dev.bobbyboss.core.anim;

import dev.bobbyboss.core.combat.AttackType;
import java.util.EnumMap;
import java.util.Map;

/**
 * What makes each attack recognisable: its particle shape, colour, accent particle, sound and a body
 * motion layered over whatever clip the attack plays. One hand-picked row per attack.
 */
public record Signature(Shape shape, int colour, Accent accent, Tone tone, float pitch, Motion motion,
                        double amplitude, int cycles, int hit) {
    public enum Shape { SHOCK, CONE, FAN, CROSS, ARCH, VORTEX, RAIN, CHEVRON, WAVES, CROWN, PILLAR, DOTS, GRID, DOUBLE_RING, ZIGZAG, TRIPLE_RING, CRESCENT, SPIKES, ORBIT, WALL, HELIX, LINE, STAR, EYE }

    public enum Accent { ASH, CAMPFIRE, CLOUD, CRIT, DAMAGE, DUST_PLUME, ELECTRIC, END_ROD, FLAME, FLASH, GLOW, GUST, HAPPY, NOTE, PORTAL, SMOKE, SONIC, SOUL, SWEEP, WAX, WITCH }

    public enum Tone { BOOM, CHIME, CLICK, CRACK, FIRE, GHOST, HORN, HUM, SWEEP, WIND, ZAP }

    public enum Motion { BOW, BUCK, HEAD_HIGH, HEAD_THRUST, HEAD_TOSS, NOD, PAW_LEFT, PAW_RIGHT, SHAKE, STAMP, SWAY, TAIL_LASH, TWIST }

    private static final Map<AttackType, Signature> ALL = new EnumMap<>(AttackType.class);

    static {
        put(AttackType.HOOF_SLAM, Shape.SHOCK, 0xFFC828, Accent.DUST_PLUME, Tone.BOOM, .6f, Motion.STAMP, 1.0, 1, 30);
        put(AttackType.STAMPEDE, Shape.CONE, 0xD2691E, Accent.CAMPFIRE, Tone.HORN, .8f, Motion.PAW_LEFT, 1.0, 3, 28);
        put(AttackType.REAR_KICK, Shape.FAN, 0xCD853F, Accent.CRIT, Tone.SWEEP, .7f, Motion.BUCK, .8, 1, 16);
        put(AttackType.FRACTURE, Shape.CROSS, 0x8B5A2B, Accent.ASH, Tone.CRACK, .6f, Motion.STAMP, .9, 2, 34);
        put(AttackType.LEAP, Shape.ARCH, 0x87CEEB, Accent.CLOUD, Tone.WIND, .7f, Motion.BOW, 1.0, 1, 24);
        put(AttackType.CYCLONE, Shape.VORTEX, 0xF4E04D, Accent.GUST, Tone.WIND, 1.2f, Motion.TAIL_LASH, 1.0, 3, 28);
        put(AttackType.METEORS, Shape.RAIN, 0xFF4500, Accent.FLAME, Tone.FIRE, .5f, Motion.HEAD_HIGH, 1.0, 1, 30);
        put(AttackType.CHAIN_DASH, Shape.CHEVRON, 0xFFD700, Accent.ELECTRIC, Tone.ZAP, 1.1f, Motion.PAW_RIGHT, 1.0, 4, 22);
        put(AttackType.NEIGH, Shape.WAVES, 0xE6E6FA, Accent.NOTE, Tone.HORN, 1.3f, Motion.HEAD_TOSS, 1.0, 2, 36);
        put(AttackType.CORRAL, Shape.CROWN, 0xDAA520, Accent.WAX, Tone.CHIME, .6f, Motion.SWAY, .9, 2, 30);
        put(AttackType.BEAM, Shape.PILLAR, 0x00E5FF, Accent.END_ROD, Tone.ZAP, .6f, Motion.NOD, .8, 1, 28);
        put(AttackType.SWEEP_BEAM, Shape.FAN, 0x40E0D0, Accent.END_ROD, Tone.ZAP, .8f, Motion.SWAY, 1.0, 1, 30);
        put(AttackType.MINES, Shape.DOTS, 0xB22222, Accent.SMOKE, Tone.CLICK, .7f, Motion.PAW_LEFT, .8, 2, 24);
        put(AttackType.CHECKERBOARD, Shape.GRID, 0xFF8C00, Accent.CRIT, Tone.CLICK, 1.3f, Motion.STAMP, .7, 4, 30);
        put(AttackType.DONUT, Shape.DOUBLE_RING, 0xFF69B4, Accent.WITCH, Tone.CHIME, .9f, Motion.TWIST, .9, 1, 30);
        put(AttackType.RINGS, Shape.WAVES, 0x7FFFD4, Accent.NOTE, Tone.CHIME, 1.2f, Motion.NOD, 1.0, 3, 30);
        put(AttackType.CHAIN_SPARK, Shape.ZIGZAG, 0x9FE8FF, Accent.ELECTRIC, Tone.ZAP, 1.6f, Motion.SHAKE, .9, 5, 22);
        put(AttackType.MAGNET, Shape.SHOCK, 0x8A2BE2, Accent.PORTAL, Tone.HUM, .7f, Motion.BOW, .8, 2, 30);
        put(AttackType.TAIL_WHIP, Shape.ARCH, 0xDEB887, Accent.SWEEP, Tone.SWEEP, 1.2f, Motion.TAIL_LASH, 1.0, 1, 14);
        put(AttackType.BITE, Shape.CONE, 0xDC143C, Accent.DAMAGE, Tone.CRACK, 1.5f, Motion.HEAD_THRUST, 1.0, 2, 14);
        put(AttackType.TRIPLE_STOMP, Shape.TRIPLE_RING, 0xC8A165, Accent.DUST_PLUME, Tone.BOOM, .9f, Motion.STAMP, 1.0, 3, 30);
        put(AttackType.BOOMERANG, Shape.CRESCENT, 0xFFDF70, Accent.CRIT, Tone.SWEEP, 1.4f, Motion.TWIST, 1.0, 2, 22);
        put(AttackType.PILLARS, Shape.PILLAR, 0xA9A9A9, Accent.ASH, Tone.CRACK, .9f, Motion.HEAD_HIGH, .7, 2, 28);
        put(AttackType.HAY_BARRAGE, Shape.RAIN, 0xE5C66B, Accent.CRIT, Tone.WIND, 1.1f, Motion.HEAD_TOSS, .8, 3, 26);
        put(AttackType.DUST_STORM, Shape.VORTEX, 0xC2B280, Accent.CLOUD, Tone.WIND, .5f, Motion.SHAKE, 1.0, 3, 34);
        put(AttackType.STACK, Shape.CROWN, 0x32CD32, Accent.HAPPY, Tone.CHIME, 1.4f, Motion.NOD, .7, 2, 30);
        put(AttackType.GHOST_HERD, Shape.WAVES, 0xB0C4DE, Accent.SOUL, Tone.GHOST, .7f, Motion.HEAD_TOSS, .9, 1, 34);
        put(AttackType.SPIKES, Shape.SPIKES, 0x708090, Accent.CRIT, Tone.CRACK, 1.1f, Motion.PAW_RIGHT, .9, 2, 26);
        put(AttackType.ORBS, Shape.ORBIT, 0xFFAA00, Accent.GLOW, Tone.CHIME, .8f, Motion.SWAY, .7, 3, 28);
        put(AttackType.WALL_WAVE, Shape.WALL, 0x1E90FF, Accent.CLOUD, Tone.BOOM, 1.2f, Motion.HEAD_THRUST, .8, 1, 30);
        put(AttackType.CROWN_RAIN, Shape.CROWN, 0xFFF44F, Accent.END_ROD, Tone.CHIME, .5f, Motion.HEAD_HIGH, .9, 3, 32);
        put(AttackType.EMBER_TRAIL, Shape.HELIX, 0xFF5722, Accent.FLAME, Tone.FIRE, .9f, Motion.TAIL_LASH, .8, 2, 24);
        put(AttackType.SKY_KICK, Shape.PILLAR, 0xB0E0E6, Accent.GUST, Tone.WIND, 1.6f, Motion.BUCK, 1.0, 2, 16);
        put(AttackType.LASSO, Shape.ORBIT, 0xCD9B1D, Accent.WAX, Tone.SWEEP, .9f, Motion.HEAD_TOSS, .7, 4, 26);
        put(AttackType.TREMOR, Shape.SHOCK, 0x6B4423, Accent.ASH, Tone.BOOM, .5f, Motion.SHAKE, .8, 8, 30);
        put(AttackType.NOOSE, Shape.DOUBLE_RING, 0x800000, Accent.SOUL, Tone.CLICK, .5f, Motion.HEAD_THRUST, .7, 2, 30);
        put(AttackType.ECHO, Shape.WAVES, 0x66CDAA, Accent.SONIC, Tone.HUM, 1.4f, Motion.NOD, .9, 4, 32);
        put(AttackType.STALKER, Shape.VORTEX, 0x2F2F4F, Accent.SMOKE, Tone.GHOST, .5f, Motion.BOW, .7, 3, 30);
        put(AttackType.HALVES, Shape.LINE, 0xFF1744, Accent.CRIT, Tone.HORN, .5f, Motion.SWAY, 1.0, 3, 34);
        put(AttackType.SPREAD, Shape.STAR, 0xFF00FF, Accent.WITCH, Tone.HUM, 1.2f, Motion.HEAD_HIGH, .8, 1, 30);
        put(AttackType.NOVA, Shape.STAR, 0xFFF8DC, Accent.FLASH, Tone.BOOM, 1.6f, Motion.TWIST, .8, 3, 34);
        put(AttackType.STATUE, Shape.GRID, 0x9E9E9E, Accent.ASH, Tone.CLICK, .4f, Motion.NOD, .5, 1, 34);
        put(AttackType.BOMB, Shape.ORBIT, 0xFF2400, Accent.SMOKE, Tone.FIRE, .6f, Motion.SHAKE, .7, 4, 32);
        put(AttackType.PENDULUM, Shape.CRESCENT, 0x9932CC, Accent.PORTAL, Tone.HUM, .5f, Motion.SWAY, .8, 4, 30);
        put(AttackType.LOOK_AWAY, Shape.EYE, 0xFFFFFF, Accent.FLASH, Tone.GHOST, 1.5f, Motion.HEAD_THRUST, .9, 1, 36);
        put(AttackType.HAVENS, Shape.DOTS, 0x98FB98, Accent.HAPPY, Tone.CHIME, 1.0f, Motion.BOW, .6, 1, 34);
        put(AttackType.PYLONS, Shape.SPIKES, 0xBA55D3, Accent.END_ROD, Tone.HUM, .9f, Motion.STAMP, .6, 5, 34);
        put(AttackType.LASER_EYES, Shape.EYE, 0xFF0033, Accent.ELECTRIC, Tone.ZAP, .5f, Motion.HEAD_THRUST, 1.0, 3, 26);
        put(AttackType.GOLD_BOLTS, Shape.LINE, 0xFFC000, Accent.WAX, Tone.ZAP, 1.2f, Motion.NOD, .6, 6, 14);
        put(AttackType.SEEKERS, Shape.DOTS, 0xFFEA00, Accent.SOUL, Tone.GHOST, 1.3f, Motion.SWAY, .6, 5, 18);
        put(AttackType.LASER_BURST, Shape.CROSS, 0xFF3D3D, Accent.ELECTRIC, Tone.ZAP, 1.4f, Motion.SHAKE, .6, 6, 16);
        put(AttackType.SHOE_VOLLEY, Shape.FAN, 0xC0C0C0, Accent.CRIT, Tone.CRACK, 1.3f, Motion.PAW_LEFT, .7, 5, 14);
        put(AttackType.SNIPE, Shape.EYE, 0x00FF7F, Accent.END_ROD, Tone.CLICK, 1.6f, Motion.BOW, .5, 1, 22);
        put(AttackType.CROSSFIRE, Shape.CROSS, 0x00BFFF, Accent.CRIT, Tone.HORN, 1.6f, Motion.TWIST, .7, 4, 18);
        put(AttackType.SUMMON, Shape.CROWN, 0xFF9D00, Accent.SOUL, Tone.HORN, .6f, Motion.HEAD_HIGH, 1.0, 2, 56);
        put(AttackType.BLADE_DASH, Shape.CHEVRON, 0x7DF9FF, Accent.SWEEP, Tone.SWEEP, 1.5f, Motion.PAW_RIGHT, .8, 3, 16);
        put(AttackType.WIND_CROSS, Shape.CROSS, 0xE0FFFF, Accent.GUST, Tone.WIND, 1.5f, Motion.TWIST, .6, 2, 20);
        put(AttackType.REBOUND, Shape.ZIGZAG, 0x00CED1, Accent.CLOUD, Tone.CRACK, 1.4f, Motion.BUCK, .6, 2, 18);
        put(AttackType.CYCLONE_TRAIL, Shape.HELIX, 0xAFEEEE, Accent.GUST, Tone.WIND, .9f, Motion.TAIL_LASH, .9, 4, 22);
        put(AttackType.BOULDER, Shape.ORBIT, 0x8D6E63, Accent.DUST_PLUME, Tone.CRACK, .5f, Motion.HEAD_TOSS, 1.0, 1, 24);
        put(AttackType.QUAKE_PILLARS, Shape.PILLAR, 0x795548, Accent.ASH, Tone.BOOM, .7f, Motion.STAMP, .8, 2, 26);
        put(AttackType.BELLY_FLOP, Shape.SHOCK, 0xA1662F, Accent.CLOUD, Tone.BOOM, .8f, Motion.BOW, .9, 1, 24);
        put(AttackType.ANVIL_DROP, Shape.RAIN, 0x616161, Accent.CRIT, Tone.CRACK, .4f, Motion.NOD, .9, 2, 28);
        put(AttackType.SHIELD_DOME, Shape.DOUBLE_RING, 0x40C4FF, Accent.END_ROD, Tone.CHIME, .7f, Motion.BOW, .6, 2, 20);
        put(AttackType.SHIELD_WALL, Shape.WALL, 0x448AFF, Accent.GLOW, Tone.CHIME, .9f, Motion.HEAD_HIGH, .6, 1, 20);
        put(AttackType.TETHER, Shape.LINE, 0x18FFFF, Accent.GLOW, Tone.HUM, 1.1f, Motion.HEAD_THRUST, .6, 3, 22);
        put(AttackType.DECOYS, Shape.DOTS, 0xE040FB, Accent.WITCH, Tone.GHOST, 1.1f, Motion.SHAKE, .5, 4, 18);
        put(AttackType.SWAP_STRIKE, Shape.ZIGZAG, 0xEA80FC, Accent.PORTAL, Tone.GHOST, 1.6f, Motion.TWIST, .9, 2, 16);
        put(AttackType.HOOF_TRAPS, Shape.GRID, 0x7C4DFF, Accent.SMOKE, Tone.CLICK, .9f, Motion.PAW_LEFT, .6, 3, 20);
        put(AttackType.PHANTOM_BARRAGE, Shape.HELIX, 0xB388FF, Accent.SOUL, Tone.GHOST, .9f, Motion.HEAD_TOSS, .6, 3, 22);
        put(AttackType.TEAM_CHARGE, Shape.CHEVRON, 0xFF6D00, Accent.CAMPFIRE, Tone.HORN, 1.0f, Motion.PAW_LEFT, .9, 2, 30);
        put(AttackType.GOLDEN_CAGE, Shape.TRIPLE_RING, 0xFFD54F, Accent.WAX, Tone.CHIME, .8f, Motion.SWAY, .5, 2, 30);
        put(AttackType.BEAM_SQUARE, Shape.GRID, 0x00E676, Accent.END_ROD, Tone.ZAP, 1.0f, Motion.NOD, .4, 2, 30);
        put(AttackType.SYNC_QUAKE, Shape.SPIKES, 0xBF360C, Accent.DUST_PLUME, Tone.BOOM, .4f, Motion.STAMP, .5, 2, 30);
        put(AttackType.HERD_STRIKE, Shape.ARCH, 0xF57F17, Accent.FLAME, Tone.HORN, 1.2f, Motion.BOW, .4, 2, 30);
    }

    private static void put(AttackType type, Shape shape, int colour, Accent accent, Tone tone, float pitch,
                            Motion motion, double amplitude, int cycles, int hit) {
        ALL.put(type, new Signature(shape, colour, accent, tone, pitch, motion, amplitude, cycles, hit));
    }

    public static Signature of(AttackType type) {
        return ALL.get(type);
    }

    /** Anticipation, strike on {@code hit}, follow-through: added on top of the running clip. */
    public Animation flourish() {
        int length = hit + 18;
        return new Animation() {
            @Override
            public Pose sample(float tick) {
                double t = Math.min(tick, length);
                // wind up slowly the wrong way, snap through at the hit, settle back
                double weight = t < hit - 5 ? -.45 * Math.sin(Math.PI / 2 * t / Math.max(1, hit - 5))
                        : t < hit ? -.45 + 1.45 * (t - (hit - 5)) / 5
                        : Math.max(0, 1 - (t - hit) / 18.0) * Math.cos((t - hit) * .22);
                double wave = Math.sin(Math.PI * 2 * cycles * t / length);
                return motion(weight * amplitude * 1.35, wave * amplitude * 1.3 * Math.sin(Math.PI * t / length));
            }

            @Override
            public int length() {
                return length;
            }

            @Override
            public boolean loops() {
                return false;
            }
        };
    }

    /** w: the strike (-0.45 .. 1); s: the repeating part, faded in and out. */
    private Pose motion(double w, double s) {
        Pose p = new Pose();
        return switch (motion) {
            case STAMP -> p.rx("body", -9 * w + 3 * s).leg("front_left", -26 * Math.max(0, -s) - 8 * w, 40 * Math.max(0, -s), 0)
                    .leg("front_right", -26 * Math.max(0, s) - 8 * w, 40 * Math.max(0, s), 0).rx("neck", 10 * w);
            case PAW_LEFT -> p.leg("front_left", -20 * w + 24 * s, 30 * Math.abs(s), 12 * s).rx("neck", 14 * w);
            case PAW_RIGHT -> p.leg("front_right", -20 * w + 24 * s, 30 * Math.abs(s), 12 * s).rx("neck", 14 * w);
            case BUCK -> p.rx("body", 10 * w).rx("neck", 8 * w).rx("tail", 40 * w + 12 * s).rx("tail_end", 20 * s);
            case BOW -> p.move("body", 0, -1.3 * Math.abs(w), 0).rx("body", 7 * w).rx("neck", 26 * w + 6 * s)
                    .rx("head", -8 * w);
            case TAIL_LASH -> p.rot("tail", 30 * w, 0, 40 * s).rot("tail_end", 0, 0, 45 * s).rot("body", 0, -5 * w, 0)
                    .rot("neck", 0, 9 * w, 0);
            case HEAD_HIGH -> p.rx("neck", -24 * w).rx("head", -18 * w + 6 * s).rx("jaw", 16 * Math.abs(w))
                    .rx("ear_left", 20 * s).rx("ear_right", 20 * s);
            case HEAD_TOSS -> p.rot("neck", -14 * w, 18 * s, 0).rot("head", -10 * w, 16 * s, 8 * s).rx("jaw", 12 * Math.abs(s));
            case HEAD_THRUST -> p.rx("neck", 30 * w).rx("head", -22 * w + 4 * s).rx("jaw", 14 * Math.max(0, w))
                    .rx("ear_left", -28 * Math.abs(w)).rx("ear_right", -28 * Math.abs(w)).move("body", 0, 0, .9 * w);
            case SWAY -> p.rot("body", 0, 0, 6 * s).rot("neck", 6 * w, 0, -10 * s).rot("head", 0, 8 * s, 0)
                    .rot("tail", 0, 0, -18 * s);
            case SHAKE -> p.rot("head", 0, 12 * s, 14 * s).rot("neck", 8 * w, 6 * s, 0).rot("body", 0, 0, 3 * s)
                    .rot("tail", 0, 0, 16 * s);
            case NOD -> p.rx("neck", 12 * w + 11 * s).rx("head", 9 * s).rx("jaw", 8 * Math.max(0, w));
            case TWIST -> p.rot("body", 0, 11 * w + 3 * s, 0).rot("neck", 0, -18 * w, 0).rot("head", 0, -10 * w, 6 * s)
                    .rot("tail", 10 * w, 20 * w, 0);
        };
    }
}
