package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.combat.HitTracker;
import dev.bobbyboss.core.combat.WaveMath;
import dev.bobbyboss.vfx.Prop;
import dev.bobbyboss.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Three attacks for each elite clone, used by nobody else. */
public final class EliteArsenal {
    private EliteArsenal() {
    }

    /** Null when the attack cannot be carried out from here. */
    public static Attack create(AttackType type, Battlefield f, Fighter s, Player t, double d, double k, double r,
                                float v) {
        return switch (type) {
            case BLADE_DASH -> new BladeDash(f, s, d, k, r, v);
            case WIND_CROSS -> new WindCross(f, s, d, k, r, v);
            case REBOUND -> new Rebound(f, s, t, d, k, r, v);
            case BOULDER -> new Boulder(f, s, t, d, k, r, v);
            case QUAKE_PILLARS -> new QuakePillars(f, s, d, k, r, v);
            case BELLY_FLOP -> new BellyFlop(f, s, t, d, k, r, v);
            case SHIELD_DOME -> new ShieldDome(f, s, d, k, r, v);
            case SHIELD_WALL -> new ShieldWall(f, s, d, k, r, v);
            case TETHER -> new Tether(f, s, d, k, r, v);
            case DECOYS -> new Decoys(f, s, t, d, k, r, v);
            case SWAP_STRIKE -> new SwapStrike(f, s, t, d, k, r, v);
            case HOOF_TRAPS -> new HoofTraps(f, s, d, k, r, v);
            case CYCLONE_TRAIL -> new CycloneTrail(f, s, t, d, k, r, v);
            case ANVIL_DROP -> new AnvilDrop(f, s, t, d, k, r, v);
            case PHANTOM_BARRAGE -> new PhantomBarrage(f, s, t, d, k, r, v);
            default -> null;
        };
    }

    /** The plain bite every clone has: a quick rear-up and stomp right in front of it. */
    public static Attack jab(Battlefield field, Fighter self, double damage, double knockback) {
        return new Attack(field, self, damage, knockback, 1f) {
            @Override
            protected boolean step() {
                var vfx = field.vfx();
                var front = self.position().add(self.forwardX() * 1.4 * self.scale, 0,
                        self.forwardZ() * 1.4 * self.scale);
                double reach = 1.6 + .8 * self.scale;
                if (tick == 0) {
                    self.play(Clip.SLAM, 2f);
                    vfx.sound(self.position(), Sound.ENTITY_HORSE_ANGRY, 1.6f, 1.1f);
                }
                if (tick < 18 && tick % 4 == 0) vfx.ring(front, reach, Vfx.ORANGE);
                if (tick == 18) {
                    for (var p : field.targets()) {
                        var at = p.getLocation();
                        if (Math.hypot(at.getX() - front.getX(), at.getZ() - front.getZ()) <= reach
                                && Math.abs(at.getY() - front.getY()) < 3) {
                            field.hit(p, self, damage, self.position(), knockback);
                        }
                    }
                    vfx.ring(front, reach, Vfx.DANGER);
                    vfx.particle(org.bukkit.Particle.SWEEP_ATTACK, front.clone().add(0, 1, 0), 6, 1, 0);
                    vfx.sound(front, Sound.ENTITY_GENERIC_EXPLODE, .8f, 1.5f);
                }
                return tick >= 28;
            }
        };
    }

    private abstract static class EliteMove extends Move {
        EliteMove(AttackType type, Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(type, f, s, d, k, r, v);
        }

        protected Particle.DustOptions colour() {
            return EliteFx.colour(self.variant);
        }

        protected boolean near(Player p, Location at, double radius) {
            return Zone.flat(p.getLocation(), at) <= radius && Math.abs(p.getY() - at.getY()) < 2.5;
        }

        /** Distance check against the segment a to b. */
        protected boolean onLine(Player p, Location a, Location b, double halfWidth) {
            double length = Zone.flat(a, b);
            if (length < .1) return near(p, a, halfWidth);
            Location l = p.getLocation();
            double[] at = WaveMath.project(l.getX(), l.getZ(), a.getX(), a.getZ(), (b.getX() - a.getX()) / length,
                    (b.getZ() - a.getZ()) / length);
            return at[0] >= -halfWidth && at[0] <= length + halfWidth && at[1] <= halfWidth
                    && Math.abs(l.getY() - a.getY()) < 3;
        }

