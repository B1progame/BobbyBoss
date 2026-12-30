package dev.bobbyboss.core.combat;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Ensures one attack instance hits each player at most once. */
public final class HitTracker {
    private final Set<UUID> hit = new HashSet<>();

    public boolean first(UUID player) {
        return hit.add(player);
    }
}
