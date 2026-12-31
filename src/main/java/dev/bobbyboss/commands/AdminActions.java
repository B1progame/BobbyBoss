package dev.bobbyboss.commands;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.boss.BossManager;
import dev.bobbyboss.boss.Encounter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.model.Variant;
import dev.bobbyboss.core.progress.ProgressState;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** What the admin menu and the console can do. Callers have already checked {@link Access}. */
public final class AdminActions {
    private final BobbyPlugin plugin;

    public AdminActions(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    public void test(Player p) {
        switch (plugin.bosses().startTest(p)) {
            case OK -> {
                send(p, "cmd.spawned");
                if (!BossManager.fightable(p)) send(p, "cmd.test-gamemode");
            }
            case PEACEFUL -> send(p, "cmd.peaceful");
            case BUSY -> send(p, "cmd.busy");
            case NO_SPACE -> send(p, "cmd.no-space");
        }
    }

    public void spawnReal(Player p) {
        switch (plugin.bosses().spawnReal(p)) {
            case OK -> send(p, "cmd.real-spawned");
            case BUSY -> send(p, "cmd.busy");
            case PENDING -> send(p, "cmd.real-pending");
            case DONE -> send(p, "cmd.real-done");
            case NO_SPACE -> send(p, "cmd.no-space");
            case PEACEFUL -> send(p, "cmd.peaceful");
        }
    }

    public void despawn(CommandSender sender) {
        send(sender, plugin.bosses().despawn() ? "cmd.despawned" : "cmd.no-fight");
    }

    public void setKills(CommandSender sender, long total) {
        ProgressState state = plugin.store().state();
        if (total < 0 || total > 1_000_000_000L) {
            send(sender, "cmd.bad-number");
            return;
        }
        state.kills = total;
        UUID trigger = sender instanceof Player p ? p.getUniqueId() : null;
        if (state.checkGoal(plugin.settings().requiredKills, trigger)) plugin.bosses().requestPendingSoon();
        plugin.store().saveNow();
        plugin.hud().refresh();
        send(sender, "cmd.kills-set", total);
    }

    public void reset(CommandSender sender) {
        Encounter fight = plugin.bosses().encounter();
        if (fight != null && !fight.test) plugin.bosses().despawn();
        plugin.store().state().reset();
        plugin.store().saveNow();
        plugin.hud().refresh();
        send(sender, "cmd.reset-done");
    }

    public void setArena(Player p) {
        var at = p.getLocation();
        plugin.getConfig().set("arena.world", at.getWorld().getName());
        plugin.getConfig().set("arena.x", at.getBlockX() + .5);
        plugin.getConfig().set("arena.y", at.getBlockY());
        plugin.getConfig().set("arena.z", at.getBlockZ() + .5);
        plugin.saveConfig();
        plugin.reload();
        send(p, "cmd.arena-set");
    }

    public void reload(CommandSender sender) {
        plugin.reload();
        send(sender, "cmd.reloaded");
    }

    public void cleanup(CommandSender sender) {
        if (plugin.bosses().encounter() != null) send(sender, "cmd.busy");
        else send(sender, "cmd.cleaned", plugin.bosses().sweep());
    }

    public void attack(Player p, AttackType type) {
        Encounter fight = plugin.bosses().encounter();
        if (fight == null) {
            send(p, "cmd.no-fight");
        } else if (type.owner() != Variant.ORIGINAL && !fight.alive(type.owner())) {
            send(p, "cmd.attack-noelite");
        } else {
            fight.aim(p, type);
            if (fight.begin(type, p, 1f)) send(p, "cmd.attack-queued", type.key());
            else send(p, "cmd.attack-busy");
        }
    }

    public void phase(Player p, int phase) {
        Encounter fight = plugin.bosses().encounter();
        if (fight == null) send(p, "cmd.no-fight");
        else {
            fight.forcePhase(phase);
            send(p, "cmd.phase-set", phase);
        }
    }

    public void model(Player p, Variant variant) {
        plugin.bosses().preview(p, variant, Clip.IDLE);
        send(p, "cmd.preview", variant.name());
    }

    public void animation(Player p, Clip clip) {
        plugin.bosses().preview(p, Variant.ORIGINAL, clip);
        send(p, "cmd.preview", clip.name());
    }

    /** Would the horse the admin is looking at count? */
    public void check(Player p) {
        if (!(p.getTargetEntity(10) instanceof org.bukkit.entity.Horse horse)) {
            send(p, "cmd.check-none");
            return;
        }
        var rejection = plugin.settings().eligibility.rejection(plugin.progress().facts(horse, true));
        send(p, "cmd.check-facts",
                plugin.lang().plain(p, "name.colour." + horse.getColor().name().toLowerCase(Locale.ROOT)),
                plugin.lang().plain(p, horse.isTamed() ? "gui.yes" : "gui.no"), horse.getWorld().getName());
        if (rejection == null) send(p, "cmd.check-counts");
        else send(p, "chat.ignored-" + rejection.name().toLowerCase(Locale.ROOT).replace('_', '-'),
                plugin.progress().colours(p));
    }

    public List<String> debug() {
        ProgressState state = plugin.store().state();
        Encounter fight = plugin.bosses().encounter();
        int owned = (int) Bukkit.getWorlds().stream().flatMap(w -> w.getEntities().stream())
                .filter(plugin.tags()::isOwned).count();
        List<String> lines = new ArrayList<>();
        lines.add(String.format(Locale.ROOT, "kills=%d status=%s drops=%d ownedEntities=%d mspt=%.1f",
                state.kills, state.status, state.drops.size(), owned, Bukkit.getAverageTickTime()));
        if (fight != null) lines.add(fight.debug());
        return lines;
    }

    public void giveArmor(CommandSender sender, Player target) {
        if (target == null) send(sender, "cmd.no-player");
        else if (target.getInventory().firstEmpty() < 0) send(sender, "cmd.inventory-full");
        else {
            target.getInventory().addItem(plugin.armor().create(UUID.randomUUID().toString()));
            send(sender, "cmd.armor-given", target.getName());
        }
    }

    private void send(CommandSender sender, String key, Object... args) {
        plugin.lang().send(sender, key, args);
    }
}