        protected void line(Location a, Location b, Particle.DustOptions dust) {
            double length = Math.max(.1, Zone.flat(a, b));
            field.vfx().line(a, (b.getX() - a.getX()) / length, (b.getZ() - a.getZ()) / length, length, 0, dust);
        }

        protected Location inside(Location at) {
            Location c = field.centre();
            double dx = at.getX() - c.getX();
            double dz = at.getZ() - c.getZ();
            double length = Math.hypot(dx, dz);
            double limit = field.radius() - 1;
            if (length > limit) {
                at = at.clone();
                at.setX(c.getX() + dx / length * limit);
                at.setZ(c.getZ() + dz / length * limit);
            }
            return floor(at);
        }
    }

    /* SWIFT: wind and speed */

    /** Three short dashes; each leaves a blade line that cuts a moment later. */
    private static final class BladeDash extends EliteMove {
        private final List<Location[]> blades = new ArrayList<>();
        private Location start;

        BladeDash(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.BLADE_DASH, f, s, d, k, r, v);
        }

        protected boolean step() {
            int cycle = tick % 24;
            int round = tick / 24;
            if (tick == 0) cast(Clip.CHARGE_WINDUP, Sound.ENTITY_BREEZE_CHARGE);
            if (round < 3) {
                List<Player> targets = field.targets();
                if (cycle < 10 && !targets.isEmpty()) {
                    self.face(targets.get(round % targets.size()).getLocation(), 30);
                    if (cycle % 3 == 0) {
                        field.vfx().line(self.position(), self.forwardX(), self.forwardZ(), range, 1, Vfx.DANGER);
                    }
                }
                if (cycle == 12) {
                    start = self.position();
                    self.play(Clip.CHARGE, speed);
                    field.vfx().sound(start, Sound.ENTITY_BREEZE_SHOOT, 2f, 1.4f);
                }
                if (cycle >= 12 && cycle < 20 && start != null) {
                    Location before = self.position();
                    self.move(self.forwardX() * range / 8, self.forwardZ() * range / 8, field.centre(), field.radius());
                    field.vfx().particle(Particle.CLOUD, before.clone().add(0, 1, 0), 4, .3, .01);
                    prop(before, Material.WHITE_STAINED_GLASS, 8, t -> Prop.box(0, .7, 0, .9, 1.1, .9, 0, 0));
                }
                if (cycle == 20 && start != null) blades.add(new Location[] {start, self.position()});
            }
            // the trails left behind cut together
            if (tick > 20 && tick < 88 && tick % 4 == 0) {
                for (Location[] blade : blades) line(blade[0], blade[1], tick > 72 ? Vfx.DANGER : colour());
            }
            if (tick == 88) {
                field.vfx().sound(self.position(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 3f, .6f);
                for (Player p : field.targets()) {
                    for (Location[] blade : blades) {
                        if (onLine(p, blade[0], blade[1], 1.3)) strike(p, hits, blade[0], 1);
                    }
                }
                for (Location[] blade : blades) {
                    field.vfx().particle(Particle.SWEEP_ATTACK,
                            blade[0].clone().add(blade[1]).multiply(.5).add(0, 1, 0), 8, 2, 0);
                }
            }
            return tick >= 100;
        }
    }

    /** Wind trails crossing through the players: stand between the lines. */
    private static final class WindCross extends EliteMove {
        private final List<Location[]> trails = new ArrayList<>();

