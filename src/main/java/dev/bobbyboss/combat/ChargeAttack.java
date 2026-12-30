package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.WaveMath;
import dev.bobbyboss.vfx.Vfx;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Golden Stampede: scrape, lock the direction shortly before launching, gallop through. */
public final class ChargeAttack extends Attack {
    private final Player target;
    private final double length;
    private final double pace;
    private final int recovery;
    private final boolean canStagger;
    private String warning = "stampede";
    private float turnRate = 12;
    private double aimOffset;
    private double travelled;
    private int stopped = -1;

    public ChargeAttack(Battlefield field, Fighter self, Player target, double damage, double knockback,
                        double length, double pace, int recovery, boolean canStagger, float speed) {
        super(field, self, damage, knockback, speed);
        this.target = target;
        this.length = length;
        this.pace = pace;
        this.recovery = recovery;
        this.canStagger = canStagger;
    }

    /** Used by the zig-zag sprint: own warning, faster turning and an aim beside the target. */
    ChargeAttack variant(String warningKey, float degreesPerTick, double offsetDegrees) {
        warning = warningKey;
        turnRate = degreesPerTick;
        aimOffset = Math.toRadians(offsetDegrees);
        return this;
    }

    @Override
    protected boolean step() {
        Vfx vfx = field.vfx();
        int windup = scaled(Clip.CHARGE_WINDUP_TICKS);
        Location at = self.position();
        if (tick == 0) {
            self.play(Clip.CHARGE_WINDUP, speed);
            if (warning != null) field.warn(warning);
        }
        if (tick < windup) {
            // tracking stops 10 ticks early: that is the window to step aside
            if (tick < windup - 10 && target.isOnline() && target.getWorld().equals(at.getWorld())) {
                Location t = target.getLocation();
                double dx = t.getX() - at.getX();
                double dz = t.getZ() - at.getZ();
                self.face(at.clone().add(dx * Math.cos(aimOffset) - dz * Math.sin(aimOffset), 0,
                        dx * Math.sin(aimOffset) + dz * Math.cos(aimOffset)), turnRate);
            }
            if (tick % 3 == 0) {
                vfx.line(at, self.forwardX(), self.forwardZ(), length, 1.6,
                        tick < windup - 10 ? Vfx.ORANGE : Vfx.DANGER);
                vfx.debris(at, at.clone().subtract(0, .5, 0).getBlock().getBlockData(), 8, self.scale * .5);
                vfx.sound(at, Sound.BLOCK_GRAVEL_HIT, 2f, .6f);
            }
            return false;
        }
        if (stopped >= 0) return tick - stopped >= recovery;
        if (tick == windup) {
            self.play(Clip.CHARGE, speed);
            vfx.sound(at, Sound.ENTITY_HORSE_ANGRY, 2f, .8f);
        }
        boolean blocked = false;
        double remaining = Math.min(pace, length - travelled);
        // sub-steps so fast charges cannot tunnel through walls or players
        for (double d = .5; d <= remaining + 1e-9 && !blocked; d += .5) {
            if (!self.move(self.forwardX() * .5, self.forwardZ() * .5, field.centre(), field.radius())) {
                blocked = true;
                break;
            }
            strike(self.position());
        }
        travelled += remaining;
        Location now = self.position();
        vfx.cloud(Vfx.GOLD, now.clone().add(0, 1, 0), 8, .6);
        vfx.debris(now, now.clone().subtract(0, .5, 0).getBlock().getBlockData(), 8, .6);
        if (tick % 3 == 0) vfx.sound(now, Sound.ENTITY_HORSE_GALLOP, 2.5f, .7f);
        if (blocked || travelled >= length) {
            stopped = tick;
            if (blocked && canStagger) {
                vfx.sound(now, Sound.ITEM_MACE_SMASH_GROUND, 2f, .7f);
                field.stagger(self);
                return true;
            }
            self.play(Clip.IDLE);
        }
        return false;
    }

    private void strike(Location at) {
        for (Player p : field.targets()) {
            Location l = p.getLocation();
            double[] along = WaveMath.project(l.getX(), l.getZ(), at.getX(), at.getZ(), self.forwardX(), self.forwardZ());
            if (along[0] > -1 && along[0] < self.scale * 1.2 && along[1] < .75 * self.scale
                    && Math.abs(l.getY() - at.getY()) < 1.4 * self.scale && hits.first(p.getUniqueId())) {
                Location origin = at.clone().subtract(self.forwardX(), 0, self.forwardZ());
                field.hit(p, self, damage, origin, knockback);
            }
        }
    }
}
