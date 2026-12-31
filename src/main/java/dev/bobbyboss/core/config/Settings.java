package dev.bobbyboss.core.config;

import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.combat.PhasePlan;
import dev.bobbyboss.core.model.Variant;
import dev.bobbyboss.core.progress.EligibilityRules;
import dev.bobbyboss.core.progress.RewardPolicy;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** Validated configuration. Invalid values fall back to the default with a warning. */
public final class Settings {
    public enum Quality {
        LOW(1, 70, .35, 40, 3), MEDIUM(2, 100, .6, 70, 2), HIGH(2, 130, 1.0, 120, 1), ULTRA(3, 220, 1.5, 200, 1);

        public final int detail;
        public final int bossBudget;
        public final double particles;
        public final int terrainBlocks;
        public final int waveSpacing;

        Quality(int detail, int bossBudget, double particles, int terrainBlocks, int waveSpacing) {
            this.detail = detail;
            this.bossBudget = bossBudget;
            this.particles = particles;
            this.terrainBlocks = terrainBlocks;
            this.waveSpacing = waveSpacing;
        }
    }

    /** What Bedrock players are shown: see docs/BEDROCK.md. */
    public enum BedrockMode {
        AUTO, STAND_IN, DISPLAYS
    }

    public record Elite(double health, double scale, double speed) {
    }

    public record Attack(double damage, double range, int cooldownTicks, double knockback) {
    }

    public record Arena(String world, double x, double y, double z) {
    }

    public record RewardItem(String material, int amount) {
    }

    private static final List<String> ALL_COLOURS =
            List.of("WHITE", "CREAMY", "CHESTNUT", "BROWN", "BLACK", "GRAY", "DARK_BROWN");

    private final Function<String, Object> source;
    private final Consumer<String> warn;

    public final long requiredKills;
    public final EligibilityRules eligibility;
    public final List<Long> milestones;
    public final Difficulty difficulty;
    public final double scale;
    public final double walkSpeed;
    public final double runSpeed;
    /** Health fraction at which phases 2 to 8 begin. */
    public final double[] thresholds;
    public final Map<Integer, Set<AttackType>> phaseAttacks = new java.util.HashMap<>();
    public final double eliteReduction;
    public final double guardianReduction;
    public final double arenaRadius;
    public final Arena arena;
    public final int timeoutSeconds;
    public final int graceSeconds;
    public final int retrySeconds;
    public final Quality quality;
    public final double soundVolume;
    public final Map<AttackType, Attack> attacks = new EnumMap<>(AttackType.class);
    public final Map<Variant, Elite> elites = new EnumMap<>(Variant.class);
    public final RewardPolicy rewardPolicy;
    public final int rewardExperience;
    public final List<RewardItem> rewardItems;
    public final List<String> rewardCommands;
    public final boolean repeatable;
    public final boolean testRewards;
    public final boolean armorProtection;
    public final boolean armorEffects;
    public final boolean voidRescue;
    public final double speedBonus;
    public final double jumpBonus;
    public final double safeFallBonus;
    public final boolean frostWalker;
    public final boolean combatTexts;
    public final List<Long> killAdvancements;
    public final boolean phaseTitles;
    public final BedrockMode bedrockMode;
    public final List<String> bedrockNames;
    public final boolean hudDefault;
    public final boolean debug;

