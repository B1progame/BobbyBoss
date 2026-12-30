package dev.bobbyboss.config;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.config.Settings;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;

/** Adapts config.yml to the validated core settings. */
public final class ConfigLoader {
    private ConfigLoader() {
    }

    public static Settings load(BobbyPlugin plugin) {
        Map<String, Object> flat = new LinkedHashMap<>();
        for (var e : plugin.getConfig().getValues(true).entrySet()) {
            if (!(e.getValue() instanceof ConfigurationSection)) flat.put(e.getKey(), e.getValue());
        }
        return new Settings(flat::get, warning -> plugin.getLogger().warning("config.yml: " + warning));
    }
}
