package dev.bobbyboss.ui;

import dev.bobbyboss.BobbyPlugin;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * The look both chest menus share: a dark frame with a golden light running round it, and icons without
 * the game's own stat lines. Plain items and slot updates only, so Java and Bedrock get the same thing.
 */
final class Chrome {
    /** Marks the inventories that are ours. */
    interface Framed extends InventoryHolder {
    }

    /** The edge of a six row chest, clockwise. */
    private static final int[] EDGE = {0, 1, 2, 3, 4, 5, 6, 7, 8, 17, 26, 35, 44, 53, 52, 51, 50, 49, 48, 47, 46, 45,
            36, 27, 18, 9};
    private static int frame;

    private Chrome() {
    }

    /** One timer for every open menu. */
    static void start(BobbyPlugin plugin) {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            frame++;
            for (Player p : Bukkit.getOnlinePlayers()) {
                Inventory top = p.getOpenInventory().getTopInventory();
                if (top.getHolder(false) instanceof Framed) paint(top);
            }
        }, 4, 4);
    }

    static void opened(Player p) {
        p.playSound(p.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, .5f, 1.4f);
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, .8f, .8f);
    }

    static void clicked(Player p) {
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, .5f, 1.5f);
    }

    /** Draws the frame into whatever part of the edge holds no button. */
    static void paint(Inventory inventory) {
        if (inventory.getSize() != 54) return;
        for (int k = 0; k < EDGE.length; k++) {
            int slot = EDGE[k];
            ItemStack there = inventory.getItem(slot);
            if (there != null && !there.getType().name().endsWith("_STAINED_GLASS_PANE")) continue;
            int step = Math.floorMod(k - frame, 13); // two lights, opposite each other
            Material pane = step == 0 ? Material.YELLOW_STAINED_GLASS_PANE
                    : step == 12 ? Material.ORANGE_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE;
            if (there == null || there.getType() != pane) inventory.setItem(slot, pane(pane));
        }
    }

    static ItemStack pane(Material material) {
        ItemStack stack = new ItemStack(material);
        stack.editMeta(meta -> meta.displayName(Component.empty()));
        stack.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().hideTooltip(true).build());
        return stack;
    }

    /** No "+7 attack damage" under a menu button. */
    static void plain(ItemStack stack) {
        stack.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.ATTRIBUTE_MODIFIERS).build());
    }

    static void glow(ItemStack stack) {
        stack.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
    }

    /** A twenty step bar for a share between 0 and 1. */
    static Component bar(double share) {
        int full = (int) Math.floor(Math.clamp(share, 0, 1) * 20);
        return Component.text("|".repeat(full), net.kyori.adventure.text.format.NamedTextColor.GOLD)
                .append(Component.text("|".repeat(20 - full), net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY))
                .append(Component.text(String.format(java.util.Locale.ROOT, "  %.1f%%", share * 100),
                        net.kyori.adventure.text.format.NamedTextColor.GRAY))
                .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false);
    }
}
