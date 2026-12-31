package dev.bobbyboss.core.progress;

import java.util.Set;

/** Which horse deaths count. An empty world set means every world. */
public record EligibilityRules(Set<String> colors, boolean countTamed, Set<String> worlds) {
    public enum Rejection { NOT_A_HORSE, OWN_ENTITY, WORLD, COLOUR, TAMED, NO_PLAYER }

    public boolean counts(HorseFacts f) {
        return rejection(f) == null;
    }

    /** Why a death does not count, or null when it does. The first reason a player can fix wins. */
    public Rejection rejection(HorseFacts f) {
        if (!f.ordinaryHorse()) return Rejection.NOT_A_HORSE;
        if (f.pluginOwned()) return Rejection.OWN_ENTITY;
        if (!worlds.isEmpty() && !worlds.contains(f.world())) return Rejection.WORLD;
        if (!colors.contains(f.color())) return Rejection.COLOUR;
        if (!countTamed && f.tamed()) return Rejection.TAMED;
        if (!f.playerKill()) return Rejection.NO_PLAYER;
        return null;
    }
}
