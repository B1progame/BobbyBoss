package dev.bobbyboss.armor;

import dev.bobbyboss.BobbyPlugin;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/** The reward item. Identity is the persistent data marker, never name, lore or glint. */
public final class LegendaryArmor {
    private final BobbyPlugin plugin;

    public LegendaryArmor(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    public ItemStack create(String itemId) {
        ItemStack stack = new ItemStack(Material.GOLDEN_HORSE_ARMOR);
        ItemMeta meta = stack.getItemMeta();
        meta.itemName(plugin.lang().itemText("item.armor.name").color(NamedTextColor.GOLD));
        List<Component> lore = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            lore.add(plugin.lang().itemText("item.armor.lore" + i)
                    .color(i == 1 || i == 5 ? NamedTextColor.YELLOW : NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(lore);
        meta.setUnbreakable(true);
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(plugin.tags().legendaryArmor, PersistentDataType.BYTE, (byte) 1);
        meta.getPersistentDataContainer().set(plugin.tags().armorId, PersistentDataType.STRING, itemId);
        stack.setItemMeta(meta);
        return stack;
    }

    public boolean isLegendary(ItemStack stack) {
        return stack != null && stack.getType() == Material.GOLDEN_HORSE_ARMOR && stack.hasItemMeta()
                && stack.getItemMeta().getPersistentDataContainer()
                .has(plugin.tags().legendaryArmor, PersistentDataType.BYTE);
    }

    /** A horse whose real body armour slot holds the genuine item right now. */
    public boolean protects(Entity entity) {
        if (!plugin.settings().armorProtection || !(entity instanceof AbstractHorse horse)) return false;
        var equipment = horse.getEquipment();
        return equipment != null && isLegendary(equipment.getItem(EquipmentSlot.BODY));
    }
}