    public Settings(Function<String, Object> source, Consumer<String> warn) {
        this.source = source;
        this.warn = warn;
        requiredKills = (long) num("progression.required-kills", 10_000, 1, 1_000_000_000);
        Set<String> colors = new LinkedHashSet<>();
        for (String c : strings("progression.horse-colors", ALL_COLOURS)) {
            String name = c.toUpperCase(Locale.ROOT);
            if (ALL_COLOURS.contains(name)) {
                colors.add(name);
            } else {
                warn.accept("progression.horse-colors: unknown colour " + c);
            }
        }
        if (colors.isEmpty()) colors.addAll(ALL_COLOURS);
        eligibility = new EligibilityRules(colors, bool("progression.count-tamed-horses", false),
                new LinkedHashSet<>(strings("progression.worlds", List.of())));
        List<Long> marks = new ArrayList<>();
        for (String s : strings("progression.milestones",
                List.of("1", "100", "1000", "2000", "3000", "4000", "5000", "6000", "7000", "8000", "9000", "9999",
                        "10000"))) {
            try {
                marks.add(Long.parseLong(s.trim()));
            } catch (NumberFormatException e) {
                warn.accept("progression.milestones: not a number: " + s);
            }
        }
        milestones = List.copyOf(marks);
        var tiers = new java.util.TreeSet<Long>();
        for (String s : strings("progression.kill-advancements", List.of("1", "100", "1000", "2500", "half"))) {
            try {
                long n = s.trim().equalsIgnoreCase("half") ? Math.max(1, requiredKills / 2) : Long.parseLong(s.trim());
                if (n > 0) tiers.add(n);
            } catch (NumberFormatException e) {
                warn.accept("progression.kill-advancements: not a number or half: " + s);
            }
        }
        killAdvancements = List.copyOf(tiers);
        difficulty = difficulty();
        scale = num("boss.scale", 2.2, .8, 4);
        walkSpeed = num("boss.walk-speed", .32, .02, 1);
        runSpeed = num("boss.run-speed", .62, .02, 1.5);
        thresholds = thresholds();
        for (int i = 1; i <= PhasePlan.PHASES; i++) phaseAttacks.put(i, phaseAttacks(i));
        eliteReduction = num("phases.damage-reduction-while-elites-live", .6, 0, .95);
        guardianReduction = num("phases.guardian-extra-reduction", .25, 0, .9);
        arenaRadius = num("arena.radius", 48, 12, 80);
        String world = str("arena.world", "");
        arena = world.isBlank() ? null : new Arena(world, num("arena.x", 0, -3e7, 3e7),
                num("arena.y", 64, -2048, 2048), num("arena.z", 0, -3e7, 3e7));
        graceSeconds = 60 * (int) num("encounter.resume-grace-minutes", 0, 0, 10_000);
        timeoutSeconds = (int) num("encounter.empty-arena-timeout-seconds", 0, 0, 86_400);
        retrySeconds = (int) num("encounter.retry-seconds", 30, 5, 3600);
        combatTexts = bool("visuals.combat-texts", false);
        phaseTitles = bool("visuals.phase-titles", true);
        bedrockMode = choice("bedrock.mode", BedrockMode.AUTO, BedrockMode.class);
        bedrockNames = strings("bedrock.players", List.of());
        quality = choice("visuals.quality", Quality.HIGH, Quality.class);
        soundVolume = num("visuals.sound-volume", 1.0, 0, 4);
        attack(AttackType.HOOF_SLAM, 11, 20, 1.0);
        attack(AttackType.STAMPEDE, 12, 44, 1.4);
        attack(AttackType.REAR_KICK, 9, 11, 1.5);
        attack(AttackType.FRACTURE, 8, 32, .5);
        attack(AttackType.LEAP, 13, 14, 1.1);
        attack(AttackType.SUMMON, 0, 64, 0);
        attack(AttackType.CYCLONE, 10, 13, 1.6);
        attack(AttackType.METEORS, 12, 4.2, .8);
        attack(AttackType.CHAIN_DASH, 10, 28, 1.2);
        attack(AttackType.NEIGH, 8, 32, 1.8);
        attack(AttackType.CORRAL, 13, 14, .9);
        attack(AttackType.BEAM, 9, 48, 1.2);
        attack(AttackType.SWEEP_BEAM, 10, 34, 1.2);
        attack(AttackType.MINES, 9, 3.4, 1.0);
        attack(AttackType.CHECKERBOARD, 10, 34, 0.8);
        attack(AttackType.DONUT, 11, 30, 1.4);
        attack(AttackType.RINGS, 9, 36, 1.0);
        attack(AttackType.CHAIN_SPARK, 8, 13, 0.6);
        attack(AttackType.MAGNET, 11, 18, 1.6);
        attack(AttackType.TAIL_WHIP, 9, 12, 1.8);
        attack(AttackType.BITE, 8, 11, 0.8);
        attack(AttackType.TRIPLE_STOMP, 8, 24, 1.1);
        attack(AttackType.BOOMERANG, 9, 40, 1.2);
        attack(AttackType.PILLARS, 10, 48, 1.0);
        attack(AttackType.HAY_BARRAGE, 10, 4.5, 1.0);
        attack(AttackType.DUST_STORM, 4, 10, 0.3);
        attack(AttackType.STACK, 22, 6, 1.0);
        attack(AttackType.GHOST_HERD, 10, 56, 1.5);
        attack(AttackType.SPIKES, 9, 3.4, 0.6);
        attack(AttackType.ORBS, 9, 24, 1.2);
        attack(AttackType.WALL_WAVE, 12, 46, 1.6);
        attack(AttackType.CROWN_RAIN, 8, 3.2, 0.5);
        attack(AttackType.EMBER_TRAIL, 6, 3, 0.2);
        attack(AttackType.SKY_KICK, 12, 60, 1.4);
        attack(AttackType.LASSO, 9, 28, 1.0);
        attack(AttackType.TREMOR, 9, 36, 0.6);
        attack(AttackType.NOOSE, 11, 36, 1.2);
        attack(AttackType.ECHO, 10, 42, 1.4);
        attack(AttackType.STALKER, 11, 3, 1.0);
        attack(AttackType.HALVES, 11, 40, 1.2);
        attack(AttackType.SPREAD, 11, 4, 1.0);
        attack(AttackType.NOVA, 12, 48, 1.8);
        attack(AttackType.STATUE, 11, 48, 0.6);
        attack(AttackType.BOMB, 13, 7, 1.4);
        attack(AttackType.PENDULUM, 13, 32, 1.8);
        attack(AttackType.LOOK_AWAY, 10, 56, 0.8);
        attack(AttackType.HAVENS, 13, 3.5, 1.0);
        attack(AttackType.PYLONS, 16, 2.5, 0.8);
        attack(AttackType.LASER_EYES, 9, 52, .8);
        attack(AttackType.GOLD_BOLTS, 6, 56, 0.5);
        attack(AttackType.SEEKERS, 8, 56, 0.8);
        attack(AttackType.LASER_BURST, 7, 60, 0.6);
        attack(AttackType.SHOE_VOLLEY, 7, 56, 1.0);
        attack(AttackType.SNIPE, 11, 64, 1.2);
        attack(AttackType.CROSSFIRE, 7, 48, 0.6);
        attack(AttackType.BLADE_DASH, 7, 18, 1.0);
        attack(AttackType.WIND_CROSS, 7, 20, 1.2);
        attack(AttackType.REBOUND, 8, 18, 1.4);
        attack(AttackType.BOULDER, 10, 4.5, 1.4);
        attack(AttackType.QUAKE_PILLARS, 8, 26, 1.0);
        attack(AttackType.BELLY_FLOP, 10, 18, 1.3);
        attack(AttackType.SHIELD_DOME, 9, 11, 1.8);
        attack(AttackType.SHIELD_WALL, 7, 18, 1.3);
        attack(AttackType.TETHER, 7, 8, .8);
        attack(AttackType.DECOYS, 8, 16, 1.1);
        attack(AttackType.SWAP_STRIKE, 9, 4.5, 1.2);
        attack(AttackType.HOOF_TRAPS, 8, 3, .8);
        attack(AttackType.CYCLONE_TRAIL, 7, 2, 0.9);
        attack(AttackType.ANVIL_DROP, 10, 2.5, 1.0);
        attack(AttackType.PHANTOM_BARRAGE, 7, 9, 0.8);
        attack(AttackType.TEAM_CHARGE, 9, 28, 1.4);
        attack(AttackType.GOLDEN_CAGE, 10, 11, 1.0);
        attack(AttackType.BEAM_SQUARE, 9, 11, 1.0);
        attack(AttackType.SYNC_QUAKE, 8, 20, 1.0);
        attack(AttackType.HERD_STRIKE, 11, 7, 1.2);
        elite(Variant.SWIFT, 140, 1.15, .42);
        elite(Variant.HEAVY, 260, 1.6, .18);
        elite(Variant.GUARDIAN, 200, 1.4, .2);
        elite(Variant.TRICKSTER, 160, 1.25, .34);
        rewardPolicy = choice("reward.distribution", RewardPolicy.TOP_DAMAGE, RewardPolicy.class);
        rewardExperience = (int) num("reward.experience", 0, 0, 100_000);
        List<RewardItem> items = new ArrayList<>();
        for (String s : strings("reward.items", List.of())) {
            String[] parts = s.split(":");
            try {
                items.add(new RewardItem(parts[0].toUpperCase(Locale.ROOT),
                        parts.length > 1 ? Math.clamp(Integer.parseInt(parts[1].trim()), 1, 64) : 1));
            } catch (NumberFormatException e) {
                warn.accept("reward.items: invalid entry " + s);
            }
        }
        rewardItems = List.copyOf(items);
        rewardCommands = strings("reward.commands", List.of());
        repeatable = bool("encounter.repeatable", true);
        testRewards = bool("test.distribute-rewards", false);
        armorProtection = bool("armor.protection", true);
        armorEffects = bool("armor.effects", true);
        voidRescue = bool("armor.void-rescue", true);
        speedBonus = num("armor.speed-bonus", .25, 0, 2);
        jumpBonus = num("armor.jump-bonus", .25, 0, 1);
        safeFallBonus = num("armor.safe-fall-bonus", 8, 0, 100);
        frostWalker = bool("armor.frost-walker", true);
        hudDefault = bool("hud.boss-bar", false);
        debug = bool("debug", false);
    }

