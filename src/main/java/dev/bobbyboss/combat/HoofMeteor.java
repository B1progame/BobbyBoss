package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.combat.HitTracker;
import dev.bobbyboss.vfx.Effect;
import dev.bobbyboss.vfx.Prop;
import dev.bobbyboss.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * One meteor: a tumbling cluster of rock that comes in at an angle with a fire and smoke trail,
 * bursts into flying chunks and leaves a smouldering crater for a few seconds (displays only).
 */
final class HoofMeteor implements Effect {
    private static final int IMPACT = 34;
    private static final int FALL = 26;
    private static final double HEIGHT = 26;
    private static final Material[] ROCK = {Material.MAGMA_BLOCK, Material.BLACKSTONE, Material.BASALT,
            Material.BLACKSTONE, Material.GILDED_BLACKSTONE, Material.MAGMA_BLOCK};

    private final Battlefield field;
    private final Fighter source;
    private final Location spot;
    private final double radius;
    private final double damage;
    private final double knockback;
    private final HitTracker struck;
    private final List<Effect> parts = new ArrayList<>();
    private final double slantX;
    private final double slantZ;
    private int age;

    HoofMeteor(Battlefield field, Fighter source, Location spot, double radius, double damage, double knockback,
               HitTracker struck) {
        this.field = field;
        this.source = source;
        this.spot = spot.clone();
        this.radius = radius;
        this.damage = damage;
        this.knockback = knockback;
        this.struck = struck;
        double a = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
        this.slantX = Math.cos(a) * 11;
        this.slantZ = Math.sin(a) * 11;
    }

    private static double random(double from, double to) {
        return ThreadLocalRandom.current().nextDouble(from, to);
    }

    /** Where the centre of the rock is, relative to the landing spot. */
    private double[] path(int t) {
        double left = 1 - Math.clamp((double) t / FALL, 0, 1);
        return new double[] {slantX * left, HEIGHT * left, slantZ * left};
    }

    private void launch() {
        double size = radius * .55;
        for (int i = 0; i < ROCK.length; i++) {
            double ox = i == 0 ? 0 : random(-.5, .5) * size;
            double oy = i == 0 ? 0 : random(-.4, .5) * size;
            double oz = i == 0 ? 0 : random(-.5, .5) * size;
            double s = i == 0 ? size * 1.2 : size * random(.45, .8);
            double spin = random(-.35, .35);
            double phase = random(0, 6);
            parts.add(new Prop(field.tags(), spot, ROCK[i], FALL, t -> {
                double[] p = path(t);
                return Prop.box(p[0] + ox, p[1] + oy, p[2] + oz, s, s, s, phase + t * spin, phase + t * spin * 1.7);
            }));
        }
    }

    private void burst() {
        Vfx vfx = field.vfx();
        vfx.sound(spot, Sound.ENTITY_GENERIC_EXPLODE, 3f, .55f);
        vfx.sound(spot, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2f, .6f);
        vfx.particle(Particle.EXPLOSION_EMITTER, spot.clone().add(0, 1, 0), 1, 0, 0);
        vfx.particle(Particle.LAVA, spot.clone().add(0, .5, 0), 30, radius * .5, 0);
        vfx.particle(Particle.CAMPFIRE_COSY_SMOKE, spot.clone().add(0, .5, 0), 25, radius * .6, .03);
        var floor = spot.clone().subtract(0, .5, 0).getBlock().getBlockData();
        vfx.debris(spot.clone().add(0, .3, 0), floor, 80, radius * .7);
        int chunks = (int) Math.round(7 * Math.min(1, field.settings().quality.particles));
        for (int i = 0; i < chunks; i++) {
            double a = random(0, Math.PI * 2);
            double v = random(.12, .35);
            double up = random(.35, .7);
            double s = random(.2, .55);
            Material m = i % 2 == 0 && floor.getMaterial().isSolid() ? floor.getMaterial() : ROCK[i % ROCK.length];
            parts.add(new Prop(field.tags(), spot, m, 30, t -> Prop.box(Math.cos(a) * v * t,
                    Math.max(0, up * t - .035 * t * t), Math.sin(a) * v * t, s, s, s, t * .4, t * .5)));
        }
        // crater: a thin scorched overlay that fades by shrinking; no block is changed
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 8;
            double d = i == 8 ? 0 : radius * random(.5, .8);
            double s = i == 8 ? radius * 1.1 : radius * random(.35, .6);
            double h = .05 + i * .004;
            parts.add(new Prop(field.tags(), spot, i % 3 == 0 ? Material.MAGMA_BLOCK : Material.BLACKSTONE, 90, t -> {
                double k = t < 60 ? 1 : Math.max(0, (90 - t) / 30.0);
                return Prop.box(Math.cos(a) * d, 0, Math.sin(a) * d, s * k, h, s * k, a, 0);
            }));
        }
        for (Player p : field.targets()) {
            Location l = p.getLocation();
            if (Zone.flat(l, spot) <= radius && Math.abs(l.getY() - spot.getY()) < 3
                    && struck.first(p.getUniqueId())) {
                p.setFireTicks(Math.max(p.getFireTicks(), 40));
                field.hit(p, source, damage, spot, knockback);
            }
        }
    }

    @Override
    public boolean tick() {
        Vfx vfx = field.vfx();
        if (age < IMPACT && age % 3 == 0) {
            vfx.ring(spot, radius, age > IMPACT - 10 ? Vfx.DANGER : Vfx.ORANGE);
            vfx.ring(spot, Math.max(.3, radius * age / IMPACT), Vfx.ORANGE);
        }
        int flying = age - (IMPACT - FALL);
        if (flying == 0) {
            launch();
            vfx.sound(spot, Sound.ENTITY_BLAZE_SHOOT, 3f, .5f);
        }
        if (flying > 0 && flying < FALL) {
            double[] p = path(flying);
            Location at = spot.clone().add(p[0], p[1] + radius * .3, p[2]);
            vfx.particle(Particle.FLAME, at, 14, radius * .25, .02);
            dev.bobbyboss.bedrock.Bedrock.marker(at, radius);
            vfx.particle(Particle.LARGE_SMOKE, at.clone().add(p[0] * .08, p[1] * .08, p[2] * .08), 6, radius * .2, .01);
        }
        if (age == IMPACT) burst();
        parts.removeIf(e -> {
            if (e.tick()) return false;
            e.remove();
            return true;
        });
        return ++age < IMPACT + 92;
    }

    @Override
    public void remove() {
        parts.forEach(Effect::remove);
        parts.clear();
    }
}
