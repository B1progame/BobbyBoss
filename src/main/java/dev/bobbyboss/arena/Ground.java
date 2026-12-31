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

    /** What is taller than this above the feet is in the way; anything lower is stepped onto. */
    private static final double STEP = 1.05;

    /** No solid or liquid block inside the box above the feet. */
    public static boolean clear(World world, double x, double y, double z, double radius, double height) {
        return clear(world, x, y, z, radius, STEP, height);
    }

    private static boolean clear(World world, double x, double y, double z, double radius, double from, double to) {
        for (int bx = (int) Math.floor(x - radius); bx <= (int) Math.floor(x + radius); bx++) {
            for (int bz = (int) Math.floor(z - radius); bz <= (int) Math.floor(z + radius); bz++) {
                if (!world.isChunkLoaded(bx >> 4, bz >> 4)) return false;
                // one row below the feet too: fences and walls reach half a block above their own cell
                for (int by = (int) Math.floor(y + .05); by <= (int) Math.floor(y + to); by++) {
                    Block b = world.getBlockAt(bx, by, bz);
                    if (b.isLiquid() && by >= Math.floor(y + from)) return false;
                    if (b.getType().isSolid()) {
                        var box = b.getBoundingBox();
                        if (box.getMaxY() > y + from && box.getMinY() < y + to) return false;
                    }
                }
            }
        }
        return true;
    }

    /** Room for the legs and trunk of a horse of this scale, standing on something. */
    public static boolean fits(World world, double x, double y, double z, double scale) {
        double floor = height(world, x, z, y);
        return !Double.isNaN(floor) && floor <= y + .6 && floor >= y - 1.3
                && clear(world, x, y, z, .6 * scale, 1.7 * scale);
    }

    /** Where the drawn model sticks out past the trunk: {ahead, radius, from, to} at scale 2.2. */
    private static final double[][] OVERHANG = {
            {0, .9, STEP, 3.4}, {1.35, .6, STEP, 3.0}, {2.2, .5, 2.3, 4.5}, {3.0, .35, 2.5, 4.2},
            {-1.7, .6, STEP, 2.9}};

    /** Room for everything the player sees, head and tail included, facing the given way. */
    public static boolean fitsModel(World world, double x, double y, double z, double scale, double forwardX,
                                    double forwardZ) {
        if (!fits(world, x, y, z, scale)) return false;
        double f = scale / 2.2;
        for (double[] p : OVERHANG) {
            if (!clear(world, x + forwardX * p[0] * f, y, z + forwardZ * p[0] * f, p[1] * f,
                    Math.max(STEP, p[2] * f), p[3] * f)) {
                return false;
            }
        }
        return true;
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
