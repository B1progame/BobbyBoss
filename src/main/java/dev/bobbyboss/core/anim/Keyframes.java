package dev.bobbyboss.core.anim;

import java.util.ArrayList;
import java.util.List;

/** A one-shot (or held) keyframe clip. */
public final class Keyframes implements Animation {
    private record Key(int tick, Pose pose, Ease ease) {
    }

    private final List<Key> keys = new ArrayList<>();

    /** ease shapes the motion arriving at this key. */
    public Keyframes key(int tick, Pose pose, Ease ease) {
        if (!keys.isEmpty() && tick <= keys.getLast().tick) throw new IllegalArgumentException("keys out of order");
        keys.add(new Key(tick, pose, ease));
        return this;
    }

    @Override
    public Pose sample(float tick) {
        if (tick <= keys.getFirst().tick) return keys.getFirst().pose;
        for (int i = 1; i < keys.size(); i++) {
            Key b = keys.get(i);
            if (tick <= b.tick) {
                Key a = keys.get(i - 1);
                return Pose.lerp(a.pose, b.pose, b.ease.apply((tick - a.tick) / (b.tick - a.tick)));
            }
        }
        return keys.getLast().pose;
    }

    @Override
    public int length() {
        return keys.getLast().tick;
    }

    @Override
    public boolean loops() {
        return false;
    }
}
