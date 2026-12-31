package dev.bobbyboss.commands;

import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.ProxiedCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.minecart.CommandMinecart;

/** Who may administer Bobby: the console, operators, and players a permission plugin granted bobby.admin. */
public final class Access {
    private Access() {
    }

    public static boolean admin(CommandSender sender) {
        // /execute: whoever typed it and whoever it runs as both need the right
        if (sender instanceof ProxiedCommandSender proxy) return admin(proxy.getCaller()) && admin(proxy.getCallee());
        // never command blocks or command minecarts: anyone who can reach a button could press it
        if (sender instanceof BlockCommandSender || sender instanceof CommandMinecart) return false;
        if (sender instanceof ConsoleCommandSender || sender instanceof RemoteConsoleCommandSender) return true;
        // the node defaults to false, so only an explicit grant makes hasPermission true for a non-operator
        return sender instanceof Player p && (p.isOp() || p.hasPermission("bobby.admin"));
    }
}
