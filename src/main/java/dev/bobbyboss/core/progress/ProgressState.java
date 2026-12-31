package dev.bobbyboss.core.progress;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Everything that must survive a restart. Not thread-safe: main thread only. */
public final class ProgressState {
    public long kills;
    public EncounterStatus status = EncounterStatus.COLLECTING;
    public String encounterId = UUID.randomUUID().toString();
    public UUID triggeredBy;
    /** Null unless a real fight is under way or waiting to be resumed. */
    public SavedFight fight;
    public final Map<UUID, Long> contributions = new HashMap<>();
    /** Every counted kill a player ever made; unlike contributions it survives a counter restart. */
    public final Map<UUID, Long> lifetime = new HashMap<>();
    public final Map<UUID, String> names = new HashMap<>();
    public final Map<UUID, String> languages = new HashMap<>();
    public final Set<UUID> hudHidden = new HashSet<>();
    public final Set<UUID> notificationsOff = new HashSet<>();
    /** Encounters whose reward has been decided; guarantees at-most-once. */
    public final Set<String> rewarded = new LinkedHashSet<>();
    /** Armours decided but not yet handed over: player -> item ids. */
    public final Map<UUID, List<String>> pendingArmor = new HashMap<>();
    /** Armours floating in the world, waiting for their winner. */
    public final List<Drop> drops = new ArrayList<>();
    /** Advancements earned but not yet given: player -> ids. */
    public final Map<UUID, List<String>> pendingAdvancements = new HashMap<>();
    private final Set<UUID> countedDeaths = new LinkedHashSet<>();

    public record KillResult(boolean counted, long total, boolean reachedGoal, List<Long> milestones) {
    }

    /** Counts one death once. The goal flips COLLECTING to PENDING exactly once. */
    public KillResult recordKill(UUID player, UUID entity, long required, Iterable<Long> milestones) {
        if (!countedDeaths.add(entity)) return new KillResult(false, kills, false, List.of());
        if (countedDeaths.size() > 4096) {
            var it = countedDeaths.iterator();
            it.next();
            it.remove();
        }
        long before = kills;
        kills++;
        contributions.merge(player, 1L, Long::sum);
        lifetime.merge(player, 1L, Long::sum);
        return new KillResult(true, kills, checkGoal(required, player), crossed(before, kills, milestones));
    }

    public static List<Long> crossed(long before, long after, Iterable<Long> milestones) {
        List<Long> out = new ArrayList<>();
        for (long m : milestones) {
            if (m > before && m <= after) out.add(m);
        }
        return out;
    }

    public boolean checkGoal(long required, UUID player) {
        if (status != EncounterStatus.COLLECTING || kills < required) return false;
        status = EncounterStatus.PENDING;
        triggeredBy = player;
        return true;
    }

    /** Records the winners for an encounter; returns false if it was already rewarded. */
    public boolean decideReward(String encounter, List<UUID> winners) {
        if (!rewarded.add(encounter)) return false;
        for (UUID w : winners) {
            pendingArmor.computeIfAbsent(w, k -> new ArrayList<>()).add(UUID.randomUUID().toString());
        }
        return true;
    }

    /**
     * Marks the real encounter won, records its winners and (if repeatable) restarts the counter, all
     * in memory so the caller can persist it in one write. False if nothing was left to do.
     */
    public boolean completeEncounter(String encounter, List<UUID> winners, boolean repeatable) {
        if (!encounter.equals(encounterId) || !decideReward(encounter, winners)) return false;
        status = EncounterStatus.DEFEATED;
        fight = null;
        if (repeatable) reset();
        return true;
    }

    /** Turns what {@link #decideReward} just recorded into armours lying at a spot, one per winner. */
    public void dropAt(List<UUID> winners, String world, double x, double y, double z) {
        for (int i = 0; i < winners.size(); i++) {
            List<String> items = pendingArmor.get(winners.get(i));
            if (items == null || items.isEmpty()) continue;
            // several winners stand in a circle
            double a = Math.PI * 2 * i / winners.size();
            double r = winners.size() == 1 ? 0 : Math.max(2, winners.size() * .35);
            drops.add(new Drop(items.removeLast(), winners.get(i), world, x + Math.cos(a) * r, y, z + Math.sin(a) * r));
            if (items.isEmpty()) pendingArmor.remove(winners.get(i));
        }
    }

