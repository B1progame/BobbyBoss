package dev.bobbyboss.core.combat;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import java.util.function.ToIntFunction;

/** Weighted choice with cooldowns, range bands, phase gates and no immediate repeats. */
public final class AttackSelector {
    private final Map<AttackType, Long> readyAt = new EnumMap<>(AttackType.class);
    private final ToIntFunction<AttackType> cooldowns;
    private final Random random;
    private AttackType last;

    public AttackSelector(ToIntFunction<AttackType> cooldowns, Random random) {
        this.cooldowns = cooldowns;
        this.random = random;
    }

    public boolean ready(AttackType type, long now) {
        return now >= readyAt.getOrDefault(type, 0L);
    }

    public void used(AttackType type, long now) {
        readyAt.put(type, now + cooldowns.applyAsInt(type));
        last = type;
    }

    /** Returns null when nothing is usable (the boss then repositions). */
    /**
     * Returns null when nothing is usable (the boss then repositions). crowded favours the cyclone,
     * high switches to the anti-air kick.
     */
    public AttackType choose(long now, double distance, java.util.Set<AttackType> allowed, boolean targetBehind,
                             boolean crowded, boolean high) {
        if (high && ready(AttackType.SKY_KICK, now)) return AttackType.SKY_KICK;
        Map<AttackType, Integer> options = new EnumMap<>(AttackType.class);
        int total = 0;
        for (AttackType t : allowed) {
            if (t.weight == 0 || t == AttackType.SKY_KICK || t == last || !ready(t, now)) continue;
            if (distance < t.minRange || distance > t.maxRange) continue;
            if (t == AttackType.REAR_KICK && !targetBehind) continue;
            int w = t.weight;
            if (t == AttackType.REAR_KICK) w *= 4;
            if (crowded && t == AttackType.CYCLONE) w *= 4;
            options.put(t, w);
            total += w;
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
