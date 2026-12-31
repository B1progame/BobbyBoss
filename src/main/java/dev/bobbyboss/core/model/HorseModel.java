package dev.bobbyboss.core.model;

import java.util.ArrayList;
import java.util.List;

/** Builds Bobby: brown horse (black mane, tail and lower legs), golden armour, brown tack. Units are pixels, facing +Z. */
public final class HorseModel {
    private static final String COAT = "BROWN_WOOL";
    private static final String COAT_WARM = "BROWN_CONCRETE";
    private static final String LEG = "BLACK_TERRACOTTA";
    private static final String HAIR = "BLACK_WOOL";
    private static final String HOOF = "BLACK_CONCRETE";
    private static final String GOLD = "GOLD_BLOCK";
    private static final String GOLD_SHADE = "RAW_GOLD_BLOCK";
    private static final String GOLD_LIGHT = "YELLOW_WOOL";
    private static final String STRAP = "DARK_OAK_PLANKS";
    private static final String SADDLE = "DARK_OAK_PLANKS";
    private static final String METAL = "LIGHT_GRAY_CONCRETE";
    private static final String ACCENT = "BLACK_CONCRETE";

    private final List<Bone> bones = new ArrayList<>();
    private final List<Cube> cubes = new ArrayList<>();

    private int bone(String name, int parent, double x, double y, double z, double restX) {
        bones.add(new Bone(bones.size(), name, parent, (float) x, (float) y, (float) z, (float) restX));
        return bones.size() - 1;
    }

    private void cube(int bone, double x, double y, double z, double w, double h, double d, String mat, int detail) {
        cubes.add(new Cube(bone, (float) x, (float) y, (float) z, (float) w, (float) h, (float) d,
                mat, detail, mat.equals(GOLD_LIGHT)));
    }

    /** Mirrored pair on both sides. */
    private void pair(int bone, double x, double y, double z, double w, double h, double d, String mat, int detail) {
        cube(bone, x, y, z, w, h, d, mat, detail);
        cube(bone, -x, y, z, w, h, d, mat, detail);
    }

    public static BossModel create(Variant variant) {
        HorseModel m = new HorseModel();
        m.build(variant);
        return new BossModel(m.bones, m.cubes);
    }

    private void build(Variant variant) {
        double bulk = variant == Variant.HEAVY ? 1.18 : variant == Variant.SWIFT ? 0.86 : 1.0;
        int root = bone("root", -1, 0, 0, 0, 0);
        int body = bone("body", root, 0, 14, -8, 0);
        torso(body, bulk);
        neckAndHead(body, variant);
        tail(body);
        leg(body, "front_left", 3.1, 16, bulk);
        leg(body, "front_right", -3.1, 16, bulk);
        leg(body, "rear_left", 3.1, 0, bulk);
        leg(body, "rear_right", -3.1, 0, bulk);
        variantParts(body, variant, bulk);
    }

    private void torso(int body, double bulk) {
        double w = 10 * bulk;
        double side = w / 2;
        cube(body, 0, 2, 8, w, 10, 22, COAT, 0);
        cube(body, 0, -3, 8, w - .6, .7, 21, COAT_WARM, 2);
        // chest and breast armour
        cube(body, 0, 1.4, 19.2, w + .8, 8.4, 1.4, GOLD, 0);
        cube(body, 0, 5, 19.6, w + 1, 1.2, 1.3, GOLD_LIGHT, 1);
        cube(body, 0, -2.4, 19.6, w + 1, 1, 1.3, ACCENT, 1);
        cube(body, 0, 1.4, 20.1, 3.2, 3.6, .6, ACCENT, 2);
        cube(body, 0, 1.4, 20.5, 1.6, 1.8, .5, GOLD_LIGHT, 2);
        // shoulder and haunch plates with dark trim and emblem
        for (double z : new double[] {15.6, .6}) {
            pair(body, side + .15, 2.6, z, .9, 9.2, 7.4, GOLD, 0);
            pair(body, side + .25, -1.6, z, .9, 1.2, 7.6, ACCENT, 1);
            pair(body, side + .3, 6.6, z, .9, 1, 7.6, GOLD_LIGHT, 2);
            pair(body, side + .55, 2.8, z, .5, 3.6, 3.6, ACCENT, 2);
            pair(body, side + .8, 2.8, z, .4, 1.8, 1.8, GOLD_SHADE, 2);
        }
        cube(body, 0, 7.15, 1, w + .6, .9, 8, GOLD, 0);
        cube(body, 0, 7.15, 15.6, w + .6, .9, 7.4, GOLD, 0);
        cube(body, 0, 7.6, 1, 2, .6, 8.2, ACCENT, 2);
        cube(body, 0, 2.8, -3.1, w + .6, 8, .9, GOLD_SHADE, 1);
        // saddle, straps, girth, stirrups
        cube(body, 0, 7.4, 8.2, w + .4, 1.5, 8, SADDLE, 0);
        cube(body, 0, 8.6, 5, 7, 1.4, 1.8, STRAP, 1);
        cube(body, 0, 8.7, 11.3, 4, 1.7, 1.5, SADDLE, 1);
        pair(body, side + .15, 3.8, 8.2, .5, 6.4, 6.4, STRAP, 1);
        pair(body, side + .45, .2, 8.2, .35, 7.4, 1.5, METAL, 1);
        cube(body, 0, -3.2, 8.2, w + 1.2, .6, 1.5, METAL, 1);
        pair(body, side + .85, -2.2, 8.2, .7, 1.8, 2.4, METAL, 2);
        pair(body, side + .1, 5.6, 4.6, .6, 1, 3.4, STRAP, 3);
        pair(body, side + .1, 5.6, 11.8, .6, 1, 3.4, STRAP, 3);
    }

