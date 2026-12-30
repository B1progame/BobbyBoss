package dev.bobbyboss.core.progress;

import java.util.Set;

/** Which horse deaths count. An empty world set means every world. */
public record EligibilityRules(Set<String> colors, boolean countTamed, Set<String> worlds) {
    public boolean counts(HorseFacts f) {
        return f.ordinaryHorse() && f.playerKill() && !f.pluginOwned() && colors.contains(f.color())
                && (countTamed || !f.tamed()) && (worlds.isEmpty() || worlds.contains(f.world()));
    }
}
