package dev.bobbyboss.combat;

import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.HitTracker;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Hoof Meteors: three waves of marked circles on several players, then golden hooves fall. */
public final class MeteorAttack extends Attack {
    private static final int WAVES = 3;
    private static final int GAP = 28;
    private final double radius;
    private final int count;

    public MeteorAttack(Battlefield field, Fighter self, double damage, double knockback, double radius,
                        int count, float speed) {
        super(field, self, damage, knockback, speed);
        this.radius = radius;
        this.count = count;
    }

    @Override
    protected boolean step() {
        if (tick == 0) {
            self.play(Clip.SUMMON);
            field.warn("meteors");
            field.vfx().sound(self.position(), Sound.ENTITY_HORSE_ANGRY, 3f, .4f);
        }
        if (tick >= 20 && (tick - 20) % GAP == 0 && (tick - 20) / GAP < WAVES) wave();
        return tick >= 20 + GAP * WAVES + 40;
    }

    private void wave() {
        HitTracker struck = new HitTracker(); // overlapping circles of one wave hit once
        List<Player> targets = new ArrayList<>(field.targets());
        Collections.shuffle(targets);
        var random = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            Location spot;
            if (i < targets.size()) {
                spot = targets.get(i).getLocation();
            } else {
                double a = random.nextDouble() * Math.PI * 2;
                double d = 4 + random.nextDouble() * Math.min(30, field.radius() - 4);
                spot = self.position().add(Math.cos(a) * d, 0, Math.sin(a) * d);
            }
            double y = Ground.height(spot.getWorld(), spot.getX(), spot.getZ(), spot.getY());
            if (Double.isNaN(y)) continue;
            spot.setY(y);
            field.effect(new HoofMeteor(field, self, spot, radius, damage, knockback, struck));
        }
    }
}
