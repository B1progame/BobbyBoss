package dev.bobbyboss.combat;

import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.Steering;
import dev.bobbyboss.core.combat.WaveMath;
import dev.bobbyboss.vfx.Vfx;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * Golden Corral: he gallops most of a circle around a player, leaving a fence, then stomps the
 * inside. Leave through the gap (the last sixth of the circle) or be outside already.
 */
public final class CorralAttack extends Attack {
    private static final double ARC = Math.PI * 2 * 5 / 6;
    private static final int RUN = 46;
    private static final int WARNING = 45;
    private final double radius;
    private final Location middle;
    private final double start;
    private final Map<UUID, Integer> touched = new HashMap<>();

    public CorralAttack(Battlefield field, Fighter self, Player target, double damage, double knockback,
                        double radius, float speed) {
        super(field, self, damage, knockback, speed);
        this.radius = Math.min(radius, field.radius() - 3);
        Location c = field.centre();
        Location t = target.getLocation();
        double[] m = Steering.clamp(t.getX(), t.getZ(), c.getX(), c.getZ(), field.radius() - this.radius);
        this.middle = new Location(t.getWorld(), m[0], t.getY(), m[1]);
        Location s = self.position();
        this.start = Math.atan2(s.getZ() - middle.getZ(), s.getX() - middle.getX());
    }

    private Location point(double angle) {
        return middle.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }

    @Override
    protected boolean step() {
        Vfx vfx = field.vfx();
        if (tick == 0) {
            self.play(Clip.GALLOP, 1.4f);
            field.warn("corral");
            field.hint("fight.corral-hint");
        }
        double drawn = ARC * Math.min(1, (double) tick / RUN);
        if (tick <= RUN) {
            Location next = point(start + drawn);
            Location at = self.position();
            self.face(next, 90);
            // if terrain blocks the way the fence still closes; he just stays where he can
            self.move(Math.clamp(next.getX() - at.getX(), -1.5, 1.5), Math.clamp(next.getZ() - at.getZ(), -1.5, 1.5),
                    field.centre(), field.radius());
            if (tick % 3 == 0) vfx.sound(self.position(), Sound.ENTITY_HORSE_GALLOP, 2.5f, .8f);
        }
        if (tick % 4 == 0) {
            for (double a = 0; a <= drawn; a += .9 / radius) {
                Location p = point(start + a);
                vfx.cloud(Vfx.GOLD, p.clone().add(0, .4, 0), 1, 0);
                vfx.cloud(Vfx.GOLD, p.add(0, 1.3, 0), 1, 0);
            }
        }
        fence(drawn);
        int boom = RUN + WARNING;
        if (tick == RUN) {
            self.face(middle, 180);
            self.play(Clip.SLAM, (float) Clip.SLAM_IMPACT / WARNING);
        }
        if (tick > RUN && tick < boom && tick % 5 == 0) {
            for (double r = 2; r < radius; r += 2.5) vfx.ring(middle, r, tick > boom - 14 ? Vfx.DANGER : Vfx.ORANGE);
            // the way out
            vfx.line(middle, Math.cos(start + ARC + (Math.PI * 2 - ARC) / 2),
                    Math.sin(start + ARC + (Math.PI * 2 - ARC) / 2), radius + 2, 0, Vfx.GOLD);
            vfx.sound(middle, Sound.BLOCK_NOTE_BLOCK_BASS, 2f, .5f + (float) (tick - RUN) / WARNING);
        }
        if (tick == boom) {
            vfx.sound(middle, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, .5f);
            Waves.spawn(field, self, middle, radius, 0, 0, 1.3);
            for (Player p : field.targets()) {
                Location l = p.getLocation();
                if (Math.hypot(l.getX() - middle.getX(), l.getZ() - middle.getZ()) < radius - .5
                        && Math.abs(l.getY() - middle.getY()) < 4 && hits.first(p.getUniqueId())) {
                    field.hit(p, self, damage, middle, knockback);
                }
            }
        }
        return tick >= boom + 25;
    }

    /** Touching the fence costs a third of the stomp and throws you back in, at most once a second. */
    private void fence(double drawn) {
        if (tick >= RUN + WARNING) return;
        for (Player p : field.targets()) {
            Location l = p.getLocation();
            double dx = l.getX() - middle.getX();
            double dz = l.getZ() - middle.getZ();
            double angle = ((Math.atan2(dz, dx) - start) % (Math.PI * 2) + Math.PI * 4) % (Math.PI * 2);
            if (Math.abs(Math.hypot(dx, dz) - radius) > .8 || angle > drawn) continue;
            double ground = Ground.height(l.getWorld(), l.getX(), l.getZ(), l.getY());
            if (!Double.isNaN(ground) && !WaveMath.grounded(l.getY() - ground, 1)) continue;
            if (tick - touched.getOrDefault(p.getUniqueId(), -100) < 20) continue;
            touched.put(p.getUniqueId(), tick);
            field.hit(p, self, damage / 3, middle.clone().add(dx * 1.6, 0, dz * 1.6), .8);
        }
    }
}
