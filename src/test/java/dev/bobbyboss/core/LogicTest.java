package dev.bobbyboss.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.bobbyboss.core.combat.AttackSelector;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.combat.HealthPool;
import dev.bobbyboss.core.combat.HitTracker;
import dev.bobbyboss.core.combat.PhasePlan;
import dev.bobbyboss.core.combat.WaveMath;
import dev.bobbyboss.core.config.Settings;
import dev.bobbyboss.core.progress.EligibilityRules;
import dev.bobbyboss.core.progress.EncounterStatus;
import dev.bobbyboss.core.progress.HorseFacts;
import dev.bobbyboss.core.progress.ProgressState;
import dev.bobbyboss.core.progress.RewardPolicy;
import dev.bobbyboss.core.progress.StateFile;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LogicTest {
    private static final List<Long> MARKS = List.of(1L, 100L, 10_000L);

    private static HorseFacts horse(String color, boolean tamed, boolean owned, boolean player, boolean ordinary) {
        return new HorseFacts(ordinary, color, tamed, owned, player, "world");
    }

    @Test
    void eligibility() {
        EligibilityRules r = new EligibilityRules(Set.of("BROWN"), false, Set.of());
        assertTrue(r.counts(horse("BROWN", false, false, true, true)));
        assertFalse(r.counts(horse("DARK_BROWN", false, false, true, true)));
        assertFalse(r.counts(horse("BROWN", true, false, true, true)), "tamed pets are protected");
        assertFalse(r.counts(horse("BROWN", false, true, true, true)), "boss entities never count");
        assertFalse(r.counts(horse("BROWN", false, false, false, true)), "needs a player kill");
        assertFalse(r.counts(horse("BROWN", false, false, true, false)), "not a donkey or undead horse");
        assertFalse(new EligibilityRules(Set.of("BROWN"), false, Set.of("other"))
                .counts(horse("BROWN", false, false, true, true)));
    }

    @Test
    void progressionTriggersExactlyOnceAtTenThousand() {
        ProgressState s = new ProgressState();
        UUID player = UUID.randomUUID();
        int triggers = 0;
        List<Long> seen = new ArrayList<>();
        for (int i = 0; i < 10_050; i++) {
            var r = s.recordKill(player, UUID.randomUUID(), 10_000, MARKS);
            if (r.reachedGoal()) {
                triggers++;
                assertEquals(10_000, r.total());
            }
            seen.addAll(r.milestones());
        }
        assertEquals(1, triggers);
        assertEquals(MARKS, seen);
        assertEquals(EncounterStatus.PENDING, s.status);
    }

    @Test
    void duplicateDeathsCountOnce() {
        ProgressState s = new ProgressState();
        UUID horse = UUID.randomUUID();
        UUID player = UUID.randomUUID();
        assertTrue(s.recordKill(player, horse, 10, MARKS).counted());
        assertFalse(s.recordKill(player, horse, 10, MARKS).counted());
        assertEquals(1, s.kills);
    }

    @Test
    void persistenceRoundTripRequeuesAnInterruptedFight(@TempDir Path dir) throws Exception {
        ProgressState s = new ProgressState();
        UUID p = UUID.randomUUID();
        s.recordKill(p, UUID.randomUUID(), 1, MARKS);
        s.status = EncounterStatus.ACTIVE;
        s.names.put(p, "Steve: #1");
        s.languages.put(p, "de");
        s.hudHidden.add(p);
        assertTrue(s.decideReward("e1", List.of(p)));
        StateFile file = new StateFile(dir.resolve("state.yml"));
        file.write(StateFile.serialise(s), 2);
        file.write("kills: 0", 1); // stale snapshot must not win
        ProgressState back = file.load();
        assertEquals(1, back.kills);
        assertEquals(EncounterStatus.PENDING, back.status);
        assertEquals("Steve: #1", back.names.get(p));
        assertEquals("de", back.languages.get(p));
        assertTrue(back.hudHidden.contains(p));
        assertEquals(s.pendingArmor, back.pendingArmor);
        assertFalse(back.decideReward("e1", List.of(p)), "reward cannot be decided twice");
        assertEquals(1, back.pendingArmor.get(p).size());
    }

    @Test
    void victoryStatusRewardAndResetArriveInOneSnapshot(@TempDir Path dir) throws Exception {
        for (boolean repeatable : new boolean[] {false, true}) {
            ProgressState s = new ProgressState();
            UUID p = UUID.randomUUID();
            s.recordKill(p, UUID.randomUUID(), 1, MARKS);
            String fought = s.encounterId;
            assertTrue(s.completeEncounter(fought, List.of(p), repeatable));
            StateFile file = new StateFile(dir.resolve(repeatable + ".yml"));
            file.write(StateFile.serialise(s), 1);
            ProgressState back = file.load();
            assertEquals(1, back.pendingArmor.get(p).size());
            assertEquals(repeatable ? EncounterStatus.COLLECTING : EncounterStatus.DEFEATED, back.status);
            assertEquals(repeatable ? 0 : 1, back.kills);
            assertEquals(!repeatable, back.encounterId.equals(fought));
            assertFalse(back.completeEncounter(fought, List.of(p), repeatable), "only once");
            assertEquals(1, back.pendingArmor.get(p).size());
        }
    }

    @Test
    void rewardPolicyIsDeterministic() {
        UUID a = new UUID(0, 1);
        UUID b = new UUID(0, 2);
        assertEquals(List.of(a), RewardPolicy.TOP_DAMAGE.winners(Map.of(b, 5.0, a, 5.0), b, 1));
        assertEquals(List.of(b), RewardPolicy.TOP_DAMAGE.winners(Map.of(b, 9.0, a, 5.0), a, 1));
        assertEquals(List.of(a, b), RewardPolicy.ALL_PARTICIPANTS.winners(Map.of(b, 1.0, a, 5.0), null, 1));
        assertEquals(List.of(), RewardPolicy.TOP_DAMAGE.winners(Map.of(), null, 1));
    }

    private static HealthPool pool(double max) {
        double[] starts = PhasePlan.THRESHOLDS.stream().mapToDouble(Double::doubleValue).toArray();
        return new HealthPool(max, starts, PhasePlan.ELITE_PHASE, .6, .25);
    }

    @Test
    void hugeHitsNeverSkipPhases() {
        HealthPool h = pool(800);
        for (int next = 2; next <= 4; next++) {
            h.damage(1_000_000);
            assertEquals(next, h.phase());
            assertEquals(800 - 100 * (next - 1), h.health(), 1e-6);
        }
        assertTrue(h.summonPending());
        h.elites(4, true);
        assertEquals(.85, h.reduction(), 1e-9);
        h.damage(1_000_000);
        assertEquals(400, h.health(), 1e-6);
        assertEquals(4, h.phase(), "elites must die first");
        h.elites(0, false);
        assertEquals(5, h.phase());
        for (int next = 6; next <= 8; next++) {
            h.damage(1_000_000);
            assertEquals(next, h.phase());
            assertFalse(h.dead());
        }
        h.damage(1_000_000);
        assertTrue(h.dead());
    }

    @Test
    void elitesDyingBeforeTheThresholdKeepsTheElitePhase() {
        HealthPool h = pool(800);
        for (int i = 0; i < 3; i++) h.damage(1000);
        h.elites(4, true);
        h.elites(0, false);
        assertEquals(4, h.phase());
        assertEquals(0, h.reduction());
        h.damage(1000);
        assertEquals(5, h.phase());
    }

    @Test
    void invulnerabilityBlocksDamage() {
        HealthPool h = pool(100);
        h.invulnerable(true);
        assertEquals(0, h.damage(50));
    }

    @Test
    void cooldownsRangeAndRepetition() {
        AttackSelector s = new AttackSelector(t -> 100, new Random(7));
        for (int i = 0; i < 200; i++) {
            AttackType t = s.choose(10_000, 5, PhasePlan.defaults(1), false, false, false);
            assertNotNull(t);
            assertTrue(PhasePlan.defaults(1).contains(t));
            assertNotEquals(AttackType.REAR_KICK, t, "needs someone behind");
            assertTrue(t.minRange <= 5 && t.maxRange >= 5);
        }
        s.used(AttackType.HOOF_SLAM, 50);
        assertFalse(s.ready(AttackType.HOOF_SLAM, 149));
        assertTrue(s.ready(AttackType.HOOF_SLAM, 150));
        for (int i = 0; i < 100; i++) assertNotEquals(AttackType.HOOF_SLAM, s.choose(10_000, 5, PhasePlan.defaults(1), true, false, false));
    }

    @Test
    void eachAttackHitsAPlayerOnce() {
        HitTracker t = new HitTracker();
        UUID p = UUID.randomUUID();
        assertTrue(t.first(p));
        assertFalse(t.first(p));
    }

    @Test
    void waveFrontCrossesEveryDistanceExactlyOnce() {
        double speed = .6;
        for (double d = 0; d <= 11; d += .07) {
            int hits = 0;
            for (int t = 0; t < 40; t++) {
                if (WaveMath.crosses(d, speed, t, 11)) hits++;
            }
            assertEquals(1, hits, "distance " + d);
        }
        assertFalse(WaveMath.crosses(11.5, speed, 20, 11));
        assertTrue(WaveMath.grounded(0, .5));
        assertFalse(WaveMath.grounded(1.1, .5), "jumping clears the wave");
        assertEquals(0, WaveMath.lift(0, 1));
        assertEquals(0, WaveMath.lift(WaveMath.BLOCK_LIFE, 1));
        assertTrue(WaveMath.lift(5, 1) > .8);
    }

    @Test
    void discIsSortedAndThinned() {
        var all = WaveMath.disc(0, 0, 2, 9, 1);
        assertTrue(all.stream().allMatch(c -> c.distance() >= 2 && c.distance() <= 9));
        for (int i = 1; i < all.size(); i++) assertTrue(all.get(i).distance() >= all.get(i - 1).distance());
        assertTrue(WaveMath.disc(0, 0, 2, 9, 3).size() < all.size() / 2);
    }

    @Test
    void coneAndLineGeometry() {
        assertTrue(WaveMath.inCone(0, -3, 0, 0, 0, -1, 7, 55));
        assertFalse(WaveMath.inCone(0, 3, 0, 0, 0, -1, 7, 55));
        assertFalse(WaveMath.inCone(0, -8, 0, 0, 0, -1, 7, 55));
        double[] p = WaveMath.project(2, 5, 0, 0, 0, 1);
        assertEquals(5, p[0], 1e-9);
        assertEquals(2, p[1], 1e-9);
    }

    @Test
    void invalidConfigurationWarnsAndUsesDefaults() {
        List<String> warnings = new ArrayList<>();
        Map<String, Object> raw = Map.of("difficulty.overrides.health", "lots", "phases.thresholds", List.of("0.2", "0.9"),
                "progression.horse-colors", List.of("PINK"), "visuals.quality", "best",
                "arena.radius", -5, "boss.scale", Double.NaN);
        Settings s = new Settings(raw::get, warnings::add);
        assertEquals(8000, s.difficulty.health());
        assertEquals(7, s.eligibility.colors().size());
        assertEquals(7, s.thresholds.length);
        assertEquals(48, s.arenaRadius);
        assertEquals(2.2, s.scale);
        assertEquals(10_000, s.requiredKills);
        assertTrue(warnings.size() >= 5, warnings.toString());
    }

    @Test
    void earnedAdvancementsSurviveARestart() {
        var state = new dev.bobbyboss.core.progress.ProgressState();
        var id = java.util.UUID.randomUUID();
        state.pendingAdvancements.put(id, new java.util.ArrayList<>(java.util.List.of("fought", "slayer")));
        var loaded = dev.bobbyboss.core.progress.ProgressState.fromMap(state.toMap());
        assertEquals(java.util.List.of("fought", "slayer"), loaded.pendingAdvancements.get(id));
    }

    @Test
    void lifetimeKillsSurviveARestartOfTheCounterAndOldSaves() {
        var state = new dev.bobbyboss.core.progress.ProgressState();
        var id = java.util.UUID.randomUUID();
        state.contributions.put(id, 120L);
        var old = state.toMap();
        old.remove("lifetime");
        var loaded = dev.bobbyboss.core.progress.ProgressState.fromMap(old);
        assertEquals(120L, loaded.lifetime.get(id));
        loaded.reset();
        assertEquals(120L, loaded.lifetime.get(id));
    }

    @Test
    void oneVictoryMakesOneDropPerWinnerAndItSurvivesRestarts(@TempDir Path dir) throws Exception {
        ProgressState s = new ProgressState();
        UUID p = UUID.randomUUID();
        for (int fight = 1; fight <= 2; fight++) {
            String id = s.encounterId;
            assertTrue(s.completeEncounter(id, List.of(p), true));
            s.dropAt(List.of(p), "world", 1, 64, 2);
            assertFalse(s.completeEncounter(id, List.of(p), true), "never twice");
            assertEquals(fight, s.drops.size());
            assertFalse(s.pendingArmor.containsKey(p), "lying in the world, not waiting for the inventory too");
        }
        StateFile file = new StateFile(dir.resolve("state.yml"));
        file.write(StateFile.serialise(s), 1);
        ProgressState back = file.load();
        assertEquals(2, back.drops.size());
        assertEquals(p, back.drops.getFirst().winner);
        assertEquals(64, back.drops.getFirst().y);
        assertFalse(back.drops.get(0).item.equals(back.drops.get(1).item));
    }
}
