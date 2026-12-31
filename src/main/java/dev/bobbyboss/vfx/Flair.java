package dev.bobbyboss.vfx;

import dev.bobbyboss.core.anim.Signature;
import java.util.function.Supplier;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

/**
 * The signature of one attack around the one performing it: the shape gathers in (anticipation),
 * bursts on the hit, then drifts outwards (follow-through). At most 24 dust points per tick.
 */
public final class Flair implements Effect {
    private static final int POINTS = 24;
    private static final int AFTER = 14;

    private final Vfx vfx;
    private final Signature look;
    private final Supplier<Location> feet;
    private final Supplier<Float> yaw;
    private final double size;
    private final int hit;
    private int age;

    public Flair(Vfx vfx, Signature look, Supplier<Location> feet, Supplier<Float> yaw, double scale, int hit) {
        this.vfx = vfx;
        this.look = look;
        this.feet = feet;
        this.yaw = yaw;
        this.size = scale;
        this.hit = Math.max(4, hit);
    }

    @Override
    public boolean tick() {
        Location at = feet.get();
        if (age < hit && age % 2 == 0) {
            double f = (double) age / hit;
            draw(at, size * (3.4 - 2.2 * f), f, POINTS / 2 + (int) (f * POINTS / 2));
        } else if (age == hit) {
            draw(at, size * 2.6, 1, POINTS);
            vfx.particle(accent(), at.clone().add(0, 1.4 * size, 0), 14, .7 * size, .05);
            if (look.accent() == Signature.Accent.FLASH) {
                vfx.cloud(dust(2.5f), at.clone().add(0, 1.6 * size, 0), 20, size);
            }
            vfx.sound(at, tone(), 2.2f, look.pitch());
        } else if (age > hit && age % 3 == 0) {
            draw(at, size * (2.6 + (age - hit) * .22), 1, POINTS / 2);
            vfx.particle(accent(), at.clone().add(0, .6 * size, 0), 3, size, .02);
        }
        return ++age <= hit + AFTER;
    }

    private Particle.DustOptions dust(float scale) {
        return new Particle.DustOptions(Color.fromRGB(look.colour()), scale);
    }

    /** f: 0 at the start of the wind-up, 1 from the hit on. */
    private void draw(Location at, double r, double f, int points) {
        Particle.DustOptions colour = dust(1.5f);
        double facing = Math.toRadians(yaw.get() + 90);
        double spin = age * .17;
        for (int i = 0; i < points; i++) {
            double u = (double) i / points;
            double a = u * Math.PI * 2;
            double x = 0;
            double y = .2;
            double z = 0;
            // x: ahead of him, z: to his side
            switch (look.shape()) {
                case SHOCK -> { x = Math.cos(a) * r; z = Math.sin(a) * r; y = .2 + .5 * size * (1 - f); }
                case DOUBLE_RING -> { double q = i % 2 == 0 ? r : r * .55; x = Math.cos(a + spin) * q; z = Math.sin(a + spin) * q; }
                case TRIPLE_RING -> { x = Math.cos(a * 3) * r * .7; z = Math.sin(a * 3) * r * .7; y = .3 + (i * 3 / points) * size * .8; }
                case CONE -> { double d = (i % 6 + 1) / 6.0; x = d * r * 1.5; z = (i / 6 - 1.5) / 1.5 * d * r * .7; }
                case FAN -> { double b = -1.2 + 2.4 * u; x = Math.cos(b) * r; z = Math.sin(b) * r; y = .8 * size; }
                case CROSS -> { double d = ((i / 4) + 1) / (points / 4.0 + 1) * r * 1.4; double b = i % 4 * Math.PI / 2 + Math.PI / 4 * f; x = Math.cos(b) * d; z = Math.sin(b) * d; }
                case ARCH -> { double b = Math.PI * u; z = Math.cos(b) * r; y = Math.sin(b) * r; x = -.5 * size; }
                case VORTEX -> { double q = r * (1 - .7 * u); x = Math.cos(a * 3 + spin * 3) * q; z = Math.sin(a * 3 + spin * 3) * q; y = u * 2.6 * size; }
                case HELIX -> { double b = u * Math.PI * 4 + spin * 2 + (i % 2) * Math.PI; x = Math.cos(b) * r * .55; z = Math.sin(b) * r * .55; y = u * 3 * size; }
                case RAIN -> { x = Math.cos(a * 5) * r * u; z = Math.sin(a * 5) * r * u; y = size * (3.8 - 2.2 * f) + (i % 3) * .35; }
                case CHEVRON -> { int row = i % 3; double side = (i / 3 - points / 6.0) / (points / 6.0); x = 1.2 * size + row * size - Math.abs(side) * r * .8 + f * size; z = side * r; }
                case WAVES -> { double q = r * (.4 + .6 * ((u * 3 + age * .06) % 1)); x = Math.cos(a * 3) * q; z = Math.sin(a * 3) * q; y = 1.7 * size; }
                case CROWN -> { x = Math.cos(a + spin) * r * .5; z = Math.sin(a + spin) * r * .5; y = 2.7 * size + (i % 3 == 0 ? .6 * size : 0); }
                case PILLAR -> { double b = (i % 4) * Math.PI / 2 + spin; x = Math.cos(b) * r * .6; z = Math.sin(b) * r * .6; y = (i / 4) / (points / 4.0) * 3.2 * size; }
                case DOTS -> { double b = (i / 4) * Math.PI * 2 / Math.max(1, points / 4) + spin; x = Math.cos(b) * r + Math.cos(i * 1.6) * .25; z = Math.sin(b) * r + Math.sin(i * 1.6) * .25; }
                case GRID -> { x = ((i % 5) - 2) * r * .4; z = ((i / 5) - 2) * r * .4; }
                case ZIGZAG -> { x = Math.cos(a) * (r + (i % 2) * .8); z = Math.sin(a) * (r + (i % 2) * .8); y = .6 * size + (i % 2) * size; }
                case CRESCENT -> { double b = spin * 2 + Math.PI * .9 * u; x = Math.cos(b) * r; z = Math.sin(b) * r; y = 1.2 * size + Math.sin(b * 2) * .4; }
                case SPIKES -> { double b = (i % 8) * Math.PI / 4; double h = (i / 8) / 3.0; x = Math.cos(b) * r * (1 - h * .4); z = Math.sin(b) * r * (1 - h * .4); y = h * 2.2 * size * (.3 + f); }
                case ORBIT -> { double b = a * 3 + spin * 4; x = Math.cos(b) * r * .8; z = Math.sin(b) * r * .8; y = 1.5 * size + Math.sin(b + i % 3 * 2.1) * size * .7; }
                case WALL -> { x = r; z = ((i % 8) - 3.5) / 3.5 * r; y = .2 + (i / 8) * size * .9; }
                case LINE -> { x = u * r * 2.4; z = (i % 2 == 0 ? -.35 : .35) * size; y = 1.3 * size; }
                case STAR -> { double q = i % 3 == 0 ? r * 1.3 : r * .6; x = Math.cos(a + spin) * q; z = Math.sin(a + spin) * q; y = 1.4 * size; }
                case EYE -> { x = 1.9 * size + f * .4; z = (i % 2 == 0 ? -.3 : .3) * size + Math.cos(a) * .35 * r * (1 - f); y = 2.1 * size + Math.sin(a) * .35 * r * (1 - f); }
            }
            if (i >= POINTS) break;
            double wx = x * Math.cos(facing) - z * Math.sin(facing);
            double wz = x * Math.sin(facing) + z * Math.cos(facing);
            vfx.cloud(colour, at.clone().add(wx, y, wz), 1, 0);
        }
    }

