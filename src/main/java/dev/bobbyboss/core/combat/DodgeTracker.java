package dev.bobbyboss.core.combat;

import java.util.ArrayDeque;
import java.util.Deque;

/** Decides when Bobby evades: projectile volleys, melee bursts or being surrounded. */
public final class DodgeTracker {
    public enum Dodge { SIDE_HOP, BACKSTEP, ESCAPE_LEAP }

    private static final int SURROUND_COUNT = 4;

    private final int cooldown;
    private final Deque<Long> ranged = new ArrayDeque<>();
    private final Deque<Long> melee = new ArrayDeque<>();
    private long readyAt;

    public DodgeTracker(int cooldown) {
        this.cooldown = cooldown;
    }

    public void hit(boolean projectile, long tick) {
        (projectile ? ranged : melee).addLast(tick);
    }

    /** Null while on cooldown or when nothing is pressing. Thresholds grow with the raid size. */
    public Dodge poll(long tick, int players, int closePlayers) {
        trim(ranged, tick - 40);
        trim(melee, tick - 20);
        if (tick < readyAt) return null;
        Dodge dodge = null;
        if (closePlayers >= Math.max(SURROUND_COUNT, players / 3)) dodge = Dodge.ESCAPE_LEAP;
        else if (ranged.size() >= Math.max(3, players / 3)) dodge = Dodge.SIDE_HOP;
        else if (melee.size() >= Math.max(4, players / 2)) dodge = Dodge.BACKSTEP;
        if (dodge == null) return null;
        readyAt = tick + cooldown;
        ranged.clear();
        melee.clear();
        return dodge;
    }

    private static void trim(Deque<Long> q, long oldest) {
        while (!q.isEmpty() && q.peekFirst() < oldest) q.removeFirst();
    }
}
