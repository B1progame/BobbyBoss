package dev.bobbyboss.armor;

import com.google.gson.Gson;
import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.progress.ProgressState;
import dev.bobbyboss.core.text.Catalog.Language;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.advancement.Advancement;
import org.bukkit.entity.Player;

/**
 * Two vanilla advancements, registered at runtime. A vanilla client cannot translate server keys, so
 * there is one copy per language and each player is given the one for theirs.
 */
public final class Advancements {
    public static final String FOUGHT = "fought";
    public static final String SLAYER = "slayer";

    private final BobbyPlugin plugin;

    public Advancements(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        for (Language language : Language.values()) {
            load(language, FOUGHT);
            load(language, SLAYER);
        }
    }

    private static NamespacedKey key(Language language, String id) {
        return new NamespacedKey("bobbyboss", language.file.toLowerCase(java.util.Locale.ROOT) + "/" + id);
    }

    @SuppressWarnings("deprecation") // the only way to add advancements without a datapack on disk
    private Advancement load(Language language, String id) {
        NamespacedKey key = key(language, id);
        Advancement existing = Bukkit.getAdvancement(key);
        if (existing != null) return existing;
        boolean slayer = id.equals(SLAYER);
        Map<String, Object> display = new LinkedHashMap<>();
        display.put("icon", Map.of("id", slayer ? "minecraft:golden_horse_armor" : "minecraft:saddle"));
        display.put("title", text(language, id + ".title"));
        display.put("description", text(language, id + ".description"));
        display.put("frame", slayer ? "challenge" : "goal");
        display.put("show_toast", true);
        display.put("announce_to_chat", true);
        Map<String, Object> json = new LinkedHashMap<>();
        if (slayer) json.put("parent", key(language, FOUGHT).toString());
        else display.put("background", "minecraft:gui/advancements/backgrounds/husbandry");
        json.put("display", display);
        json.put("criteria", Map.of("done", Map.of("trigger", "minecraft:impossible")));
        try {
            return Bukkit.getUnsafe().loadAdvancement(Key.key(key.getNamespace(), key.getKey()),
                    new Gson().toJson(json), false);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Could not register advancement " + key + ": " + e.getMessage());
            return null;
        }
    }

    private Map<String, String> text(Language language, String key) {
        return Map.of("text", plugin.lang().raw(language, "advancement." + key));
    }

    /** Remembers who earned what, so that somebody who is offline gets it when they join. */
    public void earn(ProgressState state, Set<UUID> participants, List<UUID> winners) {
        for (UUID id : participants) add(state, id, FOUGHT);
        for (UUID id : winners) {
            add(state, id, FOUGHT);
            add(state, id, SLAYER);
        }
    }

    private static void add(ProgressState state, UUID player, String id) {
        var pending = state.pendingAdvancements.computeIfAbsent(player, k -> new java.util.ArrayList<>());
        if (!pending.contains(id)) pending.add(id);
    }

    public void deliver(Player p) {
        ProgressState state = plugin.store().state();
        List<String> pending = state.pendingAdvancements.get(p.getUniqueId());
        if (pending == null) return;
        Language language = plugin.lang().language(p);
        for (String id : List.of(FOUGHT, SLAYER)) { // parent first
            if (!pending.contains(id) || has(p, id)) continue;
            Advancement advancement = load(language, id);
            if (advancement == null) return;
            p.getAdvancementProgress(advancement).awardCriteria("done");
        }
        state.pendingAdvancements.remove(p.getUniqueId());
        plugin.store().save();
    }

    /** Granted once, whichever language the player used back then. */
    private boolean has(Player p, String id) {
        for (Language language : Language.values()) {
            Advancement a = Bukkit.getAdvancement(key(language, id));
            if (a != null && p.getAdvancementProgress(a).isDone()) return true;
        }
        return false;
    }
}