    private double[] thresholds() {
        List<String> raw = strings("phases.thresholds",
                PhasePlan.THRESHOLDS.stream().map(String::valueOf).toList());
        double[] out = new double[PhasePlan.PHASES - 1];
        double previous = 1;
        boolean valid = raw.size() == out.length;
        for (int i = 0; valid && i < out.length; i++) {
            try {
                out[i] = Double.parseDouble(raw.get(i).trim());
                valid = out[i] > 0 && out[i] < previous;
                previous = out[i];
            } catch (NumberFormatException e) {
                valid = false;
            }
        }
        if (!valid) {
            warn.accept("phases.thresholds: need " + out.length + " falling numbers between 0 and 1");
            for (int i = 0; i < out.length; i++) out[i] = PhasePlan.THRESHOLDS.get(i);
        }
        return out;
    }

    private Set<AttackType> phaseAttacks(int phase) {
        Set<AttackType> out = java.util.EnumSet.noneOf(AttackType.class);
        for (String name : strings("phases.attacks." + phase,
                PhasePlan.defaults(phase).stream().map(AttackType::key).toList())) {
            try {
                AttackType type = AttackType.valueOf(name.trim().toUpperCase(Locale.ROOT));
                if (type != AttackType.SUMMON && !type.team() && type.owner() == Variant.ORIGINAL) out.add(type);
            } catch (IllegalArgumentException e) {
                warn.accept("phases.attacks." + phase + ": unknown attack " + name);
            }
        }
        return out.isEmpty() ? PhasePlan.defaults(phase) : out;
    }

