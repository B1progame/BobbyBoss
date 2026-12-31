package dev.bobbyboss.listeners;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.progress.EligibilityRules.Rejection;
import dev.bobbyboss.core.progress.HorseFacts;
import dev.bobbyboss.core.progress.ProgressState;
import java.util.Locale;
import java.util.stream.Collectors;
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
        HorseFacts facts = facts(horse, killer != null);
        var rejection = plugin.settings().eligibility.rejection(facts);
        if (rejection == null) {
            count(killer, horse.getUniqueId());
        } else if (killer != null) {
            explain(killer, rejection);
        } else if (rejection == Rejection.NO_PLAYER) {
            // fire, fall or a mob finished it: tell whoever stands next to it
            horse.getLocation().getNearbyPlayers(8).forEach(p -> explain(p, rejection));
        }
    }

    public HorseFacts facts(Horse horse, boolean playerKill) {
        return new HorseFacts(true, horse.getColor().name(), horse.isTamed(), plugin.tags().isOwned(horse),
                playerKill, horse.getWorld().getName());
    }

    private void explain(Player p, Rejection rejection) {
        if (rejection == Rejection.OWN_ENTITY || rejection == Rejection.NOT_A_HORSE
                || plugin.store().state().notificationsOff.contains(p.getUniqueId())) {
            return;
        }
        String key = "chat.ignored-" + rejection.name().toLowerCase(Locale.ROOT).replace('_', '-');
        plugin.lang().send(p, key, colours(p));
    }

    /** The counting colours in the player's language. */
    public String colours(Player p) {
        return plugin.settings().eligibility.colors().stream()
                .map(c -> plugin.lang().plain(p, "name.colour." + c.toLowerCase(Locale.ROOT)))
                .collect(Collectors.joining(", "));
    }

    private void count(Player killer, java.util.UUID horse) {
        ProgressState state = plugin.store().state();
        long required = plugin.settings().requiredKills;
        state.names.put(killer.getUniqueId(), killer.getName());
        var result = state.recordKill(killer.getUniqueId(), horse, required, plugin.settings().milestones);
        if (!result.counted()) return;
        plugin.rewards().advancements().kills(killer);
        if (!state.notificationsOff.contains(killer.getUniqueId())) {
            var locale = plugin.lang().language(killer) == dev.bobbyboss.core.text.Catalog.Language.DE
                    ? Locale.GERMANY : Locale.US;
            var number = java.text.NumberFormat.getIntegerInstance(locale);
            plugin.lang().send(killer, "chat.clone-defeated", number.format(result.total()), number.format(required),
                    String.format(locale, "%.2f", result.total() * 100.0 / required),
                    number.format(state.contributions.getOrDefault(killer.getUniqueId(), 0L)));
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
