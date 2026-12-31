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

    /**
     * Labelled test shapes for checking the Bedrock pack: three bars tipped 35 degrees about one axis
     * each, with a white knob on the end that was "up". A Java and a Bedrock screenshot should agree.
     */
    public void calibrate(Player p) {
        var forward = p.getLocation().getDirection().setY(0).normalize();
        var base = p.getLocation().add(forward.clone().multiply(6));
        base.setYaw(0);
        base.setPitch(0);
        var made = new ArrayList<org.bukkit.entity.Entity>();
        String[] names = {"X +35", "Y +35 (and X 90)", "Z +35"};
        for (int i = 0; i < 3; i++) {
            var at = base.clone().add((i - 1) * 3, 1.5, 0);
            var turn = new org.joml.Quaternionf();
            if (i == 0) turn.rotationX((float) Math.toRadians(35));
            if (i == 1) turn.rotationY((float) Math.toRadians(35)).rotateX((float) Math.toRadians(90));
            if (i == 2) turn.rotationZ((float) Math.toRadians(35));
            for (int part = 0; part < 2; part++) {
                var size = part == 0 ? new org.joml.Vector3f(.3f, 1.6f, .3f) : new org.joml.Vector3f(.5f, .3f, .5f);
                var centre = new org.joml.Vector3f(0, part == 0 ? 0 : .95f, 0);
                var offset = turn.transform(centre.sub(size.x / 2, size.y / 2, size.z / 2));
                var material = part == 0 ? org.bukkit.Material.GOLD_BLOCK : org.bukkit.Material.WHITE_CONCRETE;
                made.add(at.getWorld().spawn(at, org.bukkit.entity.BlockDisplay.class, d -> {
                    plugin.tags().mark(d);
                    d.setBlock(material.createBlockData());
                    d.setTransformation(new org.bukkit.util.Transformation(offset, turn, size, new org.joml.Quaternionf()));
                }));
            }
            String name = names[i];
            made.add(at.getWorld().spawn(at.clone().add(0, 1.8, 0), org.bukkit.entity.TextDisplay.class, d -> {
                plugin.tags().mark(d);
                d.text(net.kyori.adventure.text.Component.text(name));
                d.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
            }));
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> made.forEach(org.bukkit.entity.Entity::remove), 20 * 120);
        send(p, "cmd.calibration");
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
