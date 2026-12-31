package dev.bobbyboss.bedrock;

import dev.bobbyboss.core.config.Settings;
import java.io.File;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/**
 * Bedrock players (through Geyser) see no display entities, so no boss model and none of the flying
 * props. They get a plain horse in the boss's place and particles where the props are.
 */
public final class Bedrock {
    private static List<Player> viewers = List.of();

    private Bedrock() {
    }

    /**
     * Listed by name in the config, known to Floodgate, or carrying a Floodgate-style id (the upper
     * half is zero). Geyser without Floodgate logs in ordinary Java accounts, which only the list finds.
     */
    public static boolean is(Player p, List<String> names) {
        for (String name : names) {
            if (name.equalsIgnoreCase(p.getName())) return true;
        }
        try {
            Class<?> api = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            return (Boolean) api.getMethod("isFloodgatePlayer", java.util.UUID.class).invoke(instance, p.getUniqueId());
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return p.getUniqueId().getMostSignificantBits() == 0;
        }
    }

    /**
     * Whether Bedrock players can see block displays here: only knowable when Geyser runs as a plugin
     * on this server, where the extension's files are in reach.
     */
    public static boolean displaysWork(Settings.BedrockMode mode, File plugins) {
        return switch (mode) {
            case DISPLAYS -> true;
            case STAND_IN -> false;
            case AUTO -> new File(plugins, "Geyser-Spigot/extensions/geyserdisplayentity/block_meshes.json").isFile();
        };
    }

    /** Who needs the particle stand-ins right now. */
    public static void viewers(List<Player> players) {
        viewers = List.copyOf(players);
    }

    /** Marks where a display entity is for those who cannot see it. */
    public static void marker(Location at, double size) {
        for (Player p : viewers) {
            if (p.isOnline() && p.getWorld().equals(at.getWorld())) {
                double spread = Math.min(2, size) / 4;
                p.spawnParticle(Particle.DUST, at, 6, spread, spread, spread, 0,
                        new Particle.DustOptions(Color.fromRGB(255, 196, 40), 2f));
            }
        }
    }
}
