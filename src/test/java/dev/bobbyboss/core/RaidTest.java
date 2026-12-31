package dev.bobbyboss.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.bobbyboss.core.combat.AttackSelector;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.combat.DamageLimiter;
import dev.bobbyboss.core.combat.DodgeTracker;
import dev.bobbyboss.core.combat.DodgeTracker.Dodge;
import dev.bobbyboss.core.combat.HealBudget;
import dev.bobbyboss.core.combat.HealthPool;
import dev.bobbyboss.core.combat.PhasePlan;
import dev.bobbyboss.core.combat.Scaling;
import dev.bobbyboss.core.combat.Steering;
import dev.bobbyboss.core.config.Difficulty;
import dev.bobbyboss.core.config.Settings;
import java.util.EnumSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RaidTest {
    private static final Difficulty RAID = Difficulty.Preset.RAID.values;

    /** What an enchanted netherite fighter lands per second while attacking: sword, crits, some Strength. */
    private static final double DPS = 21.6;

    /** Seconds to empty the pool when each player attacks for the given share of the time. */
    private static double seconds(Difficulty d, int players, double uptime) {
        double health = Scaling.health(d, players);
        double net = players * DPS * uptime - health * d.regenCombat();
        assertTrue(net > 0, players + " players cannot out-damage his regrowth");
        double elites = Scaling.eliteHealth(d, 760, players) / (players * DPS * uptime);
        return health / net + elites;
    }

    @Test
    void twentyPlayersNeedAboutAnHour() {
        assertEquals(537_150, Scaling.health(RAID, 20), 1e-9);
        double minutes = seconds(RAID, 20, .4) / 60;
        assertTrue(minutes > 55 && minutes < 65, "minutes " + minutes);
        assertTrue(minutes < RAID.enrageSeconds() / 60.0, "the soft enrage must not arrive first");
    }

    @Test
    void soloTakesAQuarterToATwentyMinutesAndEveryGroupCanWin() {
        double solo = seconds(RAID, 1, .4) / 60;
        assertTrue(solo > 15 && solo < 22, "solo " + solo);
        for (Difficulty.Preset preset : Difficulty.Preset.values()) {
            Difficulty d = preset.values;
            for (int players = 1; players <= Scaling.MAX_COUNTED; players++) {
                // the worst case: every player-kill heal is used up too
                double s = seconds(d, players, .4) * (1 + d.healCap());
                assertTrue(s < 100 * 60, preset + " " + players + " players: " + s / 60);
            }
        }
    }

    @Test
    void anUnfinishedFightSurvivesARestart() {
        var state = new dev.bobbyboss.core.progress.ProgressState();
        state.fight = new dev.bobbyboss.core.progress.SavedFight();
        state.fight.phase = 6;
        state.fight.fraction = .31;
        state.fight.participants = 18;
        UUID who = UUID.randomUUID();
        state.fight.damage.put(who, 12_345.0);
        var back = dev.bobbyboss.core.progress.ProgressState.fromMap(state.toMap()).fight;
        assertEquals(6, back.phase);
        assertEquals(.31, back.fraction, 1e-9);
        assertEquals(18, back.participants);
        assertEquals(12_345.0, back.damage.get(who));
        HealthPool h = pool();
        h.restore(back.phase, back.fraction, false);
        assertEquals(6, h.phase());
        assertEquals(.31, h.fraction(), 1e-6);
        h.restore(4, .45, false);
        assertTrue(h.summonPending(), "the clones come back");
        h.restore(4, .45, true);
        assertFalse(h.summonPending());
        state.reset();
        assertNull(state.fight);
    }

    @Test
    void presetsAndOverrides() {
        Settings raid = new Settings(k -> null, w -> {
        });
        assertEquals(RAID, raid.difficulty);
        Map<String, Object> raw = Map.of("difficulty.preset", "nightmare",
                "difficulty.overrides.health", 99, "difficulty.overrides.heal-cap", "preset");
        Settings s = new Settings(raw::get, w -> fail(w));
        assertEquals(99, s.difficulty.health());
        assertEquals(Difficulty.Preset.NIGHTMARE.values.healCap(), s.difficulty.healCap());
    }

    @Test
    void strengthAndSharpnessAreNeverTrimmedByThePresets() {
        for (Difficulty.Preset preset : Difficulty.Preset.values()) {
            Difficulty d = preset.values;
            DamageLimiter limiter = new DamageLimiter(d.maxHit(), d.maxDps());
            UUID fighter = UUID.randomUUID();
            // netherite sword, Sharpness V, Strength II, critical: 30 every 12 ticks, for a minute
            for (int t = 0; t < 1200; t += 12) assertEquals(30, limiter.allow(fighter, 30, t), preset.name());
        }
    }

    @Test
    void phasesCannotBeSkippedWhileATransitionPlays() {
        HealthPool h = pool();
        assertEquals(100, h.damage(150), 1e-9);
        assertEquals(2, h.phase());
        h.hold(true);
        h.damage(10_000);
        assertEquals(2, h.phase());
        assertEquals(601, h.health(), 1e-9);
        h.hold(false);
        h.damage(10_000);
        assertEquals(3, h.phase());
    }

    @Test
    void damageIsCappedPerHitAndPerSecondForEachPlayer() {
        DamageLimiter limiter = new DamageLimiter(35, 12);
        UUID mace = UUID.randomUUID();
        assertEquals(35, limiter.allow(mace, 400, 0));
        assertEquals(0, limiter.allow(mace, 400, 0), "no second smash in the same tick");
        double total = 35;
        for (int t = 1; t <= 200; t++) total += limiter.allow(mace, 50, t);
        assertTrue(total <= 35 + 12 * 10 + 1e-6, "total " + total);
        assertEquals(10, limiter.allow(UUID.randomUUID(), 10, 200), "others have their own budget");
        assertEquals(0, limiter.allow(mace, -5, 500));
    }

    private static HealthPool pool() {
        return new HealthPool(800, PhasePlan.THRESHOLDS.stream().mapToDouble(Double::doubleValue).toArray(),
                PhasePlan.ELITE_PHASE, .6, .25);
    }

    @Test
    void poolGrowsKeepingItsFractionAndNeverShrinks() {
        HealthPool h = pool();
        h.damage(40);
        h.grow(3200);
        assertEquals(.95, h.fraction(), 1e-6);
        h.grow(800);
        assertEquals(3200, h.max());
        h.damage(1_000_000);
        assertEquals(2800, h.health(), 1e-6, "thresholds are fractions, so they grow too");
    }

    @Test
    void healingIsLimitedAndNeverUndoesAPhase() {
        HealBudget budget = new HealBudget(.02, .05);
        assertEquals(.02, budget.claim());
        assertEquals(.02, budget.claim());
        assertEquals(.01, budget.claim(), 1e-9);
        assertEquals(0, budget.claim());
        HealthPool h = pool();
        h.damage(1000);
        h.damage(30);
        h.heal(.9);
        assertEquals(700, h.health(), 1e-6, "back to the start of phase two, not beyond");
        assertEquals(2, h.phase());
        h.forcePhase(8);
        h.damage(10_000);
        assertEquals(0, h.heal(.5), "the dead stay dead");
    }

    @Test
    void attacksAndElitesScale() {
        assertEquals(3, Scaling.meteors(1));
        assertEquals(8, Scaling.meteors(20));
        assertTrue(Scaling.cracks(60) <= 8);
        assertEquals(3, Scaling.dashes(1, 1));
        assertEquals(6, Scaling.dashes(20, 3));
        assertEquals(2, Scaling.eliteTokens(4));
        assertEquals(4, Scaling.eliteTokens(20));
        assertEquals(90, Scaling.eliteHealth(RAID, 90, 1));
        assertTrue(Scaling.eliteHealth(RAID, 90, 20) > 1500);
    }

    @Test
    void softEnrageRampsAndStops() {
        assertEquals(1, Scaling.enrage(100, 0));
        assertEquals(1, Scaling.enrage(1079, 1080));
        assertEquals(1.1, Scaling.enrage(1080, 1080), 1e-9);
        assertEquals(1.2, Scaling.enrage(1110, 1080), 1e-9);
        assertEquals(2, Scaling.enrage(100_000, 1080));
    }

    @Test
    void dodgesNeedPressureAndRespectTheirCooldown() {
        DodgeTracker t = new DodgeTracker(90);
        assertNull(t.poll(0, 1, 1));
        for (int i = 0; i < 3; i++) t.hit(true, 10 + i);
        assertEquals(Dodge.SIDE_HOP, t.poll(13, 1, 0));
        for (int i = 0; i < 9; i++) t.hit(false, 50);
        assertNull(t.poll(51, 1, 0), "cooldown keeps him punishable");
        for (int i = 0; i < 9; i++) t.hit(false, 120);
        assertEquals(Dodge.BACKSTEP, t.poll(121, 1, 0));
        assertEquals(Dodge.ESCAPE_LEAP, t.poll(300, 5, 4));
        t.hit(true, 400);
        t.hit(true, 401);
        t.hit(true, 460);
        assertNull(t.poll(461, 1, 0), "old hits expire");
    }

    @Test
    void waypointsStayInsideTheLeash() {
        Random r = new Random(1);
        for (int i = 0; i < 1000; i++) {
            double[] p = Steering.orbit(r.nextInt(80) - 40, r.nextInt(80) - 40, r.nextInt(60) - 30,
                    r.nextInt(60) - 30, 10, r.nextDouble() * 4 - 2, 5, 5, 27);
            assertTrue(Math.hypot(p[0] - 5, p[1] - 5) <= 27 + 1e-6);
        }
    }

    @Test
    void everyAttackBelongsToAPhaseAndCanBeChosen() {
        Set<AttackType> used = EnumSet.noneOf(AttackType.class);
        AttackSelector s = new AttackSelector(t -> 0, new Random(3));
        for (int phase = 1; phase <= PhasePlan.PHASES; phase++) {
            for (int i = 0; i < 3000; i++) {
                AttackType a = s.choose(0, 2 + i % 30, PhasePlan.defaults(phase), i % 2 == 0, i % 3 == 0, false);
                if (a != null) used.add(a);
            }
        }
        Set<AttackType> expected = AttackType.of(dev.bobbyboss.core.model.Variant.ORIGINAL);
        expected.remove(AttackType.SUMMON);
        expected.remove(AttackType.SKY_KICK);
        assertEquals(expected, used);
        expected.add(AttackType.SKY_KICK);
        assertTrue(expected.size() >= 45, "attacks of his own: " + expected.size());
        assertEquals(AttackType.SKY_KICK,
                s.choose(0, 5, PhasePlan.defaults(1), false, false, true), "anyone airborne gets kicked");
    }

    @Test
    void everyEliteHasThreeAttacksOfItsOwn() {
        Set<AttackType> seen = EnumSet.noneOf(AttackType.class);
        for (var v : dev.bobbyboss.core.model.Variant.values()) {
            if (v == dev.bobbyboss.core.model.Variant.ORIGINAL) continue;
            Set<AttackType> own = AttackType.of(v);
            assertTrue(own.size() >= 3, v + " " + own);
            own.forEach(a -> assertTrue(seen.add(a), a + " is shared"));
            for (int phase = 1; phase <= PhasePlan.PHASES; phase++) {
                Set<AttackType> overlap = EnumSet.copyOf(own);
                overlap.retainAll(PhasePlan.defaults(phase));
                assertTrue(overlap.isEmpty(), "Bobby must not use " + overlap);
            }
            Set<AttackType> chosen = EnumSet.noneOf(AttackType.class);
            AttackSelector s = new AttackSelector(t -> 0, new Random(5));
            for (int i = 0; i < 500; i++) {
                AttackType a = s.choose(0, 5, own, false, false, false);
                if (a != null) chosen.add(a);
            }
            assertEquals(own, chosen);
        }
    }

    @Test
    void aLongPhaseShowsNearlyEverythingItHas() {
        for (int phase = 1; phase <= PhasePlan.PHASES; phase++) {
            Set<AttackType> pool = PhasePlan.defaults(phase);
            Set<AttackType> seen = EnumSet.noneOf(AttackType.class);
            AttackSelector s = new AttackSelector(a -> a.cooldown, new Random(phase));
            AttackType last = null;
            // five minutes of one attack every three seconds against moving players
            for (int now = 0; now < 6000; now += 60) {
                AttackType a = s.choose(now, 2 + (now / 60 * 7) % 22, pool, now % 180 == 0, false, false);
                if (a == null) continue;
                assertNotEquals(last, a);
                last = a;
                s.used(a, now);
                seen.add(a);
            }
            assertTrue(seen.size() >= pool.size() * 9 / 10, "phase " + phase + " showed " + seen.size() + "/" + pool.size());
        }
    }

    @Test
    void uncountedHorsesGiveAReason() {
        var rules = new dev.bobbyboss.core.progress.EligibilityRules(java.util.Set.of("BROWN"), false,
                java.util.Set.of());
        var ok = new dev.bobbyboss.core.progress.HorseFacts(true, "BROWN", false, false, true, "world");
        assertNull(rules.rejection(ok));
        assertEquals("COLOUR", rules.rejection(new dev.bobbyboss.core.progress.HorseFacts(true, "WHITE", false,
                false, true, "world")).name());
        assertEquals("TAMED", rules.rejection(new dev.bobbyboss.core.progress.HorseFacts(true, "BROWN", true,
                false, true, "world")).name());
        assertEquals("NO_PLAYER", rules.rejection(new dev.bobbyboss.core.progress.HorseFacts(true, "BROWN",
                false, false, false, "world")).name());
    }
}
