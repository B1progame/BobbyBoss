package dev.bobbyboss.combat;

import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.vfx.Vfx;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Crownfall: a checked parabolic leap onto a marked spot, then a second wave. */
public final class LeapAttack extends Attack {
    private static final double APEX = 5;
    private final double radius;
    private final Location from;
    private final Location to;

    private LeapAttack(Battlefield field, Fighter self, Location to, double damage, double knockback,
                       double radius, float speed) {
        super(field, self, damage, knockback, speed);
        this.radius = radius;
        this.from = self.position();
        this.to = to;
    }

    /** Null when the landing spot or the arc is obstructed (roof, wall, edge). */
    public static LeapAttack plan(Battlefield field, Fighter self, Player target, double damage,
                                  double knockback, double radius, float speed) {
        Location from = self.position();
        Location t = target.getLocation();
        if (Math.hypot(t.getX() - field.centre().getX(), t.getZ() - field.centre().getZ()) > field.radius()) {
            return null;
        }
        double y = Ground.height(from.getWorld(), t.getX(), t.getZ(), t.getY());
        if (Double.isNaN(y) || Math.abs(y - from.getY()) > 4) return null;
        Location to = new Location(from.getWorld(), t.getX(), y, t.getZ());
        for (int i = 1; i <= 12; i++) {
            Location p = arc(from, to, i / 12.0);
            // clear() starts one block above the feet, which tolerates gentle slopes
            if (!Ground.clear(p.getWorld(), p.getX(), p.getY(), p.getZ(), .45 * self.scale, 1.6 * self.scale)) {
                return null;
            }
        }
        return new LeapAttack(field, self, to, damage, knockback, radius, speed);
    }

    private static Location arc(Location a, Location b, double f) {
        return new Location(a.getWorld(), a.getX() + (b.getX() - a.getX()) * f,
                a.getY() + (b.getY() - a.getY()) * f + 4 * APEX * f * (1 - f),
                a.getZ() + (b.getZ() - a.getZ()) * f);
    }

    @Override
    protected boolean step() {
        Vfx vfx = field.vfx();
        int takeoff = scaled(Clip.JUMP_TAKEOFF);
        int land = scaled(Clip.JUMP_LAND);
        if (tick == 0) {
            self.play(Clip.JUMP, speed);
            self.face(to, 180);
            field.warn("leap");
            vfx.sound(from, Sound.ENTITY_HORSE_JUMP, 2.5f, .5f);
        }
        if (tick < land && tick % 3 == 0) {
            vfx.ring(to, radius, Vfx.ORANGE);
            vfx.ring(to, Math.max(.5, radius * (1 - (double) tick / land)), Vfx.DANGER);
        }
        if (tick > takeoff && tick <= land) {
            self.place(arc(from, to, (double) (tick - takeoff) / (land - takeoff)));
            vfx.cloud(Vfx.GOLD, self.position().add(0, 1, 0), 6, .5);
        }
        if (tick == land) {
            self.place(to);
            vfx.sound(to, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, .5f);
            vfx.sound(to, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 1.5f, .6f);
            Waves.spawn(field, self, to, radius, damage, knockback, 1.1);
        }
        return tick >= scaled(Clip.JUMP_LAND + 16) + 30;
    }
}
