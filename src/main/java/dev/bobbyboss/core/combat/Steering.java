package dev.bobbyboss.core.combat;

/** Waypoints for sprinting: always pulled back inside the arena leash. Points are {x, z}. */
public final class Steering {
    private Steering() {
    }

    public static double[] clamp(double x, double z, double cx, double cz, double limit) {
        double dx = x - cx;
        double dz = z - cz;
        double d = Math.hypot(dx, dz);
        if (d <= limit || d < 1e-9) return new double[] {x, z};
        return new double[] {cx + dx / d * limit, cz + dz / d * limit};
    }

    /** The next point on a circle around the target, turning by the given angle from where we are. */
    public static double[] orbit(double x, double z, double tx, double tz, double radius, double turn,
                                 double cx, double cz, double limit) {
        double angle = Math.atan2(z - tz, x - tx) + turn;
        return clamp(tx + Math.cos(angle) * radius, tz + Math.sin(angle) * radius, cx, cz, limit);
    }
}