    private void neckAndHead(int body, Variant variant) {
        String hair = variant == Variant.TRICKSTER ? "PURPLE_CONCRETE" : HAIR;
        int neck = bone("neck", body, 0, 4.5, 17, 32);
        cube(neck, 0, 4.4, 0, 4.6, 12.4, 6.6, COAT, 0);
        cube(neck, 0, .6, .2, 5.8, 2.6, 7.4, GOLD, 0);
        cube(neck, 0, 1.9, .2, 6, .6, 7.6, ACCENT, 2);
        cube(neck, 0, 5.4, 3.4, 4.4, 7.4, .8, GOLD_SHADE, 1);
        for (int i = 0; i < 3; i++) {
            pair(neck, 2.45, 3.6 + i * 2.8, .3, .6, 2.3, 5.6 - i * .5, i == 1 ? GOLD_LIGHT : GOLD, 1);
        }
        cube(neck, 0, 5, -3.9, 2.2, 12.6, 2, hair, 0);
        cube(neck, 0, 7.5, -5, 1.4, 6.5, 1, hair, 2);
        cube(neck, 0, 2, -4.8, 1.6, 4, .8, hair, 3);

        int head = bone("head", neck, 0, 10, 0, -14);
        cube(head, 0, 1, 1.4, 6, 5.6, 7, COAT, 0);
        cube(head, 0, .5, 7, 4.2, 4.4, 5.4, COAT, 0);
        cube(head, 0, .4, 10, 4.5, 4.1, 1.4, LEG, 0);
        pair(head, 1.1, 1.1, 10.75, .8, .9, .3, HOOF, 2);
        // golden face armour
        cube(head, 0, 3.9, 2.2, 5.2, .9, 6.4, GOLD, 0);
        cube(head, 0, 2.85, 6.8, 3.6, .8, 5.2, GOLD, 0);
        cube(head, 0, 4.4, 2.2, 1.2, .5, 6, GOLD_LIGHT, 2);
        cube(head, 0, 3.35, 6.8, 1, .5, 5, GOLD_LIGHT, 2);
        pair(head, 3.05, -.6, 1.2, .5, 2.4, 5.4, GOLD_SHADE, 1);
        pair(head, 2.15, 1.4, 6, .4, 2, 3, GOLD, 2);
        // eyes
        pair(head, 3.1, 1.7, 3.2, .35, 1.6, 1.9, HOOF, 0);
        pair(head, 3.3, 2, 3.75, .2, .8, .7, "WHITE_CONCRETE", 1);
        pair(head, 3.1, 2.8, 3.2, .7, .7, 2.6, ACCENT, 2);
        // bridle
        cube(head, 0, .6, 8.1, 4.8, 4.9, .9, STRAP, 1);
        cube(head, 0, 1, -.7, 6.5, 5.9, .9, STRAP, 1);
        pair(head, 3.1, .5, 3.8, .3, .8, 8.4, STRAP, 2);
        pair(head, 2.5, -.8, 8.1, .6, 1.5, 1.5, METAL, 2);
        cube(head, 0, 3.9, -.6, 2.2, 1.2, 3, hair, 1);

        int jaw = bone("jaw", head, 0, -1.6, 3.6, 0);
        // coloured like the head, deep at the cheek: an open mouth reads as a mouth, not a loose bar
        cube(jaw, 0, -.6, 3.2, 3.8, 2.1, 6, COAT, 0);
        cube(jaw, 0, -.6, 5.9, 3.9, 2.2, .9, LEG, 1);
        cube(jaw, 0, -.1, 1.2, 4, 3, 4, COAT, 0);
        for (int s : new int[] {1, -1}) {
            int ear = bone(s > 0 ? "ear_left" : "ear_right", head, 2 * s, 3.6, -.8, -8);
            cube(ear, 0, 1.25, 0, 1.7, 3.5, 1.4, COAT, 0);
            cube(ear, 0, 1.4, .75, .8, 2, .3, ACCENT, 2);
            cube(ear, 0, 3.2, 0, 1, .8, 1, GOLD, 2);
        }
    }

