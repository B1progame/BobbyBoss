package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.combat.HitTracker;
import dev.bobbyboss.vfx.Prop;
import dev.bobbyboss.vfx.Vfx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Fourteen attacks that test behaviour rather than position alone: each has its own rule. */
final class Gauntlet {
    private Gauntlet() {
    }

    static Attack create(AttackType type, Battlefield f, Fighter s, double d, double k, double r, float v) {
        return switch (type) {
            case LASSO -> new Lasso(f, s, d, k, r, v);
            case STATUE -> new Statue(f, s, d, k, r, v);
            case LOOK_AWAY -> new LookAway(f, s, d, k, r, v);
            case SPREAD -> new Spread(f, s, d, k, r, v);
            case HAVENS -> new Havens(f, s, d, k, r, v);
            case BOMB -> new Bomb(f, s, d, k, r, v);
            case HALVES -> new Halves(f, s, d, k, r, v);
            case TREMOR -> new Tremor(f, s, d, k, r, v);
            case ECHO -> new Echo(f, s, d, k, r, v);
            case STALKER -> new Stalker(f, s, d, k, r, v);
            case NOVA -> new Nova(f, s, d, k, r, v);
            case PENDULUM -> new Pendulum(f, s, d, k, r, v);
            case NOOSE -> new Noose(f, s, d, k, r, v);
            case PYLONS -> new Pylons(f, s, d, k, r, v);
            default -> null;
        };
    }

    /** A golden rope: get farther than its length before it pulls. */
    private static final class Lasso extends Move {
        private final List<Player> caught = new ArrayList<>();

