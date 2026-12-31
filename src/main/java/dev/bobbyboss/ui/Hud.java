package dev.bobbyboss.ui;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.progress.EncounterStatus;
import dev.bobbyboss.core.progress.ProgressState;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** The progression boss bar. Fight bars belong to the encounter and take its place. */
public final class Hud implements Listener {
    private final BobbyPlugin plugin;
    private final Map<UUID, BossBar> bars = new HashMap<>();

    public Hud(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    public void refresh() {
        for (Player p : plugin.getServer().getOnlinePlayers()) update(p);
    }

    private void update(Player p) {
        ProgressState state = plugin.store().state();
        UUID id = p.getUniqueId();
        boolean hidden = state.hudHidden.contains(id) == plugin.settings().hudDefault;
        boolean show = !hidden && state.status == EncounterStatus.COLLECTING && !plugin.bosses().fighting(p);
        BossBar bar = bars.get(id);
        if (!show) {
            if (bar != null) p.hideBossBar(bar);
            bars.remove(id);
            return;
        }
        long required = plugin.settings().requiredKills;
        float progress = (float) Math.clamp((double) state.kills / required, 0, 1);
        var name = plugin.lang().get(p, "hud.progress", state.kills, required);
        if (bar == null) {
            bar = BossBar.bossBar(name, progress, BossBar.Color.YELLOW, BossBar.Overlay.NOTCHED_10);
            bars.put(id, bar);
            p.showBossBar(bar);
        } else {
            bar.name(name);
            bar.progress(progress);
        }
    }

    /** hudHidden stores "differs from the server default". */
    public boolean toggle(Player p) {
        var hidden = plugin.store().state().hudHidden;
        if (!hidden.remove(p.getUniqueId())) hidden.add(p.getUniqueId());
        plugin.store().save();
        update(p);
        return visible(p);
    }

    public boolean visible(Player p) {
        return hidden(p) != plugin.settings().hudDefault;
    }

    private boolean hidden(Player p) {
        return plugin.store().state().hudHidden.contains(p.getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.store().state().names.computeIfPresent(event.getPlayer().getUniqueId(),
                (k, v) -> event.getPlayer().getName());
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (event.getPlayer().isOnline()) update(event.getPlayer());
        }, 40);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        bars.remove(event.getPlayer().getUniqueId());
    }

    public void shutdown() {
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            BossBar bar = bars.get(p.getUniqueId());
            if (bar != null) p.hideBossBar(bar);
        }
        bars.clear();
    }
}
