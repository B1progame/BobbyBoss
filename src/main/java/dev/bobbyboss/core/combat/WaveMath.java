package dev.bobbyboss.core.combat;

import java.util.ArrayList;
import java.util.List;

/** Geometry shared by the visual terrain wave and its damage, so both always agree. */
public final class WaveMath {
    private WaveMath() {
    }

    /** Ticks a single ground block stays in the air. */
    public static final int BLOCK_LIFE = 12;

    public record Cell(int x, int z, double distance) {
    }

    public static double radius(double speed, int tick) {
        return speed * tick;
    }

    /** True exactly once: on the tick the wave front crosses this distance. */
    public static boolean crosses(double distance, double speed, int tick, double maxRadius) {
        if (distance > maxRadius) return false;
        double now = radius(speed, tick);
        double before = radius(speed, tick - 1);
        return distance <= now && (distance > before || tick == 0);
    }

    /** A player standing on or near the ground is hit; a well-timed jump clears the wave. */
    public static boolean grounded(double heightAboveGround, double jumpClearance) {
        return heightAboveGround < jumpClearance && heightAboveGround > -2.5;
    }

    /** Height of a ground block, t ticks after the front reached it. Starts and ends at 0. */
    public static double lift(double t, double amplitude) {
        if (t <= 0 || t >= BLOCK_LIFE) return 0;
        double u = t / BLOCK_LIFE;
        return amplitude * Math.sin(Math.PI * Math.pow(u, 0.7));
    }

    /** Sample cells of a disc, sorted outward; spacing thins the ring for low quality. */
    public static List<Cell> disc(double cx, double cz, double inner, double radius, int spacing) {
        List<Cell> cells = new ArrayList<>();
        int r = (int) Math.ceil(radius);
        for (int x = (int) Math.floor(cx) - r; x <= (int) Math.floor(cx) + r; x++) {
            for (int z = (int) Math.floor(cz) - r; z <= (int) Math.floor(cz) + r; z++) {
                if (Math.floorMod(x + 2 * z, spacing) != 0) continue;
                double d = Math.hypot(x + .5 - cx, z + .5 - cz);
                if (d >= inner && d <= radius) cells.add(new Cell(x, z, d));
            }
        }
        cells.sort((a, b) -> Double.compare(a.distance, b.distance));
        return cells;
    }

    /** Distance along and sideways from a ray; direction must be normalised. */
    public static double[] project(double px, double pz, double ox, double oz, double dx, double dz) {
        double rx = px - ox;
        double rz = pz - oz;
        return new double[] {rx * dx + rz * dz, Math.abs(rx * -dz + rz * dx)};
    }

    /** Whether (px, pz) lies in a cone around the unit direction. */
    public static boolean inCone(double px, double pz, double ox, double oz, double dx, double dz,
                                 double range, double halfAngleDegrees) {
        double rx = px - ox;
        double rz = pz - oz;
        double len = Math.hypot(rx, rz);
        if (len > range) return false;
        if (len < 1e-6) return true;
        return (rx * dx + rz * dz) / len >= Math.cos(Math.toRadians(halfAngleDegrees));
    }
}
