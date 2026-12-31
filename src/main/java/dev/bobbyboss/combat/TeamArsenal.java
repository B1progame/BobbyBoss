package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.combat.WaveMath;
import dev.bobbyboss.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Attacks all living elites perform together. The list is the encounter's own, so an elite that dies
 * simply drops out of the pattern; the attack ends when none are left. Bobby counts as the source of
 * the damage, which therefore does not depend on any one elite surviving.
 */
public final class TeamArsenal {
    private TeamArsenal() {
    }

    public static Attack create(AttackType type, Battlefield f, List<Fighter> crew, Player target, double d,
                                double k, double r) {
        return switch (type) {
            case TEAM_CHARGE -> new Charge(f, crew, d, k, r);
            case GOLDEN_CAGE -> new Cage(f, crew, target, d, k, r);
            case BEAM_SQUARE -> new Square(f, crew, target, d, k, r);
            case SYNC_QUAKE -> new Quake(f, crew, d, k, r);
            case HERD_STRIKE -> new Herd(f, crew, target, d, k, r);
            default -> null;
        };
    }

    private abstract static class TeamMove extends Move {
        protected final List<Fighter> crew;

        TeamMove(AttackType type, Battlefield f, List<Fighter> crew, double d, double k, double r) {
            super(type, f, f.boss(), d, k, r, 1);
            this.crew = crew;
        }

        @Override
        protected final boolean step() {
            if (crew.isEmpty()) return true;
            if (tick == 0) {
                field.warn(type.key());
                field.hint("fight.hint." + type.key());
                for (Fighter f : crew) {
                    f.play(Clip.REAR);
                    field.vfx().sound(f.position(), Sound.ITEM_GOAT_HORN_SOUND_1, 3f, 1.2f);
                }
            }
            // the gold threads that say: they are doing this together
            if (tick < 30 && tick % 5 == 0) {
                for (int i = 0; i < crew.size(); i++) {
                    thread(chest(crew.get(i)), chest(crew.get((i + 1) % crew.size())), Vfx.GOLD);
                }
            }
            return play();
        }

        protected abstract boolean play();

        protected static Location chest(Fighter f) {
            return f.position().add(0, 1.4 * f.scale, 0);
        }

        protected void thread(Location a, Location b, Particle.DustOptions dust) {
            Vector step = b.toVector().subtract(a.toVector());
            double length = step.length();
            if (length < .5) return;
            step.multiply(.8 / length);
            Location at = a.clone();
            for (double d = .8; d < length; d += .8) field.vfx().cloud(dust, at.add(step), 1, 0);
        }

        protected Location pick(Player target) {
            if (target != null && target.isOnline()) return floor(Waves.feet(target));
            List<Player> players = shuffled();
            return floor(players.isEmpty() ? self.position() : Waves.feet(players.getFirst()));
        }

        protected static boolean low(Player p, Location floor, double height) {
            return Waves.feet(p).getY() - floor.getY() < height;
        }
    }

    /** Every elite draws a line through a player, then all gallop down their lines at once. */
    private static final class Charge extends TeamMove {
        private final List<Fighter> runners = new ArrayList<>();
        private final List<Vector> ways = new ArrayList<>();

        Charge(Battlefield f, List<Fighter> crew, double d, double k, double r) {
            super(AttackType.TEAM_CHARGE, f, crew, d, k, r);
        }

