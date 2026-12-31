package dev.bobbyboss.core.combat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Caps one hit and, with a token bucket per player, sustained damage per second. Stops mace
 * smashes and stacked bursts from deleting the boss.
 */
public final class DamageLimiter {
    private record Bucket(double tokens, long tick) {
    }

    private final double maxHit;
    private final double perSecond;
    private final Map<UUID, Bucket> buckets = new HashMap<>();

    public DamageLimiter(double maxHit, double perSecond) {
        this.maxHit = maxHit;
        this.perSecond = perSecond;
    }

    public double allow(UUID player, double amount, long tick) {
        if (!(amount > 0)) return 0;
        // the bucket holds one full hit, so a single strong blow after a pause is never trimmed twice
        double capacity = Math.max(maxHit, perSecond);
        Bucket b = buckets.getOrDefault(player, new Bucket(capacity, tick));
        double tokens = Math.min(capacity, b.tokens() + Math.max(0, tick - b.tick()) * perSecond / 20);
        double allowed = Math.min(Math.min(amount, maxHit), tokens);
        buckets.put(player, new Bucket(tokens - allowed, tick));
        return allowed;
    }
}
