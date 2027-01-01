package dev.bobbyboss.boss;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.config.Settings;
import dev.bobbyboss.core.model.Variant;
import dev.bobbyboss.core.progress.EncounterStatus;
import dev.bobbyboss.core.progress.ProgressState;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/** At most one encounter at a time, plus the pending queue and admin previews. */
public final class BossManager {
    private final BobbyPlugin plugin;
    private Encounter encounter;
    private Fighter preview;
    private int previewTicks;
    private long ticks;
    private long retryAt = 100;
    private boolean disabling;

    public BossManager(BobbyPlugin plugin) {
        this.plugin = plugin;
    }

    public Encounter encounter() {
        return encounter;
    }

    public void tick() {
        ticks++;
        if (encounter != null) {
            try {
                encounter.tick();
            } catch (RuntimeException e) {
                plugin.getLogger().log(java.util.logging.Level.SEVERE, "Encounter failed, cleaning up", e);
                if (encounter != null) encounter.finish(Encounter.Outcome.ABORTED);
            }
        }
        var progress = plugin.store().state();
        if (encounter == null && progress.fight != null && plugin.settings().graceSeconds > 0 && ticks % 20 == 0) {
            // forgotten only after a long stretch with nobody fighting him
            if (++progress.fight.idleSeconds >= plugin.settings().graceSeconds) {
                progress.fight = null;
                plugin.store().saveNow();
                plugin.getLogger().info("The unfinished fight was abandoned; the next one starts fresh.");
            } else if (progress.fight.idleSeconds % 60 == 0) {
                plugin.store().save();
            }
        }
        if (preview != null) {
            preview.tick();
            if (--previewTicks <= 0) clearPreview();
        }
        if (encounter == null && ticks >= retryAt
                && plugin.store().state().status == EncounterStatus.PENDING) {
            retryAt = ticks + plugin.settings().retrySeconds * 20L;
            startPending();
        }
    }

    public void requestPendingSoon() {
        retryAt = ticks + 60;
    }

    private void startPending() {
        Location at = plugin.settings().arena != null ? configuredArena() : nearPlayer();
        if (at == null) return;
        ProgressState state = plugin.store().state();
        state.status = EncounterStatus.ACTIVE;
        plugin.store().saveNow();
        encounter = new Encounter(plugin, at, state.encounterId, false);
    }

    /** The configured arena, once a player is there and the spot is free. */
    private Location configuredArena() {
        Settings.Arena arena = plugin.settings().arena;
        World world = Bukkit.getWorld(arena.world());
        if (world == null) return null;
        if (world.getDifficulty() == Difficulty.PEACEFUL) return null;
        boolean visited = world.getPlayers().stream().filter(BossManager::fightable).anyMatch(p ->
                Math.hypot(p.getX() - arena.x(), p.getZ() - arena.z()) <= plugin.settings().arenaRadius);
        if (!visited) return null;
        Location at = new Location(world, arena.x(), arena.y(), arena.z());
        double y = Ground.height(world, at.getX(), at.getZ(), at.getY());
        if (Double.isNaN(y) || !Ground.clear(world, at.getX(), y, at.getZ(), 2, 5)) return null;
        at.setY(y);
        return at;
    }

    private Location nearPlayer() {
        ProgressState state = plugin.store().state();
        List<Player> candidates = new ArrayList<>(Bukkit.getOnlinePlayers());
        Player first = state.triggeredBy == null ? null : Bukkit.getPlayer(state.triggeredBy);
        if (first != null) {
            candidates.remove(first);
            candidates.addFirst(first);
        }
        for (Player p : candidates) {
            var worlds = plugin.settings().eligibility.worlds();
            if (!fightable(p) || p.getWorld().getDifficulty() == Difficulty.PEACEFUL
                    || (!worlds.isEmpty() && !worlds.contains(p.getWorld().getName()))) {
                continue;
            }
            Location spot = find(p);
            if (spot != null) return spot;
        }
        return null;
    }

    /** Someone Bobby will actually attack. */
    public static boolean fightable(Player p) {
        return !p.isDead() && (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE);
    }

    /** Searches rings around the player for a safe open spot. */
    public Location find(Player p) {
        Location origin = p.getLocation();
        for (double distance = 10; distance <= 26; distance += 4) {
            for (int i = 0; i < 12; i++) {
                double a = Math.toRadians(origin.getYaw() + 90) + i * Math.PI / 6;
                Location probe = origin.clone().add(Math.cos(a) * distance, 0, Math.sin(a) * distance);
                Location spot = Ground.spawnSpot(probe, 3, 6);
                if (spot == null || Math.abs(spot.getY() - origin.getY()) > 8) continue;
                spot.setYaw((float) Math.toDegrees(Math.atan2(-(origin.getX() - spot.getX()), origin.getZ() - spot.getZ())));
                return spot;
            }
        }
        return null;
    }

    public enum Start { OK, BUSY, NO_SPACE, PEACEFUL }

    /** Admin test fight: no progression; its death still drops armour (reward.test-drops). */
    public Start startTest(Player p) {
        if (encounter != null) return Start.BUSY;
        if (p.getWorld().getDifficulty() == Difficulty.PEACEFUL) return Start.PEACEFUL;
        clearPreview();
        Location spot = find(p);
        if (spot == null) return Start.NO_SPACE;
        encounter = new Encounter(plugin, spot, "test-" + UUID.randomUUID(), true);
        encounter.starter = p.getUniqueId();
        return Start.OK;
    }