        @Override
        protected boolean play() {
            if (tick == 1) {
                List<Player> players = shuffled();
                if (players.isEmpty()) return true;
                for (int i = 0; i < crew.size(); i++) {
                    Fighter f = crew.get(i);
                    f.face(players.get(i % players.size()).getLocation(), 180);
                    runners.add(f);
                    ways.add(new Vector(f.forwardX(), 0, f.forwardZ()));
                }
            }
            for (int i = 0; i < runners.size(); i++) {
                Fighter f = runners.get(i);
                if (!crew.contains(f)) continue;
                Vector way = ways.get(i);
                Location at = f.position();
                if (tick < 30) {
                    if (tick % 3 == 0) {
                        field.vfx().line(at, way.getX(), way.getZ(), range, 1.3, tick > 20 ? Vfx.DANGER : Vfx.ORANGE);
                    }
                } else if (tick < 30 + range / 1.2) {
                    f.play(Clip.GALLOP, 2f);
                    f.move(way.getX() * 1.2, way.getZ() * 1.2, field.centre(), field.radius());
                    field.vfx().particle(Particle.CLOUD, at.clone().add(0, 1, 0), 5, .4, .02);
                    for (Player p : field.targets()) {
                        Location l = Waves.feet(p);
                        if (Zone.flat(l, f.position()) < 1.2 * f.scale + .4 && Math.abs(l.getY() - at.getY()) < 2.5) {
                            strike(p, hits, at, 1);
                        }
                    }
                }
            }
            return tick >= 36 + range / 1.2;
        }
    }

    /** A ring of gold closes around one spot; there is exactly one opening. */
    private static final class Cage extends TeamMove {
        private final Player target;
        private Location centre;
        private double gap;

        Cage(Battlefield f, List<Fighter> crew, Player target, double d, double k, double r) {
            super(AttackType.GOLDEN_CAGE, f, crew, d, k, r);
            this.target = target;
        }

        @Override
        protected boolean play() {
            if (tick == 0) {
                centre = pick(target);
                gap = random(-Math.PI, Math.PI);
            }
            double radius = tick < 35 ? range : Math.max(0, range - (tick - 35) * range / 50);
            if (tick % 2 == 0) {
                for (double a = 0; a < Math.PI * 2; a += .12) {
                    if (Math.abs(Math.IEEEremainder(a - gap, Math.PI * 2)) < .55) continue;
                    Location wall = centre.clone().add(Math.cos(a) * radius, .3, Math.sin(a) * radius);
                    field.vfx().cloud(tick < 35 ? Vfx.ORANGE : Vfx.DANGER, wall, 1, 0);
                    field.vfx().cloud(Vfx.GOLD, wall.add(0, 1, 0), 1, 0);
                }
                for (Fighter f : crew) {
                    thread(chest(f), centre.clone().add(0, 3, 0), Vfx.GOLD);
                }
            }
            if (tick >= 35) {
                for (Player p : field.targets()) {
                    Location l = Waves.feet(p);
                    double a = Math.atan2(l.getZ() - centre.getZ(), l.getX() - centre.getX());
                    if (Math.abs(Zone.flat(l, centre) - radius) < .9 && low(p, centre, 2.5)
                            // at the very end there is no way through any more
                            && (radius < 1.5 || Math.abs(Math.IEEEremainder(a - gap, Math.PI * 2)) >= .55)) {
                        strike(p, hits, centre, 1);
                    }
                }
            }
            return tick >= 86;
        }
    }

    /** Four corners, four beams, turning. Jump the beam as it passes. */
    private static final class Square extends TeamMove {
        private final Player target;
        private Location centre;
        private double turn;

        Square(Battlefield f, List<Fighter> crew, Player target, double d, double k, double r) {
            super(AttackType.BEAM_SQUARE, f, crew, d, k, r);
            this.target = target;
        }

