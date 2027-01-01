package dev.bobbyboss.boss;

import dev.bobbyboss.combat.Battlefield;
import dev.bobbyboss.combat.Waves;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.model.Variant;
import dev.bobbyboss.vfx.Prop;
import dev.bobbyboss.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;

/**
 * Bobby's birth, about 14 seconds: a rune circle draws itself, four hoof pillars rise, clone
 * spirits circle and pour into the centre, he climbs out of the ground and rears.
 */
final class Ritual {
    static final int TICKS = 280;
    private static final double CIRCLE = 9;
    private static final int RUNES = 20;

    private final Battlefield field;
    private final Fighter boss;
    private final Location centre;
    private final List<Fighter> spirits = new ArrayList<>();

    Ritual(Battlefield field, Fighter boss, Location centre) {
        this.field = field;
        this.boss = boss;
        this.centre = centre.clone();
    }

    void tick(int t) {
        Vfx vfx = field.vfx();
        if (t <= 40 && t % 2 == 0) rune(t / 2 - 1);
        if (t % 20 == 1 && t < 200) vfx.sound(centre, Sound.ENTITY_WARDEN_HEARTBEAT, 4f, .5f + t / 260f);
        if (t % 3 == 0 && t < 240) {
            vfx.ring(centre, CIRCLE, Vfx.GOLD);
            if (t > 30) vfx.ring(centre, CIRCLE * .6, Vfx.DARK);
            if (t > 60) vfx.spiral(centre, CIRCLE * .6, 1.5, t, Vfx.ORANGE);
        }
        if (t == 40) pillars();
        if (t == 20) diamonds();
        if (t >= 80 && t <= 98 && (t - 80) % 6 == 0) crown((t - 80) / 6);
        if (t == 60) {
            core();
            helix();
        }
        if (t == 150) halo();
        if (t == 70) summonSpirits();
        orbit(t);
        if (t > 90 && t < 190 && t % 2 == 0) beams(t);
        if (t == 110 || t == 150) Waves.spawn(field, boss, centre, 11, 0, 0, .8);
        if (t >= 150 && t <= 210) {
            // he climbs out of the ground
            double f = (t - 150) / 60.0;
            boss.place(centre.clone().add(0, -3.5 * boss.scale * (1 - f), 0));
            boss.reveal(1);
            if (t % 4 == 0) {
                vfx.debris(centre.clone().add(0, .3, 0), centre.clone().subtract(0, .5, 0).getBlock().getBlockData(),
                        40, 2.5);
                vfx.particle(Particle.CAMPFIRE_COSY_SMOKE, centre.clone().add(0, .5, 0), 10, 2, .02);
                vfx.sound(centre, Sound.BLOCK_ROOTED_DIRT_BREAK, 4f, .5f);
            }
        }
        if (t == 150) vfx.sound(centre, Sound.ENTITY_WARDEN_EMERGE, 4f, .6f);
        if (t == 190) {
            dissolve();
            burst(core(190), 36, .42, .55);
        }
        if (t == 212) {
            boss.place(centre);
            boss.play(Clip.SLAM);
            vfx.sound(centre, Sound.ENTITY_HORSE_ANGRY, 4f, .45f);
        }
        if (t == 212 + Clip.SLAM_IMPACT) {
            vfx.sound(centre, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 4f, .5f);
            vfx.sound(centre, Sound.ENTITY_ENDER_DRAGON_GROWL, 3f, .7f);
            vfx.sound(centre, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 4f, .8f);
            vfx.particle(Particle.EXPLOSION_EMITTER, centre.clone().add(0, 1, 0), 2, 1, 0);
            vfx.particle(Particle.TOTEM_OF_UNDYING, centre.clone().add(0, 3, 0), 200, 3, .7);
            vfx.cloud(Vfx.GOLD, centre.clone().add(0, 1, 0), 150, 4);
            Waves.spawn(field, boss, centre, 14, 0, 0, 1.4);
            shockRing();
            burst(centre.clone().add(0, 1, 0), 30, .3, .9);
            for (int i = 0; i < 6; i++) centre.getWorld().strikeLightningEffect(around(i * Math.PI / 3, CIRCLE, 0));
        }
    }