    private Particle accent() {
        return switch (look.accent()) {
            case ASH -> Particle.WHITE_ASH;
            case CAMPFIRE -> Particle.CAMPFIRE_COSY_SMOKE;
            case CLOUD -> Particle.CLOUD;
            case CRIT -> Particle.CRIT;
            case DAMAGE -> Particle.DAMAGE_INDICATOR;
            case DUST_PLUME -> Particle.DUST_PLUME;
            case ELECTRIC -> Particle.ELECTRIC_SPARK;
            case END_ROD -> Particle.END_ROD;
            case FLAME -> Particle.FLAME;
            case FLASH -> Particle.FIREWORK;
            case GLOW -> Particle.GLOW;
            case GUST -> Particle.SMALL_GUST;
            case HAPPY -> Particle.HAPPY_VILLAGER;
            case NOTE -> Particle.NOTE;
            case PORTAL -> Particle.REVERSE_PORTAL;
            case SMOKE -> Particle.LARGE_SMOKE;
            case SONIC -> Particle.SCULK_CHARGE_POP;
            case SOUL -> Particle.SOUL;
            case SWEEP -> Particle.SWEEP_ATTACK;
            case WAX -> Particle.WAX_ON;
            case WITCH -> Particle.WITCH;
        };
    }

    private Sound tone() {
        return switch (look.tone()) {
            case BOOM -> Sound.ENTITY_GENERIC_EXPLODE;
            case CHIME -> Sound.BLOCK_AMETHYST_BLOCK_CHIME;
            case CLICK -> Sound.BLOCK_DISPENSER_FAIL;
            case CRACK -> Sound.BLOCK_DEEPSLATE_BREAK;
            case FIRE -> Sound.ENTITY_BLAZE_SHOOT;
            case GHOST -> Sound.ENTITY_VEX_CHARGE;
            case HORN -> Sound.ENTITY_HORSE_ANGRY;
            case HUM -> Sound.BLOCK_BEACON_POWER_SELECT;
            case SWEEP -> Sound.ENTITY_PLAYER_ATTACK_SWEEP;
            case WIND -> Sound.ENTITY_BREEZE_SHOOT;
            case ZAP -> Sound.ENTITY_GUARDIAN_ATTACK;
        };
    }
}
