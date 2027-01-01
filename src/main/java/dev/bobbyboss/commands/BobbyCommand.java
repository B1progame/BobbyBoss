package dev.bobbyboss.commands;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.command.CommandCase;
import dev.bobbyboss.core.progress.ProgressState;
import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ProxiedCommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

/**
 * Two commands for players: /bobby (the chest menu) and /bobby admin (the operator menu). The console
 * has no inventory, so it keeps a few text actions.
 */
public final class BobbyCommand implements TabExecutor, Listener {
    private static final List<String> CONSOLE = List.of("reload", "setkills", "reset", "despawn", "givearmor", "debug");

    private final BobbyPlugin plugin;

    public BobbyCommand(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onTyped(PlayerCommandPreprocessEvent event) {
        String fixed = CommandCase.fix(event.getMessage());
        if (!fixed.equals(event.getMessage())) event.setMessage(fixed);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        CommandSender viewer = sender instanceof ProxiedCommandSender proxy ? proxy.getCallee() : sender;
        boolean admin = args.length > 0 && args[0].equalsIgnoreCase("admin");
        if (admin && !Access.admin(sender)) {
            plugin.lang().send(sender, "cmd.no-permission");
        } else if (viewer instanceof Player p) {
            if (admin) plugin.adminMenu().open(p);
            else plugin.menu().open(p);
        } else if (admin) {
            console(sender, args);
        } else {
            ProgressState state = plugin.store().state();
            plugin.lang().send(sender, "cmd.status", state.kills, plugin.settings().requiredKills,
                    Math.max(0, plugin.settings().requiredKills - state.kills));
        }
        return true;
    }

    private void console(CommandSender sender, String[] args) {
        if (!Access.admin(sender)) return;
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        String value = args.length > 2 ? args[2] : "";
        var actions = plugin.adminActions();
        switch (action) {
            case "reload" -> actions.reload(sender);
            case "setkills" -> {
                try {
                    actions.setKills(sender, Long.parseLong(value));
                } catch (NumberFormatException e) {
                    plugin.lang().send(sender, "cmd.bad-number");
                }
            }
            case "reset" -> {
                if (value.equalsIgnoreCase("confirm")) actions.reset(sender);
                else plugin.lang().send(sender, "cmd.reset-confirm");
            }
            case "despawn" -> actions.despawn(sender);
            case "givearmor" -> actions.giveArmor(sender, Bukkit.getPlayerExact(value));
            case "debug" -> actions.debug().forEach(sender::sendMessage);
            default -> plugin.lang().send(sender, "cmd.console-usage");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!Access.admin(sender)) return List.of();
        List<String> options = List.of();
        if (args.length == 1) options = List.of("admin");
        else if (!(sender instanceof Player) && args.length == 2 && args[0].equalsIgnoreCase("admin")) options = CONSOLE;
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.startsWith(prefix)).toList();
    }
}
