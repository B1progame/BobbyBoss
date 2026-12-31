package dev.bobbyboss.core.combat;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Ensures one attack instance hits each player at most once. */
public final class HitTracker {
    private final Set<UUID> hit = new HashSet<>();

    /** Lets a sweeping attack hit again on its next pass. */
    public void clear() {
        hit.clear();
    }

    public boolean first(UUID player) {
        return hit.add(player);
    }
}
