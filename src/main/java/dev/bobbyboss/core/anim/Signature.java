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

    /**
     * The body acting the attack out: beats of preparation, a held wind-up, the strike on {@code hit} and a
     * settle. Added on top of the running clip.
     */
    public Animation flourish() {
        Pose wind = scaled(windup(), amplitude);
        Pose strike = scaled(strike(), amplitude);
        Keyframes keys = new Keyframes().key(0, new Pose(), Ease.LINEAR);
        int hold = hit - 6;
        int beats = Math.max(1, Math.min(cycles, hold / 6));
        for (int i = 1; i < beats; i++) {
            int end = hold * i / beats;
            keys.key(end - 3, wind, Ease.IN_OUT).key(end, scaled(wind, .35), Ease.IN_OUT);
        }
        keys.key(hold, wind, Ease.BACK_OUT);
        if (motion == Motion.TWIST) {
            // one full turn into the strike; 360 and 0 look the same, so it never unwinds
            keys.key(hit, scaled(strike(), amplitude).rot("root", 0, 360, 0), Ease.IN_OUT)
                    .key(hit + 6, scaled(strike(), amplitude * .6).rot("root", 0, 360, 0), Ease.OUT)
                    .key(hit + 18, new Pose().rot("root", 0, 360, 0), Ease.IN_OUT);
        } else {
            keys.key(hit, strike, Ease.SNAP).key(hit + 7, scaled(strike, .75), Ease.OUT)
                    .key(hit + 18, new Pose(), Ease.IN_OUT);
        }
        return keys;
    }

    private static Pose scaled(Pose pose, double factor) {
        return Pose.lerp(new Pose(), pose, (float) factor);
    }

    private Pose windup() {
        return switch (motion) {
            case STAMP -> Clip.reared(-36);
            case PAW_LEFT -> new Pose().rx("body", 5).rx("neck", 34).rx("head", -8).leg("front_left", -46, 80, 16)
                    .rot("tail", 24, 0, 18);
            case PAW_RIGHT -> new Pose().rx("body", 5).rx("neck", 34).rx("head", -8).leg("front_right", -46, 80, 16)
                    .rot("tail", 24, 0, -18);
            case BUCK -> new Pose().rx("body", -13).rx("neck", -6).leg("rear_left", -30, 52, -14)
                    .leg("rear_right", -30, 52, -14);
            case BOW -> new Pose().rx("body", 15).rx("neck", 30).rx("head", 6).rx("tail", 45)
                    .leg("front_left", -52, 96, 12).leg("front_right", -52, 96, 12);
            case TAIL_LASH -> new Pose().rot("body", 0, 22, 0).rot("neck", 0, 26, 0).rot("tail", 40, -50, 30)
                    .rot("tail_end", 0, -40, 0);
            case HEAD_HIGH -> Clip.crouch().rx("neck", 22).rx("head", 14);
            case HEAD_TOSS -> new Pose().rx("body", 7).rot("neck", 40, -24, 0).rot("head", 18, -18, -14);
            case HEAD_THRUST -> new Pose().move("body", 0, 0, -3).rx("body", -7).rx("neck", -26).rx("head", -12)
                    .rx("ear_left", -32).rx("ear_right", -32).leg("front_left", -20, 14, 0);
            case SWAY -> new Pose().rot("body", 0, 0, 13).rot("neck", 0, 14, -18).rot("tail", 0, 0, -36)
                    .leg("front_right", -26, 46, 0).leg("rear_right", -12, 28, 0);
            case SHAKE -> new Pose().rot("body", 3, 0, 8).rot("neck", 14, 30, 0).rot("head", 0, 26, 20)
                    .rot("tail", 0, 0, 34).move("body", 0, -.8, 0);
            case NOD -> new Pose().rx("neck", -28).rx("head", -22).rx("jaw", 8).leg("front_left", -30, 54, 8);
            case TWIST -> new Pose().move("body", 0, -1.4, 0).rot("neck", 18, -30, 0).rot("tail", 30, 40, 0);
        };
    }

    private Pose strike() {
        return switch (motion) {
            case STAMP -> Clip.impact().rx("neck", 14).rx("body", 5);
            case PAW_LEFT, PAW_RIGHT -> new Pose().move("body", 0, -.6, 3.5).rx("body", 9).rx("neck", 44).rx("head", -20)
                    .rx("jaw", 14).rx("tail", 55).leg("front_left", -30, 6, 0).leg("front_right", -30, 6, 0)
                    .leg("rear_left", 30, 12, 0).leg("rear_right", 30, 12, 0);
            case BUCK -> new Pose().rx("body", 27).rx("neck", 24).rx("tail", 60).leg("front_left", -27, 0, 0)
                    .leg("front_right", -27, 0, 0).leg("rear_left", 50, 8, 0).leg("rear_right", 50, 8, 0);
            case BOW -> Clip.reared(-24).move("air", 0, 9, 0);
            case TAIL_LASH -> new Pose().rot("body", 0, -30, 0).rot("neck", 0, -30, 0).rot("tail", 70, 60, -40)
                    .rot("tail_end", 20, 50, 0);
            case HEAD_HIGH -> Clip.reared(-30).rx("neck", -16).rx("head", -30).rx("jaw", 20);
            case HEAD_TOSS -> new Pose().rx("body", -8).rot("neck", -34, 26, 0).rot("head", -28, 20, 16).rx("jaw", 16)
                    .leg("front_left", -40, 70, 8).leg("front_right", -26, 56, 8).move("air", 0, 4, 0);
            case HEAD_THRUST -> new Pose().move("body", 0, -.5, 4.5).rx("body", 8).rx("neck", 40).rx("head", -30)
                    .rx("jaw", 20).rx("tail", 50).leg("front_left", -26, 4, 0).leg("front_right", -26, 4, 0)
                    .leg("rear_left", 26, 16, 0).leg("rear_right", 26, 16, 0);
            case SWAY -> new Pose().rot("body", 0, 0, -13).rot("neck", 0, -14, 20).rot("head", 0, 0, 12)
                    .rot("tail", 0, 0, 40).leg("front_left", -30, 56, 0).leg("rear_left", -12, 30, 0)
                    .move("air", 0, 3, 0);
            case SHAKE -> Clip.crouch().rot("neck", 6, -34, 0).rot("head", 0, -30, -24).rot("body", 0, 0, -8)
                    .rot("tail", 0, 0, -40);
            case NOD -> Clip.crouch().rx("neck", 34).rx("head", 18).rx("jaw", 15);
            case TWIST -> new Pose().rot("body", 0, 0, -10).rx("neck", -14).rot("tail", 70, 0, 0)
                    .leg("front_left", -34, 60, 0).leg("front_right", -34, 60, 0).move("air", 0, 5, 0);
        };
    }
}