    private Difficulty difficulty() {
        Difficulty d = choice("difficulty.preset", Difficulty.Preset.RAID, Difficulty.Preset.class).values;
        return new Difficulty(
                override("health", d.health(), 20, 1_000_000),
                override("health-per-extra-player", d.healthPerPlayer(), 0, 100_000),
                override("health-growth", d.healthGrowth(), 0, 100_000),
                override("max-damage-per-hit", d.maxHit(), 1, 100_000),
                override("max-damage-per-player-per-second", d.maxDps(), 1, 100_000),
                override("heal-per-player-kill", d.healPerKill(), 0, .5),
                override("heal-cap", d.healCap(), 0, 1),
                (int) override("enrage-after-seconds", d.enrageSeconds(), 0, 36_000),
                override("attack-damage-multiplier", d.damageMultiplier(), 0, 50),
                override("max-damage-to-a-player", d.maxPlayerDamage(), 1, 1000),
                override("recovery-multiplier", d.recoveryFactor(), .2, 5),
                override("cooldown-multiplier", d.cooldownFactor(), .2, 5),
                override("elite-health-per-extra-player", d.eliteHealthPerPlayer(), 0, 20),
                (int) override("dodge-cooldown-ticks", d.dodgeCooldownTicks(), 20, 10_000),
                override("sprint-chance", d.sprintChance(), 0, 1),
                override("regen-per-second-idle", d.regenIdle(), 0, .1),
                override("regen-per-second-in-combat", d.regenCombat(), 0, .01),
                override("smash-damage-factor", d.smashFactor(), 0, 1));
    }

