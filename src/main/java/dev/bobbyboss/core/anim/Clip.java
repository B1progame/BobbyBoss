package dev.bobbyboss.core.anim;

import java.util.function.Function;

/** Every animation Bobby knows. Impact ticks here drive damage timing in combat. */
public enum Clip {
    IDLE, WALK, TROT, GALLOP, TURN, REAR, SLAM, CHARGE_WINDUP, CHARGE, KICK, HURT, SUMMON, JUMP, ENRAGE,
    STAGGER, DEATH, SPIN, NEIGH, SIDE_HOP, BACKSTEP;

    public static final int SLAM_IMPACT = 36;
    public static final int KICK_IMPACT = 18;
    public static final int CHARGE_WINDUP_TICKS = 30;
    public static final int JUMP_TAKEOFF = 20;
    public static final int JUMP_LAND = 42;
    public static final int FRACTURE_IMPACT = 36;
    public static final int NEIGH_IMPACT = 40;
    public static final int DODGE_TICKS = 12;

    private static final String[] LEGS = {"front_left", "front_right", "rear_left", "rear_right"};

    public Animation animation() {
        return switch (this) {
            case IDLE -> loop(80, t -> {
                double w = t * Math.PI * 2;
                return new Pose().move("body", 0, .25 * Math.sin(w * 2), 0).rx("neck", 2.5 * Math.sin(w * 2 + 1))
                        .rot("head", 2 * Math.sin(w), 7 * Math.sin(w), 0).rx("jaw", Math.max(0, 6 * Math.sin(w * 3)))
                        .rot("tail", 0, 0, 7 * Math.sin(w * 2)).rot("tail_end", 0, 0, 10 * Math.sin(w * 2 - 1))
                        .rx("ear_left", spike(t, .2) * 22).rx("ear_right", spike(t, .65) * 22);
            });
            case WALK -> gait(28, new double[] {0, .5, .75, .25}, 24, 34, 1.0, 4);
            case TROT -> gait(16, new double[] {0, .5, .5, 0}, 32, 55, 2.2, 5);
            case GALLOP -> gait(11, new double[] {0, .12, .5, .62}, 46, 70, 3.5, 11);
            case TURN -> loop(20, t -> {
                double w = t * Math.PI * 2;
                Pose p = new Pose().rot("neck", 0, 14, 0).rot("head", 0, 10, 0).rot("tail", 0, 0, 14);
                for (int i = 0; i < 4; i++) {
                    double lift = Math.max(0, Math.sin(w + (i == 0 || i == 3 ? 0 : Math.PI)));
                    p.leg(LEGS[i], -18 * lift, 34 * lift, -8 * lift);
                }
                return p;
            });
            case REAR -> new Keyframes().key(0, new Pose(), Ease.LINEAR).key(8, crouch(), Ease.IN_OUT)
                    .key(24, reared(-44), Ease.BACK_OUT).key(36, reared(-48), Ease.IN_OUT)
                    .key(48, new Pose(), Ease.IN);
            case SLAM -> new Keyframes().key(0, new Pose(), Ease.LINEAR).key(7, crouch(), Ease.IN_OUT)
                    .key(22, reared(-42), Ease.OUT).key(31, reared(-50), Ease.IN_OUT)
                    .key(SLAM_IMPACT, impact(), Ease.SNAP).key(43, recoil(), Ease.OUT)
                    .key(58, new Pose(), Ease.IN_OUT);
            case CHARGE_WINDUP -> new Keyframes().key(0, new Pose(), Ease.LINEAR)
                    .key(8, lowHead(), Ease.IN_OUT)
                    .key(13, lowHead().leg("front_right", -38, 46, 0), Ease.OUT)
                    .key(18, lowHead().leg("front_right", 22, 30, 20), Ease.IN)
                    .key(23, lowHead().leg("front_right", -38, 46, 0), Ease.OUT)
                    .key(CHARGE_WINDUP_TICKS, lowHead().move("body", 0, -.8, -1.5), Ease.IN);
            case CHARGE -> {
                Animation g = GALLOP.animation();
                yield loop(g.length(), t -> g.sample(t * g.length()).add(new Pose().rx("neck", 34).rx("head", -12)));
            }
            case KICK -> new Keyframes().key(0, new Pose(), Ease.LINEAR)
                    .key(12, new Pose().rx("body", 10).leg("front_left", -10, 4, 0).leg("front_right", -10, 4, 0)
                            .leg("rear_left", -24, 40, 0).leg("rear_right", -24, 40, 0)
                            .rot("neck", 14, 55, 0).rot("head", 0, 30, 0), Ease.IN_OUT)
                    .key(KICK_IMPACT, new Pose().rx("body", 27).leg("front_left", -27, 0, 0)
                            .leg("front_right", -27, 0, 0).leg("rear_left", 48, 8, 0).leg("rear_right", 48, 8, 0)
                            .rx("neck", 26).rx("tail", 45), Ease.SNAP)
                    .key(26, new Pose().rx("body", 18).leg("front_left", -18, 0, 0).leg("front_right", -18, 0, 0)
                            .leg("rear_left", 28, 25, 0).leg("rear_right", 28, 25, 0), Ease.OUT)
                    .key(38, new Pose(), Ease.IN_OUT);
            case HURT -> new Keyframes().key(0, new Pose(), Ease.LINEAR)
                    .key(3, new Pose().rot("body", -4, 0, 3).rx("neck", -12).rx("ear_left", -30).rx("ear_right", -30),
                            Ease.OUT)
                    .key(10, new Pose(), Ease.IN_OUT);
            case SUMMON -> new Keyframes().key(0, new Pose(), Ease.LINEAR).key(10, crouch(), Ease.IN_OUT)
                    .key(28, reared(-38).rx("head", -22).rx("jaw", 14), Ease.BACK_OUT)
                    .key(55, reared(-42).rx("head", -30).rx("jaw", 16), Ease.IN_OUT)
                    .key(64, impact(), Ease.SNAP).key(80, new Pose(), Ease.IN_OUT);
            case JUMP -> new Keyframes().key(0, new Pose(), Ease.LINEAR)
                    .key(JUMP_TAKEOFF - 4, crouch().move("body", 0, -3, 0), Ease.IN_OUT)
                    .key(JUMP_TAKEOFF + 4, new Pose().rx("body", -24).leg("front_left", -30, 92, 16)
                            .leg("front_right", -22, 84, 16).move("front_left", 0, -3, 2)
                            .move("front_right", 0, -3, 2).leg("rear_left", 52, 0, 0).leg("rear_right", 52, 0, 0),
                            Ease.OUT)
                    .key(JUMP_LAND - 6, new Pose().rx("body", 14).leg("front_left", -42, 10, 0)
                            .leg("front_right", -42, 10, 0).leg("rear_left", 6, 60, 0).leg("rear_right", 6, 60, 0),
                            Ease.IN_OUT)
                    .key(JUMP_LAND, impact().move("body", 0, -2, 0), Ease.IN)
                    .key(JUMP_LAND + 16, new Pose(), Ease.IN_OUT);
            case ENRAGE -> new Keyframes().key(0, new Pose(), Ease.LINEAR).key(8, crouch(), Ease.IN_OUT)
                    .key(20, reared(-36).rot("head", -15, 25, 0).rx("jaw", 15), Ease.BACK_OUT)
                    .key(28, reared(-40).rot("head", -15, -25, 0).rx("jaw", 17), Ease.IN_OUT)
                    .key(36, reared(-38).rot("head", -15, 25, 0).rx("jaw", 15), Ease.IN_OUT)
                    .key(44, impact(), Ease.SNAP).key(56, new Pose(), Ease.IN_OUT);
            case STAGGER -> loop(30, t -> {
                double w = t * Math.PI * 2;
                return new Pose().rot("body", 6, 0, 6 * Math.sin(w)).rot("neck", 30 + 6 * Math.sin(w * 2), 14 * Math.sin(w), 0)
                        .rx("head", 14).rx("jaw", 11)
                        .leg("front_left", -14, 30, 0).leg("front_right", -4, 12, 0)
                        .leg("rear_left", -6, 20, 0).leg("rear_right", -12, 28, 0);
            });
            case DEATH -> new Keyframes().key(0, new Pose(), Ease.LINEAR)
                    .key(14, new Pose().rot("body", -10, 0, -9).rx("neck", -16).rx("jaw", 13), Ease.OUT)
                    .key(30, new Pose().rot("body", 14, 0, 10).rx("neck", 22)
                            .leg("front_left", -62, 125, 0).leg("front_right", -55, 118, 0), Ease.IN_OUT)
                    .key(48, new Pose().leg("front_left", -68, 135, 0).leg("front_right", -62, 128, 0)
                            .leg("rear_left", -55, 115, 0).leg("rear_right", -48, 108, 0).rx("neck", 28), Ease.IN)
                    .key(68, fallen(), Ease.IN).key(74, fallen().rot("body", 0, 0, -5), Ease.OUT)
                    .key(80, fallen(), Ease.IN);
            // the cyclone: braced low, head down and tail whipping; the yaw is spun by code
            case SPIN -> loop(12, t -> {
                double w = t * Math.PI * 2;
                return new Pose().move("body", 0, -1.2, 0).rot("body", 4, 0, -9).rot("neck", 34, -28, 0)
                        .rx("head", -10).rot("tail", 70 + 10 * Math.sin(w), 30, 0).rx("tail_end", 25)
                        .leg("front_left", -30, 20 + 14 * Math.sin(w), 0).leg("front_right", -12, 34, 0)
                        .leg("rear_left", 14, 30, 0).leg("rear_right", 32, 14 + 14 * Math.sin(w), 0);
            });
            case NEIGH -> new Keyframes().key(0, new Pose(), Ease.LINEAR).key(10, crouch(), Ease.IN_OUT)
                    .key(26, reared(-16).rx("neck", -22).rx("head", -30).rx("jaw", 15), Ease.BACK_OUT)
                    .key(NEIGH_IMPACT - 4, reared(-18).rx("neck", -30).rx("head", -34).rx("jaw", 18), Ease.IN_OUT)
                    .key(NEIGH_IMPACT, impact().rx("neck", -14).rx("head", -18).rx("jaw", 18), Ease.SNAP)
                    .key(NEIGH_IMPACT + 18, new Pose(), Ease.IN_OUT);
            case SIDE_HOP -> new Keyframes().key(0, new Pose(), Ease.LINEAR).key(3, crouch(), Ease.OUT)
                    .key(7, new Pose().rot("body", -6, 0, 17).rot("neck", 0, 0, -12).rot("tail", 0, 0, -30)
                            .leg("front_left", -24, 56, 0).leg("front_right", -18, 48, 0)
                            .leg("rear_left", 6, 58, 0).leg("rear_right", 10, 50, 0), Ease.OUT)
                    .key(DODGE_TICKS, crouch(), Ease.IN).key(DODGE_TICKS + 5, new Pose(), Ease.OUT);
            case BACKSTEP -> new Keyframes().key(0, new Pose(), Ease.LINEAR).key(3, crouch(), Ease.OUT)
                    .key(7, new Pose().rx("body", -16).rx("neck", 18).rx("head", 8).rx("tail", 30)
                            .leg("front_left", -30, 70, 10).leg("front_right", -18, 60, 10)
                            .leg("rear_left", 34, 24, 0).leg("rear_right", 26, 34, 0), Ease.OUT)
                    .key(DODGE_TICKS, crouch(), Ease.IN).key(DODGE_TICKS + 5, new Pose(), Ease.OUT);
        };
    }

