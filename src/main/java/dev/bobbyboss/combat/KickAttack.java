package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.WaveMath;
import dev.bobbyboss.vfx.Vfx;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Rear Kick: a 60 degree half-angle cone behind the horse. */
public final class KickAttack extends Attack {
    private static final double HALF_ANGLE = 60;
    private final double range;

    public KickAttack(Battlefield field, Fighter self, double damage, double knockback, double range, float speed) {
        super(field, self, damage, knockback, speed);
        this.range = range;
    }

    @Override
    protected boolean step() {
        Vfx vfx = field.vfx();
        Location at = self.position();
        double bx = -self.forwardX();
        double bz = -self.forwardZ();
        int impact = scaled(Clip.KICK_IMPACT);
        if (tick == 0) {
            self.play(Clip.KICK, speed);
            field.warn("rear_kick");
            vfx.sound(at, Sound.ENTITY_HORSE_BREATHE, 2f, .5f);
        }
        if (tick < impact && tick % 3 == 0) {
            vfx.cone(at, bx, bz, range, HALF_ANGLE, Vfx.ORANGE);
        }
        if (tick == impact) {
            Location burst = at.clone().add(bx * self.scale * 1.4, self.scale, bz * self.scale * 1.4);
            vfx.particle(Particle.SWEEP_ATTACK, burst, 8, .8, 0);
            vfx.cloud(Vfx.GOLD, burst, 40, 1);
            vfx.sound(at, Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 2.5f, .5f);
            for (Player p : field.targets()) {
                Location l = p.getLocation();
                if (WaveMath.inCone(l.getX(), l.getZ(), at.getX(), at.getZ(), bx, bz, range, HALF_ANGLE)
                        && Math.abs(l.getY() - at.getY()) < 1.6 * self.scale && hits.first(p.getUniqueId())) {
                    field.hit(p, self, damage, at, knockback);
                }
            }
        }
        return tick >= scaled(38) + 14;
    }
}