        Lasso(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.LASSO, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.SPIN, Sound.ITEM_LEAD_TIED);
                shuffled().stream().filter(p -> Zone.flat(p.getLocation(), self.position()) < range)
                        .limit(1 + players() / 8).forEach(caught::add);
                if (caught.isEmpty()) return true;
            }
            caught.removeIf(p -> !p.isOnline() || p.isDead());
            Location from = mouth();
            for (var it = caught.iterator(); it.hasNext();) {
                Player p = it.next();
                if (Zone.flat(p.getLocation(), self.position()) > range) {
                    vfx.sound(p.getLocation(), Sound.ITEM_SHIELD_BREAK, 2f, 1.6f);
                    it.remove();
                } else if (tick % 2 == 0 && tick < 60) {
                    var step = p.getLocation().add(0, 1, 0).toVector().subtract(from.toVector()).multiply(1.0 / 16);
                    Location at = from.clone();
                    var rope = tick > 44 ? Vfx.DANGER : Vfx.GOLD;
                    for (int i = 0; i < 24; i++) {
                        at.add(step.clone().multiply(16.0 / 24));
                        // two strands twisted round each other
                        double a = i * .9 - tick * .5;
                        vfx.cloud(rope, at.clone().add(Math.cos(a) * .18, Math.sin(a) * .18, 0), 1, 0);
                        vfx.cloud(Vfx.DARK, at.clone().add(-Math.cos(a) * .18, -Math.sin(a) * .18, 0), 1, 0);
                    }
                    vfx.ring(p.getLocation().add(0, .9, 0), .7, rope);
                }
            }
            if (tick == 60) {
                for (Player p : caught) {
                    var pull = self.position().toVector().subtract(p.getLocation().toVector()).setY(0);
                    strike(p, hits, p.getLocation().add(0, -1, 0), 1);
                    if (pull.lengthSquared() > 1) p.setVelocity(pull.normalize().multiply(1.3).setY(.45));
                    vfx.sound(p.getLocation(), Sound.ITEM_TRIDENT_HIT, 2f, .6f);
                }
            }
            return tick >= 72;
        }
    }

    /** His eyes open: anyone who moves while he watches is punished. */
    private static final class Statue extends Move {
        private final Map<UUID, Location> last = new HashMap<>();

        Statue(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.STATUE, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) cast(Clip.REAR, Sound.ENTITY_WARDEN_SONIC_CHARGE);
            if (tick < 30 && tick % 4 == 0) vfx.ring(self.position(), 3 + (30 - tick) * .5, Vfx.ORANGE);
            if (tick == 30) vfx.sound(self.position(), Sound.BLOCK_BELL_RESONATE, 4f, .6f);
            if (tick >= 30 && tick < 75) {
                if (tick % 3 == 0) {
                    vfx.particle(Particle.FLAME, mouth().add(0, .8 * self.scale, 0), 14, .5, .01);
                    vfx.ring(self.position(), range * .5, Vfx.DANGER);
                }
                for (Player p : field.targets()) {
                    Location now = p.getLocation();
                    Location before = last.put(p.getUniqueId(), now);
                    // the first moments forgive momentum
                    if (tick > 36 && before != null && Zone.flat(before, now) > .09
                            && Zone.flat(now, self.position()) < range) {
                        strike(p, hits, now.clone().add(0, -1, 0), 1);
                    }
                }
            }
            return tick >= 85;
        }
    }

    /** A blinding flash from his face: turn your back. */
    private static final class LookAway extends Move {
        LookAway(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.LOOK_AWAY, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            Location head = self.position().add(0, 2 * self.scale, 0);
            if (tick == 0) cast(Clip.CHARGE_WINDUP, Sound.BLOCK_END_PORTAL_FRAME_FILL);
            if (tick < 40 && tick % 3 == 0) {
                vfx.particle(Particle.END_ROD, head, 6 + tick / 3, 2.2 - tick * .05, .01);
                vfx.cloud(tick > 28 ? Vfx.DANGER : Vfx.GOLD, head, 6, .5);
            }
            if (tick == 40) {
                vfx.sound(head, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 3f, 1.6f);
                vfx.particle(Particle.FIREWORK, head, 80, 1, .5);
                for (Player p : field.targets()) {
                    var to = head.toVector().subtract(p.getEyeLocation().toVector());
                    if (to.length() < range && p.getEyeLocation().getDirection().dot(to.normalize()) > .45) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 50, 0));
                        strike(p, hits, head, 1);
                    }
                }
            }
            return tick >= 54;
        }
    }

    /** A mark under everyone: keep apart. Alone, the mark stops and you leave it. */
    private static final class Spread extends Move {
        private Location locked;

        Spread(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.SPREAD, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) cast(Clip.NEIGH, Sound.BLOCK_SCULK_SHRIEKER_SHRIEK);
            List<Player> targets = field.targets();
            if (targets.isEmpty()) return true;
            boolean solo = targets.size() == 1;
            if (solo && tick == 30) locked = floor(targets.getFirst().getLocation());
            if (tick < 50 && tick % 3 == 0) {
                for (Player p : targets) {
                    vfx.ring(locked != null ? locked : p.getLocation(), range, tick > 36 ? Vfx.DANGER : Vfx.ORANGE);
                }
            }
            if (tick == 50) {
                for (Player p : targets) {
                    boolean caught = solo ? locked != null && Zone.flat(p.getLocation(), locked) < range
                            : targets.stream().anyMatch(o -> o != p && Zone.flat(o.getLocation(), p.getLocation()) < range);
                    vfx.particle(Particle.EXPLOSION, p.getLocation().add(0, 1, 0), 2, .5, 0);
                    if (caught) strike(p, hits, p.getLocation().add(1, 0, 0), 1);
                }
                vfx.sound(self.position(), Sound.ENTITY_GENERIC_EXPLODE, 2f, 1.1f);
            }
            return tick >= 62;
        }
    }

    /** Only the golden havens are safe. */
    private static final class Havens extends Move {
        private final List<Location> spots = new ArrayList<>();

        Havens(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.HAVENS, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.SUMMON, Sound.BLOCK_BEACON_ACTIVATE);
                List<Player> targets = shuffled();
                int count = Math.clamp(players() / 3, 2, 5);
                for (int i = 0; i < count; i++) {
                    Location base = targets.isEmpty() ? self.position() : targets.get(i % targets.size()).getLocation();
                    double a = random(0, Math.PI * 2);
                    Location spot = floor(base.add(Math.cos(a) * 8, 0, Math.sin(a) * 8));
                    if (Zone.flat(spot, field.centre()) > field.radius() - range) spot = floor(field.centre());
                    spots.add(spot);
                }
            }
            if (tick < 70 && tick % 4 == 0) {
                for (Location spot : spots) {
                    vfx.ring(spot, range, Vfx.GOLD);
                    vfx.spiral(spot, range * .6, 5, tick, Vfx.GOLD);
                }
                for (int i = 0; i < 30; i++) {
                    Location p = field.centre().add(random(-field.radius() * .75, field.radius() * .75), .2, random(-field.radius() * .75, field.radius() * .75));
                    if (spots.stream().noneMatch(s -> Zone.flat(s, p) < range)) {
                        vfx.cloud(tick > 50 ? Vfx.DANGER : Vfx.ORANGE, p, 2, .2);
                    }
                }
            }
            if (tick == 70) {
                vfx.sound(self.position(), Sound.ENTITY_GENERIC_EXPLODE, 4f, .5f);
                for (Player p : field.targets()) {
                    vfx.particle(Particle.EXPLOSION, p.getLocation().add(0, .5, 0), 1, 0, 0);
                    if (spots.stream().noneMatch(s -> Zone.flat(p.getLocation(), s) <= range)) {
                        strike(p, hits, p.getLocation().add(0, -1, 0), 1);
                    }
                }
            }
            return tick >= 82;
        }
    }

    /** A live horseshoe: pass it on by touching someone, or carry it back to him. */
    private static final class Bomb extends Move {
        private Player carrier;
        private int passed;

        Bomb(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.BOMB, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.KICK, Sound.ENTITY_TNT_PRIMED);
                carrier = shuffled().stream().findFirst().orElse(null);
            }
            if (carrier == null || !carrier.isOnline() || carrier.isDead()) return true;
            Location at = carrier.getLocation();
            if (tick % Math.max(2, (140 - tick) / 12) == 0) {
                vfx.cloud(Vfx.DANGER, at.clone().add(0, 2.5, 0), 8, .25);
                vfx.particle(Particle.FLAME, at.clone().add(0, 2.5, 0), 4, .2, .01);
                vfx.ring(at, range, tick > 90 ? Vfx.DANGER : Vfx.ORANGE);
                vfx.sound(at, Sound.BLOCK_NOTE_BLOCK_HAT, 2f, .5f + tick / 100f);
            }
            if (tick - passed > 12) {
                for (Player p : field.targets()) {
                    if (p != carrier && Zone.flat(p.getLocation(), at) < 1.6) {
                        carrier = p;
                        passed = tick;
                        vfx.sound(at, Sound.ENTITY_ITEM_PICKUP, 2f, .7f);
                        break;
                    }
                }
            }
            if (tick > 20 && Zone.flat(at, self.position()) < 1.4 * self.scale) {
                vfx.particle(Particle.EXPLOSION_EMITTER, self.position().add(0, self.scale, 0), 1, 0, 0);
                vfx.sound(at, Sound.ENTITY_GENERIC_EXPLODE, 3f, .8f);
                field.hint("fight.bomb-returned");
                field.stagger(self);
                return true;
            }
            if (tick >= 130) {
                vfx.particle(Particle.EXPLOSION_EMITTER, at.clone().add(0, 1, 0), 1, 0, 0);
                vfx.sound(at, Sound.ENTITY_GENERIC_EXPLODE, 3f, .6f);
                for (Player p : field.targets()) {
                    if (Zone.flat(p.getLocation(), at) < range) strike(p, hits, at.clone().add(.5, -1, 0), 1);
                }
                return true;
            }
            return false;
        }
    }

    /** First one side of the arena erupts, then the other: cross over. */
    private static final class Halves extends Move {
        private Location at;
        private double fx;
        private double fz;

        Halves(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.HALVES, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) {
                cast(Clip.REAR, Sound.ENTITY_RAVAGER_ROAR);
                at = self.position();
                fx = self.forwardX();
                fz = self.forwardZ();
            }
            if (tick < 36 && tick % 4 == 0) mark(1, tick > 24);
            if (tick == 36) blast(1);
            if (tick > 40 && tick < 76 && tick % 4 == 0) mark(-1, tick > 64);
            if (tick == 76) blast(-1);
            return tick >= 90;
        }

        private Location point(double along, double across) {
            return at.clone().add(fx * along - fz * across, 0, fz * along + fx * across);
        }

        private void mark(int side, boolean soon) {
            var colour = soon ? Vfx.DANGER : Vfx.ORANGE;
            for (double along = -range; along <= range; along += 1) field.vfx().cloud(colour, point(along, side * .2).add(0, .2, 0), 1, 0);
            for (int i = 0; i < 40; i++) {
                field.vfx().cloud(colour, point(random(-range, range), side * random(.5, range)).add(0, .2, 0), 1, 0);
            }
        }

        private void blast(int side) {
            field.vfx().sound(at, Sound.ENTITY_GENERIC_EXPLODE, 4f, .6f);
            for (int i = 0; i < 24; i++) {
                field.vfx().particle(Particle.EXPLOSION,
                        point(random(-range, range), side * random(1, range)).add(0, .6, 0), 1, 0, 0);
            }
            HitTracker half = new HitTracker();
            for (Player p : field.targets()) {
                Location l = p.getLocation();
                double across = -(l.getX() - at.getX()) * fz + (l.getZ() - at.getZ()) * fx;
                if (across * side > 0 && Zone.flat(l, at) < range && Math.abs(l.getY() - at.getY()) < 4) {
                    strike(p, half, point(0, 0), 1);
                }
            }
        }
    }

    /** Four beats: be in the air on each one. */
    private static final class Tremor extends Move {
        Tremor(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.TREMOR, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            Location at = self.position();
            if (tick == 0) cast(Clip.SLAM, Sound.BLOCK_DEEPSLATE_BREAK);
            int phase = (tick - 4) % 20;
            if (tick >= 4 && tick < 84) {
                if (phase % 4 == 0 && phase < 16) {
                    vfx.ring(at, range * (1 - phase / 20.0), phase >= 12 ? Vfx.DANGER : Vfx.ORANGE);
                    vfx.sound(at, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 3f, .6f + phase / 20f);
                }
                if (phase == 16) {
                    vfx.sound(at, Sound.ITEM_MACE_SMASH_GROUND, 4f, .5f);
                    HitTracker beat = new HitTracker();
                    for (Player p : field.targets()) {
                        vfx.debris(p.getLocation(), Material.DIRT.createBlockData(), 10, .8);
                        if (Zone.flat(p.getLocation(), at) < range && !airborne(p)) {
                            strike(p, beat, p.getLocation().add(0, -1, 0), .7);
                        }
                    }
                }
            }
            return tick >= 90;
        }
    }

    /** A pulse of sound: sneak and it passes over you. */
    private static final class Echo extends Move {
        Echo(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.ECHO, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            Location at = self.position();
            if (tick == 0) cast(Clip.NEIGH, Sound.BLOCK_SCULK_SENSOR_CLICKING);
            for (int start : new int[] {20, 50}) {
                int t = tick - start;
                if (t < 0) continue;
                double reach = t * .9;
                if (reach > range) continue;
                if (t == 0) {
                    hits.clear();
                    vfx.sound(at, Sound.ENTITY_WARDEN_SONIC_BOOM, 3f, .8f);
                }
                if (t % 2 == 0) {
                    vfx.ring(at, Math.max(1, reach), Vfx.DANGER);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4 + t * .1;
                        vfx.particle(Particle.SCULK_SOUL, at.clone().add(Math.cos(a) * reach, 1, Math.sin(a) * reach), 1, .1, .01);
                    }
                }
                for (Player p : field.targets()) {
                    double d = Zone.flat(p.getLocation(), at);
                    if (d <= reach && d > reach - 1 && !p.isSneaking()) strike(p, hits, at, 1);
                }
            }
            return tick >= 50 + (int) (range / .9) + 4;
        }
    }

    /** A shadow that walks you down: sprint until it fades. */
    private static final class Stalker extends Move {
        private final Map<Player, Location> shadows = new HashMap<>();

        Stalker(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.STALKER, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.SUMMON, Sound.ENTITY_PHANTOM_AMBIENT);
                shuffled().stream().limit(1 + players() / 6).forEach(p -> shadows.put(p, floor(self.position())));
            }
            for (var it = shadows.entrySet().iterator(); it.hasNext();) {
                var e = it.next();
                Player p = e.getKey();
                Location at = e.getValue();
                if (!p.isOnline() || p.isDead()) {
                    it.remove();
                    continue;
                }
                var step = p.getLocation().toVector().subtract(at.toVector()).setY(0);
                if (tick > 16 && step.lengthSquared() > .05) at.add(step.normalize().multiply(.23));
                at.setY(floor(p.getLocation()).getY());
                if (tick % 2 == 0) {
                    vfx.particle(Particle.SQUID_INK, at.clone().add(0, .5, 0), 6, .35, .01);
                    vfx.ring(at, range, Vfx.DARK);
                    vfx.cloud(Vfx.DANGER, at.clone().add(0, 1.6, 0), 2, .15);
                }
                if (tick > 16 && Zone.flat(p.getLocation(), at) < range) {
                    vfx.sound(at, Sound.ENTITY_PHANTOM_BITE, 2f, .6f);
                    strike(p, hits, at, 1);
                    it.remove();
                }
            }
            return tick >= 130 || (tick > 0 && shadows.isEmpty());
        }
    }

    /** A burst that weakens with distance: run as far as you can. */
    private static final class Nova extends Move {
        Nova(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.NOVA, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            Location at = self.position();
            if (tick == 0) {
                cast(Clip.ENRAGE, Sound.ENTITY_CREEPER_PRIMED);
                prop(at, Material.SHROOMLIGHT, 60, t -> {
                    double size = .5 + t * .05;
                    return Prop.box(0, 4.5, 0, size, size, size, t * .2, t * .15);
                });
            }
            if (tick < 60 && tick % 4 == 0) {
                vfx.particle(Particle.FLAME, at.clone().add(0, 3, 0), 20, 3 - tick * .045, .02);
                for (double r = 6; r < range; r += 6) vfx.ring(at, r, tick > 40 && r < 12 ? Vfx.DANGER : Vfx.ORANGE);
            }
            if (tick == 60) {
                vfx.sound(at, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 4f, .5f);
                vfx.particle(Particle.EXPLOSION_EMITTER, at.clone().add(0, 2, 0), 3, 2, 0);
                for (Player p : field.targets()) {
                    double d = Zone.flat(p.getLocation(), at);
                    if (d < range) strike(p, hits, at, Math.clamp(1.4 - 1.3 * (d - 5) / (range - 5), .1, 1.4));
                }
            }
            return tick >= 74;
        }
    }

    /** A giant horseshoe swings across the arena: cross behind it. */
    private static final class Pendulum extends Move {
        private double ax;
        private double az;

        Pendulum(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.PENDULUM, f, s, d, k, r, v);
        }

        private double along(int t) {
            return -range * Math.cos(Math.max(0, t - 30) * Math.PI / 40);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            Location c = field.centre();
            if (tick == 0) {
                cast(Clip.REAR, Sound.BLOCK_ANVIL_LAND);
                double a = random(0, Math.PI * 2);
                ax = Math.cos(a);
                az = Math.sin(a);
                for (double[] part : new double[][] {{-1.3, 0}, {0, 1.3}, {1.3, 0}}) {
                    double side = part[0];
                    double up = part[1];
                    prop(c, Material.GOLD_BLOCK, 150, t -> {
                        double d = along(t);
                        double height = .2 + 7 * Math.pow(d / range, 2);
                        return Prop.box(ax * d - az * side, height + up, az * d + ax * side, 1.2, up > 0 ? .9 : 2, 1.2,
                                Math.atan2(ax, az), 0);
                    });
                }
            }
            if (tick < 30 && tick % 4 == 0) vfx.line(c.clone().add(-ax * range, 0, -az * range), ax, az, range * 2, 2, Vfx.DANGER);
            if (tick >= 30 && tick < 150) {
                double d = along(tick);
                if ((tick - 30) % 40 == 0) {
                    hits.clear();
                    vfx.sound(c, Sound.ENTITY_PHANTOM_FLAP, 4f, .5f);
                }
                Location at = c.clone().add(ax * d, 0, az * d);
                if (Math.abs(d) < range * .65) {
                    vfx.debris(at, Material.GOLD_BLOCK.createBlockData(), 6, 1);
                    for (Player p : field.targets()) {
                        if (Zone.flat(p.getLocation(), at) < 2.3 && Math.abs(p.getY() - c.getY()) < 4) {
                            strike(p, hits, at, 1);
                        }
                    }
                }
            }
            return tick >= 150;
        }
    }

    /** A ring closes in from the edge: jump it as it reaches you. */
    private static final class Noose extends Move {
        Noose(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.NOOSE, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            Location at = self.position();
            if (tick == 0) cast(Clip.SPIN, Sound.BLOCK_CHAIN_PLACE);
            if (tick < 24) {
                if (tick % 4 == 0) vfx.ring(at, range, Vfx.DANGER);
                return false;
            }
            double reach = range - (tick - 24) * .38;
            if (reach < 1.5) return tick > 24 + (int) (range / .38) + 8;
            if (tick % 2 == 0) {
                vfx.ring(at, reach, Vfx.DANGER);
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5 - tick * .05;
                    vfx.particle(Particle.FLAME, at.clone().add(Math.cos(a) * reach, .3, Math.sin(a) * reach), 1, .05, 0);
                }
            }
            if (tick % 8 == 0) vfx.sound(at, Sound.BLOCK_CHAIN_STEP, 4f, .6f);
            for (Player p : field.targets()) {
                double d = Zone.flat(p.getLocation(), at);
                if (Math.abs(d - reach) < .35 && !airborne(p) && Math.abs(p.getY() - at.getY()) < 3) {
                    strike(p, hits, at, 1);
                }
            }
            return false;
        }
    }

    /** Golden totems charge a blast: stand on each to stamp it out. */
    private static final class Pylons extends Move {
        private static final int FUSE = 160;
        private final List<Totem> totems = new ArrayList<>();
        private int total;

        private static final class Totem {
            final Location at;
            final List<Prop> parts = new ArrayList<>();
            int progress;

            Totem(Location at) {
                this.at = at;
            }
        }

        Pylons(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.PYLONS, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.SUMMON, Sound.ITEM_TOTEM_USE);
                total = Math.clamp(2 + players() / 4, 2, 6);
                double turn = random(0, Math.PI * 2);
                for (int i = 0; i < total; i++) {
                    double a = turn + i * Math.PI * 2 / total;
                    Totem t = new Totem(floor(self.position().add(Math.cos(a) * 9, 0, Math.sin(a) * 9)));
                    if (Zone.flat(t.at, field.centre()) > field.radius() - 2) {
                        t = new Totem(floor(field.centre().add(Math.cos(a) * 7, 0, Math.sin(a) * 7)));
                    }
                    // the displays live in the attack's effect list, so they vanish with the fight
                    for (double[] p : new double[][] {{0, 1.2, .6}, {1.2, .5, 1.1}, {1.7, .6, .7}}) {
                        Totem owner = t;
                        Prop part = new Prop(field.tags(), t.at, Material.GOLD_BLOCK, FUSE + 4,
                                x -> Prop.box(0, owner.progress >= 30 ? -20 : p[0], 0, p[2], p[1], p[2], x * .05, 0));
                        t.parts.add(part);
                        field.effect(part);
                    }
                    totems.add(t);
                }
            }
            int need = players() == 1 ? 20 : 30;
            for (Totem t : totems) {
                if (t.progress >= 30) continue;
                if (field.targets().stream().anyMatch(p -> Zone.flat(p.getLocation(), t.at) < range
                        && Math.abs(p.getY() - t.at.getY()) < 2.5)) {
                    t.progress += 30 / need + (tick % 2 == 0 && need == 20 ? 1 : 0);
                    if (t.progress >= 30) {
                        vfx.sound(t.at, Sound.BLOCK_AMETHYST_BLOCK_BREAK, 3f, 1.4f);
                        vfx.debris(t.at.clone().add(0, 1, 0), Material.GOLD_BLOCK.createBlockData(), 40, .6);
                    }
                }
                if (tick % 4 == 0) {
                    vfx.ring(t.at, range, tick > FUSE - 50 ? Vfx.DANGER : Vfx.ORANGE);
                    vfx.spiral(t.at, 1.2, 3, tick, Vfx.GOLD);
                }
            }
            long left = totems.stream().filter(t -> t.progress < 30).count();
            if (left == 0) {
                field.hint("fight.pylons-broken");
                field.stagger(self);
                return true;
            }
            if (tick >= FUSE) {
                vfx.sound(self.position(), Sound.ENTITY_GENERIC_EXPLODE, 4f, .4f);
                for (Player p : field.targets()) {
                    vfx.particle(Particle.EXPLOSION, p.getLocation().add(0, 1, 0), 2, .3, 0);
                    strike(p, hits, p.getLocation().add(0, -1, 0), (double) left / total);
                }
                return true;
            }
            return false;
        }
    }
}
