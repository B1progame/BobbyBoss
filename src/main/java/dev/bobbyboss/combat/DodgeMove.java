package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.combat.DodgeTracker.Dodge;
import dev.bobbyboss.vfx.Vfx;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Side-hop, backstep or escape leap along a checked arc. */
public final class DodgeMove extends Attack {
    private final Location from;
    private final Location to;
    private final double apex;
    private final int takeoff;
    private final int duration;
    private final Clip clip;
    private final float clipSpeed;

    private DodgeMove(Battlefield field, Fighter self, Location to, Dodge type) {
        super(field, self, 0, 0, 1);
        this.from = self.position();
        this.to = to;
        boolean leap = type == Dodge.ESCAPE_LEAP;
        this.apex = leap ? 4 : 1.2;
        this.clip = leap ? Clip.JUMP : type == Dodge.SIDE_HOP ? Clip.SIDE_HOP : Clip.BACKSTEP;
        this.clipSpeed = leap ? 1.5f : 1f;
        this.takeoff = leap ? (int) Math.ceil(Clip.JUMP_TAKEOFF / clipSpeed) : 3;
        this.duration = leap ? (int) Math.ceil(Clip.JUMP_LAND / clipSpeed) : Clip.DODGE_TICKS;
    }

    /** Null when no safe landing exists in any candidate direction. */
    public static DodgeMove plan(Battlefield field, Fighter self, Dodge type, List<Player> threats) {
        Location at = self.position();
        double x = 0;
        double z = 0;
        for (Player p : threats) {
            x += p.getX() / threats.size();
            z += p.getZ() / threats.size();
        }
        // away from the crowd; directly backwards when standing inside it
        double away = Math.atan2(at.getZ() - z, at.getX() - x);
        if (threats.isEmpty() || Math.hypot(at.getX() - x, at.getZ() - z) < 1) {
            away = Math.atan2(-self.forwardZ(), -self.forwardX());
        }
        double side = ThreadLocalRandom.current().nextBoolean() ? Math.PI / 2 : -Math.PI / 2;
        double[] angles = switch (type) {
            case SIDE_HOP -> new double[] {away + side, away - side};
            case BACKSTEP -> new double[] {away, away + .7, away - .7};
            case ESCAPE_LEAP -> new double[] {away, away + side, away - side, away + Math.PI};
        };
        double distance = type == Dodge.ESCAPE_LEAP ? 13 : 6;
        for (double a : angles) {
            Location to = Paths.landing(field, self, at.getX() + Math.cos(a) * distance,
                    at.getZ() + Math.sin(a) * distance, type == Dodge.ESCAPE_LEAP ? 4 : 1.2);
            if (to != null) return new DodgeMove(field, self, to, type);
        }
        return null;
    }

    @Override
    public boolean movementOnly() {
        return true;
    }

    @Override
    protected boolean step() {
        Vfx vfx = field.vfx();
        if (tick == 0) {
            self.play(clip, clipSpeed);
            vfx.sound(from, Sound.ENTITY_HORSE_JUMP, 2f, .9f);
            vfx.debris(from, from.clone().subtract(0, .5, 0).getBlock().getBlockData(), 20, self.scale * .5);
        }
        if (tick > takeoff && tick <= duration) {
            self.place(Paths.arc(from, to, (double) (tick - takeoff) / (duration - takeoff), apex));
            vfx.cloud(Vfx.GOLD, self.position().add(0, self.scale, 0), 5, .5);
        }
        if (tick == duration) {
            self.place(to);
            vfx.debris(to, to.clone().subtract(0, .5, 0).getBlock().getBlockData(), 20, self.scale * .5);
            vfx.sound(to, Sound.ENTITY_HORSE_LAND, 2f, .7f);
        }
        return tick >= duration + 4;
    }
}
