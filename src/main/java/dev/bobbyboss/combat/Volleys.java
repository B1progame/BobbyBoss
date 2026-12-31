package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.combat.HitTracker;
import dev.bobbyboss.vfx.Effect;
import dev.bobbyboss.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Fast shots aimed at individual players. Every one is announced by a short sight line and fixes its
 * course before it arrives, so a player who keeps moving can get out of the way.
 */
final class Volleys {
    private Volleys() {
    }

    static Attack create(AttackType type, Battlefield f, Fighter s, double d, double k, double r, float v) {
        return switch (type) {
            // shots, ticks between shots, warning, speed, homing ticks, lead ticks, fan
            case GOLD_BOLTS -> new Volley(type, f, s, d, k, r, v, new Shot(5, 11, 12, 1.8, 0, 0, 1));
            case SEEKERS -> new Volley(type, f, s, d, k, r, v, new Shot(2, 18, 14, 1.0, 16, 0, 1));
            case LASER_BURST -> new Volley(type, f, s, d, k, r, v, new Shot(3, 14, 10, 4.5, 0, 9, 1));
            case SHOE_VOLLEY -> new Volley(type, f, s, d, k, r, v, new Shot(3, 14, 12, 1.6, 0, 3, 3));
            case SNIPE -> new Volley(type, f, s, d, k, r, v, new Shot(2, 26, 20, 7.0, 0, 3, 1));
            case CROSSFIRE -> new Volley(type, f, s, d, k, r, v, new Shot(3, 18, 16, 1.5, 0, 0, 4));
            default -> throw new IllegalArgumentException(type.name());
        };
    }

    private record Shot(int count, int interval, int warning, double speed, int homing, int lead, int fan) {
    }

    private static Location body(Player p) {
        return p.getLocation().add(0, 1, 0);
    }

    private static final class Volley extends Move {
        private final Shot shot;
        private final List<Player> marked = new ArrayList<>();
        private final List<Location> before = new ArrayList<>();
        private final List<Location> aim = new ArrayList<>();

        Volley(AttackType type, Battlefield f, Fighter s, double d, double k, double r, float v, Shot shot) {
            super(type, f, s, d, k, r, v);
            this.shot = shot;
        }

        /** The muzzle: his eyes, or for crossfire the corners of a square around the victim. */
        private Location muzzle(Location target, int n) {
            if (type == AttackType.CROSSFIRE) {
                double a = Math.PI / 2 * n + Math.PI / 4;
                return target.clone().add(Math.cos(a) * 11, 3, Math.sin(a) * 11);
            }
            if (type == AttackType.LASER_BURST || type == AttackType.SNIPE) return self.eyes()[n % 2];
            return mouth();
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) cast(Clip.CHARGE_WINDUP, Sound.ENTITY_EVOKER_PREPARE_ATTACK);
            int t = tick % (shot.warning + shot.interval);
            int round = tick / (shot.warning + shot.interval);
            if (round >= shot.count) return tick >= shot.count * (shot.warning + shot.interval) + 10;
            if (t == 0) pick();
            if (!marked.isEmpty() && marked.getFirst().isOnline()) self.face(marked.getFirst().getLocation(), 25);
            int lock = shot.warning - 5;
            for (int i = 0; i < marked.size(); i++) {
                Player p = marked.get(i);
                if (!p.isOnline() || !p.getWorld().equals(self.position().getWorld())) continue;
                if (t == 0) before.set(i, body(p));
                if (t <= lock) {
                    // predict where the movement of the last ticks leads
                    Location now = body(p);
                    Vector lead = now.toVector().subtract(before.get(i).toVector())
                            .multiply(t == 0 ? 0 : (double) shot.lead / t);
                    lead.setY(0);
                    if (lead.length() > 6) lead.normalize().multiply(6);
                    aim.set(i, now.add(lead));
                }
                if (t < shot.warning && t % 2 == 0) {
                    for (int n = 0; n < (type == AttackType.CROSSFIRE ? shot.fan : 1); n++) {
                        sight(muzzle(aim.get(i), n), aim.get(i), t > lock);
                    }
                    vfx.ring(aim.get(i).clone().add(0, -.9, 0), .9, t > lock ? Vfx.DANGER : Vfx.ORANGE);
                    vfx.sound(aim.get(i), Sound.BLOCK_NOTE_BLOCK_BIT, 1f, .9f + t / 16f);
                }
                if (t == shot.warning) fire(p, aim.get(i));
            }
            return false;
        }