    private void tail(int body) {
        int tail = bone("tail", body, 0, 5.4, -2.6, 38);
        cube(tail, 0, -2.8, -.4, 3, 6.6, 3, HAIR, 0);
        cube(tail, 0, -.8, -.4, 3.4, 1.2, 3.4, GOLD, 2);
        int end = bone("tail_end", tail, 0, -5.6, -.4, -16);
        cube(end, 0, -3.4, 0, 3.8, 7.8, 3.8, HAIR, 0);
        cube(end, 0, -7.6, 0, 2.8, 2, 2.8, HAIR, 1);
    }

    private void leg(int body, String name, double x, double z, double bulk) {
        int upper = bone(name, body, x * bulk, 0, z, 0);
        int lower = bone(name + "_lower", upper, 0, -6.5, 0, 0);
        int hoof = bone(name + "_hoof", lower, 0, -5, 0, 0);
        cube(upper, 0, -3, 0, 4 * bulk, 8.4, 4.4 * bulk, LEG, 0);
        cube(upper, 0, -2.2, 0, 4.6 * bulk, 5.6, 5 * bulk, GOLD, 0);
        cube(upper, 0, .4, 0, 4.9 * bulk, .9, 5.3 * bulk, GOLD_LIGHT, 2);
        cube(upper, 0, -5.3, 0, 4.7 * bulk, .9, 5.1 * bulk, STRAP, 1);
        cube(lower, 0, -2.3, 0, 3.4 * bulk, 6.2, 3.4 * bulk, LEG, 0);
        cube(lower, 0, -2.2, 0, 3.9 * bulk, 4.2, 3.9 * bulk, GOLD, 0);
        cube(lower, 0, -.3, .2, 4.1 * bulk, .8, 4.1 * bulk, GOLD_SHADE, 2);
        cube(lower, 0, -4.6, 0, 3.8 * bulk, .7, 3.8 * bulk, STRAP, 2);
        cube(hoof, 0, -.95, .15, 4 * bulk, 3.1, 4.3 * bulk, HOOF, 0);
    }

    private void variantParts(int body, Variant variant, double bulk) {
        int head = find("head");
        double side = 5 * bulk;
        switch (variant) {
            case SWIFT -> {
                pair(body, side + 1.2, 6, 17, 2, .8, 5, "WHITE_CONCRETE", 0);
                pair(body, side + 2.6, 6.8, 15.5, 1.6, .8, 4, "WHITE_CONCRETE", 0);
                cube(head, 0, 4.6, 2.2, 1.6, .7, 6.6, "WHITE_CONCRETE", 0);
            }
            case HEAVY -> {
                pair(body, side + .6, 7.4, 15.6, 2.6, 2.6, 8, "NETHERITE_BLOCK", 0);
                pair(body, side + .6, 7.4, .6, 2.6, 2.6, 8, "NETHERITE_BLOCK", 0);
                pair(head, 3, 4.6, .6, 1.4, 2.6, 1.4, "NETHERITE_BLOCK", 0);
            }
            case GUARDIAN -> {
                cube(body, 0, 1.6, 21, 8.6, 9.6, 1, GOLD, 0);
                cube(body, 0, 1.6, 21.7, 3, 3, .7, "SEA_LANTERN", 0);
                pair(head, 2, 4.9, 3.8, .9, 1.6, .9, GOLD_LIGHT, 0);
                cube(head, 0, 4.9, 4.6, .9, 2.4, .9, "SEA_LANTERN", 0);
                cube(head, 0, 4.6, 4.2, 4.9, .7, 1.2, GOLD_LIGHT, 0);
            }
            case TRICKSTER -> {
                cube(head, 0, 3.4, 4.4, 6.4, 1.4, .9, "PURPLE_CONCRETE", 0);
                pair(body, side + .9, 2.8, 15.6, .4, 1.6, 1.6, "PURPLE_CONCRETE", 0);
                pair(body, side + .9, 2.8, .6, .4, 1.6, 1.6, "PURPLE_CONCRETE", 0);
            }
            default -> {
            }
        }
    }

    private int find(String name) {
        for (Bone b : bones) {
            if (b.name().equals(name)) return b.index();
        }
        throw new IllegalStateException(name);
    }
}
