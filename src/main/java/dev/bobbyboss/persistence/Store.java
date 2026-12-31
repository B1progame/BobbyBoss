package dev.bobbyboss.persistence;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.progress.ProgressState;
import dev.bobbyboss.core.progress.StateFile;
import java.io.IOException;

/** Owns the progress state. Kills are batched; rewards and encounter changes are written at once. */
public final class Store {
    private final BobbyPlugin plugin;
    private final StateFile file;
    private ProgressState state = new ProgressState();
    private long sequence;
    private boolean loaded;
    private boolean scheduled;

    public Store(BobbyPlugin plugin) {
        this.plugin = plugin;
        this.file = new StateFile(plugin.getDataFolder().toPath().resolve("state.yml"));
    }

    public void load() throws IOException {
        state = file.load();
        loaded = true;
    }

    public boolean loaded() {
        return loaded;
    }

    public ProgressState state() {
        return state;
    }

    /** Coalesced asynchronous save, about one second later. */
    public void save() {
        if (scheduled) return;
        scheduled = true;
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            scheduled = false;
            String yaml = StateFile.serialise(state);
            long n = ++sequence;
            plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> file.write(yaml, n));
        }, 20);
    }

    /** Synchronous: used before anything that must never happen twice, and on shutdown. */
    public void saveNow() {
        file.write(StateFile.serialise(state), ++sequence);
    }
}
