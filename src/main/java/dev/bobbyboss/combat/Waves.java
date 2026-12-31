package dev.bobbyboss.combat;

import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.combat.HitTracker;
import dev.bobbyboss.core.combat.WaveMath;
import dev.bobbyboss.vfx.TerrainWave;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** Builds a terrain wave; damage null source means purely cosmetic. */
public final class Waves {
    private static final double SPEED = .6;
    private static final double JUMP_CLEARANCE = .5;

    private Waves() {
    }

    /** A rider is as grounded as the horse under them. */
    public static Location feet(Player p) {
        var vehicle = p.getVehicle();
        return vehicle == null ? p.getLocation() : vehicle.getLocation();
    }

    public static void spawn(Battlefield field, Fighter source, Location centre, double radius,
                             double damage, double knockback, double amplitude) {
        HitTracker hits = new HitTracker();
        var quality = field.settings().quality;
        TerrainWave.Front front = damage <= 0 ? null : tick -> {
            for (Player p : field.targets()) {
                Location at = feet(p);
                double distance = Math.hypot(at.getX() - centre.getX(), at.getZ() - centre.getZ());
                if (!WaveMath.crosses(distance, SPEED, tick, radius)) continue;
                double ground = Ground.height(at.getWorld(), at.getX(), at.getZ(), at.getY());
                if (Double.isNaN(ground) || Math.abs(ground - centre.getY()) > 6) continue;
                if (WaveMath.grounded(at.getY() - ground, JUMP_CLEARANCE) && hits.first(p.getUniqueId())) {
                    field.hit(p, source, damage, centre, knockback);
                }
            }
        };
        field.effect(new TerrainWave(field.tags(), field.vfx(), centre, SPEED, radius, amplitude,
                quality.terrainBlocks, quality.waveSpacing, front));
    }
}