        @Override
        protected boolean play() {
            if (tick == 0) centre = pick(target);
            turn += tick > 30 ? .035 : 0;
            Location[] corner = new Location[4];
            for (int i = 0; i < 4; i++) {
                double a = turn + i * Math.PI / 2;
                corner[i] = centre.clone().add(Math.cos(a) * range, .4, Math.sin(a) * range);
            }
            if (tick % 2 == 0) {
                Particle.DustOptions dust = tick < 30 ? Vfx.ORANGE : Vfx.DANGER;
                for (int i = 0; i < 4; i++) {
                    thread(corner[i], corner[(i + 1) % 4], dust);
                    thread(corner[i], corner[(i + 2) % 4], dust);
                }
                for (int i = 0; i < crew.size(); i++) thread(chest(crew.get(i)), corner[i % 4], Vfx.GOLD);
            }
            if (tick == 30) field.vfx().sound(centre, Sound.ENTITY_GUARDIAN_ATTACK, 3f, .6f);
            // each pass of a beam may hit once
            if (tick % 15 == 0) hits.clear();
            if (tick > 30) {
                for (Player p : field.targets()) {
                    if (!low(p, centre, .5)) continue;
                    Location l = Waves.feet(p);
                    for (int i = 0; i < 6; i++) {
                        Location a = corner[i < 4 ? i : i - 4];
                        Location b = corner[i < 4 ? (i + 1) % 4 : i - 2];
                        double length = Zone.flat(a, b);
                        double[] on = WaveMath.project(l.getX(), l.getZ(), a.getX(), a.getZ(),
                                (b.getX() - a.getX()) / length, (b.getZ() - a.getZ()) / length);
                        if (on[0] >= 0 && on[0] <= length && on[1] < .8) strike(p, hits, centre, 1);
                    }
                }
            }
            return tick >= 110;
        }
    }

    /** All stamp together, three times; jump each wave. */
    private static final class Quake extends TeamMove {
        Quake(Battlefield f, List<Fighter> crew, double d, double k, double r) {
            super(AttackType.SYNC_QUAKE, f, crew, d, k, r);
        }

        @Override
        protected boolean play() {
            int beat = tick % 30;
            if (tick < 90) {
                for (Fighter f : crew) {
                    if (beat == 0 && tick > 0) f.play(Clip.REAR);
                    if (beat < 20 && beat % 4 == 0) field.vfx().ring(f.position(), 3, Vfx.DANGER);
                    if (beat == 20) {
                        Waves.spawn(field, self, f.position(), range, damage, knockback, .7);
                        field.vfx().sound(f.position(), Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2f, .7f);
                    }
                }
            }
            return tick >= 100;
        }
    }

    /** They herd everyone near a spot into it, let go, and strike the spot together. */
    private static final class Herd extends TeamMove {
        private final Player target;
        private Location centre;

        Herd(Battlefield f, List<Fighter> crew, Player target, double d, double k, double r) {
            super(AttackType.HERD_STRIKE, f, crew, d, k, r);
            this.target = target;
        }

        @Override
        protected boolean play() {
            if (tick == 0) centre = pick(target);
            if (tick < 40) {
                if (tick % 4 == 0) {
                    field.vfx().ring(centre, Math.max(2, range * 2 * (1 - tick / 40.0)), Vfx.ORANGE);
                    for (Fighter f : crew) thread(chest(f), centre.clone().add(0, 1, 0), Vfx.GOLD);
                }
                if (tick % 5 == 0) {
                    for (Player p : field.targets()) {
                        double flat = Zone.flat(p.getLocation(), centre);
                        if (flat > 1.5 && flat < range * 2 && p.getVehicle() == null) {
                            Vector pull = centre.toVector().subtract(p.getLocation().toVector()).setY(0)
                                    .normalize().multiply(.45);
                            p.setVelocity(pull.setY(.12));
                        }
                    }
                }
            } else if (tick == 40) {
                // the pull is over: there is now a second and a half to run
                for (int i = 0; i < crew.size(); i++) {
                    crew.get(i).play(Clip.REAR);
                    double a = Math.PI * 2 * i / crew.size();
                    zone(centre.clone().add(Math.cos(a) * 2, 0, Math.sin(a) * 2), 0, range * .7, 30, hits,
                            org.bukkit.Material.GILDED_BLACKSTONE);
                }
                zone(centre, 0, range, 30, hits, org.bukkit.Material.GOLD_BLOCK);
                field.vfx().sound(centre, Sound.ENTITY_EVOKER_PREPARE_ATTACK, 3f, .7f);
            }
            return tick >= 80;
        }
    }
}