    public void reset() {
        kills = 0;
        status = EncounterStatus.COLLECTING;
        encounterId = UUID.randomUUID().toString();
        triggeredBy = null;
        fight = null;
        contributions.clear();
        countedDeaths.clear();
    }

    public List<Map.Entry<UUID, Long>> top(int n) {
        return contributions.entrySet().stream()
                .sorted(Map.Entry.<UUID, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(n).toList();
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("kills", kills);
        m.put("status", status.name());
        m.put("encounter", encounterId);
        if (triggeredBy != null) m.put("triggered-by", triggeredBy.toString());
        if (fight != null) m.put("fight", fight.toMap());
        m.put("contributions", keys(contributions));
        m.put("lifetime", keys(lifetime));
        m.put("names", keys(names));
        m.put("languages", keys(languages));
        m.put("hud-hidden", hudHidden.stream().map(UUID::toString).toList());
        m.put("notifications-off", notificationsOff.stream().map(UUID::toString).toList());
        m.put("rewarded", new ArrayList<>(rewarded));
        m.put("pending-armor", keys(pendingArmor));
        m.put("drops", drops.stream().map(Drop::toMap).toList());
        m.put("pending-advancements", keys(pendingAdvancements));
        return m;
    }

    private static <V> Map<String, Object> keys(Map<UUID, V> in) {
        Map<String, Object> out = new LinkedHashMap<>();
        in.forEach((k, v) -> out.put(k.toString(), v instanceof List<?> l ? new ArrayList<>(l) : v));
        return out;
    }

    public static ProgressState fromMap(Map<?, ?> m) {
        ProgressState s = new ProgressState();
        if (m == null) return s;
        if (m.get("kills") instanceof Number n) s.kills = Math.max(0, n.longValue());
        if (m.get("status") != null) s.status = EncounterStatus.valueOf(m.get("status").toString());
        if (m.get("encounter") != null) s.encounterId = m.get("encounter").toString();
        if (m.get("triggered-by") != null) s.triggeredBy = UUID.fromString(m.get("triggered-by").toString());
        map(m.get("contributions")).forEach((k, v) -> s.contributions.put(k, ((Number) v).longValue()));
        map(m.get("lifetime")).forEach((k, v) -> s.lifetime.put(k, ((Number) v).longValue()));
        // saves from before lifetime kills were kept: what is in the current count is the least they made
        s.contributions.forEach((k, v) -> s.lifetime.merge(k, v, Math::max));
        map(m.get("names")).forEach((k, v) -> s.names.put(k, v.toString()));
        map(m.get("languages")).forEach((k, v) -> s.languages.put(k, v.toString()));
        map(m.get("pending-armor")).forEach((k, v) -> s.pendingArmor.put(k,
                new ArrayList<>(((List<?>) v).stream().map(Object::toString).toList())));
        map(m.get("pending-advancements")).forEach((k, v) -> s.pendingAdvancements.put(k,
                new ArrayList<>(((List<?>) v).stream().map(Object::toString).toList())));
        list(m.get("drops")).forEach(o -> s.drops.add(Drop.fromMap((Map<?, ?>) o)));
        list(m.get("hud-hidden")).forEach(o -> s.hudHidden.add(UUID.fromString(o.toString())));
        list(m.get("notifications-off")).forEach(o -> s.notificationsOff.add(UUID.fromString(o.toString())));
        list(m.get("rewarded")).forEach(o -> s.rewarded.add(o.toString()));
        if (m.get("fight") instanceof Map<?, ?> f) s.fight = SavedFight.fromMap(f);
        // An interrupted fight is queued again rather than lost.
        if (s.status == EncounterStatus.ACTIVE) s.status = EncounterStatus.PENDING;
        return s;
    }

    private static List<?> list(Object o) {
        return o instanceof List<?> l ? l : List.of();
    }

    private static Map<UUID, Object> map(Object o) {
        Map<UUID, Object> out = new LinkedHashMap<>();
        if (o instanceof Map<?, ?> m) m.forEach((k, v) -> out.put(UUID.fromString(k.toString()), v));
        return out;
    }
}
