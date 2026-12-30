package dev.bobbyboss.combat;

import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.WaveMath;
import dev.bobbyboss.vfx.Vfx;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** Deafening Neigh: a sound ring. Jump as it reaches you, or put a block between you and him. */
public final class NeighAttack extends Attack {
    private static final double WAVE_SPEED = 1.1;
    private final double range;

    public NeighAttack(Battlefield field, Fighter self, double damage, double knockback, double range, float speed) {
        super(field, self, damage, knockback, speed);
        this.range = range;
    }

    @Override
    protected boolean step() {
        Vfx vfx = field.vfx();
        Location at = self.position();
        int impact = scaled(Clip.NEIGH_IMPACT);
        if (tick == 0) {
            self.play(Clip.NEIGH, speed);
            field.warn("neigh");
            field.hint("fight.neigh-hint");
            vfx.sound(at, Sound.ENTITY_HORSE_BREATHE, 3f, .5f);
        }
        if (tick < impact) {
            if (tick % 5 == 0) {
                vfx.ring(at, range, tick > impact - 12 ? Vfx.DANGER : Vfx.ORANGE);
                vfx.ring(at, range * (1 - (double) tick / impact) + 1, Vfx.ORANGE);
                vfx.sound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 2f, .5f + (float) tick / impact);
            }
            return false;
        }
        int t = tick - impact;
        if (t == 0) {
            vfx.sound(at, Sound.ENTITY_HORSE_ANGRY, 4f, .5f);
            vfx.sound(at, Sound.ENTITY_WARDEN_SONIC_BOOM, 2f, .8f);
        }
        double radius = WaveMath.radius(WAVE_SPEED, t);
        if (radius <= range) {
            vfx.ring(at.clone().add(0, 1, 0), Math.max(1, radius), Vfx.GOLD);
            vfx.particle(Particle.SONIC_BOOM, at.clone().add(self.forwardX() * radius, 2, self.forwardZ() * radius),
                    1, 0, 0);
        }
        Location mouth = at.clone().add(self.forwardX() * self.scale, 2.2 * self.scale, self.forwardZ() * self.scale);
        for (Player p : field.targets()) {
            Location l = p.getLocation();
            if (!WaveMath.crosses(Math.hypot(l.getX() - at.getX(), l.getZ() - at.getZ()), WAVE_SPEED, t, range)) {
                continue;
            }
            double ground = Ground.height(l.getWorld(), l.getX(), l.getZ(), l.getY());
            boolean jumped = !Double.isNaN(ground) && !WaveMath.grounded(l.getY() - ground, .5);
            if (jumped || covered(mouth, p) || !hits.first(p.getUniqueId())) continue;
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1));
            field.hit(p, self, damage, at, knockback);
        }
        return radius > range && tick >= impact + 30;
    }

    private static boolean covered(Location mouth, Player p) {
        Vector to = p.getEyeLocation().toVector().subtract(mouth.toVector());
        double length = to.length();
        return length > 1 && mouth.getWorld().rayTraceBlocks(mouth, to.normalize(), length,
                FluidCollisionMode.NEVER, true) != null;
    }
}
