package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.combat.HitTracker;
import dev.bobbyboss.core.combat.WaveMath;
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

/** Twenty-three of the attacks (the rest are in Gauntlet), each with its own way to survive it. */
public final class Arsenal {
    private Arsenal() {
    }

    public static Attack create(AttackType type, Battlefield f, Fighter s, Player target, double dmg, double kb,
                                double range, float speed) {
        return switch (type) {
            case BEAM -> new Beam(f, s, target, dmg, kb, range, speed);
            case SWEEP_BEAM -> new SweepBeam(f, s, dmg, kb, range, speed);
            case MINES -> new Mines(f, s, dmg, kb, range, speed);
            case CHECKERBOARD -> new Checkerboard(f, s, dmg, kb, range, speed);
            case DONUT -> new Donut(f, s, dmg, kb, range, speed);
            case RINGS -> new Rings(f, s, dmg, kb, range, speed);
            case CHAIN_SPARK -> new ChainSpark(f, s, dmg, kb, range, speed);
            case MAGNET -> new Magnet(f, s, dmg, kb, range, speed);
            case TAIL_WHIP -> new TailWhip(f, s, dmg, kb, range, speed);
            case BITE -> new Bite(f, s, target, dmg, kb, range, speed);
            case TRIPLE_STOMP -> new TripleStomp(f, s, dmg, kb, range, speed);
            case BOOMERANG -> new Boomerang(f, s, dmg, kb, range, speed);
            case PILLARS -> new Pillars(f, s, target, dmg, kb, range, speed);
            case HAY_BARRAGE -> new HayBarrage(f, s, dmg, kb, range, speed);
            case DUST_STORM -> new DustStorm(f, s, dmg, kb, range, speed);
            case STACK -> new Stack(f, s, dmg, kb, range, speed);
            case GHOST_HERD -> new GhostHerd(f, s, dmg, kb, range, speed);
            case SPIKES -> new Spikes(f, s, dmg, kb, range, speed);
            case ORBS -> new Orbs(f, s, dmg, kb, range, speed);
            case WALL_WAVE -> new WallWave(f, s, dmg, kb, range, speed);
            case CROWN_RAIN -> new CrownRain(f, s, dmg, kb, range, speed);
            case EMBER_TRAIL -> new EmberTrail(f, s, dmg, kb, range, speed);
            case SKY_KICK -> new SkyKick(f, s, dmg, kb, range, speed);
            case GOLD_BOLTS, SEEKERS, LASER_BURST, SHOE_VOLLEY, SNIPE, CROSSFIRE ->
                    Volleys.create(type, f, s, dmg, kb, range, speed);
            case LASER_EYES -> new LaserEyes(f, s, target, dmg, kb, range, speed);
            default -> Gauntlet.create(type, f, s, dmg, kb, range, speed);
        };
    }

    /** Forehead beam: follows you, locks, fires. Step sideways after the lock. */
    private static final class Beam extends Move {
        private final Player target;

