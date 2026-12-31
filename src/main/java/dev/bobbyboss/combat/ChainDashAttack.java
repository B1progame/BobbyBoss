package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.anim.Clip;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.entity.Player;

/** Zig-Zag Sprint: several short charges in a row, each with its own lane warning. */
public final class ChainDashAttack extends Attack {
    private final int dashes;
    private final double length;
    private Attack current;
    private int done;
    private int rest;

    public ChainDashAttack(Battlefield field, Fighter self, double damage, double knockback, double length,
                           int dashes, float speed) {
        super(field, self, damage, knockback, speed);
        this.length = length;
        this.dashes = dashes;
    }

    @Override
    protected boolean step() {
        if (tick == 0) field.warn("chain_dash");
        if (rest > 0) {
            rest--;
            return false;
        }
        if (current == null) {
            List<Player> targets = field.targets();
            if (done >= dashes || targets.isEmpty()) {
                self.play(Clip.STAGGER);
                return true; // the encounter adds the punish window
            }
            Player target = targets.get(ThreadLocalRandom.current().nextInt(targets.size()));
            // speed 2 halves the windup: about half a second to leave the lane once it locks
            current = new ChargeAttack(field, self, target, damage, knockback, length, 1.3 * speed, 0, false,
                    2f * speed).variant(null, 45, done % 2 == 0 ? 14 : -14);
        }
        if (current.tick()) {
            current = null;
            done++;
            rest = 4;
        }
        return false;
    }
}
