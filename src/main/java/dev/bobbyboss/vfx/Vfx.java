package dev.bobbyboss.vfx;

import dev.bobbyboss.core.config.Settings;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.data.BlockData;

/**
 * Particle shapes and sounds. Colour language: gold = Bobby's power, orange = imminent impact,
 * red = danger zone outline, block dust = debris. Warnings keep their density at every quality.
 */
public final class Vfx {
    public static final Particle.DustOptions GOLD = new Particle.DustOptions(Color.fromRGB(255, 200, 40), 1.6f);
    public static final Particle.DustOptions DARK = new Particle.DustOptions(Color.fromRGB(60, 35, 20), 1.8f);
    public static final Particle.DustOptions ORANGE = new Particle.DustOptions(Color.fromRGB(255, 110, 0), 1.8f);
    public static final Particle.DustOptions DANGER = new Particle.DustOptions(Color.fromRGB(255, 30, 20), 1.8f);

    /** Set only by the review tooling, to see what an attack draws; null in normal play. */
    public static volatile Tap tap;

    public interface Tap {
        void draw(String kind, Location at, int rgb, int count, double spread, float size);
    }

    private static void tapped(String kind, Location at, int rgb, int count, double spread, float size) {
        Tap t = tap;
        if (t != null) t.draw(kind, at, rgb, count, spread, size);
    }

    private final Settings settings;

    public Vfx(Settings settings) {
        this.settings = settings;
    }

    private int scaled(int count) {
        return Math.max(1, (int) Math.round(count * settings.quality.particles));
    }

    private static void dust(Location at, Particle.DustOptions colour) {
        tapped("DUST", at, colour.getColor().asRGB(), 1, 0, colour.getSize());
        at.getWorld().spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, colour);
    }

    /** Essential telegraph: fixed spacing of about 0.7 blocks. */
    public void ring(Location centre, double radius, Particle.DustOptions colour) {
        int points = (int) Math.max(12, radius * 9);
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            dust(centre.clone().add(Math.cos(a) * radius, .15, Math.sin(a) * radius), colour);
        }
    }

    public void line(Location from, double dx, double dz, double length, double halfWidth,
                     Particle.DustOptions colour) {
        for (double d = 1; d <= length; d += .8) {
            for (double side : halfWidth > 0 ? new double[] {-halfWidth, halfWidth} : new double[] {0}) {
                dust(from.clone().add(dx * d - dz * side, .15, dz * d + dx * side), colour);
            }
        }
    }

    public void cone(Location from, double dx, double dz, double range, double halfAngle,
                     Particle.DustOptions colour) {
        double facing = Math.atan2(dz, dx);
        double half = Math.toRadians(halfAngle);
        for (double a = -half; a <= half; a += .13) {
            dust(from.clone().add(Math.cos(facing + a) * range, .15, Math.sin(facing + a) * range), colour);
        }
        for (double a : new double[] {-half, half}) {
            line(from, Math.cos(facing + a), Math.sin(facing + a), range, 0, colour);
        }
    }

    public void spiral(Location base, double radius, double height, int age, Particle.DustOptions colour) {
        int n = scaled(10);
        for (int i = 0; i < n; i++) {
            double f = (double) i / n;
            double a = age * .35 + f * Math.PI * 4;
            double r = radius * (1 - f * .6);
            dust(base.clone().add(Math.cos(a) * r, f * height, Math.sin(a) * r), colour);
        }
    }

    public void cloud(Particle.DustOptions colour, Location at, int count, double spread) {
        tapped("DUST", at, colour.getColor().asRGB(), scaled(count), spread, colour.getSize());
        at.getWorld().spawnParticle(Particle.DUST, at, scaled(count), spread, spread, spread, 0, colour);
    }

    public void debris(Location at, BlockData block, int count, double spread) {
        tapped("BLOCK", at, 0, scaled(count), spread, 1);
        at.getWorld().spawnParticle(Particle.BLOCK, at, scaled(count), spread, .2, spread, 0, block);
    }

    public void particle(Particle particle, Location at, int count, double spread, double speed) {
        tapped(particle.name(), at, 0, scaled(count), spread, 1);
        at.getWorld().spawnParticle(particle, at, scaled(count), spread, spread, spread, speed);
    }

    public void sound(Location at, Sound sound, float volume, float pitch) {
        float v = (float) (volume * settings.soundVolume);
        if (v > 0) at.getWorld().playSound(at, sound, SoundCategory.HOSTILE, v, pitch);
    }
}
