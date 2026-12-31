package dev.bobbyboss.core.model;

import dev.bobbyboss.core.anim.Pose;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Immutable model definition plus the forward kinematics that turns a pose into matrices. */
public final class BossModel {
    private final List<Bone> bones;
    private final List<Cube> cubes;

    BossModel(List<Bone> bones, List<Cube> cubes) {
        this.bones = List.copyOf(bones);
        this.cubes = List.copyOf(cubes);
    }

    public List<Bone> bones() {
        return bones;
    }

    public List<Cube> cubes() {
        return cubes;
    }

    public int boneIndex(String name) {
        for (Bone b : bones) {
            if (b.name().equals(name)) return b.index();
        }
        throw new IllegalArgumentException("unknown bone " + name);
    }

    /** Keeps the most essential cubes within a detail level and entity budget. */
    public BossModel reduced(int maxDetail, int budget) {
        List<Cube> out = new ArrayList<>();
        for (int level = 0; level <= maxDetail; level++) {
            for (Cube c : cubes) {
                if (c.detail() == level && (level == 0 || out.size() < budget)) out.add(c);
            }
        }
        return new BossModel(bones, out);
    }

    /**
     * Model-space matrices (in pixels) that map the unit cube onto each part.
     * When grounded, the whole model is shifted so its lowest corner rests on y = 0.
     */
    public Matrix4f[] pose(Pose pose, boolean grounded) {
        Matrix4f[] joint = new Matrix4f[bones.size()];
        for (Bone b : bones) { // parents always precede children
            Matrix4f m = b.parent() < 0 ? new Matrix4f() : new Matrix4f(joint[b.parent()]);
            float[] p = pose.get(b.name());
            m.translate(b.px() + p[3], b.py() + p[4], b.pz() + p[5]);
            m.rotateY((float) Math.toRadians(p[1]));
            m.rotateX((float) Math.toRadians(b.restX() + p[0]));
            m.rotateZ((float) Math.toRadians(p[2]));
            joint[b.index()] = m;
        }
        Matrix4f[] out = new Matrix4f[cubes.size()];
        float min = Float.MAX_VALUE;
        Vector3f v = new Vector3f();
        for (int i = 0; i < out.length; i++) {
            Cube c = cubes.get(i);
            out[i] = new Matrix4f(joint[c.bone()])
                    .translate(c.cx() - c.sx() / 2, c.cy() - c.sy() / 2, c.cz() - c.sz() / 2)
                    .scale(c.sx(), c.sy(), c.sz());
            if (grounded) {
                for (int k = 0; k < 8; k++) {
                    out[i].transformPosition(v.set(k & 1, (k >> 1) & 1, (k >> 2) & 1));
                    min = Math.min(min, v.y);
                }
            }
        }
        if (grounded && out.length > 0) {
            // "air" is not a bone: it is the height of a hop, added after the hooves were set down
            Matrix4f shift = new Matrix4f().translation(0, -min + pose.get("air")[4], 0);
            for (int i = 0; i < out.length; i++) out[i] = new Matrix4f(shift).mul(out[i]);
        }
        return out;
    }
}
