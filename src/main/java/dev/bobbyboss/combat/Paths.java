package dev.bobbyboss.combat;

import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.boss.Fighter;
import org.bukkit.Location;

/** Validated arcs for leaps and hops: inside the leash, solid landing, nothing in the way. */
public final class Paths {
    private Paths() {
    }

    /** The landing spot for (x, z), or null when the jump would be unsafe. */
    public static Location landing(Battlefield field, Fighter self, double x, double z, double apex) {
        Location from = self.position();
        if (Math.hypot(x - field.centre().getX(), z - field.centre().getZ()) > field.radius()) return null;
        double y = Ground.height(from.getWorld(), x, z, from.getY());
        if (Double.isNaN(y) || Math.abs(y - from.getY()) > 3) return null;
        Location to = new Location(from.getWorld(), x, y, z);
        for (int i = 1; i <= 12; i++) {
            Location p = arc(from, to, i / 12.0, apex);
            // clear() starts one block above the feet, which tolerates gentle slopes
            if (!Ground.clear(p.getWorld(), p.getX(), p.getY(), p.getZ(), .6 * self.scale, 1.7 * self.scale)) {
                return null;
            }
        }
        return Ground.fits(to.getWorld(), x, y, z, self.scale) ? to : null;
    }

    public static Location arc(Location a, Location b, double f, double apex) {
        return new Location(a.getWorld(), a.getX() + (b.getX() - a.getX()) * f,
                a.getY() + (b.getY() - a.getY()) * f + 4 * apex * f * (1 - f),
                a.getZ() + (b.getZ() - a.getZ()) * f);
    }
}
