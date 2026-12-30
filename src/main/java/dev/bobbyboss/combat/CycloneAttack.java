package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.vfx.Vfx;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Golden Cyclone: brace, then spin through everyone in the ring. Ends dizzy and open. */
public final class CycloneAttack extends Attack {
    private static final int WINDUP = 28;
    private static final int SPIN = 36;
    private static final int DIZZY = 36;
    private final double radius;

    public CycloneAttack(Battlefield field, Fighter self, double damage, double knockback, double radius,
                         float speed) {
        super(field, self, damage, knockback, speed);
        this.radius = radius;
    }

    @Override
    protected boolean step() {
        Vfx vfx = field.vfx();
        Location at = self.position();
        int windup = scaled(WINDUP);
        if (tick == 0) {
            self.play(Clip.SPIN, .3f);
            field.warn("cyclone");
        }
        if (tick < windup) {
            self.turn(3 + 12f * tick / windup);
            if (tick % 4 == 0) {
                vfx.ring(at, radius, tick > windup - 10 ? Vfx.DANGER : Vfx.ORANGE);
                vfx.sound(at, Sound.ENTITY_BREEZE_CHARGE, 2f, .5f + (float) tick / windup);
            }
        } else if (tick < windup + SPIN) {
            if (tick == windup) self.play(Clip.SPIN, 1.5f);
            self.turn(40);
            vfx.spiral(at, radius, 2.5 * self.scale, tick * 3, Vfx.GOLD);
            vfx.ring(at, radius, Vfx.GOLD);
            vfx.particle(Particle.SWEEP_ATTACK, at.clone().add(0, self.scale, 0), 3, radius * .4, 0);
            if (tick % 6 == 0) vfx.sound(at, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2f, .5f);
            for (Player p : field.targets()) {
                Location l = p.getLocation();
                if (Math.hypot(l.getX() - at.getX(), l.getZ() - at.getZ()) <= radius
                        && Math.abs(l.getY() - at.getY()) < 1.6 * self.scale && hits.first(p.getUniqueId())) {
                    field.hit(p, self, damage, at, knockback);
                }
            }
        } else if (tick == windup + SPIN) {
            self.play(Clip.STAGGER);
        }
        return tick >= windup + SPIN + DIZZY;
    }
}
