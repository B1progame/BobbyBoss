package dev.bobbyboss.core.progress;

/** What the listener knows about a dead entity. color is the Horse.Color name. */
public record HorseFacts(boolean ordinaryHorse, String color, boolean tamed, boolean pluginOwned,
                         boolean playerKill, String world) {
}
