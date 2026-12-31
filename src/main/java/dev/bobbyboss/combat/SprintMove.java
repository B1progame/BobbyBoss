package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.Steering;
import dev.bobbyboss.vfx.Vfx;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** A fast gallop around the target to flank it. Walls, drops and the leash turn him around. */
public final class SprintMove extends Attack {
    private static final double ORBIT = 10;
    private final Player target;
    private final double pace;
    private final int length;
    private double turn = ThreadLocalRandom.current().nextBoolean() ? .9 : -.9;
    private int stuck;
    private double[] waypoint;

    public SprintMove(Battlefield field, Fighter self, Player target, double pace) {
        super(field, self, 0, 0, 1);
        this.target = target;
        this.pace = Math.min(1, pace);
        this.length = 30 + ThreadLocalRandom.current().nextInt(25);
    }

    @Override
    public boolean movementOnly() {
        return true;
    }

    @Override
    protected boolean step() {
        if (!target.isOnline() || !target.getWorld().equals(self.position().getWorld())) return true;
        Vfx vfx = field.vfx();
        Location at = self.position();
        Location centre = field.centre();
        if (waypoint == null || Math.hypot(waypoint[0] - at.getX(), waypoint[1] - at.getZ()) < 2) {
            Location t = target.getLocation();
            waypoint = Steering.orbit(at.getX(), at.getZ(), t.getX(), t.getZ(), ORBIT, turn, centre.getX(),
                    centre.getZ(), field.radius() - self.scale);
        }
        self.face(new Location(at.getWorld(), waypoint[0], at.getY(), waypoint[1]), 22);
        self.play(Clip.GALLOP, 1.3f);
        if (self.move(self.forwardX() * pace, self.forwardZ() * pace, centre, field.radius())) {
            stuck = 0;
            vfx.debris(at, at.clone().subtract(0, .5, 0).getBlock().getBlockData(), 6, self.scale * .4);
            vfx.cloud(Vfx.GOLD, at.clone().add(0, self.scale * .7, 0), 3, .4);
            if (tick % 4 == 0) vfx.sound(at, Sound.ENTITY_HORSE_GALLOP, 2f, .9f);
        } else if (++stuck > 3) {
            stuck = 0;
            turn = -turn;
            waypoint = new double[] {centre.getX(), centre.getZ()};
        }
        if (tick < length) return false;
        self.face(target.getLocation(), 180);
        self.play(Clip.IDLE);
        return true;
    }
}
