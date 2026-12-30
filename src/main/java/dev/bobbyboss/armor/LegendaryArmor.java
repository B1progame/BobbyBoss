package dev.bobbyboss.armor;

import dev.bobbyboss.BobbyPlugin;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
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
        for (int i = 1; i <= 6; i++) {
            lore.add(plugin.lang().itemText("item.armor.lore" + i)
                    .color(i == 1 || i == 6 ? NamedTextColor.YELLOW : NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(lore);
        meta.setUnbreakable(true);
        // adding any modifier replaces the material's defaults, so golden horse armour's 7 is restored
        boost(meta, Attribute.ARMOR, "armor", 7, AttributeModifier.Operation.ADD_NUMBER);
        boost(meta, Attribute.MOVEMENT_SPEED, "speed", plugin.settings().speedBonus,
                AttributeModifier.Operation.ADD_SCALAR);
        boost(meta, Attribute.JUMP_STRENGTH, "jump", plugin.settings().jumpBonus,
                AttributeModifier.Operation.ADD_NUMBER);
        boost(meta, Attribute.SAFE_FALL_DISTANCE, "fall", plugin.settings().safeFallBonus,
                AttributeModifier.Operation.ADD_NUMBER);
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(plugin.tags().legendaryArmor, PersistentDataType.BYTE, (byte) 1);
        meta.getPersistentDataContainer().set(plugin.tags().armorId, PersistentDataType.STRING, itemId);
        stack.setItemMeta(meta);
        return stack;
    }

    private void boost(ItemMeta meta, Attribute attribute, String name, double amount,
                       AttributeModifier.Operation operation) {
        meta.addAttributeModifier(attribute, new AttributeModifier(new NamespacedKey(plugin, "legendary_" + name),
                amount, operation, EquipmentSlotGroup.BODY));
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
