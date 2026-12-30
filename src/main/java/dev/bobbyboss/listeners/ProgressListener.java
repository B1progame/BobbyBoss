package dev.bobbyboss.listeners;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.progress.HorseFacts;
import dev.bobbyboss.core.progress.ProgressState;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

/** Counts eligible clone deaths. */
public final class ProgressListener implements Listener {
    private final BobbyPlugin plugin;

    public ProgressListener(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        if (event.getEntityType() != EntityType.HORSE || !(event.getEntity() instanceof Horse horse)) return;
        Player killer = horse.getKiller();
        if (killer == null) return;
        HorseFacts facts = new HorseFacts(true, horse.getColor().name(), horse.isTamed(),
                plugin.tags().isOwned(horse), true, horse.getWorld().getName());
        if (plugin.settings().eligibility.counts(facts)) {
            count(killer, horse.getUniqueId());
        }
    }

    private void count(Player killer, java.util.UUID horse) {
        ProgressState state = plugin.store().state();
        long required = plugin.settings().requiredKills;
        state.names.put(killer.getUniqueId(), killer.getName());
        var result = state.recordKill(killer.getUniqueId(), horse, required, plugin.settings().milestones);
        if (!result.counted()) return;
        if (!state.notificationsOff.contains(killer.getUniqueId())) {
            plugin.lang().actionBar(killer, "chat.clone-defeated", result.total(), required);
        }
        result.milestones().forEach(this::announce);
        plugin.hud().refresh();
        if (result.reachedGoal()) {
            plugin.store().saveNow();
            for (Player p : plugin.getServer().getOnlinePlayers()) plugin.lang().send(p, "chat.awakening");
            plugin.bosses().requestPendingSoon();
        } else {
            plugin.store().save();
        }
    }

    public void announce(long milestone) {
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (plugin.store().state().notificationsOff.contains(p.getUniqueId())) continue;
            String key = "milestone." + milestone;
            if (plugin.lang().plain(p, key).equals(key)) key = "milestone.other";
            plugin.lang().send(p, key, milestone);
            p.playSound(p.getLocation(), Sound.AMBIENT_CAVE, 0.6f, 0.7f);
        }
    }
}
