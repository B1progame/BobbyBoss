package dev.bobbyboss.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.bobbyboss.core.anim.AnimationController;
import dev.bobbyboss.core.anim.Animation;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.anim.Ease;
import dev.bobbyboss.core.anim.Pose;
import dev.bobbyboss.core.anim.Signature;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.model.BossModel;
import dev.bobbyboss.core.model.HorseModel;
import dev.bobbyboss.core.model.Variant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class ModelTest {
    private static final float TOLERANCE = .35f; // pixels
    private static final float SEATED = .9f;

    @Test
    void budgetsAndScaleAreSensible() {
        BossModel full = HorseModel.create(Variant.ORIGINAL);
        int high = full.reduced(2, 130).cubes().size();
        assertTrue(high >= 50 && high <= 130, "high = " + high);
        assertTrue(full.reduced(1, 70).cubes().size() <= 80);
    }

    @Test
    void noPartEverFloats() {
        List<String> failures = new ArrayList<>();
        for (Variant v : Variant.values()) {
            for (BossModel model : List.of(HorseModel.create(v), HorseModel.create(v).reduced(1, 70))) {
                for (Clip clip : Clip.values()) {
                    Animation a = clip.animation();
                    for (int t = 0; t <= a.length(); t++) {
                        int loose = disconnected(model.pose(a.sample(t), true));
                        if (loose >= 0) {
                            failures.add(v + " " + clip + " t=" + t + " cube " + model.cubes().get(loose));
                            break;
                        }
                    }
                }
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void everyAttackHasItsOwnLookAndMotion() {
        var looks = new java.util.HashMap<String, AttackType>();
        var motions = new java.util.HashMap<String, AttackType>();
        for (AttackType type : AttackType.values()) {
            Signature s = Signature.of(type);
            assertNotNull(s, type + " has no signature");
            assertNull(looks.put(s.shape() + " " + s.colour(), type), type + " looks like another attack");
            assertNull(motions.put(s.motion() + " " + s.amplitude() + " " + s.cycles() + " " + s.hit(), type),
                    type + " moves like another attack");
            assertTrue(s.hit() >= 10, type + " gives no time to react");
        }
    }

    /** The signature motions are added on top of attack clips, so they are checked on top of them. */
    @Test
    void signatureMotionsKeepEveryJointSeated() {
        List<String> failures = new ArrayList<>();
        for (Variant v : Variant.values()) {
            BossModel model = HorseModel.create(v).reduced(1, 70);
            for (AttackType type : AttackType.values()) {
                Animation extra = Signature.of(type).flourish();
                for (Clip base : new Clip[] {Clip.IDLE, Clip.SLAM, Clip.NEIGH, Clip.CHARGE_WINDUP, Clip.SPIN}) {
                    for (int t = 0; t <= extra.length(); t += 2) {
                        Pose pose = new Pose().add(base.animation().sample(t))
                                .add(Pose.blend(extra.sample(t), dev.bobbyboss.core.anim.AnimationController.weight(base)));
                        Matrix4f[] parts = model.pose(pose, true);
                        for (var bone : model.bones()) {
                            float depth = seating(model, parts, bone.index(), bone.parent());
                            if (depth < SEATED * .6f && bone.parent() >= 0) {
                                failures.add(v + " " + type + " over " + base + " t=" + t + " " + bone.name() + " " + depth);
                            }
                        }
                    }
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.size() + " loose joints:\n"
                + String.join("\n", failures.subList(0, Math.min(40, failures.size()))));
    }

    /** Touching is not enough: every bone must stay visibly seated in its parent. */
    @Test
    void jointsStaySeatedInEveryClip() {
        List<String> failures = new ArrayList<>();
        for (Variant v : Variant.values()) {
            for (BossModel model : List.of(HorseModel.create(v), HorseModel.create(v).reduced(1, 70))) {
                for (Clip clip : Clip.values()) {
                    Animation a = clip.animation();
                    for (int t = 0; t <= a.length(); t++) {
                        Matrix4f[] parts = model.pose(a.sample(t), true);
                        for (var bone : model.bones()) {
                            float depth = seating(model, parts, bone.index(), bone.parent());
                            if (depth < SEATED) failures.add(v + " " + clip + " t=" + t + " " + bone.name() + " " + depth);
                        }
                    }
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.size() + " loose joints:\n"
                + String.join("\n", failures.subList(0, Math.min(40, failures.size()))));
    }

    /** Deepest overlap between a bone's cubes and its parent's; large when either has no cubes. */
    private static float seating(BossModel model, Matrix4f[] parts, int bone, int parent) {
        float best = -1;
        boolean own = false;
        boolean theirs = false;
        for (int i = 0; i < parts.length; i++) {
            if (model.cubes().get(i).bone() != bone) continue;
            own = true;
            for (int j = 0; j < parts.length; j++) {
                if (model.cubes().get(j).bone() != parent) continue;
                theirs = true;
                best = Math.max(best, penetration(corners(parts[i]), corners(parts[j])));
            }
        }
        return own && theirs ? best : Float.MAX_VALUE;
    }

    /** Smallest overlap along any separating axis; negative when apart. */
    private static float penetration(Vector3f[] a, Vector3f[] b) {
        Vector3f[] ea = edges(a);
        Vector3f[] eb = edges(b);
        List<Vector3f> axes = new ArrayList<>(List.of(ea));
        axes.addAll(List.of(eb));
        for (Vector3f x : ea) {
            for (Vector3f y : eb) axes.add(new Vector3f(x).cross(y));
        }
        float depth = Float.MAX_VALUE;
        for (Vector3f axis : axes) {
            if (axis.lengthSquared() < 1e-6) continue;
            Vector3f n = new Vector3f(axis).normalize();
            float minA = Float.MAX_VALUE, maxA = -Float.MAX_VALUE, minB = Float.MAX_VALUE, maxB = -Float.MAX_VALUE;
            for (Vector3f v : a) {
                minA = Math.min(minA, v.dot(n));
                maxA = Math.max(maxA, v.dot(n));
            }
            for (Vector3f v : b) {
                minB = Math.min(minB, v.dot(n));
                maxB = Math.max(maxB, v.dot(n));
            }
            depth = Math.min(depth, Math.min(maxA - minB, maxB - minA));
        }
        return depth;
    }

    @Test
    void groundedPoseRestsOnTheGroundAndRearingLiftsTheFrontHooves() {
        BossModel m = HorseModel.create(Variant.ORIGINAL);
        Matrix4f[] rear = m.pose(Clip.SLAM.animation().sample(31), true);
        int front = m.boneIndex("front_left_hoof");
        int back = m.boneIndex("rear_left_hoof");
        float frontY = 0;
        float backY = 0;
        float lowest = Float.MAX_VALUE;
        for (int i = 0; i < rear.length; i++) {
            float y = minY(rear[i]);
            lowest = Math.min(lowest, y);
            if (m.cubes().get(i).bone() == front) frontY = y;
            if (m.cubes().get(i).bone() == back) backY = y;
        }
        assertEquals(0, lowest, 1e-3);
        assertTrue(backY < 1.5, "rear hoof should stay planted: " + backY);
        assertTrue(frontY > 14, "front hoof should be high: " + frontY);
    }

    @Test
    void easingAndInterpolation() {
        for (Ease e : Ease.values()) {
            assertEquals(0, e.apply(0), 1e-5);
            assertEquals(1, e.apply(1), 1e-5);
        }
        Pose mid = Pose.lerp(new Pose().rx("body", 10), new Pose().rx("body", 30), .5f);
        assertEquals(20, mid.get("body")[0], 1e-5);
    }

    @Test
    void controllerBlendsInsteadOfSnapping() {
        AnimationController c = new AnimationController();
        c.tick(10);
        c.play(Clip.STAGGER);
        float first = c.tick(1).get("neck")[0];
        float later = c.tick(10).get("neck")[0];
        assertTrue(Math.abs(first) < Math.abs(later));
        c.play(Clip.SLAM);
        c.tick(100);
        assertTrue(c.finished());
    }

    private static float minY(Matrix4f m) {
        float min = Float.MAX_VALUE;
        for (Vector3f v : corners(m)) min = Math.min(min, v.y);
        return min;
    }

    private static Vector3f[] corners(Matrix4f m) {
        Vector3f[] c = new Vector3f[8];
        for (int k = 0; k < 8; k++) c[k] = m.transformPosition(new Vector3f(k & 1, (k >> 1) & 1, (k >> 2) & 1));
        return c;
    }

    /** Index of a cube not connected to the first one, or -1. Uses the separating axis theorem. */
    private static int disconnected(Matrix4f[] parts) {
        Vector3f[][] boxes = new Vector3f[parts.length][];
        for (int i = 0; i < parts.length; i++) boxes[i] = corners(parts[i]);
        boolean[] seen = new boolean[parts.length];
        ArrayDeque<Integer> open = new ArrayDeque<>(List.of(0));
        seen[0] = true;
        while (!open.isEmpty()) {
            int a = open.pop();
            for (int b = 0; b < parts.length; b++) {
                if (!seen[b] && touches(boxes[a], boxes[b])) {
                    seen[b] = true;
                    open.push(b);
                }
            }
        }
        for (int i = 0; i < parts.length; i++) {
            if (!seen[i]) return i;
        }
        return -1;
    }

    private static boolean touches(Vector3f[] a, Vector3f[] b) {
        Vector3f[] ea = edges(a);
        Vector3f[] eb = edges(b);
        List<Vector3f> axes = new ArrayList<>(List.of(ea));
        axes.addAll(List.of(eb));
        for (Vector3f x : ea) {
            for (Vector3f y : eb) axes.add(new Vector3f(x).cross(y));
        }
        for (Vector3f axis : axes) {
            if (axis.lengthSquared() < 1e-6) continue;
            Vector3f n = new Vector3f(axis).normalize();
            float minA = Float.MAX_VALUE, maxA = -Float.MAX_VALUE, minB = Float.MAX_VALUE, maxB = -Float.MAX_VALUE;
            for (Vector3f v : a) {
                minA = Math.min(minA, v.dot(n));
                maxA = Math.max(maxA, v.dot(n));
            }
            for (Vector3f v : b) {
                minB = Math.min(minB, v.dot(n));
                maxB = Math.max(maxB, v.dot(n));
            }
            if (maxA + TOLERANCE < minB || maxB + TOLERANCE < minA) return false;
        }
        return true;
    }

    private static Vector3f[] edges(Vector3f[] c) {
        return new Vector3f[] {new Vector3f(c[1]).sub(c[0]), new Vector3f(c[2]).sub(c[0]), new Vector3f(c[4]).sub(c[0])};
    }
}
