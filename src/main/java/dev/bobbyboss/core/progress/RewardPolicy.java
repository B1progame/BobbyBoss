package dev.bobbyboss.core.progress;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Who receives a legendary armour. Ties on damage are broken by the lower UUID. */
public enum RewardPolicy {
    TOP_DAMAGE, ALL_PARTICIPANTS, RANDOM, FINAL_BLOW;

    public List<UUID> winners(Map<UUID, Double> damage, UUID finalBlow, long seed) {
        List<UUID> ranked = new ArrayList<>(damage.keySet());
        ranked.sort(Comparator.<UUID>comparingDouble(u -> -damage.get(u)).thenComparing(Comparator.naturalOrder()));
        if (ranked.isEmpty()) return finalBlow == null ? List.of() : List.of(finalBlow);
        return switch (this) {
            case TOP_DAMAGE -> List.of(ranked.getFirst());
            case ALL_PARTICIPANTS -> ranked;
            case RANDOM -> List.of(ranked.get(new Random(seed).nextInt(ranked.size())));
            case FINAL_BLOW -> List.of(finalBlow != null ? finalBlow : ranked.getFirst());
        };
    }
}
