package dev.bobbyboss.ui;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.boss.Encounter;
import dev.bobbyboss.commands.Access;
import dev.bobbyboss.commands.AdminActions;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.model.Variant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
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

/** /bobby admin: every admin function as a button. The right to use it is checked again on each click. */
public final class AdminMenu implements Listener {
    /** Seven by four entries a page, inside the frame. */
    private static final int PAGE = 28;

    private enum Screen { MAIN, KILLS, RESET, ATTACKS, ANIMATIONS, MODELS, ARMOUR }

    private static final class Holder implements Chrome.Framed {
        private Inventory inventory;
        private Screen screen;
        private int page;
        private final Consumer<Player>[] actions = actions();

        @SuppressWarnings("unchecked")
        private static Consumer<Player>[] actions() {
            return new Consumer[54];
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final BobbyPlugin plugin;

    public AdminMenu(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p) {
        show(p, Screen.MAIN, 0);
    }

    private void show(Player p, Screen screen, int page) {
        if (!Access.admin(p)) {
            p.closeInventory();
            return;
        }
        Holder h = new Holder();
        h.screen = screen;
        h.page = page;
        h.inventory = Bukkit.createInventory(h, 54, plugin.lang().get(p, "admin.title-"
                + screen.name().toLowerCase(Locale.ROOT)));
        switch (screen) {
            case MAIN -> main(h, p);
            case KILLS -> kills(h, p);
            case RESET -> reset(h, p);
            case ATTACKS -> attacks(h, p);
            case ANIMATIONS -> animations(h, p);
            case MODELS -> models(h, p);
            case ARMOUR -> armour(h, p);
        }
        if (screen != Screen.MAIN) button(h, p, 49, Material.ARROW, "back", q -> show(q, Screen.MAIN, 0));
        Chrome.paint(h.inventory);
        p.openInventory(h.inventory);
        Chrome.opened(p);
    }

    private void main(Holder h, Player p) {
        AdminActions act = plugin.adminActions();
        button(h, p, 10, Material.WOODEN_SWORD, "test", closing(act::test));
        button(h, p, 11, Material.DRAGON_HEAD, "spawn", closing(act::spawnReal));
        button(h, p, 12, Material.BARRIER, "despawn", q -> act.despawn(q));
        button(h, p, 14, Material.GOLD_BLOCK, "kills", q -> show(q, Screen.KILLS, 0));
        button(h, p, 15, Material.TNT, "reset", q -> show(q, Screen.RESET, 0));
        button(h, p, 16, Material.LODESTONE, "arena", q -> act.setArena(q));
        for (int phase = 1; phase <= 8; phase++) {
            int value = phase;
            ItemStack stack = item(Material.BLAZE_POWDER, plugin.lang().label(p, "admin.phase", phase),
                    List.of(plugin.lang().label(p, "admin.phase-lore")));
            stack.setAmount(phase);
            set(h, 18 + phase - 1 + (phase > 4 ? 1 : 0), stack, closing(q -> act.phase(q, value)));
        }
        button(h, p, 29, Material.NETHERITE_AXE, "attacks", q -> show(q, Screen.ATTACKS, 0));
        button(h, p, 30, Material.ARMOR_STAND, "models", q -> show(q, Screen.MODELS, 0));
        button(h, p, 31, Material.CLOCK, "animations", q -> show(q, Screen.ANIMATIONS, 0));
        button(h, p, 32, Material.GOLDEN_HORSE_ARMOR, "armour", q -> show(q, Screen.ARMOUR, 0));
        button(h, p, 33, Material.SPYGLASS, "check", closing(act::check));
        button(h, p, 34, Material.PAINTING, "calibrate", closing(act::calibrate));
        button(h, p, 39, Material.REPEATER, "reload", q -> act.reload(q));
        button(h, p, 40, Material.WATER_BUCKET, "cleanup", q -> act.cleanup(q));
        List<Component> debug = new ArrayList<>();
        for (String line : act.debug()) {
            // long lines are unreadable as one lore row
            for (String part : wrap(line)) debug.add(plain(part, NamedTextColor.GRAY));
        }
        debug.add(plugin.lang().label(p, "admin.debug-lore"));
        set(h, 41, item(Material.COMPARATOR, plugin.lang().label(p, "admin.debug"), debug),
                q -> show(q, Screen.MAIN, 0));
        Encounter fight = plugin.bosses().encounter();
        set(h, 4, item(Material.NETHER_STAR, plugin.lang().label(p, "admin.state"), List.of(
                plugin.lang().label(p, "admin.state-kills", plugin.store().state().kills,
                        plugin.settings().requiredKills),
                plugin.lang().label(p, "gui.status-" + plugin.store().state().status.name().toLowerCase(Locale.ROOT)),
                plugin.lang().label(p, fight == null ? "admin.fight-none" : fight.test ? "admin.fight-test"
                        : "admin.fight-real"))), null);
    }

    private static List<String> wrap(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder row = new StringBuilder();
        for (String word : line.split(" ")) {
            if (row.length() + word.length() > 40) {
                out.add(row.toString().trim());
                row.setLength(0);
            }
            row.append(word).append(' ');
        }
        out.add(row.toString().trim());
        return out;
    }

    private void kills(Holder h, Player p) {
        long required = plugin.settings().requiredKills;
        long[] add = {1, 10, 100, 1000, -1, -10, -100, -1000};
        for (int i = 0; i < add.length; i++) {
            long amount = add[i];
            set(h, (i < 4 ? 10 : 19) + i % 4, item(amount > 0 ? Material.LIME_DYE : Material.RED_DYE,
                    plain((amount > 0 ? "+" : "") + amount, amount > 0 ? NamedTextColor.GREEN : NamedTextColor.RED),
                    List.of()), q -> change(q, plugin.store().state().kills + amount));
        }
        long[] exact = {0, required / 2, required - 1, required};
        for (int i = 0; i < exact.length; i++) {
            long value = exact[i];
            set(h, 28 + i, item(Material.GOLD_INGOT, plugin.lang().label(p, "admin.set", value), i == 3
                            ? List.of(plugin.lang().label(p, "admin.set-goal-lore")) : List.of()),
                    q -> change(q, value));
        }
        set(h, 16, item(Material.NETHER_STAR, plugin.lang().label(p, "admin.state-kills",
                plugin.store().state().kills, required), List.of()), null);
    }

    private void change(Player p, long total) {
        plugin.adminActions().setKills(p, Math.max(0, total));
        show(p, Screen.KILLS, 0);
    }

    private void reset(Holder h, Player p) {
        button(h, p, 20, Material.LIME_CONCRETE, "reset-no", q -> show(q, Screen.MAIN, 0));
        button(h, p, 24, Material.RED_CONCRETE, "reset-yes", q -> {
            plugin.adminActions().reset(q);
            show(q, Screen.MAIN, 0);
        });
    }

    private void attacks(Holder h, Player p) {
        AttackType[] all = AttackType.values();
        paged(h, p, all.length, i -> {
            AttackType type = all[i];
            set(h, inside(i), item(type.owner() == Variant.ORIGINAL ? Material.FIRE_CHARGE : Material.ENDER_PEARL,
                    plain(plugin.lang().plain(p, "name.attack." + type.key()), NamedTextColor.GOLD),
                    List.of(plain(type.name().toLowerCase(Locale.ROOT), NamedTextColor.DARK_GRAY))),
                    closing(q -> plugin.adminActions().attack(q, type)));
        });
    }

    private void animations(Holder h, Player p) {
        Clip[] all = Clip.values();
        paged(h, p, all.length, i -> set(h, inside(i), item(Material.PAPER,
                plain(all[i].name().toLowerCase(Locale.ROOT), NamedTextColor.YELLOW), List.of()),
                closing(q -> plugin.adminActions().animation(q, all[i]))));
    }

    private void models(Holder h, Player p) {
        Variant[] all = Variant.values();
        paged(h, p, all.length, i -> set(h, inside(i), item(Material.ARMOR_STAND,
                plain(all[i].name().toLowerCase(Locale.ROOT), NamedTextColor.YELLOW), List.of()),
                closing(q -> plugin.adminActions().model(q, all[i]))));
    }

    private void armour(Holder h, Player p) {
        List<? extends Player> online = List.copyOf(Bukkit.getOnlinePlayers());
        paged(h, p, online.size(), i -> {
            Player target = online.get(i);
            ItemStack head = item(Material.PLAYER_HEAD, plain(target.getName(), NamedTextColor.GOLD),
                    List.of(plugin.lang().label(p, "admin.give-lore")));
            SkullMeta skull = (SkullMeta) head.getItemMeta();
            skull.setOwningPlayer(target);
            head.setItemMeta(skull);
            set(h, inside(i), head, q -> plugin.adminActions().giveArmor(q, target.isOnline() ? target : null));
        });
    }

    private static int inside(int entry) {
        int n = entry % PAGE;
        return 10 + n / 7 * 9 + n % 7;
    }

    private void paged(Holder h, Player p, int size, java.util.function.IntConsumer entry) {
        for (int i = h.page * PAGE; i < Math.min(size, (h.page + 1) * PAGE); i++) entry.accept(i);
        Screen screen = h.screen;
        int page = h.page;
        if (page > 0) button(h, p, 45, Material.SPECTRAL_ARROW, "previous", q -> show(q, screen, page - 1));
        if ((page + 1) * PAGE < size) button(h, p, 53, Material.SPECTRAL_ARROW, "next", q -> show(q, screen, page + 1));
    }

    /** Closes the menu first, so the admin sees what happens. */
    private static Consumer<Player> closing(Consumer<Player> action) {
        return p -> {
            p.closeInventory();
            action.accept(p);
        };
    }

    private void button(Holder h, Player p, int slot, Material material, String key, Consumer<Player> action) {
        List<Component> lore = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            String line = "admin." + key + ".lore" + i;
            if (!plugin.lang().plain(p, line).equals(line)) lore.add(plugin.lang().label(p, line));
        }
        set(h, slot, item(material, plugin.lang().label(p, "admin." + key + ".name"), lore), action);
    }

    private static void set(Holder h, int slot, ItemStack stack, Consumer<Player> action) {
        h.inventory.setItem(slot, stack);
        h.actions[slot] = action;
    }

    private static Component plain(String text, NamedTextColor colour) {
        return Component.text(text, colour).decoration(TextDecoration.ITALIC, false);
    }

    private static ItemStack item(Material material, Component name, List<Component> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(name);
        meta.lore(new ArrayList<>(lore));
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.values());
        stack.setItemMeta(meta);
        Chrome.plain(stack);
        return stack;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof Holder h)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != h.inventory || !(event.getWhoClicked() instanceof Player p)) return;
        Consumer<Player> action = h.actions[event.getSlot()];
        if (action == null) return;
        // next tick: inventories must not be opened or closed inside the click itself
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline() || p.getOpenInventory().getTopInventory() != h.inventory) return;
            if (!Access.admin(p)) { // the right may have been taken away while the menu was open
                p.closeInventory();
                plugin.lang().send(p, "cmd.no-permission");
                return;
            }
            Chrome.clicked(p);
            action.accept(p);
        });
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
