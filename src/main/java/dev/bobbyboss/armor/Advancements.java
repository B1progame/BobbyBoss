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
 * Vanilla advancements, registered at runtime. A vanilla client cannot translate server keys, so
 * there is one copy per language and each player is given the one for theirs.
 */
public final class Advancements {
    public static final String FOUGHT = "fought";
    public static final String SLAYER = "slayer";
    /**
     * Everyone gets this one silently. Vanilla hides an advancement until a close ancestor is done, so all
     * others hang directly below it: that way the whole list can be seen from the start.
     */
    private static final String ROOT = "root";

    private final BobbyPlugin plugin;

    public Advancements(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    private static final String KILLS = "kills_";

    public void register() {
        for (Language language : Language.values()) {
            load(language, ROOT);
            load(language, FOUGHT);
            load(language, SLAYER);
            for (long n : plugin.settings().killAdvancements) load(language, KILLS + n);
        }
    }

    /** Personal kill tiers. Called on every counted kill and on join, so old saves are caught up. */
    public void kills(Player p) {
        long mine = plugin.store().state().lifetime.getOrDefault(p.getUniqueId(), 0L);
        Language language = plugin.lang().language(p);
        Advancement root = load(language, ROOT);
        if (root != null && !p.getAdvancementProgress(root).isDone()) {
            p.getAdvancementProgress(root).awardCriteria("done");
        }
        for (long n : plugin.settings().killAdvancements) {
            if (n > mine) break;
            String id = KILLS + n;
            if (has(p, id)) continue;
            Advancement advancement = load(language, id);
            if (advancement != null) p.getAdvancementProgress(advancement).awardCriteria("done");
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
        boolean root = id.equals(ROOT);
        boolean slayer = id.equals(SLAYER);
        boolean kills = id.startsWith(KILLS);
        long n = kills ? Long.parseLong(id.substring(KILLS.length())) : 0;
        boolean half = kills && n == plugin.settings().requiredKills / 2;
        String icon = root ? "hay_block" : slayer ? "golden_horse_armor" : !kills ? "saddle" : half ? "golden_apple"
                : n <= 1 ? "wheat" : n < 1000 ? "lead" : n < 2500 ? "iron_horse_armor" : "diamond_horse_armor";
        Map<String, Object> display = new LinkedHashMap<>();
        display.put("icon", Map.of("id", "minecraft:" + icon));
        if (kills) {
            String tier = half ? "half" : n == 1 || n == 100 || n == 1000 || n == 2500 ? String.valueOf(n) : "other";
            display.put("title", text(language, "kills_" + tier + ".title", n));
            display.put("description", text(language, "kills_" + tier + ".description", n));
        } else {
            display.put("title", text(language, id + ".title", 0));
            display.put("description", text(language, id + ".description", 0));
        }
        display.put("frame", slayer || half ? "challenge" : kills ? "task" : "goal");
        display.put("show_toast", !root);
        display.put("announce_to_chat", !root);
        Map<String, Object> json = new LinkedHashMap<>();
        if (!root && load(language, ROOT) != null) json.put("parent", key(language, ROOT).toString());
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

    private Map<String, String> text(Language language, String key, long number) {
        String amount = java.text.NumberFormat.getIntegerInstance(language.locale).format(number);
        return Map.of("text", plugin.lang().raw(language, "advancement." + key).replace("{0}", amount));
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
