package dev.bobbyboss.core.anim;

import java.util.HashMap;
import java.util.Map;

/** Per-bone offsets from the rest pose: {rotX, rotY, rotZ (degrees), x, y, z (pixels)}. */
public final class Pose {
    private static final float[] ZERO = new float[6];
    private final Map<String, float[]> bones = new HashMap<>();

    public float[] get(String bone) {
        return bones.getOrDefault(bone, ZERO);
    }

    private float[] edit(String bone) {
        return bones.computeIfAbsent(bone, k -> new float[6]);
    }

    public Pose rot(String bone, double x, double y, double z) {
        float[] a = edit(bone);
        a[0] += (float) x;
        a[1] += (float) y;
        a[2] += (float) z;
        return this;
    }

    public Pose rx(String bone, double x) {
        return rot(bone, x, 0, 0);
    }

    public Pose move(String bone, double x, double y, double z) {
        float[] a = edit(bone);
        a[3] += (float) x;
        a[4] += (float) y;
        a[5] += (float) z;
        return this;
    }

    /** Sets a whole leg chain: upper, lower and hoof pitch. */
    public Pose leg(String name, double upper, double lower, double hoof) {
        return rx(name, upper).rx(name + "_lower", lower).rx(name + "_hoof", hoof);
    }

    /** Adds another pose on top of this one. */
    public Pose add(Pose other) {
        other.bones.forEach((k, v) -> {
            float[] a = edit(k);
            for (int i = 0; i < 6; i++) a[i] += v[i];
        });
        return this;
    }

    /** The pose at part strength, without the legs; a whole-body turn keeps its full angle so it still ends where it began. */
    public static Pose blend(Pose pose, float strength) {
        Pose out = lerp(new Pose(), pose, strength);
        // a clip that already moves a lot keeps its own legs: two bends added up would tear the joints
        if (strength < 1) out.bones.keySet().removeIf(bone -> bone.startsWith("front_") || bone.startsWith("rear_"));
        float[] root = pose.bones.get("root");
        if (root != null) out.edit("root")[1] = root[1];
        return out;
    }

    public static Pose lerp(Pose a, Pose b, float t) {
        Pose out = new Pose();
        a.bones.forEach((k, v) -> {
            float[] o = out.edit(k);
            for (int i = 0; i < 6; i++) o[i] = v[i] * (1 - t);
        });
        b.bones.forEach((k, v) -> {
            float[] o = out.edit(k);
            for (int i = 0; i < 6; i++) o[i] += v[i] * t;
        });
        return out;
    }
}