    private static double spike(double t, double at) {
        double d = Math.abs(t - at);
        return d > .05 ? 0 : 1 - d / .05;
    }

    private static Pose crouch() {
        return new Pose().move("body", 0, -1.6, 0).rx("body", 5).rx("neck", 10)
                .leg("front_left", -16, 30, -8).leg("front_right", -16, 30, -8)
                .leg("rear_left", -26, 44, -12).leg("rear_right", -26, 44, -12);
    }

    /** Standing on the hind legs; rear legs counter the body pitch so the hooves stay planted. */
    private static Pose reared(double pitch) {
        double a = -pitch;
        return new Pose().rx("body", pitch).rx("neck", a * .35).rx("head", a * .3)
                .leg("rear_left", a - 24, 46, -22).leg("rear_right", a - 24, 46, -22)
                .leg("front_left", -40, 92, 22).leg("front_right", -16, 80, 20)
                // shoulders extend out of the armour so the bent forelegs stay visible
                .move("front_left", 0, -3.2, 2.2).move("front_right", 0, -3.2, 2.2)
                .rx("tail", a * .7).rx("tail_end", 14);
    }

    private static Pose impact() {
        return new Pose().rx("body", 8).rx("neck", 24).rx("head", 8).rx("jaw", 10)
                .leg("front_left", -20, 6, 6).leg("front_right", -20, 6, 6)
                .leg("rear_left", -14, 12, -6).leg("rear_right", -14, 12, -6).rx("tail", 38);
    }

