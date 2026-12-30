package dev.bobbyboss.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.bobbyboss.core.combat.AttackSelector;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.combat.DamageLimiter;
import dev.bobbyboss.core.combat.DodgeTracker;
import dev.bobbyboss.core.combat.DodgeTracker.Dodge;
import dev.bobbyboss.core.combat.HealBudget;
import dev.bobbyboss.core.combat.HealthPool;
import dev.bobbyboss.core.combat.Scaling;
import dev.bobbyboss.core.combat.Steering;
import dev.bobbyboss.core.config.Difficulty;
import dev.bobbyboss.core.config.Settings;
import java.util.EnumSet;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RaidTest {
    private static final Difficulty RAID = Difficulty.Preset.RAID.values;

    @Test
    void twentyPlayersNeedAboutTwelveToTwentyMinutes() {
        double health = Scaling.health(RAID, 20);
        assertEquals(77_200, health, 1e-9);
        // documented assumption: players land 35-45 % of the capped damage rate
        double fastest = health / (20 * RAID.maxDps() * .45) / 60;
        double slowest = health / (20 * RAID.maxDps() * .35) / 60;
        assertTrue(fastest > 11 && slowest < 20, fastest + " " + slowest);
        assertTrue(health / (20 * RAID.maxDps()) > 300, "even perfect play takes over five minutes");
        assertEquals(1200, Scaling.health(RAID, 1), "solo testing stays practical");
        assertEquals(Scaling.health(RAID, 60), Scaling.health(RAID, 500));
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

    @Test
    void poolGrowsKeepingItsFractionAndNeverShrinks() {
        HealthPool h = new HealthPool(1000, .65, .3, .6, .25);
        h.damage(200);
        h.grow(4000);
        assertEquals(.8, h.fraction(), 1e-6);
        h.grow(1000);
        assertEquals(4000, h.max());
        h.damage(1_000_000);
        assertEquals(2600, h.health(), 1e-6, "floors grow with the pool");
    }

    @Test
    void healingIsLimitedAndNeverUndoesAPhase() {
        HealBudget budget = new HealBudget(.02, .05);
        assertEquals(.02, budget.claim());
        assertEquals(.02, budget.claim());
        assertEquals(.01, budget.claim(), 1e-9);
        assertEquals(0, budget.claim());
        HealthPool h = new HealthPool(1000, .65, .3, .6, .25);
        h.damage(10_000);
        h.elites(4, false);
        h.heal(.5);
        assertEquals(650, h.health(), 1e-6);
        assertEquals(2, h.phase());
        h.damage(10_000);
        h.elites(0, false);
        h.heal(.5);
        assertEquals(300, h.health(), 1e-6);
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
        assertEquals(1, Scaling.eliteTokens(4));
        assertEquals(3, Scaling.eliteTokens(20));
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
    void everyNewAttackCanBeChosenAndCrowdsDrawTheCyclone() {
        AttackSelector s = new AttackSelector(t -> 0, new Random(3));
        var seen = EnumSet.noneOf(AttackType.class);
        int calm = 0;
        int crowded = 0;
        for (int i = 0; i < 2000; i++) {
            double distance = i % 2 == 0 ? 6 : 12;
            AttackType a = s.choose(0, distance, 3, false, false);
            seen.add(a);
            if (distance == 6 && a == AttackType.CYCLONE) calm++;
            if (distance == 6 && s.choose(0, distance, 3, false, true) == AttackType.CYCLONE) crowded++;
        }
        assertTrue(seen.containsAll(EnumSet.of(AttackType.CYCLONE, AttackType.METEORS, AttackType.CHAIN_DASH,
                AttackType.NEIGH, AttackType.CORRAL)), seen.toString());
        assertTrue(crowded > calm);
    }

    @Test
    void uncountedHorsesGiveAReason() {
        var rules = new dev.bobbyboss.core.progress.EligibilityRules(java.util.Set.of("DARK_BROWN"), false,
                java.util.Set.of());
        var ok = new dev.bobbyboss.core.progress.HorseFacts(true, "DARK_BROWN", false, false, true, "world");
        assertNull(rules.rejection(ok));
        assertEquals("COLOUR", rules.rejection(new dev.bobbyboss.core.progress.HorseFacts(true, "WHITE", false,
                false, true, "world")).name());
        assertEquals("TAMED", rules.rejection(new dev.bobbyboss.core.progress.HorseFacts(true, "DARK_BROWN", true,
                false, true, "world")).name());
        assertEquals("NO_PLAYER", rules.rejection(new dev.bobbyboss.core.progress.HorseFacts(true, "DARK_BROWN",
                false, false, false, "world")).name());
    }
}
