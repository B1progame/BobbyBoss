package dev.bobbyboss.core.progress;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * An unfinished real fight, so that an hour of work survives a restart, a crash or a wipe. It is
 * dropped only by victory, an admin reset, or nobody fighting for the grace period of server uptime.
 */
public final class SavedFight {
    public double fraction = 1;
    public int phase = 1;
    public boolean elitesDefeated;
    public int participants = 1;
    public int seconds;
    public double healed;
    /** Seconds the server has run with nobody hitting him. Downtime does not count. */
    public int idleSeconds;
    public final Map<UUID, Double> damage = new HashMap<>();

    Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("fraction", fraction);
        m.put("phase", phase);
        m.put("elites-defeated", elitesDefeated);
        m.put("participants", participants);
        m.put("seconds", seconds);
        m.put("healed", healed);
        m.put("idle-seconds", idleSeconds);
        Map<String, Object> dealt = new LinkedHashMap<>();
        damage.forEach((k, v) -> dealt.put(k.toString(), v));
        m.put("damage", dealt);
        return m;
    }

    static SavedFight fromMap(Map<?, ?> m) {
        SavedFight f = new SavedFight();
        if (m.get("fraction") instanceof Number n) f.fraction = Math.clamp(n.doubleValue(), 0, 1);
        if (m.get("phase") instanceof Number n) f.phase = n.intValue();
        f.elitesDefeated = Boolean.TRUE.equals(m.get("elites-defeated"));
        if (m.get("participants") instanceof Number n) f.participants = Math.max(1, n.intValue());
        if (m.get("seconds") instanceof Number n) f.seconds = n.intValue();
        if (m.get("healed") instanceof Number n) f.healed = n.doubleValue();
        if (m.get("idle-seconds") instanceof Number n) f.idleSeconds = n.intValue();
        if (m.get("damage") instanceof Map<?, ?> dealt) {
            dealt.forEach((k, v) -> f.damage.put(UUID.fromString(k.toString()), ((Number) v).doubleValue()));
        }
        return f;
    }
}
