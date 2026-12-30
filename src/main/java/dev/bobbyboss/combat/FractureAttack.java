package dev.bobbyboss.combat;

import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.vfx.Vfx;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Fractured Earth: five cracks fanning out; the wedges between them are safe. */
public final class FractureAttack extends Attack {
    private static final int LINES = 5;
    private final double range;
    private final double[] angles = new double[LINES];
    private final Location origin;

    public FractureAttack(Battlefield field, Fighter self, Player target, double damage, double knockback,
                          double range, float speed) {
        super(field, self, damage, knockback, speed);
        this.range = range;
        this.origin = self.position();
        Location t = target.getLocation();
        // the first crack aims at the target, the rest are evenly spread with a little jitter
        double base = Math.atan2(t.getZ() - origin.getZ(), t.getX() - origin.getX());
        for (int i = 0; i < LINES; i++) {
            double jitter = i == 0 ? 0 : ThreadLocalRandom.current().nextDouble(-.2, .2);
            angles[i] = base + i * Math.PI * 2 / LINES + jitter;
        }
    }

    @Override
    protected boolean step() {
        Vfx vfx = field.vfx();
        int impact = scaled(Clip.FRACTURE_IMPACT);
        if (tick == 0) {
            self.play(Clip.SLAM, speed);
            field.warn("fracture");
        }
        if (tick < impact) {
            if (tick % 4 == 0) {
                for (double a : angles) {
                    vfx.line(origin, Math.cos(a), Math.sin(a), range, .8, tick > impact - 10 ? Vfx.DANGER : Vfx.ORANGE);
                }
                vfx.sound(origin, Sound.BLOCK_STONE_BREAK, 2f, .5f + (float) tick / impact);
            }
            return false;
        }
        if (tick == impact) vfx.sound(origin, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, .5f);
        int step = tick - impact;
        double distance = 2 + step * .8; // one eruption every other tick, 1.6 blocks apart
        if (step % 2 == 0 && distance <= range) {
            for (double a : angles) erupt(distance, a);
        }
        return distance > range + 8;
    }

    private void erupt(double distance, double angle) {
        double x = origin.getX() + Math.cos(angle) * distance;
        double z = origin.getZ() + Math.sin(angle) * distance;
        double y = Ground.height(origin.getWorld(), x, z, origin.getY());
        if (Double.isNaN(y)) return;
        Location at = new Location(origin.getWorld(), x, y, z);
        Waves.spawn(field, self, at, 1.8, 0, 0, 1.3);
        var vfx = field.vfx();
        vfx.debris(at.clone().add(0, .3, 0), at.clone().subtract(0, .5, 0).getBlock().getBlockData(), 14, .4);
        vfx.particle(Particle.FLAME, at.clone().add(0, .4, 0), 6, .3, .05);
        vfx.sound(at, Sound.BLOCK_DEEPSLATE_BREAK, 1f, .6f);
        for (Player p : field.targets()) {
            Location l = p.getLocation();
            if (Math.hypot(l.getX() - x, l.getZ() - z) <= 1.2 && Math.abs(l.getY() - y) < 2
                    && hits.first(p.getUniqueId())) {
                field.hit(p, self, damage, at.clone().subtract(0, 1, 0), knockback);
            }
        }
    }
}
