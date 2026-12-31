package dev.bobbyboss.util;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** Persistent data keys. Every entity the plugin spawns carries {@link #owned}. */
public final class Tags {
    public final NamespacedKey owned;
    public final NamespacedKey legendaryArmor;
    public final NamespacedKey armorId;
    public final NamespacedKey safeSpot;

    public Tags(Plugin plugin) {
        owned = new NamespacedKey(plugin, "owned");
        legendaryArmor = new NamespacedKey(plugin, "legendary_armor");
        armorId = new NamespacedKey(plugin, "armor_id");
        safeSpot = new NamespacedKey(plugin, "safe_spot");
    }

    public void mark(Entity entity) {
        entity.getPersistentDataContainer().set(owned, PersistentDataType.BYTE, (byte) 1);
        entity.setPersistent(false);
    }

    public boolean isOwned(Entity entity) {
        return entity.getPersistentDataContainer().has(owned, PersistentDataType.BYTE);
    }
}
