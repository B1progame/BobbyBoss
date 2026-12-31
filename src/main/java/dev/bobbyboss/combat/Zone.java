package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.combat.HitTracker;
import dev.bobbyboss.vfx.Effect;
import dev.bobbyboss.vfx.Prop;
import dev.bobbyboss.vfx.Vfx;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** A marked ring on the floor (optionally with a safe middle) that erupts after a delay. */
final class Zone implements Effect {
    private final Battlefield field;
    private final Fighter source;
    private final Location at;
    private final double inner;
    private final double outer;
    private final int delay;
    private final double damage;
    private final double knockback;
    private final HitTracker hits;
    private final Material eruption;
    private int age;

    Zone(Battlefield field, Fighter source, Location at, double inner, double outer, int delay, double damage,
         double knockback, HitTracker hits, Material eruption) {
        this.field = field;
        this.source = source;
        this.at = at.clone();
        this.inner = inner;
        this.outer = outer;
        this.delay = delay;
        this.damage = damage;
        this.knockback = knockback;
        this.hits = hits;
        this.eruption = eruption;
    }

    static double flat(Location a, Location b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    @Override
    public boolean tick() {
        Vfx vfx = field.vfx();
        if (age % 4 == 0 && age < delay) {
            var colour = age > delay - 10 ? Vfx.DANGER : Vfx.ORANGE;
            vfx.ring(at, outer, colour);
            if (inner > 0) vfx.ring(at, inner, Vfx.GOLD);
        }
        if (age == delay) {
            vfx.sound(at, outer > 6 ? Sound.ENTITY_GENERIC_EXPLODE : Sound.BLOCK_ANCIENT_DEBRIS_BREAK, 2f, .7f);
            vfx.particle(Particle.EXPLOSION, at.clone().add(0, .6, 0), outer > 6 ? 8 : 1, outer * .5, 0);
            vfx.debris(at.clone().add(0, .2, 0), at.clone().subtract(0, .5, 0).getBlock().getBlockData(),
                    (int) Math.min(60, outer * 8), outer * .5);
            if (eruption != null) {
                double w = Math.min(1.6, outer * .8);
                field.effect(new Prop(field.tags(), at, eruption, 14, t ->
                        Prop.box(0, -3 + Math.min(3, t), 0, w, 3, w, .6, 0)));
            }
            for (Player p : field.targets()) {
                Location l = p.getLocation();
                double d = flat(l, at);
                if (d <= outer && d >= inner && Math.abs(l.getY() - at.getY()) < 4 && hits.first(p.getUniqueId())) {
                    field.hit(p, source, damage, at, knockback);
                }
            }
        }
        return ++age <= delay;
    }
}
