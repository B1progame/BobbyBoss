package dev.bobbyboss.listeners;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.boss.Encounter;
import dev.bobbyboss.boss.Fighter;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.PlayerLeashEntityEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;

/** Damage intake for the hitboxes and protection against every other interaction with them. */
public final class BossListener implements Listener {
    private final BobbyPlugin plugin;

    public BossListener(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean owned(Entity e) {
        return plugin.tags().isOwned(e);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player victim && event instanceof EntityDamageByEntityEvent blow
                && owned(blow.getDamager())) {
            limit(victim, event);
            return;
        }
        if (!owned(entity) || event.getCause() == EntityDamageEvent.DamageCause.KILL) return;
        Encounter encounter = plugin.bosses().encounter();
        Fighter fighter = encounter == null ? null : encounter.fighterOf(entity);
        Player attacker = null;
        if (event instanceof EntityDamageByEntityEvent hit) {
            if (hit.getDamager() instanceof Player p) attacker = p;
            else if (hit.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player p) attacker = p;
        }
        // the stand-in shares the hitbox's place: a sweeping blow must not count twice
        boolean doubled = fighter != null && fighter.hasStandIn()
                && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK;
        if (fighter == null || attacker == null || event.isCancelled() || doubled) {
            event.setCancelled(true); // environment damage never counts
            return;
        }
        double amount = event.getFinalDamage();
        event.setDamage(0); // health is tracked by the encounter; the hitbox never dies
        encounter.damaged(fighter, attacker, amount,
                ((EntityDamageByEntityEvent) event).getDamager() instanceof Projectile);
    }

    /** No boss hit takes more than the configured amount, whatever the gear or difficulty. */
    private void limit(Player victim, EntityDamageEvent event) {
        double cap = plugin.settings().difficulty.maxPlayerDamage();
        double dealt = event.getFinalDamage();
        if (dealt > cap) event.setDamage(event.getDamage() * cap / dealt);
    }

    private long complained;

    /** Another plugin cancelling his hits looks like broken attacks, so tell the people who can fix it. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onCancelled(EntityDamageEvent event) {
        if (!event.isCancelled() || !(event.getEntity() instanceof Player victim)
                || !(event instanceof EntityDamageByEntityEvent blow) || !owned(blow.getDamager())
                || System.currentTimeMillis() - complained < 60_000) {
            return;
        }
        complained = System.currentTimeMillis();
        plugin.getLogger().warning("Bobby's hit on " + victim.getName() + " was cancelled by another plugin "
                + "(region protection, god mode, team protection...).");
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (p.equals(victim) || dev.bobbyboss.commands.Access.admin(p)) plugin.lang().send(p, "fight.cancelled", victim.getName());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Encounter encounter = plugin.bosses().encounter();
        if (encounter != null && !event.isCancelled()) encounter.playerDied(event.getEntity());
    }

    /** Melee on the head box is replayed against the body so cooldown, crits and enchantments apply. */
    // Interaction entities are "not attackable" in vanilla, so this event arrives already cancelled
    @EventHandler
    public void onPreAttack(PrePlayerAttackEntityEvent event) {
        if (!(event.getAttacked() instanceof Interaction box) || !owned(box)) return;
        event.setCancelled(true);
        Encounter encounter = plugin.bosses().encounter();
        Fighter fighter = encounter == null ? null : encounter.fighterOf(box);
        if (fighter != null && fighter.body() != null) event.getPlayer().attack(fighter.body());
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (owned(event.getEntity())) {
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMount(EntityMountEvent event) {
        if (owned(event.getMount())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (owned(event.getRightClicked())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteractAt(PlayerInteractAtEntityEvent event) {
        if (owned(event.getRightClicked())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onLeash(PlayerLeashEntityEvent event) {
        if (owned(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEffect(EntityPotionEffectEvent event) {
        if (event.getNewEffect() != null && owned(event.getEntity())) event.setCancelled(true);
    }

    /** Leftovers from a crash: nothing tagged is persistent, this is the safety net. */
    @EventHandler
    public void onLoad(EntitiesLoadEvent event) {
        Encounter encounter = plugin.bosses().encounter();
        if (encounter != null) return;
        event.getEntities().stream().filter(this::owned).forEach(Entity::remove);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onUnload(WorldUnloadEvent event) {
        plugin.bosses().worldUnloading(event.getWorld());
    }
}
