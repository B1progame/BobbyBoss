package dev.bobbyboss.arena;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

/** Terrain queries for movement and spawning. Never loads chunks. */
public final class Ground {
    private Ground() {
    }

    /** Top of the highest walkable block within reach of y, or NaN. */
    public static double height(World world, double x, double z, double y) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) return Double.NaN;
        for (int by = (int) Math.floor(y + 1.3); by >= (int) Math.floor(y) - 5; by--) {
            Block b = world.getBlockAt(bx, by, bz);
            if (b.isLiquid()) return Double.NaN;
            if (b.getType().isSolid()) {
                double top = b.getBoundingBox().getMaxY();
                if (top <= y + 1.3) return top;
            }
        }
        return Double.NaN;
    }

    /** No solid or liquid block inside the box above the feet. */
    public static boolean clear(World world, double x, double y, double z, double radius, double height) {
        for (int bx = (int) Math.floor(x - radius); bx <= (int) Math.floor(x + radius); bx++) {
            for (int bz = (int) Math.floor(z - radius); bz <= (int) Math.floor(z + radius); bz++) {
                if (!world.isChunkLoaded(bx >> 4, bz >> 4)) return false;
                for (int by = (int) Math.floor(y + 1.05); by <= (int) Math.floor(y + height); by++) {
                    Block b = world.getBlockAt(bx, by, bz);
                    if (b.getType().isSolid() || b.isLiquid()) return false;
                }
            }
        }
        return true;
    }

    /** Room for the whole body of a horse of this scale, standing on something. */
    public static boolean fits(World world, double x, double y, double z, double scale) {
        double floor = height(world, x, z, y);
        return !Double.isNaN(floor) && floor <= y + .6 && floor >= y - 1.3
                && clear(world, x, y, z, .6 * scale, 1.7 * scale);
    }

    /** A flat, open, outdoor spot of the given footprint, or null. */
    public static Location spawnSpot(Location around, double radius, double height) {
        World world = around.getWorld();
        int bx = around.getBlockX();
        int bz = around.getBlockZ();
        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) return null;
        // highest motion-blocking block: rejects anything under a roof or underground
        int top = world.getHighestBlockYAt(bx, bz);
        Block floor = world.getBlockAt(bx, top, bz);
        if (!floor.getType().isSolid()) return null;
        double y = top + 1;
        for (double dx = -radius; dx <= radius; dx += 1) {
            for (double dz = -radius; dz <= radius; dz += 1) {
                double h = height(world, around.getX() + dx, around.getZ() + dz, y);
                if (Double.isNaN(h) || Math.abs(h - y) > 1) return null;
            }
        }
        if (!clear(world, around.getX(), y, around.getZ(), radius, height)) return null;
        return new Location(world, around.getX(), y, around.getZ(), around.getYaw(), 0);
    }
}