    private static Pose recoil() {
        return new Pose().rx("body", -3).rx("neck", 8).leg("front_left", -6, 14, 0).leg("front_right", -6, 14, 0)
                .leg("rear_left", -8, 14, -4).leg("rear_right", -8, 14, -4).rx("tail", 12);
    }

    private static Pose lowHead() {
        return new Pose().rx("body", 6).rx("neck", 42).rx("head", -14).rx("tail", 24)
                .leg("front_left", -6, 0, 0).leg("front_right", -6, 0, 0)
                .leg("rear_left", -18, 24, -6).leg("rear_right", -18, 24, -6);
    }

    private static Pose fallen() {
        return new Pose().rot("root", 0, 0, 86).rx("neck", 26).rx("head", 10).rx("jaw", 13)
                .leg("front_left", -40, 60, 0).leg("front_right", -18, 34, 0)
                .leg("rear_left", 26, 30, 0).leg("rear_right", 6, 44, 0).rx("tail", 30);
    }

    /** offsets give each leg's phase in order FL, FR, RL, RR. */
    private static Animation gait(int length, double[] offsets, double swing, double knee, double bob, double pitch) {
        return loop(length, t -> {
            double w = t * Math.PI * 2;
            Pose p = new Pose().move("body", 0, bob * Math.abs(Math.sin(w)), 0).rx("body", pitch * .5 * Math.sin(w))
                    .rx("neck", pitch * Math.sin(w + 1.2)).rx("head", -pitch * .5 * Math.sin(w + 1.2))
                    .rx("tail", swing * .7 + pitch * Math.sin(w * 2)).rx("tail_end", pitch * Math.sin(w * 2 - 1));
            for (int i = 0; i < 4; i++) {
                double a = w + offsets[i] * Math.PI * 2;
                double lift = Math.max(0, -Math.cos(a));
                p.leg(LEGS[i], swing * Math.sin(a), knee * lift, -knee * .25 * lift);
            }
            return p;
        });
    }

    private static Animation loop(int length, Function<Float, Pose> fn) {
        return new Animation() {
            @Override
            public Pose sample(float tick) {
                return fn.apply((tick % length) / length);
            }

            @Override
            public int length() {
                return length;
            }

            @Override
            public boolean loops() {
                return true;
            }
        };
    }
}