        Beam(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.BEAM, f, s, d, k, r, v);
            target = t;
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) cast(Clip.CHARGE_WINDUP, Sound.BLOCK_BEACON_ACTIVATE);
            if (tick < 26 && target.isOnline()) self.face(target.getLocation(), 15);
            Location at = self.position();
            if (tick < 38 && tick % 3 == 0) {
                vfx.line(at, self.forwardX(), self.forwardZ(), range, 1.2, tick < 26 ? Vfx.ORANGE : Vfx.DANGER);
                vfx.particle(Particle.END_ROD, mouth(), 4, .3, .02);
            }
            if (tick == 38) {
                vfx.sound(at, Sound.ENTITY_WARDEN_SONIC_BOOM, 3f, 1.4f);
                Location from = mouth();
                for (double d = 0; d < range; d += .7) {
                    Location p = from.clone().add(self.forwardX() * d, -Math.min(d * .25, 1.7 * self.scale - 1),
                            self.forwardZ() * d);
                    vfx.particle(Particle.END_ROD, p, 2, .2, .01);
                    vfx.cloud(Vfx.GOLD, p, 4, .4);
                }
                for (Player p : field.targets()) {
                    Location l = p.getLocation();
                    double[] a = WaveMath.project(l.getX(), l.getZ(), at.getX(), at.getZ(), self.forwardX(), self.forwardZ());
                    if (a[0] > 0 && a[0] < range && a[1] < 1.3 && Math.abs(l.getY() - at.getY()) < 7) strike(p, hits, at, 1);
                }
            }
            return tick >= 52;
        }
    }

    /** A low beam turning a full circle. Jump over it. */
    private static final class SweepBeam extends Move {
        SweepBeam(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.SWEEP_BEAM, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            Location at = self.position();
            if (tick == 0) cast(Clip.CHARGE_WINDUP, Sound.BLOCK_BEACON_POWER_SELECT);
            if (tick < 30) {
                if (tick % 4 == 0) vfx.line(at, self.forwardX(), self.forwardZ(), range, 0, Vfx.DANGER);
                return false;
            }
            int t = tick - 30;
            if (t < 72) {
                self.turn(5);
                double fx = self.forwardX();
                double fz = self.forwardZ();
                for (double d = self.scale; d < range; d += .8) {
                    vfx.cloud(Vfx.GOLD, at.clone().add(fx * d, .5, fz * d), 1, 0);
                }
                if (t % 6 == 0) vfx.sound(at, Sound.BLOCK_BEACON_AMBIENT, 3f, 1.6f);
                for (Player p : field.targets()) {
                    Location l = p.getLocation();
                    double dx = l.getX() - at.getX();
                    double dz = l.getZ() - at.getZ();
                    double dist = Math.hypot(dx, dz);
                    double along = (dx * fx + dz * fz) / Math.max(.01, dist);
                    if (dist < range && along > Math.cos(Math.toRadians(6)) && !airborne(p)
                            && Math.abs(l.getY() - at.getY()) < 3) {
                        strike(p, hits, at, 1);
                    }
                }
            }
            return tick >= 112;
        }
    }

    /** Hoofprint mines: look where you step. */
    private static final class Mines extends Move {
        Mines(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.MINES, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) cast(Clip.SUMMON, Sound.BLOCK_TRIPWIRE_CLICK_ON);
            if (tick == 12) {
                List<Player> targets = shuffled();
                int count = Math.min(14, 5 + players() / 2);
                for (int i = 0; i < count; i++) {
                    Location near = targets.isEmpty() ? self.position()
                            : targets.get(i % targets.size()).getLocation();
                    Location spot = floor(near.add(random(-5, 5), 0, random(-5, 5)));
                    field.effect(new Mine(field, self, spot, range, damage, knockback));
                }
            }
            return tick >= 40;
        }
    }

    private static final class Mine implements dev.bobbyboss.vfx.Effect {
        private final Battlefield field;
        private final Fighter source;
        private final Location at;
        private final double radius;
        private final double damage;
        private final double knockback;
        private final Prop shoe;
        private int age;

        Mine(Battlefield field, Fighter source, Location at, double radius, double damage, double knockback) {
            this.field = field;
            this.source = source;
            this.at = at;
            this.radius = radius;
            this.damage = damage;
            this.knockback = knockback;
            this.shoe = new Prop(field.tags(), at, Material.RAW_GOLD_BLOCK, 100_000,
                    t -> Prop.box(0, 0, 0, 1.1, .2, 1.1, .785, 0));
        }

        public boolean tick() {
            age++;
            shoe.tick();
            if (age % 10 == 0) field.vfx().ring(at, radius, age < 25 ? Vfx.ORANGE : Vfx.DANGER);
            if (age < 25) return true;
            boolean stepped = field.targets().stream().anyMatch(p -> Zone.flat(p.getLocation(), at) < 1.3
                    && Math.abs(p.getY() - at.getY()) < 1.5);
            if (!stepped && age < 200) return true;
            field.effect(new Zone(field, source, at, 0, radius, 4, damage, knockback, new HitTracker(),
                    Material.MAGMA_BLOCK));
            return false;
        }

        public void remove() {
            shoe.remove();
        }
    }

    /** The floor in four-block tiles: stand on the colour that is not marked, then swap. */
    private static final class Checkerboard extends Move {
        private static final int TILE = 4;
        private final int cx;
        private final int cz;

        Checkerboard(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.CHECKERBOARD, f, s, d, k, r, v);
            cx = s.position().getBlockX();
            cz = s.position().getBlockZ();
        }

        protected boolean step() {
            if (tick == 0) cast(Clip.SUMMON, Sound.BLOCK_NOTE_BLOCK_PLING);
            if (tick < 40 && tick % 6 == 0) mark(0, tick > 28);
            if (tick == 40) blast(0);
            if (tick > 46 && tick < 84 && tick % 6 == 0) mark(1, tick > 72);
            if (tick == 84) blast(1);
            return tick >= 100;
        }

        private static int parity(double x, double z, int cx, int cz) {
            return (Math.floorDiv((int) Math.floor(x) - cx, TILE) + Math.floorDiv((int) Math.floor(z) - cz, TILE)) & 1;
        }

        private void mark(int colour, boolean soon) {
            Location at = self.position();
            int n = (int) (range / TILE);
            for (int i = -n; i < n; i++) {
                for (int j = -n; j < n; j++) {
                    if (((i + j) & 1) != colour) continue;
                    Location corner = new Location(at.getWorld(), cx + i * TILE + .3, at.getY(), cz + j * TILE + .3);
                    double side = TILE - .6;
                    for (double a = 0; a < side; a += 1.1) {
                        for (double[] p : new double[][] {{a, 0}, {side, a}, {side - a, side}, {0, side - a}}) {
                            field.vfx().cloud(soon ? Vfx.DANGER : Vfx.ORANGE, corner.clone().add(p[0], .15, p[1]), 1, 0);
                        }
                    }
                }
            }
        }

        private void blast(int colour) {
            Location at = self.position();
            field.vfx().sound(at, Sound.ENTITY_GENERIC_EXPLODE, 3f, .6f);
            field.vfx().particle(Particle.EXPLOSION, at.clone().add(0, 1, 0), 30, range * .5, 0);
            HitTracker wave = new HitTracker();
            for (Player p : field.targets()) {
                Location l = p.getLocation();
                if (Zone.flat(l, at) < range && Math.abs(l.getY() - at.getY()) < 3
                        && parity(l.getX(), l.getZ(), cx, cz) == colour) {
                    strike(p, wave, l.clone().add(0, -1, 0), 1);
                }
            }
        }
    }

    /** Everything from a few blocks out erupts: run in to him. */
    private static final class Donut extends Move {
        Donut(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.DONUT, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) {
                cast(Clip.NEIGH, Sound.ENTITY_EVOKER_PREPARE_ATTACK);
                zone(self.position(), 5.5, range, scaled(44), hits, null);
            }
            if (tick % 5 == 0 && tick < 40) {
                for (double r = 7; r < range; r += 3) field.vfx().ring(self.position(), r, Vfx.ORANGE);
                // the safe circle in gold, and sparks standing on the ground that will erupt
                field.vfx().ring(self.position(), 5.5, Vfx.GOLD);
                for (int i = 0; i < 16; i++) {
                    double q = i * Math.PI / 8 + tick * .03;
                    field.vfx().particle(Particle.FLAME, self.position().add(Math.cos(q) * 9, .2, Math.sin(q) * 9),
                            2, .2, .02);
                }
            }
            return tick >= scaled(58);
        }
    }

    /** Inner, outer, inner: move out and back in time. */
    private static final class Rings extends Move {
        Rings(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.RINGS, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) cast(Clip.REAR, Sound.BLOCK_BELL_USE);
            Location at = self.position();
            if (tick == 4) zone(at, 0, 8, 30, new HitTracker(), null);
            if (tick == 38) zone(at, 8, range, 28, new HitTracker(), null);
            if (tick == 70) zone(at, 0, 8, 28, new HitTracker(), null);
            return tick >= 110;
        }
    }

    /** Sparks jump between players standing together. Alone, it strikes where you stood. */
    private static final class ChainSpark extends Move {
        private final List<Player> marked = new ArrayList<>();
        private final List<Location> spots = new ArrayList<>();

        ChainSpark(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.CHAIN_SPARK, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) cast(Clip.SUMMON, Sound.ENTITY_LIGHTNING_BOLT_THUNDER);
            int beat = tick % 26;
            if (tick < 104 && beat == 4) {
                marked.clear();
                spots.clear();
                shuffled().stream().limit(Math.max(1, players() / 3)).forEach(p -> {
                    marked.add(p);
                    spots.add(p.getLocation());
                });
                for (Location l : spots) zone(l, 0, 2.2, 20, new HitTracker(), null);
            }
            for (Player p : marked) {
                if (beat > 4 && beat < 24 && beat % 3 == 0) {
                    vfx.particle(Particle.ELECTRIC_SPARK, p.getLocation().add(0, 2.4, 0), 6, .2, .05);
                }
                if (beat == 24) {
                    HitTracker chain = new HitTracker();
                    for (Player other : field.targets()) {
                        if (other == p || Zone.flat(other.getLocation(), p.getLocation()) > range) continue;
                        arc(p.getLocation().add(0, 1, 0), other.getLocation().add(0, 1, 0));
                        strike(other, chain, p.getLocation(), 1);
                        strike(p, chain, other.getLocation(), 1);
                    }
                }
            }
            return tick >= 112;
        }

        private void arc(Location a, Location b) {
            var step = b.toVector().subtract(a.toVector()).multiply(1.0 / 10);
            for (int i = 0; i < 10; i++) field.vfx().particle(Particle.ELECTRIC_SPARK, a.add(step), 2, .1, .02);
        }
    }

    /** Drags everyone in, then stomps. Sprint away from the pull. */
    private static final class Magnet extends Move {
        Magnet(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.MAGNET, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            Location at = self.position();
            if (tick == 0) cast(Clip.CHARGE_WINDUP, Sound.BLOCK_RESPAWN_ANCHOR_CHARGE);
            if (tick < 44) {
                if (tick % 3 == 0) vfx.ring(at, range, Vfx.ORANGE);
                if (tick % 2 == 0) {
                    vfx.spiral(at, 28 - tick * .4, 3, -tick, Vfx.DARK);
                    // streaks running inwards show which way the pull goes
                    for (int i = 0; i < 8; i++) {
                        double q = i * Math.PI / 4;
                        double out = 22 - (tick * .7 + i % 2 * 5) % 18;
                        for (int k = 0; k < 4; k++) {
                            vfx.cloud(Vfx.DARK, at.clone().add(Math.cos(q) * (out + k * .5), 1,
                                    Math.sin(q) * (out + k * .5)), 1, 0);
                        }
                    }
                }
                for (Player p : field.targets()) {
                    var to = at.toVector().subtract(p.getLocation().toVector()).setY(0);
                    double d = to.length();
                    if (d > 3 && d < 30) p.setVelocity(p.getVelocity().add(to.normalize().multiply(.11)));
                }
            }
            if (tick == 36) self.play(Clip.SLAM, (float) Clip.SLAM_IMPACT / 16);
            if (tick == 44) vfx.ring(at, range, Vfx.DANGER);
            if (tick == 52) {
                zone(at, 0, range, 0, hits, null);
                Waves.spawn(field, self, at, range, 0, 0, 1.1);
            }
            return tick >= 72;
        }
    }

    /** His tail takes everything beside and behind him. Stand in front. */
    private static final class TailWhip extends Move {
        TailWhip(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.TAIL_WHIP, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            Location at = self.position();
            if (tick == 0) cast(Clip.KICK, Sound.ENTITY_PLAYER_ATTACK_SWEEP);
            if (tick < 18 && tick % 3 == 0) {
                vfx.cone(at, -self.forwardX(), -self.forwardZ(), range, 135, tick > 9 ? Vfx.DANGER : Vfx.ORANGE);
            }
            if (tick == 18) {
                for (double a = 45; a <= 315; a += 9) {
                    double r = Math.toRadians(a);
                    double x = self.forwardX() * Math.cos(r) - self.forwardZ() * Math.sin(r);
                    double z = self.forwardX() * Math.sin(r) + self.forwardZ() * Math.cos(r);
                    vfx.particle(Particle.SWEEP_ATTACK, at.clone().add(x * range * .7, 1, z * range * .7), 1, .2, 0);
                }
                for (Player p : field.targets()) {
                    Location l = p.getLocation();
                    if (Zone.flat(l, at) < range && Math.abs(l.getY() - at.getY()) < 4 && !WaveMath.inCone(l.getX(),
                            l.getZ(), at.getX(), at.getZ(), self.forwardX(), self.forwardZ(), range, 45)) {
                        strike(p, hits, at, 1);
                    }
                }
            }
            if (tick < 30 && tick >= 18) self.turn(tick < 24 ? 14 : -14);
            return tick >= 34;
        }
    }

    /** A short lunging bite that heals him when it lands. Dodge sideways. */
    private static final class Bite extends Move {
        private final Player target;

        Bite(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.BITE, f, s, d, k, r, v);
            target = t;
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) cast(Clip.CHARGE_WINDUP, Sound.ENTITY_HORSE_EAT);
            if (tick < 9 && target.isOnline()) self.face(target.getLocation(), 20);
            Location at = self.position();
            if (tick < 16 && tick % 3 == 0) {
                vfx.cone(at, self.forwardX(), self.forwardZ(), range, 35, tick > 8 ? Vfx.DANGER : Vfx.ORANGE);
            }
            if (tick >= 16 && tick < 20) {
                self.move(self.forwardX() * .8, self.forwardZ() * .8, field.centre(), field.radius());
            }
            if (tick == 20) {
                self.play(Clip.HURT);
                vfx.sound(at, Sound.ENTITY_PLAYER_ATTACK_CRIT, 3f, .6f);
                for (Player p : field.targets()) {
                    Location l = p.getLocation();
                    if (WaveMath.inCone(l.getX(), l.getZ(), at.getX(), at.getZ(), self.forwardX(), self.forwardZ(),
                            range * .75, 40) && Math.abs(l.getY() - at.getY()) < 4 && hits.first(p.getUniqueId())) {
                        field.hit(p, self, damage, at, knockback);
                        field.heal(.003);
                        vfx.particle(Particle.HEART, mouth(), 5, .5, 0);
                    }
                }
            }
            return tick >= 30;
        }
    }

    /** Three stomps, three waves: three jumps. */
    private static final class TripleStomp extends Move {
        TripleStomp(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.TRIPLE_STOMP, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) cast(Clip.SLAM, Sound.ENTITY_RAVAGER_ROAR);
            Location at = self.position();
            if (tick % 22 == 1 && tick < 66) field.vfx().ring(at, range, Vfx.DANGER);
            if (tick % 22 == 16 && tick < 66) self.play(Clip.SLAM, (float) Clip.SLAM_IMPACT / 8);
            if (tick % 22 == 21 && tick < 66) {
                field.vfx().sound(at, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, .6f + tick / 100f);
                Waves.spawn(field, self, at, range, damage, knockback, .8);
            }
            return tick >= 96;
        }
    }

    /** Golden horseshoes fly out in a curve and come back. */
    private static final class Boomerang extends Move {
        private final List<Location> from = new ArrayList<>();
        private final List<double[]> aim = new ArrayList<>();
        private final HitTracker back = new HitTracker();

        Boomerang(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.BOOMERANG, f, s, d, k, r, v);
        }

        private Location point(int i, int t) {
            double f = t / 50.0;
            double out = Math.sin(f * Math.PI) * range;
            double side = Math.sin(f * Math.PI * 2) * 5;
            double[] a = aim.get(i);
            return from.get(i).clone().add(a[0] * out - a[1] * side, 0, a[1] * out + a[0] * side);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) cast(Clip.KICK, Sound.ITEM_TRIDENT_THROW);
            if (tick == 16) {
                List<Player> targets = shuffled();
                int count = Math.clamp(2 + players() / 5, 2, 5);
                for (int i = 0; i < count; i++) {
                    Location start = floor(self.position()).add(0, 1, 0);
                    double angle = i < targets.size()
                            ? Math.atan2(targets.get(i).getZ() - start.getZ(), targets.get(i).getX() - start.getX())
                            : random(0, Math.PI * 2);
                    from.add(start);
                    aim.add(new double[] {Math.cos(angle), Math.sin(angle)});
                    int index = i;
                    for (int side : new int[] {-1, 0, 1}) {
                        prop(start, Material.GOLD_BLOCK, 50, t -> {
                            Location p = point(index, t);
                            double spin = t * .7;
                            return Prop.box(p.getX() - start.getX() + Math.cos(spin + side * 1.8) * .7, 0,
                                    p.getZ() - start.getZ() + Math.sin(spin + side * 1.8) * .7, .5, .25, .5, spin, 0);
                        });
                    }
                }
            }
            int t = tick - 16;
            if (t > 0 && t <= 50) {
                for (int i = 0; i < from.size(); i++) {
                    Location p = point(i, t);
                    vfx.cloud(Vfx.GOLD, p, 3, .3);
                    for (Player player : field.targets()) {
                        if (Zone.flat(player.getLocation(), p) < 1.5 && Math.abs(player.getY() - p.getY()) < 2.5) {
                            strike(player, t < 25 ? hits : back, p, 1);
                        }
                    }
                }
                if (t % 8 == 0) vfx.sound(self.position(), Sound.ITEM_TRIDENT_RIPTIDE_1, 2f, 1.4f);
            }
            return tick >= 72;
        }
    }

    /** Lines of golden pillars march outwards. Stand between the lines. */
    private static final class Pillars extends Move {
        private final Player target;

        Pillars(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.PILLARS, f, s, d, k, r, v);
            target = t;
        }

        protected boolean step() {
            if (tick == 0) {
                if (target.isOnline()) self.face(target.getLocation(), 180);
                cast(Clip.SUMMON, Sound.BLOCK_DEEPSLATE_BREAK);
                int lines = players() > 8 ? 7 : 5;
                for (int l = 0; l < lines; l++) {
                    double angle = Math.atan2(self.forwardZ(), self.forwardX()) + (l - lines / 2) * .42;
                    for (double d = 4; d <= range; d += 3) {
                        zone(self.position().add(Math.cos(angle) * d, 0, Math.sin(angle) * d), 0, 1.7,
                                (int) (16 + d), hits, Material.GOLD_BLOCK);
                    }
                }
            }
            return tick >= 60;
        }
    }

    /** Lobbed hay bales: watch the landing rings. */
    private static final class HayBarrage extends Move {
        HayBarrage(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.HAY_BARRAGE, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) cast(Clip.REAR, Sound.BLOCK_GRASS_BREAK);
            if (tick >= 12 && tick < 72 && tick % 20 == 12) {
                HitTracker volley = new HitTracker();
                List<Player> targets = shuffled();
                int count = Math.clamp(2 + players() / 3, 2, 8);
                for (int i = 0; i < count; i++) {
                    Location to = floor(targets.isEmpty() ? self.position().add(random(-9, 9), 0, random(-9, 9))
                            : targets.get(i % targets.size()).getLocation().add(random(-1.5, 1.5) * (i == 0 ? 0 : 1),
                            0, random(-1.5, 1.5) * (i == 0 ? 0 : 1)));
                    Location start = self.position().add(0, 2.5 * self.scale, 0);
                    double dx = to.getX() - start.getX();
                    double dy = to.getY() - start.getY();
                    double dz = to.getZ() - start.getZ();
                    prop(start, Material.HAY_BLOCK, 28, t -> {
                        double f = Math.min(1, t / 28.0);
                        return Prop.box(dx * f, dy * f + 7 * 4 * f * (1 - f), dz * f, 1.3, 1.3, 1.3, t * .2, t * .35);
                    });
                    zone(to, 0, range, 28, volley, null);
                }
                field.vfx().sound(self.position(), Sound.ENTITY_HORSE_JUMP, 3f, .5f);
            }
            return tick >= 100;
        }
    }

    /** A dust storm with a drifting eye: stay inside it. */
    private static final class DustStorm extends Move {
        private Location eye;
        private double dx;
        private double dz;

        DustStorm(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.DUST_STORM, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.NEIGH, Sound.ENTITY_BREEZE_IDLE_GROUND);
                eye = self.position();
                double a = random(0, Math.PI * 2);
                dx = Math.cos(a) * .08;
                dz = Math.sin(a) * .08;
            }
            eye.add(dx, 0, dz);
            if (Zone.flat(eye, field.centre()) > field.radius() - range) {
                dx = -dx;
                dz = -dz;
            }
            if (tick % 4 == 0) {
                vfx.ring(eye, range, tick < 40 ? Vfx.ORANGE : Vfx.GOLD);
                Location c = field.centre();
                for (int i = 0; i < 40; i++) {
                    Location p = c.clone().add(random(-field.radius(), field.radius()), random(0, 4),
                            random(-field.radius(), field.radius()));
                    if (Zone.flat(p, eye) > range + 1) vfx.particle(Particle.CAMPFIRE_COSY_SMOKE, p, 1, .4, .02);
                }
            }
            if (tick % 20 == 0) vfx.sound(eye, Sound.ENTITY_BREEZE_WHIRL, 3f, .6f);
            if (tick >= 40 && tick % 20 == 0) {
                HitTracker gust = new HitTracker();
                for (Player p : field.targets()) {
                    if (Zone.flat(p.getLocation(), eye) <= range) continue;
                    p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 30, 0));
                    strike(p, gust, p.getLocation().add(0, -1, 0), 1);
                }
            }
            return tick >= 160;
        }
    }

    /** Shared damage: stand together in the circle. Alone, reach the golden refuge. */
    private static final class Stack extends Move {
        private Player marked;
        private Location refuge;

        Stack(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.STACK, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.SUMMON, Sound.BLOCK_NOTE_BLOCK_CHIME);
                List<Player> targets = shuffled();
                if (targets.isEmpty()) return true;
                marked = targets.getFirst();
                if (targets.size() == 1) {
                    double a = random(0, Math.PI * 2);
                    refuge = floor(marked.getLocation().add(Math.cos(a) * 9, 0, Math.sin(a) * 9));
                    if (Zone.flat(refuge, field.centre()) > field.radius() - 3) refuge = floor(field.centre());
                }
            }
            if (marked == null || !marked.isOnline()) return true;
            Location spot = refuge != null ? refuge : floor(marked.getLocation());
            if (tick % 3 == 0 && tick < 60) {
                vfx.ring(spot, range * (refuge != null ? .7 : 1), Vfx.GOLD);
                vfx.spiral(spot, 2, 4, tick, Vfx.GOLD);
                vfx.cloud(Vfx.DANGER, marked.getLocation().add(0, 2.6, 0), 4, .2);
            }
            if (tick == 60) {
                vfx.sound(spot, Sound.ENTITY_GENERIC_EXPLODE, 2f, .8f);
                vfx.particle(Particle.EXPLOSION, spot.clone().add(0, 1, 0), 6, 2, 0);
                if (refuge != null) {
                    if (Zone.flat(marked.getLocation(), refuge) > range * .7) strike(marked, hits, refuge, 1);
                } else {
                    List<Player> inside = field.targets().stream()
                            .filter(p -> Zone.flat(p.getLocation(), spot) <= range).toList();
                    for (Player p : inside) strike(p, hits, spot, 1.0 / Math.max(1, inside.size()));
                }
            }
            return tick >= 70;
        }
    }

    /** Ghost horses stampede across in lanes. Find a lane without one. */
    private static final class GhostHerd extends Move {
        private static final double LANE = 3.5;
        private final List<Integer> lanes = new ArrayList<>();
        private double ax;
        private double az;

        GhostHerd(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.GHOST_HERD, f, s, d, k, r, v);
        }

        private Location point(int lane, double along) {
            return field.centre().add(ax * along - az * lane * LANE, 0, az * along + ax * lane * LANE);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.NEIGH, Sound.ENTITY_SKELETON_HORSE_AMBIENT);
                double a = random(0, Math.PI * 2);
                ax = Math.cos(a);
                az = Math.sin(a);
                int n = (int) (range / LANE);
                int gap = (int) Math.round(random(-n + 1, n - 1));
                for (int i = -n; i <= n; i++) {
                    if (i != gap && Math.floorMod(i - gap, 3) != 0) lanes.add(i);
                }
            }
            if (tick < 36 && tick % 5 == 0) {
                for (int lane : lanes) {
                    vfx.line(point(lane, -range), ax, az, range * 2, 1.2, tick > 24 ? Vfx.DANGER : Vfx.ORANGE);
                }
            }
            if (tick == 36) {
                for (int lane : lanes) {
                    Location start = point(lane, -range);
                    double yaw = Math.atan2(ax, az);
                    prop(start, Material.LIGHT_BLUE_STAINED_GLASS, 50, t -> Prop.box(ax * range * 2 * t / 50, .9,
                            az * range * 2 * t / 50, 1.2, 1.3, 2.6, yaw, 0));
                    prop(start, Material.WHITE_STAINED_GLASS, 50, t -> Prop.box(ax * (range * 2 * t / 50 + 1.6), 1.9,
                            az * (range * 2 * t / 50 + 1.6), .7, 1, 1.1, yaw, 0));
                }
                vfx.sound(field.centre(), Sound.ENTITY_SKELETON_HORSE_GALLOP_WATER, 4f, .6f);
            }
            int t = tick - 36;
            if (t > 0 && t <= 50) {
                double along = -range + range * 2 * t / 50.0;
                for (int lane : lanes) {
                    Location head = point(lane, along);
                    vfx.particle(Particle.SOUL, head.clone().add(0, 1, 0), 2, .4, .02);
                    for (Player p : field.targets()) {
                        Location l = p.getLocation();
                        if (Zone.flat(l, head) < 1.7 && Math.abs(l.getY() - head.getY()) < 4) {
                            strike(p, hits, point(lane, along - 2), 1);
                        }
                    }
                }
            }
            return tick >= 96;
        }
    }

    /** Spikes break out under every player, again and again. Never stop moving. */
    private static final class Spikes extends Move {
        Spikes(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.SPIKES, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) cast(Clip.SUMMON, Sound.BLOCK_POINTED_DRIPSTONE_BREAK);
            if (tick >= 8 && tick <= 72 && tick % 13 == 8) {
                HitTracker round = new HitTracker();
                for (Player p : field.targets()) {
                    zone(p.getLocation(), 0, range, 17, round, Material.DRIPSTONE_BLOCK);
                }
            }
            return tick >= 96;
        }
    }

    /** Orbs circle him, the orbit breathing in and out. Time your way through. */
    private static final class Orbs extends Move {
        private final Map<UUID, Integer> last = new HashMap<>();

        Orbs(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.ORBS, f, s, d, k, r, v);
        }

        private double radius(int t) {
            return 4 + (range - 4) * (.5 - .5 * Math.cos(t * Math.PI / 75));
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            Location at = self.position();
            int count = (int) Math.clamp(range / 2, 6, 14);
            if (tick == 0) {
                cast(Clip.SPIN, Sound.BLOCK_AMETHYST_BLOCK_CHIME);
                for (int i = 0; i < count; i++) {
                    double offset = i * Math.PI * 2 / count;
                    prop(at, Material.SEA_LANTERN, 150, t -> Prop.box(Math.cos(offset + t * .07) * radius(t), .6,
                            Math.sin(offset + t * .07) * radius(t), .9, .9, .9, t * .3, t * .2));
                }
                origin = at;
            }
            if (tick > 20 && tick < 150) {
                for (int i = 0; i < count; i++) {
                    double a = i * Math.PI * 2 / count + tick * .07;
                    Location orb = origin.clone().add(Math.cos(a) * radius(tick), 1, Math.sin(a) * radius(tick));
                    vfx.cloud(Vfx.GOLD, orb, 2, .3);
                    for (Player p : field.targets()) {
                        if (Zone.flat(p.getLocation(), orb) < 1.2 && Math.abs(p.getY() + 1 - orb.getY()) < 1.6
                                && tick - last.getOrDefault(p.getUniqueId(), -100) > 25) {
                            last.put(p.getUniqueId(), tick);
                            field.hit(p, self, damage, orb, knockback);
                        }
                    }
                }
            }
            // he keeps fighting while the orbs turn
            return tick >= 100;
        }

        private Location origin;
    }

    /** A wall of light crosses the arena with a single gap. */
    private static final class WallWave extends Move {
        private double ax;
        private double az;
        private double gap;

        WallWave(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.WALL_WAVE, f, s, d, k, r, v);
        }

        private Location point(double along, double across) {
            return field.centre().add(ax * along - az * across, 0, az * along + ax * across);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.REAR, Sound.BLOCK_END_PORTAL_SPAWN);
                double a = random(0, Math.PI * 2);
                ax = Math.cos(a);
                az = Math.sin(a);
                gap = random(-range * .5, range * .5);
            }
            int t = tick - 40;
            double along = -range + Math.max(0, t) * .65;
            if (tick % 2 == 0 && along <= range) {
                for (double across = -range; across <= range; across += 1.1) {
                    if (Math.abs(across - gap) < 3) continue;
                    Location p = point(along, across);
                    vfx.cloud(t < 0 ? Vfx.DANGER : Vfx.GOLD, p.clone().add(0, .4, 0), 1, 0);
                    if (t >= 0) vfx.cloud(Vfx.GOLD, p.clone().add(0, 1.9, 0), 1, .2);
                }
                for (double d = -range; d <= range; d += 2) vfx.cloud(Vfx.ORANGE, point(d, gap).add(0, .2, 0), 1, 0);
            }
            if (t > 0 && t % 6 == 0) vfx.sound(point(along, 0), Sound.BLOCK_BEACON_DEACTIVATE, 4f, 1.6f);
            if (t >= 0) {
                for (Player p : field.targets()) {
                    Location l = p.getLocation();
                    Location c = field.centre();
                    double pa = (l.getX() - c.getX()) * ax + (l.getZ() - c.getZ()) * az;
                    double pc = -(l.getX() - c.getX()) * az + (l.getZ() - c.getZ()) * ax;
                    if (Math.abs(pa - along) < .8 && Math.abs(pc - gap) > 3 && Math.abs(l.getY() - c.getY()) < 6) {
                        strike(p, hits, point(along - 2, pc), 1);
                    }
                }
            }
            return along >= range;
        }
    }

    /** Golden shards rain all over the arena. Keep your eyes on the floor. */
    private static final class CrownRain extends Move {
        CrownRain(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.CROWN_RAIN, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) cast(Clip.NEIGH, Sound.BLOCK_AMETHYST_CLUSTER_BREAK);
            if (tick >= 10 && tick < 80 && tick % 8 == 2) {
                HitTracker shower = new HitTracker();
                List<Player> targets = shuffled();
                int count = Math.clamp(5 + players() / 2, 5, 14);
                for (int i = 0; i < count; i++) {
                    Location spot = floor(i < Math.min(3, targets.size()) ? targets.get(i).getLocation()
                            : self.position().add(random(-field.radius() * .75, field.radius() * .75), 0, random(-field.radius() * .75, field.radius() * .75)));
                    zone(spot, 0, range, 22, shower, null);
                    prop(spot, Material.GOLD_BLOCK, 24, t -> Prop.box(0, Math.max(0, 16 - t * .75), 0, .35, 1.4, .35,
                            t * .4, 0));
                }
            }
            return tick >= 100;
        }
    }

    /** Burning trail under marked players: keep running, away from the others. */
    private static final class EmberTrail extends Move {
        private final List<Player> marked = new ArrayList<>();

        EmberTrail(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.EMBER_TRAIL, f, s, d, k, r, v);
        }

        protected boolean step() {
            if (tick == 0) {
                cast(Clip.CHARGE_WINDUP, Sound.ITEM_FIRECHARGE_USE);
                shuffled().stream().limit(Math.max(1, players() / 4)).forEach(marked::add);
            }
            if (tick >= 10 && tick < 110 && tick % 9 == 1) {
                HitTracker embers = new HitTracker();
                for (Player p : marked) {
                    if (!p.isOnline() || p.isDead()) continue;
                    zone(p.getLocation(), 0, range, 18, embers, null);
                    field.vfx().particle(Particle.FLAME, p.getLocation().add(0, 1, 0), 12, .4, .03);
                }
            }
            return tick >= 120;
        }
    }

    /** Anyone in the air or up a pillar is shot down. */
    private static final class SkyKick extends Move {
        private final List<Player> high = new ArrayList<>();

        SkyKick(Battlefield f, Fighter s, double d, double k, double r, float v) {
            super(AttackType.SKY_KICK, f, s, d, k, r, v);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) {
                cast(Clip.KICK, Sound.ENTITY_BREEZE_SHOOT);
                double base = self.position().getY();
                field.targets().stream().filter(p -> airborne(p) || p.getY() - base > 3).forEach(high::add);
                if (high.isEmpty()) high.addAll(shuffled().stream().limit(1).toList());
            }
            if (tick < 14 && tick % 3 == 0) {
                for (Player p : high) vfx.ring(p.getLocation(), 1.5, Vfx.DANGER);
            }
            if (tick == 14) {
                Location from = mouth();
                for (Player p : high) {
                    if (!p.isOnline() || Zone.flat(p.getLocation(), from) > range) continue;
                    Location at = from.clone();
                    var step = p.getLocation().add(0, 1, 0).toVector().subtract(at.toVector()).multiply(1.0 / 20);
                    for (int i = 0; i < 20; i++) vfx.particle(Particle.END_ROD, at.add(step), 1, .1, 0);
                    p.setGliding(false);
                    strike(p, hits, from, 1);
                    p.setVelocity(p.getVelocity().setY(-1.3));
                }
                vfx.sound(from, Sound.ENTITY_WARDEN_SONIC_BOOM, 3f, 1.8f);
            }
            return tick >= 26;
        }
    }

    /** Twin beams from his eyes, raking the ground in an arc and back again. */
    private static final class LaserEyes extends Move {
        private static final int LOCK = 30;
        private static final int SWEEP = 30;
        private final Player target;
        private double facing;
        private double distance;

        LaserEyes(Battlefield f, Fighter s, Player t, double d, double k, double r, float v) {
            super(AttackType.LASER_EYES, f, s, d, k, r, v);
            target = t;
        }

        /** Where one beam meets the floor at this moment; the two run a little apart. */
        private Location end(int t, int eye) {
            double a = angle(t, t) + (eye == 0 ? -.02 : .02);
            // a little past the target, so that the beam crosses them at body height
            double reach = Math.min(range, distance * 1.35);
            return floor(self.position().add(Math.cos(a) * reach, 0, Math.sin(a) * reach));
        }

        /** Where the sweep points at tick t, in the pass that tick belongs to. */
        private double angle(int t, int pass) {
            double f = Math.clamp((t - pass / SWEEP * SWEEP) / (double) SWEEP, 0, 1);
            if (pass / SWEEP % 2 == 1) f = 1 - f;
            return facing + Math.toRadians(-50 + 100 * f);
        }

        protected boolean step() {
            Vfx vfx = field.vfx();
            if (tick == 0) cast(Clip.CHARGE_WINDUP, Sound.BLOCK_BEACON_ACTIVATE);
            if (tick < LOCK - 8 && target.isOnline()) {
                self.face(target.getLocation(), 20);
                Location at = self.position();
                facing = Math.atan2(target.getZ() - at.getZ(), target.getX() - at.getX());
                distance = Math.clamp(Zone.flat(target.getLocation(), at), 4, range);
            }
            Location[] eyes = self.eyes();
            if (tick < LOCK) {
                for (Location eye : eyes) {
                    vfx.particle(Particle.END_ROD, eye, 2, .08, .01);
                    vfx.cloud(Vfx.DANGER, eye, 3, .08);
                }
                if (tick % 4 == 0) {
                    for (int t = 0; t < SWEEP; t += 3) vfx.cloud(Vfx.DANGER, end(t, 0).add(0, .2, 0), 2, .1);
                    vfx.sound(eyes[0], Sound.BLOCK_NOTE_BLOCK_BIT, 2f, .8f + tick / 30f);
                }
                return false;
            }
            int t = tick - LOCK;
            if (t >= SWEEP * 2) return tick >= LOCK + SWEEP * 2 + 16;
            if (t % SWEEP == 0) {
                hits.clear();
                vfx.sound(eyes[0], Sound.ENTITY_GUARDIAN_ATTACK, 3f, .7f);
            }
            for (int i = 0; i < 2; i++) {
                Location from = eyes[i];
                Location to = end(t, i);
                var ray = to.toVector().subtract(from.toVector());
                double length = ray.length();
                if (length < .5) continue;
                ray.normalize();
                Location at = from.clone();
                for (double d = 0; d < length; d += .55) {
                    vfx.cloud(Vfx.DANGER, at.add(ray.getX() * .55, ray.getY() * .55, ray.getZ() * .55), 1, 0);
                }
                vfx.particle(Particle.FLAME, to.clone().add(0, .2, 0), 6, .25, .02);
                vfx.particle(Particle.LAVA, to, 1, .1, 0);
            }
            // anyone between where the beams were and where they are now is caught, however fast they move
            double before = angle(Math.max(0, t - 1), t);
            double now = angle(t, t);
            for (Player p : field.targets()) {
                Location l = p.getLocation();
                double flat = Zone.flat(l, self.position());
                double a = Math.atan2(l.getZ() - self.position().getZ(), l.getX() - self.position().getX());
                double slack = 1.3 / Math.max(1.3, flat);
                double from = Math.IEEEremainder(a - before, Math.PI * 2);
                double to = Math.IEEEremainder(a - now, Math.PI * 2);
                boolean swept = Math.min(Math.abs(from), Math.abs(to)) <= slack || from * to < 0 && Math.abs(from) < 1;
                if (swept && flat <= distance * 1.4 + 1 && Math.abs(l.getY() - self.position().getY()) < 3.5) {
                    strike(p, hits, self.position(), 1);
                }
            }
            return false;
        }
    }
}
