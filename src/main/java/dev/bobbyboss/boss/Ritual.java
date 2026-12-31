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
        if (t == 190) dissolve();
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
        }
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
                    double rise = Math.min(1, t / 40.0);
                    double sink = t > 210 ? (t - 210) / 30.0 : 0;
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
