package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.combat.HitTracker;

/** One attack instance: anticipation, execution and recovery on a single tick counter. */
public abstract class Attack {
    protected final Battlefield field;
    protected final Fighter self;
    protected final double damage;
    protected final double knockback;
    protected final HitTracker hits = new HitTracker();
    /** Above 1 shortens animations and windups (phase three). */
    protected final float speed;
    protected int tick;

    protected Attack(Battlefield field, Fighter self, double damage, double knockback, float speed) {
        this.field = field;
        this.self = self;
        this.damage = damage;
        this.knockback = knockback;
        this.speed = speed;
    }

    /** Animation tick converted to server ticks at this speed, matching what players see. */
    protected int scaled(int animationTick) {
        return (int) Math.ceil(animationTick / speed);
    }

    /** Sprints and dodges: no damage, and a real attack may replace them. */
    public boolean movementOnly() {
        return false;
    }

    /** Returns true when finished. */
    public final boolean tick() {
        boolean done = step();
        tick++;
        return done;
    }

    protected abstract boolean step();
}
