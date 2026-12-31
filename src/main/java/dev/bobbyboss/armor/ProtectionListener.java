package dev.bobbyboss.armor;

import dev.bobbyboss.BobbyPlugin;
import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockCookEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * Damage immunity and void rescue. Nothing is written to the horse's invulnerability flag, so
 * removing the armour restores normal behaviour at once.
 */
public final class ProtectionListener implements Listener {
    private static final int RESCUE_COOLDOWN = 60;

    private final BobbyPlugin plugin;
    private final Set<UUID> tracked = new HashSet<>();
    private final Map<UUID, Long> lastEffect = new HashMap<>();
    private final Map<UUID, Long> lastRescue = new HashMap<>();
    private long now;

    public ProtectionListener(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (!plugin.armor().protects(entity)) return;
        // /kill and similar administrative removal stays possible
        if (event.getCause() == EntityDamageEvent.DamageCause.KILL) return;
        event.setCancelled(true);
        entity.setFireTicks(0);
        entity.setFreezeTicks(0);
        tracked.add(entity.getUniqueId());
        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            rescue((AbstractHorse) entity);
        } else if (plugin.settings().armorEffects && now - lastEffect.getOrDefault(entity.getUniqueId(), -100L) >= 20) {
            lastEffect.put(entity.getUniqueId(), now);
            Location at = entity.getLocation().add(0, 1, 0);
            entity.getWorld().spawnParticle(Particle.WAX_ON, at, 14, .6, .6, .6, 0);
            entity.getWorld().playSound(at, Sound.ITEM_SHIELD_BLOCK, .6f, 1.5f);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCombust(EntityCombustEvent event) {
        if (plugin.armor().protects(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEffect(EntityPotionEffectEvent event) {
        var effect = event.getNewEffect();
        if (effect == null || !plugin.armor().protects(event.getEntity())) return;
        PotionEffectType type = effect.getType();
        if (type.equals(PotionEffectType.POISON) || type.equals(PotionEffectType.WITHER)) event.setCancelled(true);
    }

    /** Smelting would turn the reward into a gold nugget. */
    @EventHandler(ignoreCancelled = true)
    public void onCook(BlockCookEvent event) {
        if (plugin.armor().isLegendary(event.getSource())) event.setCancelled(true);
    }

    @EventHandler
    public void onEquip(EntityEquipmentChangedEvent event) {
        if (event.getEntity() instanceof AbstractHorse horse) check(horse);
    }

    @EventHandler
    public void onLoad(EntitiesLoadEvent event) {
        for (Entity e : event.getEntities()) {
            if (e instanceof AbstractHorse horse) check(horse);
        }
    }

    public void scanLoaded() {
        for (World world : Bukkit.getWorlds()) {
            for (AbstractHorse horse : world.getEntitiesByClass(AbstractHorse.class)) check(horse);
        }
    }

    private void check(AbstractHorse horse) {
        if (plugin.armor().protects(horse)) tracked.add(horse.getUniqueId());
    }

    /*
     * Vanilla Frost Walker only runs from a player's or mob's feet slot, never the horse body slot,
     * so it is emulated. Frosted ice melts by itself in light; whatever is left is turned back.
     */
    private final Map<Block, Long> frozen = new LinkedHashMap<>();

    private final Map<UUID, Location> previous = new HashMap<>();

    /**
     * A ridden horse is moved by the rider's client, so its server-side velocity and ground flag are
     * of no use. Its movement since the last tick predicts where it is coming down, and the water
     * there is frozen before it arrives.
     */
    private void freeze(AbstractHorse horse) {
        if (!plugin.settings().frostWalker) return;
        Location at = horse.getLocation();
        Location before = previous.put(horse.getUniqueId(), at);
        double dx = 0;
        double dy = 0;
        double dz = 0;
        if (before != null && before.getWorld().equals(at.getWorld()) && before.distanceSquared(at) < 16) {
            dx = at.getX() - before.getX();
            dy = at.getY() - before.getY();
            dz = at.getZ() - before.getZ();
        }
        freezeBelow(horse, at, 3 + Math.max(0, -dy) * 8);
        // where it will be a few ticks from now, for a gallop or a jump across the bank
        if (Math.hypot(dx, dz) > .02) freezeBelow(horse, at.clone().add(dx * 5, 0, dz * 5), 4 + Math.max(0, -dy) * 8);
    }

    /** Freezes a patch of the first water surface found under the point. */
    private void freezeBelow(AbstractHorse horse, Location at, double depth) {
        var world = at.getWorld();
        int x = at.getBlockX();
        int z = at.getBlockZ();
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return;
        int top = (int) Math.floor(at.getY() + .2);
        for (int y = top; y >= top - (int) Math.min(12, depth); y--) {
            Block under = world.getBlockAt(x, y, z);
            if (under.getType() == Material.WATER || under.getType() == Material.FROSTED_ICE) {
                patch(horse, world, x, y, z);
                return;
            }
            if (under.getType().isSolid()) break;
        }
        // on a bank: the water beside it, at foot level
        patch(horse, world, x, (int) Math.floor(at.getY() - .5), z);
    }

    private void patch(AbstractHorse horse, World world, int x, int y, int z) {
        var body = horse.getBoundingBox();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 6 || !world.isChunkLoaded((x + dx) >> 4, (z + dz) >> 4)) continue;
                Block block = world.getBlockAt(x + dx, y, z + dz);
                if (frozen.containsKey(block)) {
                    frozen.put(block, now + 100);
                } else if (block.getType() == Material.WATER && block.getBlockData() instanceof Levelled water
                        && water.getLevel() == 0 && block.getRelative(BlockFace.UP).getType().isAir()
                        // never around a horse that is already swimming in that block
                        && (body.getMinY() >= y + .85 || !body.overlaps(block.getLocation().toVector(),
                        block.getLocation().add(1, 1, 1).toVector()))) {
                    block.setType(Material.FROSTED_ICE);
                    frozen.put(block, now + 100);
                }
            }
        }
    }

    private void thaw(boolean all) {
        for (var it = frozen.entrySet().iterator(); it.hasNext();) {
            var e = it.next();
            if (!all && e.getValue() > now) continue;
            Block block = e.getKey();
            if (block.getType() == Material.FROSTED_ICE) block.setType(Material.WATER);
            it.remove();
        }
    }

    /** Plugin disable: no ice stays behind. */
    public void shutdown() {
        thaw(true);
    }

    public void tick(long tick) {
        now = tick;
        if (!tracked.isEmpty()) {
            for (UUID id : tracked) {
                if (Bukkit.getEntity(id) instanceof AbstractHorse horse && protects(horse)) freeze(horse);
            }
        }
        if (tick % 10 == 0) thaw(false);
        if (tick % 5 != 0 || tracked.isEmpty()) return;
        for (var it = tracked.iterator(); it.hasNext();) {
            Entity entity = Bukkit.getEntity(it.next());
            if (!(entity instanceof AbstractHorse horse) || !protects(horse)) {
                it.remove();
                continue;
            }
            horse.setFireTicks(0);
            Location at = horse.getLocation();
            if (at.getY() < at.getWorld().getMinHeight() - 8) {
                rescue(horse);
            } else if (horse.isOnGround() && safe(at)) {
                horse.getPersistentDataContainer().set(plugin.tags().safeSpot, PersistentDataType.STRING,
                        at.getWorld().getUID() + ";" + at.getX() + ";" + at.getY() + ";" + at.getZ());
            }
        }
    }

    private boolean protects(AbstractHorse horse) {
        return plugin.armor().protects(horse);
    }

    private static boolean safe(Location at) {
        Block below = at.clone().subtract(0, .2, 0).getBlock();
        Block body = at.getBlock();
        return below.getType().isSolid() && !body.isLiquid() && !body.getType().isSolid()
                && at.getY() >= at.getWorld().getMinHeight();
    }

    private void rescue(AbstractHorse horse) {
        if (!plugin.settings().voidRescue
                || now - lastRescue.getOrDefault(horse.getUniqueId(), -1000L) < RESCUE_COOLDOWN) {
            return;
        }
        lastRescue.put(horse.getUniqueId(), now);
        Location target = savedSpot(horse);
        if (target == null) {
            send(horse, spawnOf(horse.getWorld()));
            return;
        }
        Location saved = target;
        // loads at most the one destination chunk, then validates it
        saved.getWorld().getChunkAtAsync(saved).thenAccept(chunk -> {
            if (horse.isValid()) send(horse, safe(saved) ? saved : spawnOf(saved.getWorld()));
        });
    }

    private Location savedSpot(AbstractHorse horse) {
        String raw = horse.getPersistentDataContainer().get(plugin.tags().safeSpot, PersistentDataType.STRING);
        if (raw == null) return null;
        try {
            String[] p = raw.split(";");
            World world = Bukkit.getWorld(UUID.fromString(p[0]));
            // never drag a horse back across worlds (portals)
            if (world == null || !world.equals(horse.getWorld())) return null;
            return new Location(world, Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Location spawnOf(World world) {
        Location spawn = world.getSpawnLocation();
        int y = world.getHighestBlockYAt(spawn.getBlockX(), spawn.getBlockZ());
        if (y <= world.getMinHeight()) {
            // void world: fall back to the configured spawn point itself
            return spawn.add(.5, 0, .5);
        }
        return new Location(world, spawn.getBlockX() + .5, y + 1, spawn.getBlockZ() + .5);
    }

    private void send(AbstractHorse horse, Location to) {
        horse.setVelocity(new Vector());
        horse.setFallDistance(0);
        horse.getPassengers().forEach(p -> p.setFallDistance(0));
        // passengers stay mounted by default
        horse.teleportAsync(to, PlayerTeleportEvent.TeleportCause.PLUGIN)
                .thenAccept(ok -> {
                    if (!ok) return;
                    horse.setVelocity(new Vector());
                    horse.setFallDistance(0);
                });
    }
}
