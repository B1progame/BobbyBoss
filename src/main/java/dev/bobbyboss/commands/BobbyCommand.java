package dev.bobbyboss.commands;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.boss.BossManager;
import dev.bobbyboss.boss.Encounter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.model.Variant;
import dev.bobbyboss.core.progress.ProgressState;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

public final class BobbyCommand implements TabExecutor {
    private static final List<String> PLAYER = List.of("status", "stats", "top", "hud", "language", "about");
    private static final List<String> ADMIN = List.of("spawn", "test", "despawn", "setkills", "addkills", "reset",
            "setarena", "reload", "cleanup", "attack", "phase", "model", "animation", "debug", "givearmor", "check");

    private final BobbyPlugin plugin;

    public BobbyCommand(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("bobby.use")) {
            send(sender, "cmd.no-permission");
            return true;
        }
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        ProgressState state = plugin.store().state();
        long required = plugin.settings().requiredKills;
        switch (sub) {
            case "" -> player(sender, p -> plugin.menu().open(p));
            case "status" -> {
                send(sender, "cmd.status", state.kills, required, Math.max(0, required - state.kills));
                send(sender, "gui.status-" + state.status.name().toLowerCase(Locale.ROOT));
            }
            case "stats" -> player(sender, p -> {
                long mine = state.contributions.getOrDefault(p.getUniqueId(), 0L);
                long rank = mine == 0 ? 0 : 1 + state.contributions.values().stream().filter(v -> v > mine).count();
                send(p, "cmd.stats", mine, rank == 0 ? "-" : rank);
            });
            case "top" -> {
                send(sender, "cmd.top-header");
                var top = state.top(10);
                if (top.isEmpty()) send(sender, "cmd.top-empty");
                for (int i = 0; i < top.size(); i++) {
                    send(sender, "cmd.top-line", i + 1, state.names.getOrDefault(top.get(i).getKey(), "?"),
                            top.get(i).getValue());
                }
            }
            case "hud" -> player(sender, p -> send(p, "cmd.hud",
                    plugin.lang().plain(p, plugin.hud().toggle(p) ? "gui.on" : "gui.off").replaceAll("<[^>]+>", "")));
            case "language" -> player(sender, p -> language(p, args));
            case "about" -> send(sender, "cmd.about");
            case "admin" -> admin(sender, args);
            default -> send(sender, "cmd.usage");
        }
        return true;
    }

    private void language(Player p, String[] args) {
        String choice = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        var languages = plugin.store().state().languages;
        switch (choice) {
            case "de", "en" -> languages.put(p.getUniqueId(), choice);
            case "auto" -> languages.remove(p.getUniqueId());
            default -> {
                send(p, "cmd.usage");
                return;
            }
        }
        plugin.store().save();
        plugin.hud().refresh();
        send(p, "cmd.language", choice.equals("auto") ? plugin.lang().plain(p, "cmd.language-auto")
                : choice.toUpperCase(Locale.ROOT));
    }

    private void admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("bobby.admin")) {
            send(sender, "cmd.no-permission");
            return;
        }
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        String value = args.length > 2 ? args[2] : "";
        BossManager bosses = plugin.bosses();
        Encounter fight = bosses.encounter();
        ProgressState state = plugin.store().state();
        switch (action) {
            case "spawn", "test" -> player(sender, p -> {
                switch (bosses.startTest(p)) {
                    case OK -> {
                        send(p, "cmd.spawned");
                        if (!BossManager.fightable(p)) send(p, "cmd.test-gamemode");
                    }
                    case PEACEFUL -> send(p, "cmd.peaceful");
                    case BUSY -> send(p, "cmd.busy");
                    case NO_SPACE -> send(p, "cmd.no-space");
                }
            });
            case "despawn" -> send(sender, bosses.despawn() ? "cmd.despawned" : "cmd.no-fight");
            case "setkills", "addkills" -> kills(sender, action.equals("addkills"), value);
            case "reset" -> {
                if (!value.equalsIgnoreCase("confirm")) {
                    send(sender, "cmd.reset-confirm");
                    return;
                }
                if (fight != null && !fight.test) bosses.despawn();
                state.reset();
                plugin.store().saveNow();
                plugin.hud().refresh();
                send(sender, "cmd.reset-done");
            }
            case "setarena" -> player(sender, p -> {
                var at = p.getLocation();
                plugin.getConfig().set("arena.world", at.getWorld().getName());
                plugin.getConfig().set("arena.x", at.getBlockX() + .5);
                plugin.getConfig().set("arena.y", at.getBlockY());
                plugin.getConfig().set("arena.z", at.getBlockZ() + .5);
                plugin.saveConfig();
                plugin.reload();
                send(p, "cmd.arena-set");
            });
            case "reload" -> {
                plugin.reload();
                send(sender, "cmd.reloaded");
            }
            case "cleanup" -> {
                if (fight != null) send(sender, "cmd.busy");
                else send(sender, "cmd.cleaned", bosses.sweep());
            }
            case "attack" -> attack(sender, fight, value);
            case "phase" -> {
                int phase = value.matches("[1-8]") ? Integer.parseInt(value) : 0;
                if (fight == null) send(sender, "cmd.no-fight");
                else if (phase == 0) send(sender, "cmd.bad-number");
                else {
                    fight.forcePhase(phase);
                    send(sender, "cmd.phase-set", phase);
                }
            }
            case "model" -> player(sender, p -> {
                Variant v = value.isEmpty() ? Variant.ORIGINAL : parse(Variant.class, value);
                if (v == null) send(p, "cmd.unknown", value);
                else {
                    bosses.preview(p, v, Clip.IDLE);
                    send(p, "cmd.preview", v.name());
                }
            });
            case "animation" -> player(sender, p -> {
                Clip clip = parse(Clip.class, value);
                if (clip == null) send(p, "cmd.unknown", value);
                else {
                    bosses.preview(p, Variant.ORIGINAL, clip);
                    send(p, "cmd.preview", clip.name());
                }
            });
            case "check" -> player(sender, this::check);
            case "debug" -> {
                int owned = (int) Bukkit.getWorlds().stream().flatMap(w -> w.getEntities().stream())
                        .filter(plugin.tags()::isOwned).count();
                sender.sendMessage(String.format(Locale.ROOT, "kills=%d status=%s ownedEntities=%d mspt=%.1f",
                        state.kills, state.status, owned, Bukkit.getAverageTickTime()));
                if (fight != null) sender.sendMessage(fight.debug());
            }
            case "givearmor" -> {
                Player target = Bukkit.getPlayerExact(value);
                if (target == null) send(sender, "cmd.no-player");
                else if (target.getInventory().firstEmpty() < 0) send(sender, "cmd.inventory-full");
                else {
                    target.getInventory().addItem(plugin.armor().create(java.util.UUID.randomUUID().toString()));
                    send(sender, "cmd.armor-given", target.getName());
                }
            }
            default -> send(sender, "cmd.admin-usage");
        }
    }

    /** Would the horse the admin is looking at count? */
    private void check(Player p) {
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

    private void kills(CommandSender sender, boolean add, String value) {
        long amount;
        try {
            amount = Long.parseLong(value);
        } catch (NumberFormatException e) {
            send(sender, "cmd.bad-number");
            return;
        }
        ProgressState state = plugin.store().state();
        long total = add ? state.kills + amount : amount;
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

    private void attack(CommandSender sender, Encounter fight, String value) {
        AttackType type = parse(AttackType.class, value);
        if (fight == null) {
            send(sender, "cmd.no-fight");
            return;
        }
        if (type == null) {
            send(sender, "cmd.unknown", value);
            return;
        }
        if (type.owner() != dev.bobbyboss.core.model.Variant.ORIGINAL && !fight.alive(type.owner())) {
            send(sender, "cmd.attack-noelite");
            return;
        }
        Player target = sender instanceof Player p ? p : fight.targets().stream().findFirst().orElse(null);
        if (target != null) fight.aim(target, type);
        if (target != null && fight.begin(type, target, 1f)) send(sender, "cmd.attack-queued", type.key());
        else send(sender, "cmd.attack-busy");
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value) {
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void player(CommandSender sender, java.util.function.Consumer<Player> action) {
        if (sender instanceof Player p) action.accept(p);
        else send(sender, "cmd.player-only");
    }

    private void send(CommandSender sender, String key, Object... args) {
        plugin.lang().send(sender, key, args);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        boolean admin = sender.hasPermission("bobby.admin");
        Stream<String> options = Stream.empty();
        if (args.length == 1) {
            options = admin ? Stream.concat(PLAYER.stream(), Stream.of("admin")) : PLAYER.stream();
        } else if (args.length == 2 && args[0].equalsIgnoreCase("language")) {
            options = Stream.of("de", "en", "auto");
        } else if (args.length == 2 && admin && args[0].equalsIgnoreCase("admin")) {
            options = ADMIN.stream();
        } else if (args.length == 3 && admin && args[0].equalsIgnoreCase("admin")) {
            options = switch (args[1].toLowerCase(Locale.ROOT)) {
                case "attack" -> names(AttackType.values());
                case "animation" -> names(Clip.values());
                case "model" -> names(Variant.values());
                case "phase" -> Stream.of("1", "2", "3", "4", "5", "6", "7", "8");
                case "reset" -> Stream.of("confirm");
                case "givearmor" -> Bukkit.getOnlinePlayers().stream().map(Player::getName);
                default -> Stream.empty();
            };
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.filter(o -> o.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }

    private static Stream<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(v -> v.name().toLowerCase(Locale.ROOT));
    }
}
