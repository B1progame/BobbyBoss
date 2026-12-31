package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.vfx.Vfx;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

/** Royal Hoof Slam: rear up, ring warning, slam, travelling terrain wave. */
public final class SlamAttack extends Attack {
    private final double radius;
    private final int recovery;

    public SlamAttack(Battlefield field, Fighter self, double damage, double knockback, double radius,
                      int recovery, float speed) {
        super(field, self, damage, knockback, speed);
        this.radius = radius;
        this.recovery = recovery;
    }

    @Override
    protected boolean step() {
        Vfx vfx = field.vfx();
        Location at = self.position();
        int impact = scaled(Clip.SLAM_IMPACT);
        if (tick == 0) {
            self.play(Clip.SLAM, speed);
            field.warn("hoof_slam");
            vfx.sound(at, Sound.ENTITY_HORSE_ANGRY, 2f, .6f);
        }
        if (tick < impact) {
            if (tick % 4 == 0) {
                vfx.ring(at, radius, tick > impact - 10 ? Vfx.DANGER : Vfx.ORANGE);
                vfx.sound(at, Sound.BLOCK_NOTE_BLOCK_BASS, 1.5f, .6f + 1.2f * tick / impact);
            }
            Location hooves = at.clone().add(self.forwardX() * self.scale, self.scale, self.forwardZ() * self.scale);
            vfx.cloud(Vfx.GOLD, hooves, 6, .5);
        } else if (tick == impact) {
            Location centre = at.clone().add(self.forwardX() * self.scale * .5, 0, self.forwardZ() * self.scale * .5);
            vfx.sound(at, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, .6f);
            vfx.sound(at, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, .6f);
            vfx.particle(Particle.EXPLOSION, centre.clone().add(0, .5, 0), 4, 1, 0);
            vfx.cloud(Vfx.GOLD, centre.clone().add(0, .6, 0), 60, 1.4);
            Waves.spawn(field, self, centre, radius, damage, knockback, .9);
        }
        return tick >= scaled(58) + recovery;
    }
}
