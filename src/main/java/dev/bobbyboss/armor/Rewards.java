package dev.bobbyboss.armor;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.progress.ProgressState;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

/** Hands out rewards at most once: the decision and each removal are on disk before the item. */
public final class Rewards implements Listener {
    private final BobbyPlugin plugin;

    private final Advancements advancements;

    public Rewards(BobbyPlugin plugin) {
        this.plugin = plugin;
        this.advancements = new Advancements(plugin);
        advancements.register();
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getOnlinePlayers().forEach(advancements::kills));
    }

    public Advancements advancements() {
        return advancements;
    }

    /** test fights have no encounter state to complete, only a reward to record. */
    /** spot is where the armour appears; null hands it out to the inventory instead. */
    public void grant(String encounterId, Map<UUID, Double> damage, UUID finalBlow, Location spot) {
        ProgressState state = plugin.store().state();
        List<UUID> winners = plugin.settings().rewardPolicy.winners(damage, finalBlow, encounterId.hashCode());
        var known = state.drops.stream().map(d -> d.item).collect(java.util.stream.Collectors.toSet());
        if (!state.completeEncounter(encounterId, winners, plugin.settings().repeatable)) return;
        if (winners.isEmpty()) plugin.getLogger().warning("Bobby fell without a recorded fighter: no armour to give.");
        var participants = damage.entrySet().stream().filter(e -> e.getValue() > 0).map(Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toSet());
        advancements.earn(state, participants, winners);
        if (spot != null) {
            Location safe = RewardDrops.safeSpot(spot);
            state.dropAt(winners, safe.getWorld().getName(), safe.getX(), safe.getY(), safe.getZ());
        }
        plugin.store().saveNow();
        // the reveal waits until he has finished collapsing
        for (var drop : state.drops) {
            if (!drop.revealed && !known.contains(drop.item)) plugin.drops().announce(drop, 160);
        }
        for (UUID id : damage.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) extras(p);
        }
        for (UUID id : winners) {
            // a fighter who never killed a counting horse is only known if online
            Player winner = Bukkit.getPlayer(id);
            String name = winner != null ? winner.getName() : state.names.getOrDefault(id, "?");
            for (Player online : Bukkit.getOnlinePlayers()) plugin.lang().send(online, "chat.winner", name);
        }
        deliverAll();
        Bukkit.getOnlinePlayers().forEach(advancements::deliver);
    }

    private void extras(Player p) {
        p.giveExp(plugin.settings().rewardExperience);
        for (var item : plugin.settings().rewardItems) {
            Material material = Material.matchMaterial(item.material());
            if (material == null || !material.isItem()) {
                plugin.getLogger().warning("reward.items: unknown item " + item.material());
                continue;
            }
            p.getInventory().addItem(new ItemStack(material, item.amount())).values()
                    .forEach(left -> p.getWorld().dropItem(p.getLocation(), left));
        }
        for (String command : plugin.settings().rewardCommands) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", p.getName()));
        }
    }

    public void deliverAll() {
        for (Player p : Bukkit.getOnlinePlayers()) deliver(p);
    }

    private void deliver(Player p) {
        ProgressState state = plugin.store().state();
        List<String> pending = state.pendingArmor.get(p.getUniqueId());
        if (pending == null || p.isDead()) return;
        while (!pending.isEmpty() && p.getInventory().firstEmpty() >= 0) {
            String itemId = pending.removeFirst();
            if (pending.isEmpty()) state.pendingArmor.remove(p.getUniqueId());
            plugin.store().saveNow(); // at most once, even if the server dies right here
            p.getInventory().addItem(plugin.armor().create(itemId));
            plugin.lang().send(p, "chat.armor-received");
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline()) return;
            deliver(p);
            advancements.deliver(p);
            advancements.kills(p);
            if (plugin.store().state().pendingArmor.containsKey(p.getUniqueId())) {
                plugin.lang().send(p, "chat.armor-waiting");
            }
        }, 60);
    }
}