        private void pick() {
            marked.clear();
            before.clear();
            aim.clear();
            List<Player> players = shuffled();
            players.removeIf(p -> p.getLocation().distanceSquared(self.position()) > range * range);
            int count = Math.min(players.size(), 1 + (players() - 1) / 4);
            for (Player p : players.subList(0, count)) {
                marked.add(p);
                before.add(body(p));
                aim.add(body(p));
            }
        }

        private void sight(Location from, Location to, boolean locked) {
            Vector step = to.toVector().subtract(from.toVector());
            double length = step.length();
            if (length < 1) return;
            step.multiply(1 / length);
            Location at = from.clone();
            for (double d = 1; d < length; d += 1) {
                field.vfx().cloud(locked ? Vfx.DANGER : Vfx.ORANGE, at.add(step), 1, 0);
            }
        }

        private void fire(Player target, Location at) {
            HitTracker volley = new HitTracker();
            int shots = shot.fan;
            for (int n = 0; n < shots; n++) {
                Location from = muzzle(at, n);
                Vector way = at.toVector().subtract(from.toVector());
                if (way.lengthSquared() < .01) continue;
                way.normalize().multiply(shot.speed);
                if (type == AttackType.SHOE_VOLLEY) way.rotateAroundY(Math.toRadians((n - 1) * 9));
                field.effect(new Bolt(field, self, from, way, damage, knockback, volley,
                        shot.homing > 0 ? target : null, shot.homing, range * 1.3));
                field.vfx().sound(from, type == AttackType.SNIPE || type == AttackType.LASER_BURST
                        ? Sound.ENTITY_GUARDIAN_ATTACK : Sound.ENTITY_BLAZE_SHOOT, 2f, 1.4f);
            }
        }
    }

    /** One projectile: particles only, so there is nothing that could be left behind. */
    private static final class Bolt implements Effect {
        private final Battlefield field;
        private final Fighter source;
        private final Location at;
        private final Vector way;
        private final double damage;
        private final double knockback;
        private final HitTracker hits;
        private final Player homing;
        private final int homingTicks;
        private double left;
        private int age;

        Bolt(Battlefield field, Fighter source, Location from, Vector way, double damage, double knockback,
             HitTracker hits, Player homing, int homingTicks, double reach) {
            this.field = field;
            this.source = source;
            this.at = from.clone();
            this.way = way;
            this.damage = damage;
            this.knockback = knockback;
            this.hits = hits;
            this.homing = homing;
            this.homingTicks = homingTicks;
            this.left = reach;
        }

        @Override
        public boolean tick() {
            Vfx vfx = field.vfx();
            // it commits after the homing window, which is when to jump aside
            if (homing != null && age < homingTicks && homing.isOnline() && homing.getWorld().equals(at.getWorld())) {
                Vector wanted = body(homing).toVector().subtract(at.toVector());
                if (wanted.lengthSquared() > .01) {
                    double speed = way.length();
                    way.add(wanted.normalize().multiply(speed * .25)).normalize().multiply(speed);
                }
            }
            double speed = way.length();
            int steps = Math.max(1, (int) Math.ceil(speed / .5));
            Vector part = way.clone().multiply(1.0 / steps);
            for (int i = 0; i < steps; i++) {
                at.add(part);
                left -= speed / steps;
                vfx.cloud(Vfx.GOLD, at, 2, .08);
                if (at.getBlock().getType().isOccluding()) return burst();
                for (Player p : field.targets()) {
                    Location b = body(p);
                    if (b.getWorld().equals(at.getWorld()) && b.distanceSquared(at) < 1.1 * 1.1
                            && hits.first(p.getUniqueId())) {
                        field.hit(p, source, damage, at.clone().subtract(way), knockback);
                        return burst();
                    }
                }
            }
            vfx.particle(Particle.END_ROD, at, 1, 0, 0);
            age++;
            if (left > 0 && age < 100) return true;
            return burst();
        }

        private boolean burst() {
            field.vfx().particle(Particle.EXPLOSION, at, 1, 0, 0);
            field.vfx().particle(Particle.FLAME, at, 8, .2, .05);
            return false;
        }

        @Override
        public void remove() {
        }
    }
}
