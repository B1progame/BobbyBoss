package dev.bobbyboss.core.progress;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** One armour floating in the world until its winner takes it. */
public final class Drop {
    public final String item;
    public final UUID winner;
    public final String world;
    public final double x;
    public final double y;
    public final double z;
    /** The reveal has played; after a restart it goes straight to floating. */
    public boolean revealed;

    public Drop(String item, UUID winner, String world, double x, double y, double z) {
        this.item = item;
        this.winner = winner;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("item", item);
        m.put("winner", winner.toString());
        m.put("world", world);
        m.put("x", x);
        m.put("y", y);
        m.put("z", z);
        m.put("revealed", revealed);
        return m;
    }

    static Drop fromMap(Map<?, ?> m) {
        Drop d = new Drop(m.get("item").toString(), UUID.fromString(m.get("winner").toString()), m.get("world").toString(),
                ((Number) m.get("x")).doubleValue(), ((Number) m.get("y")).doubleValue(),
                ((Number) m.get("z")).doubleValue());
        d.revealed = Boolean.TRUE.equals(m.get("revealed"));
        return d;
    }
}