        WindCross(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.WIND_CROSS, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) {
                cast(Clip.SPIN, Sound.ENTITY_BREEZE_INHALE);
                double turn = random(0, Math.PI);
                for (Player p : shuffled().stream().limit(Math.min(3, players())).toList()) {
                    Location c = floor(p.getLocation());
                    for (double a : new double[] {turn, turn + Math.PI / 2}) {
                        double x = Math.cos(a) * range;
                        double z = Math.sin(a) * range;
                        trails.add(new Location[] {c.clone().add(-x, 0, -z), c.clone().add(x, 0, z)});
                    }
                }
            }
            if (tick < 30 && tick % 4 == 0) {
                for (Location[] t : trails) line(t[0], t[1], tick > 20 ? Vfx.DANGER : colour());
            }
            if (tick == 30) {
                HitTracker gust = new HitTracker();
                field.vfx().sound(self.position(), Sound.ENTITY_BREEZE_WIND_BURST, 3f, .9f);
                for (Location[] t : trails) {
                    for (int i = 0; i <= 8; i++) {
                        Location at = t[0].clone().add(t[1].toVector().subtract(t[0].toVector()).multiply(i / 8.0));
                        field.vfx().particle(Particle.GUST, at.add(0, .8, 0), 1, .2, 0);
                    }
                    for (Player p : field.targets()) {
                        if (onLine(p, t[0], t[1], 1.1)) strike(p, gust, p.getLocation().add(1, 0, 0), 1);
                    }
                }
            }
            return tick >= 44;
        }
    }

    /** A speed streak that bounces off an invisible ring, four legs drawn before it flies. */
    private static final class Rebound extends EliteMove {
        private final Location[] corners = new Location[5];

        Rebound(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.REBOUND, f, s, d, k, r, v);
            corners[0] = s.position();
            corners[1] = floor(t.getLocation());
            double a = Math.atan2(corners[1].getZ() - corners[0].getZ(), corners[1].getX() - corners[0].getX());
            for (int i = 2; i < 5; i++) {
                a += Math.PI * .72;
                corners[i] = inside(corners[i - 1].clone().add(Math.cos(a) * range, 0, Math.sin(a) * range));
            }
        }

        protected boolean step() {
            if (tick == 0) cast(Clip.CHARGE_WINDUP, Sound.ENTITY_BREEZE_SLIDE);
            if (tick < 28 && tick % 4 == 0) {
                for (int i = 0; i < 4; i++) {
                    if (i * 5 <= tick) line(corners[i], corners[i + 1], tick > 20 ? Vfx.DANGER : colour());
                }
            }
            int t = tick - 28;
            if (t >= 0 && t < 48) {
                int leg = t / 12;
                double f = (t % 12 + 1) / 12.0;
                Location at = corners[leg].clone()
                        .add(corners[leg + 1].toVector().subtract(corners[leg].toVector()).multiply(f));
                Location from = corners[leg].clone();
                field.vfx().particle(Particle.END_ROD, at.clone().add(0, 1, 0), 8, .3, .03);
                field.vfx().cloud(colour(), at.clone().add(0, 1, 0), 10, .4);
                prop(at, Material.LIGHT_BLUE_STAINED_GLASS, 6, x -> Prop.box(0, .6, 0, 1.2, 1.2, 1.2, x, x * .5));
                if (t % 12 == 0) field.vfx().sound(from, Sound.ITEM_TRIDENT_RIPTIDE_1, 2f, 1.4f);
                for (Player p : field.targets()) {
                    if (near(p, at, 1.8)) strike(p, hits, from, 1);
                }
            }
            return tick >= 84;
        }
    }

    /* HEAVY: stone and weight */

    /** Lobs a rock onto a marked spot. */
    private static final class Boulder extends EliteMove {
        private final Player target;
        private Location spot;

        Boulder(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.BOULDER, f, s, d, k, r, v);
            target = t;
        }

        protected boolean step() {
            if (tick == 0) {
                cast(Clip.REAR, Sound.ENTITY_RAVAGER_ROAR);
                spot = floor(target.getLocation());
                Location from = self.position().add(0, 2 * self.scale, 0);
                double dx = spot.getX() - from.getX();
                double dy = spot.getY() - from.getY();
                double dz = spot.getZ() - from.getZ();
                for (int i = 0; i < 3; i++) {
                    double shift = (i - 1) * .5;
                    prop(from, i == 1 ? Material.DEEPSLATE : Material.COBBLESTONE, 40, t -> {
                        double f = Math.max(0, t - 8) / 32.0;
                        return Prop.box(dx * f + shift, dy * f + 24 * f * (1 - f) + shift * .4, dz * f, 1.1, 1.1, 1.1,
                                t * .3, t * .25);
                    });
                }
            }
            if (tick < 40 && tick % 4 == 0) {
                field.vfx().ring(spot, range, tick > 28 ? Vfx.DANGER : colour());
                field.vfx().ring(spot, range * tick / 40.0, Vfx.DANGER);
            }
            if (tick == 40) {
                zone(spot, 0, range, 0, hits, Material.COBBLED_DEEPSLATE);
                field.vfx().sound(spot, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, .5f);
            }
            return tick >= 54;
        }
    }

    /** Three fault lines of rising pillars. */
    private static final class QuakePillars extends EliteMove {
        QuakePillars(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.QUAKE_PILLARS, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) {
                cast(Clip.SLAM, Sound.BLOCK_DEEPSLATE_BREAK);
                Location from = self.position();
                double facing = Math.atan2(self.forwardZ(), self.forwardX());
                for (double side : new double[] {-.6, 0, .6}) {
                    int i = 0;
                    for (double d = 3; d <= range; d += 2.6, i++) {
                        Location at = from.clone().add(Math.cos(facing + side) * d, 0, Math.sin(facing + side) * d);
                        if (Zone.flat(at, field.centre()) > field.radius()) break;
                        zone(at, 0, 1.3, 20 + i * 3, hits, Material.DEEPSLATE);
                    }
                }
            }
            return tick >= 56;
        }
    }

    /** Leaps, lands belly first and sends an armour shockwave along the ground: jump it. */
    private static final class BellyFlop extends EliteMove {
        private final Location from;
        private final Location to;

        BellyFlop(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.BELLY_FLOP, f, s, d, k, r, v);
            from = s.position();
            Location l = t.getLocation();
            Location landing = Paths.landing(f, s, l.getX(), l.getZ(), 4);
            to = landing == null ? from : landing; // no room: flop where he stands
        }

        protected boolean step() {
            if (tick == 0) {
                cast(Clip.JUMP, Sound.ENTITY_IRON_GOLEM_ATTACK);
                self.face(to, 180);
            }
            int land = scaled(Clip.JUMP_LAND);
            int takeoff = scaled(Clip.JUMP_TAKEOFF);
            if (tick < land && tick % 3 == 0) {
                field.vfx().ring(to, 3, Vfx.DANGER);
                field.vfx().ring(to, range, colour());
            }
            if (tick > takeoff && tick <= land) {
                self.place(Paths.arc(from, to, (double) (tick - takeoff) / (land - takeoff), 4));
            }
            if (tick == land) {
                self.place(to);
                field.vfx().sound(to, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, .4f);
                field.vfx().sound(to, Sound.ITEM_ARMOR_EQUIP_NETHERITE, 3f, .5f);
                zone(to, 0, 3, 0, hits, null);
                Waves.spawn(field, self, to, range, damage * .8, knockback, 1.2);
            }
            return tick >= scaled(Clip.JUMP_LAND + 16) + 20;
        }
    }

    /* GUARDIAN: shields and light */

    /** A golden dome closes over the area around him and bursts: get out. */
    private static final class ShieldDome extends EliteMove {
        ShieldDome(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.SHIELD_DOME, f, s, d, k, r, v);
        }

        protected boolean step() {
            Location at = self.position();
            if (tick == 0) {
                cast(Clip.ENRAGE, Sound.BLOCK_BEACON_ACTIVATE);
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6;
                    prop(at, Material.YELLOW_STAINED_GLASS, 46, t -> {
                        double f = Math.min(1, t / 36.0);
                        double e = f * Math.PI * .42;
                        double r = range * Math.cos(e);
                        return Prop.box(Math.cos(a) * r, range * Math.sin(e) * .7, Math.sin(a) * r, 1.4, .5, 1.4, -a, 0);
                    });
                }
            }
            if (tick < 40 && tick % 4 == 0) field.vfx().ring(at, range, tick > 28 ? Vfx.DANGER : colour());
            if (tick == 40) {
                field.vfx().sound(at, Sound.BLOCK_AMETHYST_BLOCK_BREAK, 3f, .5f);
                field.vfx().particle(Particle.END_ROD, at.clone().add(0, 2, 0), 60, range * .4, .2);
                for (Player p : field.targets()) {
                    if (near(p, at, range)) strike(p, hits, at, 1);
                }
            }
            return tick >= 54;
        }
    }

    /** Two walls of shields turn around him: jump them or keep your distance. */
    private static final class ShieldWall extends EliteMove {
        private double angle;

        ShieldWall(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.SHIELD_WALL, f, s, d, k, r, v);
        }

        protected boolean step() {
            Location at = self.position();
            if (tick == 0) {
                cast(Clip.SPIN, Sound.ITEM_SHIELD_BLOCK);
                angle = random(0, Math.PI * 2);
                for (int side = 0; side < 2; side++) {
                    for (double d = 3; d <= range; d += 2) {
                        double offset = angle + side * Math.PI;
                        double reach = d;
                        prop(at, Material.GOLD_BLOCK, 96, t -> {
                            double a = offset + Math.max(0, t - 24) * .07;
                            return Prop.box(Math.cos(a) * reach, .1, Math.sin(a) * reach, 1.5, .9, .3,
                                    -a, 0);
                        });
                    }
                }
            }
            if (tick < 24 && tick % 4 == 0) field.vfx().ring(at, range, Vfx.DANGER);
            if (tick >= 24) {
                if (tick % 30 == 0) hits.clear(); // each pass may hit again
                double a = angle + (tick - 24) * .07;
                for (double side : new double[] {0, Math.PI}) {
                    double fx = Math.cos(a + side);
                    double fz = Math.sin(a + side);
                    for (Player p : field.targets()) {
                        Location l = p.getLocation();
                        double[] pos = WaveMath.project(l.getX(), l.getZ(), at.getX(), at.getZ(), fx, fz);
                        if (pos[0] > 2 && pos[0] < range + 1 && pos[1] < .8 && !airborne(p)
                                && Math.abs(l.getY() - at.getY()) < 2.5) {
                            strike(p, hits, at, 1);
                        }
                    }
                }
            }
            return tick >= 96;
        }
    }

    /** A beam that feeds the original. Hurt the guardian enough to break it, or it bursts. */
    private static final class Tether extends EliteMove {
        private double start;

        Tether(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.TETHER, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            Location at = self.position();
            Location boss = field.boss().position();
            if (tick == 0) {
                cast(Clip.SUMMON, Sound.BLOCK_CONDUIT_ACTIVATE);
                start = self.health;
            }
            if (tick % 3 == 0) {
                Location a = at.clone().add(0, 1.4 * self.scale, 0);
                var step = boss.clone().add(0, 1.5 * field.boss().scale, 0).toVector().subtract(a.toVector())
                        .multiply(1.0 / 24);
                for (int i = 0; i < 24; i++) vfx.cloud(tick < 30 ? Vfx.ORANGE : colour(), a.add(step), 1, .05);
                line(at, boss, tick < 30 ? Vfx.DANGER : colour());
            }
            if (tick >= 30) {
                if (self.health < start - Math.max(12, start * .12)) {
                    vfx.sound(at, Sound.ITEM_SHIELD_BREAK, 3f, .8f);
                    field.hint("fight.tether-broken");
                    field.stagger(self);
                    return true;
                }
                if (tick % 20 == 0) {
                    field.heal(.003);
                    HitTracker burn = new HitTracker();
                    for (Player p : field.targets()) {
                        if (onLine(p, at, boss, 1)) strike(p, burn, p.getLocation().add(0, -1, 0), .6);
                    }
                    vfx.sound(boss, Sound.BLOCK_BEACON_AMBIENT, 3f, 1.8f);
                }
            }
            if (tick >= 100 && tick % 4 == 0) vfx.ring(at, range, Vfx.DANGER);
            if (tick == 130) {
                vfx.sound(at, Sound.ENTITY_GENERIC_EXPLODE, 2f, 1.3f);
                vfx.particle(Particle.EXPLOSION, at.clone().add(0, 1, 0), 10, range * .4, 0);
                for (Player p : field.targets()) {
                    if (near(p, at, range)) strike(p, hits, at, 1.3);
                }
            }
            return tick >= 140;
        }
    }

    /* TRICKSTER: illusions */

    /** Four trickster shapes, only one is real: it is the one that leaves hoof dust. */
    private static final class Decoys extends EliteMove {
        private final Player target;
        private final List<Location> spots = new ArrayList<>();
        private int real;
        private Location mark;

        Decoys(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.DECOYS, f, s, d, k, r, v);
            target = t;
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.IDLE, Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR);
                Location c = floor(target.getLocation());
                double turn = random(0, Math.PI * 2);
                for (int i = 0; i < 4; i++) {
                    double a = turn + i * Math.PI / 2;
                    spots.add(inside(c.clone().add(Math.cos(a) * 7, 0, Math.sin(a) * 7)));
                }
                real = (int) random(0, 4);
                self.place(spots.get(real));
                self.unstuck(field.centre(), field.radius());
                spots.set(real, self.position());
                for (int i = 0; i < 4; i++) {
                    if (i == real) continue;
                    Location spot = spots.get(i);
                    prop(spot, Material.PURPLE_STAINED_GLASS, 40, x -> Prop.box(0, 1, 0, 1, 1, 2.2, 0, 0));
                    prop(spot, Material.PURPLE_STAINED_GLASS, 40, x -> Prop.box(0, 1.8, 1.1, .6, 1.2, .7, 0, 0));
                }
            }
            self.face(target.getLocation(), 30);
            if (tick % 5 == 0 && tick < 40) {
                for (int i = 0; i < 4; i++) vfx.cloud(colour(), spots.get(i).clone().add(0, 2.4, 0), 5, .3);
                vfx.debris(spots.get(real).clone().add(0, .2, 0), Material.DIRT.createBlockData(), 12, .7);
            }
            if (tick == 24) mark = floor(target.getLocation());
            if (mark != null && tick < 40 && tick % 3 == 0) line(spots.get(real), mark, Vfx.DANGER);
            if (tick >= 40 && tick < 52) {
                Location before = self.position();
                self.face(mark, 180);
                self.move(self.forwardX(), self.forwardZ(), field.centre(), field.radius());
                vfx.cloud(colour(), before.add(0, 1, 0), 12, .5);
                for (Player p : field.targets()) {
                    if (near(p, self.position(), 1.9)) strike(p, hits, before, 1);
                }
            }
            return tick >= 60;
        }
    }

    /** Vanishes, reappears behind a player and strikes the marked circle. */
    private static final class SwapStrike extends EliteMove {
        private final Player target;
        private Location mark;

        SwapStrike(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.SWAP_STRIKE, f, s, d, k, r, v);
            target = t;
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) cast(Clip.TURN, Sound.ENTITY_ENDERMAN_TELEPORT);
            if (tick < 16 && tick % 3 == 0) {
                vfx.ring(target.getLocation(), 1.5, colour());
                vfx.particle(Particle.WITCH, self.position().add(0, 1.5, 0), 8, .6, 0);
            }
            if (tick == 16) {
                Location l = target.getLocation();
                var look = l.getDirection().setY(0);
                if (look.lengthSquared() < 1e-4) look.setX(1);
                Location behind = inside(l.clone().subtract(look.normalize().multiply(4)));
                Location left = self.position();
                prop(left, Material.PURPLE_STAINED_GLASS, 16, x -> Prop.box(0, .3, 0, 1.4, 1.8 - x * .1, 1.4, x * .2, 0));
                self.place(behind);
                self.face(l, 180);
                self.unstuck(field.centre(), field.radius());
                self.play(Clip.SLAM, speed);
                mark = floor(l);
                vfx.sound(behind, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 3f, .9f);
                zone(mark, 0, range, 18, hits, Material.AMETHYST_BLOCK);
            }
            return tick >= 50;
        }
    }

    /** A field of hoofprints; only those that start to glow are real. */
    private static final class HoofTraps extends EliteMove {
        private final List<Location> real = new ArrayList<>();

        HoofTraps(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.HOOF_TRAPS, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) {
                cast(Clip.SUMMON, Sound.ENTITY_EVOKER_PREPARE_ATTACK);
                List<Player> targets = shuffled();
                int count = Math.min(18, 9 + players() / 2);
                for (int i = 0; i < count; i++) {
                    Location near = targets.isEmpty() ? self.position() : targets.get(i % targets.size()).getLocation();
                    boolean armed = i < Math.max(targets.size(), count / 3);
                    Location spot = floor(armed && i < targets.size() ? near
                            : near.add(random(-7, 7), 0, random(-7, 7)));
                    if (armed) real.add(spot);
                    prop(spot, Material.PURPUR_BLOCK, 58, x -> Prop.box(0, .02, 0, 1.2, .12, 1.2, .785, 0));
                }
            }
            if (tick >= 20 && tick < 46 && tick % 4 == 0) {
                for (Location spot : real) {
                    field.vfx().ring(spot, range, tick > 34 ? Vfx.DANGER : colour());
                    field.vfx().particle(Particle.END_ROD, spot.clone().add(0, .5, 0), 2, .3, .01);
                }
            }
            if (tick == 46) {
                for (Location spot : real) zone(spot, 0, range, 0, hits, Material.PURPLE_CONCRETE);
            }
            return tick >= 62;
        }
    }

    /* one aimed, ranged attack more for three of them */

    /** A little whirlwind that follows one player, slower than a sprint. */
    private static final class CycloneTrail extends EliteMove {
        private final Player target;
        private Location at;

        CycloneTrail(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.CYCLONE_TRAIL, f, s, d, k, r, v);
            target = t;
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.SPIN, Sound.ENTITY_BREEZE_INHALE);
                at = floor(self.position().add(self.forwardX() * 2, 0, self.forwardZ() * 2));
            }
            if (tick > 16 && target.isOnline() && target.getWorld().equals(at.getWorld())) {
                var way = target.getLocation().toVector().subtract(at.toVector()).setY(0);
                if (way.length() > .3) at = floor(at.add(way.normalize().multiply(.24)));
            }
            vfx.spiral(at, range * .6, 3, tick, colour());
            if (tick % 4 == 0) vfx.ring(at, range, Vfx.DANGER);
            if (tick % 10 == 0) vfx.sound(at, Sound.ENTITY_BREEZE_IDLE_GROUND, 1.5f, 1.4f);
            if (tick % 25 == 0) hits.clear();
            if (tick > 24) {
                for (Player p : field.targets()) {
                    if (near(p, at, range)) strike(p, hits, at, 1);
                }
            }
            return tick >= 120;
        }
    }

    /** An anvil hangs over one player, stops, then falls. */
    private static final class AnvilDrop extends EliteMove {
        private final Player target;
        private Location mark;

        AnvilDrop(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.ANVIL_DROP, f, s, d, k, r, v);
            target = t;
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            int cycle = tick % 36;
            if (tick == 0) cast(Clip.REAR, Sound.BLOCK_ANVIL_PLACE);
            if (tick >= 108) return tick >= 116;
            if (cycle == 0 || cycle < 18) {
                if (target.isOnline() && target.getWorld().equals(self.position().getWorld())) {
                    mark = floor(target.getLocation());
                }
            }
            if (mark == null) return true;
            if (cycle % 3 == 0 && cycle < 30) {
                vfx.ring(mark, range, cycle < 18 ? Vfx.ORANGE : Vfx.DANGER);
                vfx.cloud(colour(), mark.clone().add(0, 7, 0), 8, .5);
            }
            if (cycle == 18) {
                prop(mark, Material.ANVIL, 14, t -> Prop.box(0, Math.max(0, 9 - t * .75), 0, 2.4, 2.4, 2.4, 0, 0));
            }
            if (cycle == 30) {
                vfx.sound(mark, Sound.BLOCK_ANVIL_LAND, 3f, .6f);
                vfx.particle(Particle.EXPLOSION, mark.clone().add(0, .5, 0), 3, range * .3, 0);
                hits.clear();
                for (Player p : field.targets()) {
                    if (near(p, mark, range)) strike(p, hits, mark, 1);
                }
            }
            return false;
        }
    }

    /** Glass images appear around a player and fire one after another. */
    private static final class PhantomBarrage extends EliteMove {
        private final Player target;
        private Location from;
        private Location aim;

        PhantomBarrage(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.PHANTOM_BARRAGE, f, s, d, k, r, v);
            target = t;
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            int cycle = tick % 18;
            if (tick == 0) cast(Clip.SPIN, Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR);
            if (tick >= 90) return tick >= 100;
            if (!target.isOnline() || !target.getWorld().equals(self.position().getWorld())) return true;
            if (cycle == 0) {
                double a = random(0, Math.PI * 2);
                from = target.getLocation().add(Math.cos(a) * range, 1.6, Math.sin(a) * range);
                prop(from, Material.PURPLE_STAINED_GLASS, 16, t -> Prop.box(0, -.8, 0, 1, 1.6, 1.4, t * .2, 0));
            }
            if (cycle < 10) aim = target.getLocation().add(0, 1, 0);
            if (cycle < 14 && cycle % 2 == 0) {
                var way = aim.toVector().subtract(from.toVector());
                double length = way.length();
                way.multiply(1 / Math.max(.1, length));
                Location dot = from.clone();
                for (double d = 1; d < length; d += 1) vfx.cloud(cycle < 10 ? colour() : Vfx.DANGER, dot.add(way), 1, 0);
            }
            if (cycle == 14) {
                var way = aim.toVector().subtract(from.toVector()).normalize().multiply(2.2);
                field.effect(new Volleys.Bolt(field, self, from, way, damage, knockback, new HitTracker(), null, 0,
                        range * 2));
                vfx.sound(from, Sound.ENTITY_BLAZE_SHOOT, 2f, 1.6f);
            }
            return false;
        }
    }
}
