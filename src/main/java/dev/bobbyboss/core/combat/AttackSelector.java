package dev.bobbyboss.core.combat;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import java.util.function.ToIntFunction;

/** Weighted choice with cooldowns, range bands, phase gates, recent history and a bias to the unseen. */
public final class AttackSelector {
    private final Map<AttackType, Long> readyAt = new EnumMap<>(AttackType.class);
    private final ToIntFunction<AttackType> cooldowns;
    private final Random random;
    /** The last few attacks, newest first: they sit out while anything else is possible. */
    private final java.util.ArrayDeque<AttackType> recent = new java.util.ArrayDeque<>();
    private final Map<AttackType, Long> usedAt = new EnumMap<>(AttackType.class);

    public AttackSelector(ToIntFunction<AttackType> cooldowns, Random random) {
        this.cooldowns = cooldowns;
        this.random = random;
    }

    public boolean ready(AttackType type, long now) {
        return now >= readyAt.getOrDefault(type, 0L);
    }

    public void used(AttackType type, long now) {
        readyAt.put(type, now + cooldowns.applyAsInt(type));
        usedAt.put(type, now);
        recent.remove(type);
        recent.addFirst(type);
        while (recent.size() > 6) recent.removeLast();
    }

    /**
     * Returns null when nothing is usable (the boss then repositions). crowded favours the cyclone,
     * high switches to the anti-air kick.
     */
    public AttackType choose(long now, double distance, java.util.Set<AttackType> allowed, boolean targetBehind,
                             boolean crowded, boolean high) {
        if (high && ready(AttackType.SKY_KICK, now)) return AttackType.SKY_KICK;
        Map<AttackType, Integer> options = new EnumMap<>(AttackType.class);
        int total = 0;
        // skip as much recent history as still leaves a choice, but never repeat the last one
        for (int skip = recent.size(); total == 0 && skip >= Math.min(1, recent.size()); skip--) {
            var sitting = recent.stream().limit(skip).toList();
            for (AttackType t : allowed) {
                if (t.weight == 0 || t == AttackType.SKY_KICK || sitting.contains(t) || !ready(t, now)) continue;
                if (distance < t.minRange || distance > t.maxRange) continue;
                if (t == AttackType.REAR_KICK && !targetBehind) continue;
                // the longer it has not been seen, the likelier it is
                int w = t.weight * (int) (1 + Math.min(4, (now - usedAt.getOrDefault(t, -100_000L)) / 600));
                if (t == AttackType.REAR_KICK) w *= 4;
                if (crowded && t == AttackType.CYCLONE) w *= 4;
                options.put(t, w);
                total += w;
            }
            if (skip == 0) break;
        }
        if (total == 0) return null;
        int roll = random.nextInt(total);
        for (var e : options.entrySet()) {
            roll -= e.getValue();
            if (roll < 0) return e.getKey();
        }
        return null;
    }
}
