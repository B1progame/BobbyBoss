package dev.bobbyboss.armor;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.progress.Drop;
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

    /** A drop winner meaning "whoever takes it", for a death that nobody at all was around for. */
    public static final UUID ANYONE = new UUID(0, 0);

    /**
     * A real Bobby died: completes the cycle and lays the armour where he fell. Returns false if this
     * encounter cannot complete the cycle (already rewarded, or progress was reset while he lived).
     */
    public boolean grant(String encounterId, Map<UUID, Double> damage, UUID finalBlow, UUID fallback, Location spot) {
        ProgressState state = plugin.store().state();
        List<UUID> winners = winners(encounterId, damage, finalBlow, fallback, spot);
        var known = state.drops.stream().map(d -> d.item).collect(java.util.stream.Collectors.toSet());
        if (!state.completeEncounter(encounterId, winners, plugin.settings().repeatable)) return false;
        var participants = damage.entrySet().stream().filter(e -> e.getValue() > 0).map(Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toSet());
        advancements.earn(state, participants, winners.stream().filter(w -> !w.equals(ANYONE)).toList());
        Location safe = RewardDrops.safeSpot(spot);
        state.dropAt(winners, safe.getWorld().getName(), safe.getX(), safe.getY(), safe.getZ());
        plugin.store().saveNow();
        // the reveal waits until he has finished collapsing
        for (var drop : state.drops) {
            if (!drop.revealed && !known.contains(drop.item)) plugin.drops().announce(drop, 160);
        }
        for (UUID id : damage.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) extras(p);
        }
        tell(winners);
        deliverAll();
        Bukkit.getOnlinePlayers().forEach(advancements::deliver);
        return true;
    }

    /** Armour only: no counter, cycle, advancements, experience or commands. */
    public void dropOnly(String encounterId, Map<UUID, Double> damage, UUID finalBlow, UUID fallback, Location spot) {
        ProgressState state = plugin.store().state();
        List<UUID> winners = winners(encounterId, damage, finalBlow, fallback, spot);
        Location safe = RewardDrops.safeSpot(spot);
        // beside, not inside, armours still lying there
        for (int i = 1; i <= 8 && occupied(state, safe); i++) {
            double a = i * Math.PI / 3;
            safe = RewardDrops.safeSpot(spot.clone().add(Math.cos(a) * 3, 0, Math.sin(a) * 3));
        }
        var made = new java.util.ArrayList<Drop>();
        for (int i = 0; i < winners.size(); i++) {
            made.add(new Drop(UUID.randomUUID().toString(), winners.get(i), safe.getWorld().getName(),
                    safe.getX() + i * 2, safe.getY(), safe.getZ()));
        }
        state.drops.addAll(made);
        plugin.store().saveNow();
        made.forEach(d -> plugin.drops().announce(d, 160));
        tell(winners);
    }

    private static boolean occupied(ProgressState state, Location at) {
        return state.drops.stream().anyMatch(d -> d.world.equals(at.getWorld().getName())
                && Math.hypot(d.x - at.getX(), d.z - at.getZ()) < 2.5 && Math.abs(d.y - at.getY()) < 3);
    }

    /** Never empty: the configured policy, else the killer, the one who called him, or whoever is nearest. */
    private List<UUID> winners(String encounterId, Map<UUID, Double> damage, UUID finalBlow, UUID fallback,
                               Location spot) {
        List<UUID> winners = plugin.settings().rewardPolicy.winners(damage, finalBlow, encounterId.hashCode());
        if (!winners.isEmpty()) return winners;
        Player nearest = spot.getWorld().getPlayers().stream().min(java.util.Comparator
                .comparingDouble((Player p) -> p.getLocation().distanceSquared(spot))).orElse(null);
        UUID chosen = fallback != null ? fallback : nearest != null ? nearest.getUniqueId() : ANYONE;
        plugin.getLogger().info("No recorded damage on Bobby; the armour goes to "
                + (chosen.equals(ANYONE) ? "whoever takes it" : chosen.toString()));
        return List.of(chosen);
    }

    private void tell(List<UUID> winners) {
        for (UUID id : winners) {
            if (id.equals(ANYONE)) continue;
            // a fighter who never killed a counting horse is only known if online
            Player winner = Bukkit.getPlayer(id);
            String name = winner != null ? winner.getName() : plugin.store().state().names.getOrDefault(id, "?");
            if (winner != null) plugin.store().state().names.put(id, winner.getName());
            for (Player online : Bukkit.getOnlinePlayers()) plugin.lang().send(online, "chat.winner", name);
        }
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
