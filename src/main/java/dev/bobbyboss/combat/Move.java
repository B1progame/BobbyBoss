package dev.bobbyboss.combat;

import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.combat.HitTracker;
import dev.bobbyboss.vfx.Prop;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntFunction;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.joml.Matrix4f;

/** Shared tools of the arsenal attacks. */
abstract class Move extends Attack {
    protected final AttackType type;
    protected final double range;

    protected Move(AttackType type, Battlefield field, Fighter self, double damage, double knockback, double range,
                   float speed) {
        super(field, self, damage, knockback, speed);
        this.type = type;
        this.range = range;
    }

    /** Warning, survival hint, animation and sound at the start. */
    protected void cast(Clip clip, Sound sound) {
        self.play(clip, speed);
        field.warn(type.key());
        field.hint("fight.hint." + type.key());
        field.vfx().sound(self.position(), sound, 3f, .7f);
    }

    protected Location mouth() {
        return self.position().add(self.forwardX() * 1.6 * self.scale, 1.7 * self.scale,
                self.forwardZ() * 1.6 * self.scale);
    }

    protected Location floor(Location at) {
        double y = Ground.height(at.getWorld(), at.getX(), at.getZ(), at.getY());
        if (Double.isNaN(y)) y = self.position().getY();
        Location out = at.clone();
        out.setY(y);
        return out;
    }

    protected boolean airborne(Player p) {
        Location l = p.getLocation();
        double y = Ground.height(l.getWorld(), l.getX(), l.getZ(), l.getY());
        return !Double.isNaN(y) && l.getY() - y > .5;
    }

    protected List<Player> shuffled() {
        List<Player> out = new ArrayList<>(field.targets());
        Collections.shuffle(out);
        return out;
    }

    protected static double random(double from, double to) {
        return ThreadLocalRandom.current().nextDouble(from, to);
    }

    protected void zone(Location at, double inner, double outer, int delay, HitTracker tracker, Material eruption) {
        field.effect(new Zone(field, self, floor(at), inner, outer, delay, damage, knockback, tracker, eruption));
    }

    protected void prop(Location origin, Material material, int life, IntFunction<Matrix4f> shape) {
        field.effect(new Prop(field.tags(), origin, material, life, shape));
    }

    protected void strike(Player p, HitTracker tracker, Location origin, double factor) {
        if (tracker.first(p.getUniqueId())) field.hit(p, self, damage * factor, origin, knockback);
    }

    protected int players() {
        return Math.max(1, field.targets().size());
    }
}
