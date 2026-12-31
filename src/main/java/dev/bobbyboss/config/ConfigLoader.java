package dev.bobbyboss.config;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.config.Settings;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/** Adapts config.yml to the validated core settings. */
public final class ConfigLoader {
    private ConfigLoader() {
    }

    public static final int VERSION = 5;
    /** Choices that survive a migration; everything else takes the new defaults. */
    private static final List<String> KEPT = List.of("progression.required-kills", "progression.horse-colors",
            "progression.count-tamed-horses", "progression.worlds", "progression.kill-advancements", "arena", "visuals", "hud", "bedrock",
            "debug");

    /** An older config.yml would pin old balance values, so it is backed up and replaced. */
    public static void migrate(BobbyPlugin plugin) {
        var config = plugin.getConfig();
        if (config.contains("config-version", true) && config.getInt("config-version") >= VERSION) return;
        File file = new File(plugin.getDataFolder(), "config.yml");
        int from = Math.max(1, config.contains("config-version", true) ? config.getInt("config-version") : 1);
        File backup = new File(plugin.getDataFolder(), "config.yml.v" + from + ".bak");
        YamlConfiguration old = YamlConfiguration.loadConfiguration(file);
        try {
            Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            Files.delete(file.toPath());
            // extracted language files would keep outdated texts the same way
            for (String lang : List.of("de_DE", "en_US")) {
                File text = new File(plugin.getDataFolder(), "lang/" + lang + ".yml");
                if (text.exists()) {
                    Files.move(text.toPath(), text.toPath().resolveSibling(lang + ".yml.v" + from + ".bak"),
                            StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Cannot migrate config.yml, keeping it: " + e);
            return;
        }
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        for (var entry : old.getValues(true).entrySet()) {
            String path = entry.getKey();
            boolean kept = KEPT.stream().anyMatch(k -> path.equals(k) || path.startsWith(k + "."));
            // an earlier default is not a choice: replace it, keep one the owner made
            boolean oldDefault = path.equals("progression.horse-colors")
                    && (old.getStringList(path).equals(List.of("DARK_BROWN"))
                    || old.getStringList(path).equals(List.of("BROWN")));
            if (kept && !oldDefault && !(entry.getValue() instanceof ConfigurationSection)) {
                plugin.getConfig().set(path, entry.getValue());
            }
        }
        plugin.saveConfig();
        plugin.getLogger().warning("config.yml was from an older version: new defaults applied, the old file is "
                + backup.getName());
    }

    public static Settings load(BobbyPlugin plugin) {
        Map<String, Object> flat = new LinkedHashMap<>();
        for (var e : plugin.getConfig().getValues(true).entrySet()) {
            if (!(e.getValue() instanceof ConfigurationSection)) flat.put(e.getKey(), e.getValue());
        }
        return new Settings(flat::get, warning -> plugin.getLogger().warning("config.yml: " + warning));
    }
}
