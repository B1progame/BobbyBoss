package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.vfx.Vfx;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Crownfall: a checked parabolic leap onto a marked spot, then a second wave. */
public final class LeapAttack extends Attack {
    private static final double APEX = 5;
    private final double radius;
    private final Location from;
    private final Location to;

    private LeapAttack(Battlefield field, Fighter self, Location to, double damage, double knockback,
                       double radius, float speed) {
        super(field, self, damage, knockback, speed);
        this.radius = radius;
        this.from = self.position();
        this.to = to;
    }

    /** Null when the landing spot or the arc is obstructed (roof, wall, edge). */
    public static LeapAttack plan(Battlefield field, Fighter self, Player target, double damage,
                                  double knockback, double radius, float speed) {
        Location t = target.getLocation();
        Location to = Paths.landing(field, self, t.getX(), t.getZ(), APEX);
        if (to == null) return null;
        return new LeapAttack(field, self, to, damage, knockback, radius, speed);
    }

    @Override
    protected boolean step() {
        Vfx vfx = field.vfx();
        int takeoff = scaled(Clip.JUMP_TAKEOFF);
        int land = scaled(Clip.JUMP_LAND);
        if (tick == 0) {
            self.play(Clip.JUMP, speed);
            self.face(to, 180);
            field.warn("leap");
            vfx.sound(from, Sound.ENTITY_HORSE_JUMP, 2.5f, .5f);
        }
        if (tick < land && tick % 3 == 0) {
            vfx.ring(to, radius, Vfx.ORANGE);
            vfx.ring(to, Math.max(.5, radius * (1 - (double) tick / land)), Vfx.DANGER);
        }
        if (tick > takeoff && tick <= land) {
            self.place(Paths.arc(from, to, (double) (tick - takeoff) / (land - takeoff), APEX));
            vfx.cloud(Vfx.GOLD, self.position().add(0, 1, 0), 6, .5);
        }
        if (tick == land) {
            self.place(to);
            vfx.sound(to, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, .5f);
            vfx.sound(to, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 1.5f, .6f);
            Waves.spawn(field, self, to, radius, damage, knockback, 1.1);
        }
        return tick >= scaled(Clip.JUMP_LAND + 16) + 30;
    }
}
