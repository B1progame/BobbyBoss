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
    public AttackType choose(long now, double distance, int phase, boolean targetBehind) {
        return choose(now, distance, phase, targetBehind, false);
    }

    /** crowded: several players hug him, which favours the cyclone. */
    public AttackType choose(long now, double distance, int phase, boolean targetBehind, boolean crowded) {
        Map<AttackType, Integer> options = new EnumMap<>(AttackType.class);
        int total = 0;
        for (AttackType t : AttackType.values()) {
            if (t.weight == 0 || t.minPhase > phase || t == last || !ready(t, now)) continue;
            if (distance < t.minRange || distance > t.maxRange) continue;
            if (t == AttackType.REAR_KICK && !targetBehind) continue;
            int w = t.weight;
            if (t == AttackType.REAR_KICK) w *= 4;
            if (crowded && t == AttackType.CYCLONE) w *= 4;
            if (phase >= 3 && t == AttackType.LEAP) w *= 2;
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
