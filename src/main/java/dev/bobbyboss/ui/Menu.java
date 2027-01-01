package dev.bobbyboss.ui;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.progress.ProgressState;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

/** The /bobby inventory. Every click and drag while it is open is cancelled. */
public final class Menu implements Listener {
    private static final int HUD = 47;
    private static final int NOTIFY = 49;
    private static final int LANGUAGE = 51;
    private static final int[] RANKS = {29, 30, 31, 32, 33, 38, 39, 40, 41, 42};

    private static final class Holder implements Chrome.Framed {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final BobbyPlugin plugin;

    public Menu(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    /** Starts the moving frame of both menus. */
    public static void animate(BobbyPlugin plugin) {
        Chrome.start(plugin);
    }

    public void open(Player p) {
        Holder holder = new Holder();
        holder.inventory = Bukkit.createInventory(holder, 54, plugin.lang().get(p, "gui.title"));
        fill(holder.inventory, p);
        p.openInventory(holder.inventory);
        Chrome.opened(p);
    }

    private void fill(Inventory inv, Player p) {
        var lang = plugin.lang();
        ProgressState state = plugin.store().state();
        long required = plugin.settings().requiredKills;
        ItemStack filler = item(Material.BROWN_STAINED_GLASS_PANE, Component.empty(), List.of());
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, filler);
        inv.setItem(4, item(Material.WRITABLE_BOOK, lang.label(p, "gui.legend"), List.of(
                lang.label(p, "gui.legend1"), lang.label(p, "gui.legend2"), lang.label(p, "gui.legend3"),
                lang.label(p, "gui.credits"))));
        inv.setItem(11, item(Material.GOLD_BLOCK, lang.label(p, "gui.progress"),
                List.of(lang.label(p, "gui.progress-line", state.kills, required),
                        Chrome.bar((double) state.kills / required))));
        long mine = state.contributions.getOrDefault(p.getUniqueId(), 0L);
        long rank = 1 + state.contributions.values().stream().filter(v -> v > mine).count();
        inv.setItem(12, item(Material.IRON_SWORD, lang.label(p, "gui.personal"), List.of(
                lang.label(p, "gui.personal-line", mine),
                lang.label(p, "gui.personal-rank", mine == 0 ? "-" : String.valueOf(rank)),
                lang.label(p, "gui.personal-lifetime", state.lifetime.getOrDefault(p.getUniqueId(), 0L)))));
        inv.setItem(13, item(Material.CLOCK, lang.label(p, "gui.remaining"), List.of(
                lang.label(p, "gui.personal-line", Math.max(0, required - state.kills)))));
        inv.setItem(14, item(Material.NETHER_STAR, lang.label(p, "gui.status"), List.of(
                lang.label(p, "gui.status-" + state.status.name().toLowerCase(Locale.ROOT)))));
        inv.setItem(15, item(Material.GOLDEN_HORSE_ARMOR, lang.label(p, "gui.reward"),
                List.of(lang.label(p, "gui.reward1"), lang.label(p, "gui.reward2"))));
        for (int slot : new int[] {4, 14, 15}) Chrome.glow(inv.getItem(slot));
        var top = state.top(RANKS.length);
        for (int i = 0; i < top.size(); i++) {
            ItemStack head = item(Material.PLAYER_HEAD,
                    lang.label(p, "gui.rank", i + 1, state.names.getOrDefault(top.get(i).getKey(), "?")),
                    List.of(lang.label(p, "gui.rank-line", top.get(i).getValue())));
            SkullMeta skull = (SkullMeta) head.getItemMeta();
            skull.setOwningPlayer(Bukkit.getOfflinePlayer(top.get(i).getKey()));
            head.setItemMeta(skull);
            inv.setItem(RANKS[i], head);
        }
        List<Component> click = List.of(lang.label(p, "gui.click"));
        inv.setItem(HUD, item(Material.COMPASS,
                lang.markup(p, "gui.hud", plugin.hud().visible(p) ? "gui.on" : "gui.off"), click));
        boolean notify = !state.notificationsOff.contains(p.getUniqueId());
        inv.setItem(NOTIFY, item(Material.BELL, lang.markup(p, "gui.notify", notify ? "gui.on" : "gui.off"), click));
        String preference = state.languages.getOrDefault(p.getUniqueId(), "auto");
        inv.setItem(LANGUAGE, item(Material.GLOBE_BANNER_PATTERN, lang.label(p, "gui.language",
                preference.toUpperCase(Locale.ROOT)), click));
        Chrome.paint(inv);
    }

    private static ItemStack item(Material material, Component name, List<Component> lore) {
        if (material == Material.BROWN_STAINED_GLASS_PANE) return Chrome.pane(material);
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(name);
        meta.lore(new ArrayList<>(lore));
        stack.setItemMeta(meta);
        Chrome.plain(stack);
        return stack;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof Holder holder)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != holder.inventory || !(event.getWhoClicked() instanceof Player p)) return;
        ProgressState state = plugin.store().state();
        switch (event.getSlot()) {
            case HUD -> plugin.hud().toggle(p);
            case NOTIFY -> {
                if (!state.notificationsOff.remove(p.getUniqueId())) state.notificationsOff.add(p.getUniqueId());
                plugin.store().save();
            }
            case LANGUAGE -> {
                String now = state.languages.get(p.getUniqueId());
                if (now == null) state.languages.put(p.getUniqueId(), "de");
                else if (now.equals("de")) state.languages.put(p.getUniqueId(), "en");
                else state.languages.remove(p.getUniqueId());
                plugin.store().save();
                plugin.hud().refresh();
            }
            default -> {
                return;
            }
        }
        Chrome.clicked(p);
        fill(holder.inventory, p);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof Holder) event.setCancelled(true);
    }

    public void closeAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof Holder) p.closeInventory();
        }
    }
}