    /** "preset" (the shipped value) keeps the preset's number. */
    private double override(String key, double preset, double min, double max) {
        String path = "difficulty.overrides." + key;
        return "preset".equals(String.valueOf(source.apply(path))) ? preset : num(path, preset, min, max);
    }

    private void attack(AttackType type, double damage, double range, double knockback) {
        String p = "attacks." + type.key() + ".";
        attacks.put(type, new Attack(num(p + "damage", damage, 0, 200), num(p + "range", range, 2, 64),
                (int) (num(p + "cooldown-seconds", type.cooldown / 20.0, 0, 600) * 20),
                num(p + "knockback", knockback, 0, 5)));
    }

    private void elite(Variant v, double health, double scale, double speed) {
        String p = "elites." + v.name().toLowerCase(Locale.ROOT) + ".";
        elites.put(v, new Elite(num(p + "health", health, 1, 10_000), num(p + "scale", scale, .5, 3),
                num(p + "speed", speed, .02, 1)));
    }

    private double num(String path, double def, double min, double max) {
        Object v = source.apply(path);
        if (v == null) return def;
        double d;
        try {
            d = v instanceof Number n ? n.doubleValue() : Double.parseDouble(v.toString());
        } catch (NumberFormatException e) {
            warn.accept(path + ": '" + v + "' is not a number, using " + def);
            return def;
        }
        if (!(d >= min && d <= max)) {
            warn.accept(path + ": " + v + " is outside " + min + ".." + max + ", using " + def);
            return def;
        }
        return d;
    }

    private boolean bool(String path, boolean def) {
        Object v = source.apply(path);
        if (v == null) return def;
        if (v instanceof Boolean b) return b;
        warn.accept(path + ": expected true or false, using " + def);
        return def;
    }

    private String str(String path, String def) {
        Object v = source.apply(path);
        return v == null ? def : v.toString();
    }

    private List<String> strings(String path, List<String> def) {
        Object v = source.apply(path);
        if (v == null) return def;
        if (v instanceof List<?> l) return l.stream().map(String::valueOf).toList();
        warn.accept(path + ": expected a list, using default");
        return def;
    }

    private <E extends Enum<E>> E choice(String path, E def, Class<E> type) {
        String v = str(path, def.name()).toUpperCase(Locale.ROOT).replace('-', '_');
        try {
            return Enum.valueOf(type, v);
        } catch (IllegalArgumentException e) {
            warn.accept(path + ": unknown value " + v + ", using " + def);
            return def;
        }
    }
}