    /** A second ring of floating, tumbling pieces that turns against the first and rises. */
    private void diamonds() {
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            field.effect(new Prop(field.tags(), centre, i % 2 == 0 ? Material.RAW_GOLD_BLOCK : Material.SHROOMLIGHT,
                    170, t -> {
                double turn = a - t * .035;
                double size = .55 * ease(t / 20.0) * ease((170 - t) / 20.0);
                double y = .3 + 1.4 * ease(t / 120.0) + Math.sin(t * .12 + a * 2) * .25;
                return Prop.box(Math.cos(turn) * CIRCLE * .6, y, Math.sin(turn) * CIRCLE * .6, size, size, size,
                        t * .09, .78);
            }));
        }
    }

    /** A golden cube lands above each pillar, with a flash. */
    private void crown(int i) {
        double a = Math.PI / 4 + i * Math.PI / 2;
        Location top = around(a, CIRCLE, 6.6);
        field.effect(new Prop(field.tags(), centre, Material.GOLD_BLOCK, 132, t -> {
            double size = 1.1 * ease(t / 10.0) * ease((132 - t) / 12.0);
            double y = 7.2 + Math.sin(t * .1 + i) * .3;
            return Prop.box(Math.cos(a) * CIRCLE, y, Math.sin(a) * CIRCLE, size, size, size, t * .11, .8);
        }));
        centre.getWorld().strikeLightningEffect(top);
        field.vfx().particle(Particle.END_ROD, top.clone().add(0, 1, 0), 30, .5, .12);
    }

    private Location core(int t) {
        return centre.clone().add(0, 2 + Math.max(0, t - 90) / 40.0, 0);
    }

    /** The heart the beams feed: it grows, turns ever faster and beats, then bursts. */
    private void core() {
        int life = 130;
        for (int k = 0; k < 2; k++) {
            boolean outer = k == 1;
            field.effect(new Prop(field.tags(), centre, outer ? Material.YELLOW_STAINED_GLASS : Material.GOLD_BLOCK,
                    life, t -> {
                double grow = ease(t / 100.0);
                double size = (.2 + 1.4 * grow) * (1 + .12 * Math.sin(t * .35)) * (outer ? 1.6 : 1);
                double spin = t * t * .0011 * (outer ? -1 : 1);
                double y = core(t + 60).getY() - centre.getY();
                return Prop.box(0, y - size / 2, 0, size, size, size, spin, spin * .6);
            }));
        }
    }

    /** Sixteen sparks of gold spiralling up into the heart. */
    private void helix() {
        for (int i = 0; i < 16; i++) {
            int n = i;
            field.effect(new Prop(field.tags(), centre, Material.GOLD_BLOCK, 128, t -> {
                double p = ((t + n * 5) % 50) / 50.0;
                double a = n * Math.PI / 4 + p * 5 + t * .02;
                double r = CIRCLE * .55 * (1 - p) + .4;
                double y = (core(t + 60).getY() - centre.getY()) * p;
                double size = .34 * ease(p * 5) * ease((1 - p) * 5) * ease(t / 12.0);
                return Prop.box(Math.cos(a) * r, y, Math.sin(a) * r, size, size, size, a * 2, .7);
            }));
        }
    }

    /** A turning crown of light that rises out of the ground with him. */
    private void halo() {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            boolean gold = i % 2 == 0;
            field.effect(new Prop(field.tags(), centre, gold ? Material.GOLD_BLOCK : Material.SEA_LANTERN,
                    90, t -> {
                double turn = a + t * .07;
                double up = ease(t / 70.0);
                double r = 4.5 - 2 * up;
                double size = ease(t / 10.0) * ease((90 - t) / 14.0);
                return Prop.box(Math.cos(turn) * r, .2 + 4.6 * up, Math.sin(turn) * r, .3 * size,
                        (gold ? 1.1 : .5) * size, .3 * size, -turn, 0);
            }));
        }
    }

    /** Shards thrown out on arcs, shrinking as they fall. */
    private void burst(Location from, int count, double speed, double lift) {
        Material[] kinds = {Material.GOLD_BLOCK, Material.RAW_GOLD_BLOCK, Material.BLACK_CONCRETE};
        double height = from.getY() - centre.getY();
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            double v = speed * (.7 + (i % 5) * .15);
            double vy = lift * (.5 + (i % 3) * .3);
            field.effect(new Prop(field.tags(), centre, kinds[i % 3], 36, t -> {
                double size = (.25 + (a % .3)) * ease((36 - t) / 16.0);
                return Prop.box(Math.cos(a) * v * t, Math.max(0, height + vy * t - .025 * t * t),
                        Math.sin(a) * v * t, size, size, size, t * .3, t * .25);
            }));
        }
    }

    /** A ring of gold that races outward along the ground when he lands. */
    private void shockRing() {
        int parts = 28;
        for (int i = 0; i < parts; i++) {
            double a = i * Math.PI * 2 / parts;
            field.effect(new Prop(field.tags(), centre, Material.GOLD_BLOCK, 26, t -> {
                double out = ease(t / 24.0);
                double r = 1.5 + 13 * out;
                double fade = ease((26 - t) / 10.0);
                return Prop.box(Math.cos(a) * r, .05, Math.sin(a) * r, .5 * fade, 1.2 * fade,
                        r * Math.PI * 2 / parts * .7 * fade, -a, 0);
            }));
        }
    }

    /** 0 to 1, fast at first and settling without overshoot. */
    private static double ease(double x) {
        double p = 1 - Math.clamp(x, 0, 1);
        return 1 - p * p * p;
    }

    private Location around(double angle, double radius, double y) {
        return centre.clone().add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }

    /** One glowing tile of the circle; they then turn slowly. */
    private void rune(int i) {
        if (i < 0 || i >= RUNES) return;
        double a = i * Math.PI * 2 / RUNES;
        int born = i * 2 + 2;
        field.effect(new Prop(field.tags(), centre, i % 2 == 0 ? Material.GOLD_BLOCK : Material.BLACK_CONCRETE,
                TICKS - born, t -> {
            double turn = a + (t + born) * .008;
            double grow = Math.min(1, t / 8.0);
            return Prop.box(Math.cos(turn) * CIRCLE, .02, Math.sin(turn) * CIRCLE, 1.1 * grow, .08, 1.9 * grow,
                    -turn, 0);
        }));
    }

    private void pillars() {
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            double x = Math.cos(a) * CIRCLE;
            double z = Math.sin(a) * CIRCLE;
            Material[] layers = {Material.BLACKSTONE, Material.BLACKSTONE, Material.GOLD_BLOCK,
                    Material.BLACK_CONCRETE};
            for (int l = 0; l < layers.length; l++) {
                int level = l;
                double w = l == 3 ? 1.9 : 1.3;
                field.effect(new Prop(field.tags(), centre, layers[l], TICKS - 40, t -> {
                    double rise = ease(t / 40.0);
                    double sink = t > 210 ? Math.min(1, (t - 210) / 30.0) : 0;
                    double y = -6 + (6 + level * 1.6) * rise - sink * 8;
                    return Prop.box(x, y, z, w, 1.6, w, -a, 0);
                }));
            }
            field.vfx().sound(around(a, CIRCLE, 0), Sound.BLOCK_DEEPSLATE_BREAK, 4f, .5f);
        }
    }

    private void summonSpirits() {
        Variant[] kinds = {Variant.SWIFT, Variant.HEAVY, Variant.GUARDIAN, Variant.TRICKSTER};
        for (int i = 0; i < kinds.length; i++) {
            Fighter f = new Fighter(field.tags(), kinds[i], around(i * Math.PI / 2, CIRCLE * .75, 1), .9, 1, 45,
                    false);
            f.play(Clip.GALLOP);
            spirits.add(f);
        }
        field.vfx().sound(centre, Sound.ENTITY_EVOKER_PREPARE_SUMMON, 4f, .6f);
    }

    private void orbit(int t) {
        for (int i = 0; i < spirits.size(); i++) {
            Fighter f = spirits.get(i);
            // the circle tightens and climbs as they are drawn in
            double pull = Math.max(0, (t - 140) / 50.0);
            double r = CIRCLE * .75 * (1 - Math.min(.95, pull));
            double a = i * Math.PI / 2 + t * (.05 + pull * .12);
            Location at = around(a, r, 1.2 + pull * 3 + Math.sin(t * .15 + i) * .4);
            at.setYaw((float) Math.toDegrees(a));
            f.place(at);
            f.turn((float) Math.toDegrees(.05 + pull * .12));
            f.tick();
            if (t % 3 == 0) field.vfx().particle(Particle.SOUL_FIRE_FLAME, at.clone().add(0, 1, 0), 3, .3, .01);
        }
    }

    private void beams(int t) {
        Location core = centre.clone().add(0, 2 + (t - 90) / 40.0, 0);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            Location from = around(a, CIRCLE, 6.4);
            var step = core.toVector().subtract(from.toVector()).multiply(1.0 / 14);
            for (int k = 0; k < 14; k++) {
                from.add(step);
                if ((k + t / 2) % 3 != 0) field.vfx().cloud(Vfx.GOLD, from, 1, .05);
            }
        }
        field.vfx().particle(Particle.END_ROD, core, 6, .5, .05);
    }

    private void dissolve() {
        for (Fighter f : spirits) {
            field.vfx().particle(Particle.SOUL, f.position().add(0, 1, 0), 30, .6, .08);
            f.remove();
        }
        spirits.clear();
        field.vfx().sound(centre, Sound.BLOCK_BEACON_POWER_SELECT, 4f, .5f);
        centre.getWorld().spawnParticle(Particle.FLASH, centre.clone().add(0, 3, 0), 1, org.bukkit.Color.WHITE);
    }

    void remove() {
        spirits.forEach(Fighter::remove);
        spirits.clear();
    }
}