    /** Any Bobby is dead: his armour appears where he fell. Only the real one also completes the cycle. */
    public void killed(Encounter dead, Map<UUID, Double> damage, UUID finalBlow) {
        var log = plugin.getLogger();
        if (dead.test) {
            if (!plugin.settings().testDrops) {
                log.info("Test Bobby died: no armour, because reward.test-drops is false.");
                return;
            }
            plugin.rewards().dropOnly(dead.id, damage, finalBlow, dead.starter, dead.deathSpot());
            return;
        }
        UUID caller = plugin.store().state().triggeredBy;
        // saves status and reward together
        if (!plugin.rewards().grant(dead.id, damage, finalBlow, caller, dead.deathSpot())) {
            log.warning("This Bobby could not complete the cycle (already rewarded, or progress was reset while he "
                    + "lived). The armour still drops.");
            plugin.rewards().dropOnly(dead.id, damage, finalBlow, caller, dead.deathSpot());
        }
        plugin.hud().refresh();
    }

    public void ended(Encounter ended, Encounter.Outcome outcome, List<Player> audience) {
        if (encounter == ended) encounter = null;
        ProgressState state = plugin.store().state();
        if (outcome == Encounter.Outcome.DEFEATED) {
            if (!disabling) { // always said, whatever combat-texts is; no tasks may be scheduled while the plugin is disabling
                Bukkit.getScheduler().runTaskLater(plugin, () -> audience.stream().filter(Player::isOnline)
                        .forEach(p -> plugin.lang().send(p, "chat.final-question")), 60);
            }
            return;
        }
        audience.forEach(p -> plugin.lang().send(p, "chat.aborted"));
        if (ended.test || !ended.id.equals(state.encounterId)) return;
        state.status = EncounterStatus.PENDING;
        retryAt = ticks + plugin.settings().retrySeconds * 20L;
        plugin.store().saveNow();
        plugin.hud().refresh();
    }

    public enum Real { OK, BUSY, PENDING, DONE, NO_SPACE, PEACEFUL }

    /**
     * Calls the real Bobby for the current cycle before the counter is full. Refused while any Bobby is
     * around or waiting to appear, so a cycle can never get a second one.
     */
    public Real spawnReal(Player p) {
        ProgressState state = plugin.store().state();
        if (encounter != null) return Real.BUSY;
        if (state.status == EncounterStatus.PENDING || state.status == EncounterStatus.ACTIVE) return Real.PENDING;
        if (state.status == EncounterStatus.DEFEATED) return Real.DONE;
        if (p.getWorld().getDifficulty() == Difficulty.PEACEFUL) return Real.PEACEFUL;
        clearPreview();
        Location at = plugin.settings().arena != null ? configuredArena() : null;
        if (at == null) at = find(p);
        if (at == null) return Real.NO_SPACE;
        state.status = EncounterStatus.ACTIVE;
        state.triggeredBy = p.getUniqueId();
        plugin.store().saveNow();
        encounter = new Encounter(plugin, at, state.encounterId, false);
        plugin.hud().refresh();
        return Real.OK;
    }

    public boolean despawn() {
        if (encounter == null) return false;
        encounter.finish(Encounter.Outcome.ABORTED);
        return true;
    }

    public void preview(Player p, Variant variant, Clip clip) {
        clearPreview();
        Location at = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(8));
        at.setYaw(p.getLocation().getYaw() + 110);
        at.setPitch(0);
        var q = plugin.settings().quality;
        preview = new Fighter(plugin.tags(), variant, at, plugin.settings().scale, q.detail, q.bossBudget, false);
        preview.play(clip);
        previewTicks = 600;
        if (!clip.animation().loops()) {
            // replay one-shot clips until the preview expires
            int period = clip.animation().length() + 30;
            Fighter shown = preview;
            Bukkit.getScheduler().runTaskTimer(plugin, task -> {
                if (preview != shown) {
                    task.cancel();
                    return;
                }
                shown.play(Clip.IDLE);
                shown.play(clip);
            }, period, period);
        }
    }

    private void clearPreview() {
        if (preview != null) preview.remove();
        preview = null;
    }

    public boolean fighting(Player p) {
        return encounter != null && encounter.shows(p);
    }

    /** Removes tagged entities that no live fight or preview owns. */
    public int sweep() {
        if (encounter != null) return 0;
        clearPreview();
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Entity e : world.getEntities()) {
                if (plugin.tags().isOwned(e)) {
                    e.remove();
                    removed++;
                }
            }
        }
        return removed;
    }

    public void worldUnloading(World world) {
        if (encounter != null && encounter.centre().getWorld().equals(world)) {
            encounter.finish(Encounter.Outcome.ABORTED);
        }
        clearPreview();
    }

    /** Plugin disable: remove entities; an unfinished real fight stays queued, a won one is rewarded. */
    public void shutdown() {
        disabling = true;
        clearPreview();
        if (encounter == null) return;
        if (encounter.state() == Encounter.State.DYING) {
            encounter.finish(Encounter.Outcome.DEFEATED);
            return;
        }
        if (!encounter.test) {
            encounter.remember();
            plugin.store().state().status = EncounterStatus.PENDING;
        }
        encounter.dispose();
        encounter = null;
    }
}
