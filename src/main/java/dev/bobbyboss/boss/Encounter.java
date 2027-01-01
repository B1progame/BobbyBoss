package dev.bobbyboss.boss;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.bedrock.Bedrock;
import dev.bobbyboss.combat.Arsenal;
import dev.bobbyboss.combat.Attack;
import dev.bobbyboss.combat.Battlefield;
import dev.bobbyboss.combat.ChainDashAttack;
import dev.bobbyboss.combat.ChargeAttack;
import dev.bobbyboss.combat.CorralAttack;
import dev.bobbyboss.combat.CycloneAttack;
import dev.bobbyboss.combat.DodgeMove;
import dev.bobbyboss.combat.MeteorAttack;
import dev.bobbyboss.combat.NeighAttack;
import dev.bobbyboss.combat.SprintMove;
import dev.bobbyboss.combat.FractureAttack;
import dev.bobbyboss.combat.KickAttack;
import dev.bobbyboss.combat.LeapAttack;
import dev.bobbyboss.combat.SlamAttack;
import dev.bobbyboss.combat.Waves;
import dev.bobbyboss.combat.EliteArsenal;
import dev.bobbyboss.combat.EliteFx;
import dev.bobbyboss.combat.TeamArsenal;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.anim.Signature;
import dev.bobbyboss.vfx.Flair;
import dev.bobbyboss.core.combat.AttackSelector;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.combat.DamageLimiter;
import dev.bobbyboss.core.combat.DodgeTracker;
import dev.bobbyboss.core.combat.HealBudget;
import dev.bobbyboss.core.combat.HealthPool;
import dev.bobbyboss.core.combat.PhasePlan;
import dev.bobbyboss.core.combat.Scaling;
import dev.bobbyboss.core.config.Difficulty;
import dev.bobbyboss.core.config.Settings;
import dev.bobbyboss.core.model.Variant;
import dev.bobbyboss.core.progress.SavedFight;
import dev.bobbyboss.util.Tags;
import dev.bobbyboss.vfx.Effect;
import dev.bobbyboss.vfx.Vfx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** One fight from the introduction to cleanup. All on the main thread. */
public final class Encounter implements Battlefield {
    public enum State { INTRO, FIGHT, SUMMONING, ENRAGING, STAGGERED, DYING, DONE }

    public enum Outcome { DEFEATED, ABORTED }

    private static final int INTRO_TICKS = Ritual.TICKS;
    /** Armour trim per phase. */
    private static final Material[] LOOKS = {Material.YELLOW_WOOL, Material.HONEYCOMB_BLOCK,
            Material.WAXED_COPPER_BLOCK, Material.SEA_LANTERN, Material.SHROOMLIGHT, Material.AMETHYST_BLOCK,
            Material.REDSTONE_BLOCK, Material.CRYING_OBSIDIAN};
    private static final org.bukkit.Color[] AURAS = {org.bukkit.Color.fromRGB(255, 200, 40),
            org.bukkit.Color.fromRGB(255, 150, 20), org.bukkit.Color.fromRGB(230, 90, 50),
            org.bukkit.Color.fromRGB(80, 220, 230), org.bukkit.Color.fromRGB(255, 90, 0),
            org.bukkit.Color.fromRGB(170, 90, 255), org.bukkit.Color.fromRGB(255, 20, 20),
            org.bukkit.Color.fromRGB(110, 0, 160)};
    private static final Variant[] ELITES = {Variant.SWIFT, Variant.HEAVY, Variant.GUARDIAN, Variant.TRICKSTER};

    private final BobbyPlugin plugin;
    private final Settings settings;
    private final Vfx vfx;
    private final Location centre;
    public final boolean test;
    public final String id;

    private final Fighter boss;
    private final List<Fighter> elites = new ArrayList<>();
    private final Map<Fighter, Attack> eliteAttacks = new HashMap<>();
    private final Map<Variant, AttackSelector> eliteSelectors = new java.util.EnumMap<>(Variant.class);
    private int lastEliteStart;
    private final Map<Fighter, Long> specialAt = new HashMap<>();
    private final Map<Fighter, Long> jabAt = new HashMap<>();
    private final List<Effect> effects = new ArrayList<>();
    private final List<Effect> incoming = new ArrayList<>();
    private final Map<UUID, BossBar> bars = new HashMap<>();
    private final Map<UUID, Double> damage = new HashMap<>();
    private final AttackSelector selector;
    private final Random random = new Random();
    private final Difficulty difficulty;
    private final DamageLimiter limiter;
    private final HealBudget healing;
    private final DodgeTracker dodges;
    private final Map<UUID, Integer> presence = new HashMap<>();
    /** Everyone ever counted. It only grows, so leaving and rejoining changes nothing. */
    private final Set<UUID> counted = new HashSet<>();
    private int scaledFor = 1;
    private int fightTicks;
    private double frenzy = 1;
    private int punish;
    private boolean sprintNext;

    private State state = State.INTRO;
    private HealthPool health;
    private Attack attack;
    /** What all living elites are doing together right now. */
    private Attack team;
    private AttackType lastTeam;
    private int teamEnded;
    private UUID targetId;
    private UUID finalBlow;
    private boolean settled;
    /** Who started a test fight. */
    UUID starter;
    private int stateTicks;
    private int age;
    private int recovery = 40;
    private int behindTicks;
    private int stuckTicks;
    private int emptyTicks;
    private int shownPhase = 1;
    private int lastHurt;
    private boolean antiAir;
    private final Ritual ritual;
    private int surgedPhase;
    private int surgeTicks;

    public Encounter(BobbyPlugin plugin, Location centre, String id, boolean test) {
        this.plugin = plugin;
        this.settings = plugin.settings();
        this.vfx = new Vfx(settings);
        this.centre = centre.clone();
        this.id = id;
        this.test = test;
        this.difficulty = settings.difficulty;
        this.limiter = new DamageLimiter(difficulty.maxHit(), difficulty.maxDps());
        this.healing = new HealBudget(difficulty.healPerKill(), difficulty.healCap());
        this.dodges = new DodgeTracker(difficulty.dodgeCooldownTicks());
        this.health = newPool(1);
        this.selector = new AttackSelector(
                t -> (int) (settings.attacks.get(t).cooldownTicks() * difficulty.cooldownFactor()), random);
        var q = settings.quality;
        chunkTickets(true);
        this.boss = new Fighter(plugin.tags(), Variant.ORIGINAL, centre, settings.scale, q.detail, q.bossBudget, false);
        this.ritual = new Ritual(this, boss, this.centre);
        boss.reveal(0);
        boss.tick();
    }

    private HealthPool newPool(int participants) {
        return new HealthPool(Scaling.health(difficulty, participants), settings.thresholds, PhasePlan.ELITE_PHASE,
                settings.eliteReduction, settings.guardianReduction);
    }

    private void chunkTickets(boolean add) {
        World w = centre.getWorld();
        int r = (int) Math.ceil(radius() / 16);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int cx = (centre.getBlockX() >> 4) + x;
                int cz = (centre.getBlockZ() >> 4) + z;
                if (add) w.addPluginChunkTicket(cx, cz, plugin);
                else w.removePluginChunkTicket(cx, cz, plugin);
            }
        }
    }

    /* Battlefield */

    @Override
    public Settings settings() {
        return settings;
    }

    @Override
    public Tags tags() {
        return plugin.tags();
    }

    @Override
    public Vfx vfx() {
        return vfx;
    }

    @Override
    public Location centre() {
        return centre.clone();
    }

    @Override
    public double radius() {
        return settings.arenaRadius;
    }

    @Override
    public Fighter boss() {
        return boss;
    }

    @Override
    public List<Player> targets() {
        List<Player> out = new ArrayList<>();
        for (Player p : centre.getWorld().getPlayers()) {
            if (!BossManager.fightable(p)) continue;
            if (flatDistance(p.getLocation(), centre) <= radius() && Math.abs(p.getY() - centre.getY()) < 16) out.add(p);
        }
        return out;
    }

    private List<Player> audience() {
        List<Player> out = new ArrayList<>();
        for (Player p : centre.getWorld().getPlayers()) {
            if (flatDistance(p.getLocation(), centre) <= radius() + 16) out.add(p);
        }
        return out;
    }

    private static double flatDistance(Location a, Location b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    @Override
    public void effect(Effect effect) {
        incoming.add(effect);
    }

    @Override
    public void hint(String langKey) {
        announce(null, langKey, 30);
    }

    @Override
    @SuppressWarnings("UnstableApiUsage")
    public void hit(Player player, Fighter source, double amount, Location origin, double knockback) {
        if (amount <= 0 || source == null) return;
        amount *= difficulty.damageMultiplier() * frenzy;
        // a fallen elite's lingering effect still counts as Bobby's, so the damage cap applies
        if (source.body() == null || !source.body().isValid()) source = boss;
        var builder = DamageSource.builder(DamageType.MOB_ATTACK);
        // the direct entity gives shields their facing check
        if (source.body() != null && source.body().isValid()) {
            builder.withCausingEntity(source.body()).withDirectEntity(source.body());
        }
        boolean blocking = player.isBlocking();
        player.damage(amount, builder.build());
        if (blocking) { // a shield saves you once, then it is knocked away
            player.clearActiveItem();
            player.setCooldown(Material.SHIELD, 100);
        }
        Vector away = player.getLocation().toVector().subtract(origin.toVector()).setY(0);
        if (away.lengthSquared() < 1e-4) away = new Vector(source.forwardX(), 0, source.forwardZ());
        away.normalize().multiply(.6 * knockback * (blocking ? .4 : 1));
        player.setVelocity(away.setY(.32 * Math.min(1.2, knockback)));
    }

    @Override
    public void heal(double fraction) {
        health.heal(fraction);
    }

    @Override
    public void warn(String attackKey) {
        if (!settings.combatTexts) return;
        for (Player p : audience()) {
            p.sendActionBar(plugin.lang().get(p, "fight.warn", plugin.lang().plain(p, "name.attack." + attackKey)));
        }
    }

    @Override
    public void stagger(Fighter fighter) {
        if (fighter != boss) {
            fighter.busy = 40;
            fighter.play(Clip.STAGGER);
            return;
        }
        if (state != State.FIGHT) return;
        enter(State.STAGGERED);
        attack = null;
        boss.play(Clip.STAGGER);
        announce(null, "fight.staggered", 40);
    }

    /* damage intake */

    private void standIns() {
        List<Player> bedrock = audience().stream().filter(p -> Bedrock.is(p, settings.bedrockNames)).toList();
        boolean displays = !bedrock.isEmpty()
                && Bedrock.displaysWork(settings.bedrockMode, plugin.getDataFolder().getParentFile());
        Bedrock.watching(displays);
        List<Player> viewers = displays ? List.of() : bedrock;
        Bedrock.viewers(viewers);
        boss.standIn(plugin, viewers);
        elites.forEach(f -> f.standIn(plugin, viewers));
    }

    public Fighter fighterOf(org.bukkit.entity.Entity entity) {
        if (boss.owns(entity)) return boss;
        for (Fighter f : elites) {
            if (f.owns(entity)) return f;
        }
        return null;
    }

    public void damaged(Fighter fighter, Player attacker, double amount, boolean projectile) {
        if (state == State.INTRO || state == State.DYING || state == State.DONE || amount <= 0) {
            return;
        }
        if (attacker != null) {
            // no sniping from outside the arena (creative players may hit: that is how admins try things)
            if (flatDistance(attacker.getLocation(), centre) > radius()) return;
            if (projectile && flatDistance(attacker.getLocation(), boss.position()) > 18) {
                amount *= .35;
                sprintNext = true;
            }
            if (!projectile && attacker.getInventory().getItemInMainHand().getType() == Material.MACE
                    && attacker.getFallDistance() > 1.5f) {
                // the one guard left: a fall with a mace must not delete him in a single blow
                amount = Math.min(amount * difficulty.smashFactor(), difficulty.maxHit() / 5);
                antiAir = true;
                vfx.sound(boss.position(), Sound.ITEM_SHIELD_BLOCK, 2f, .5f);
            }
        }
        if (fighter == boss) {
            dodges.hit(projectile, age);
            lastHurt = age;
        }
        if (attacker != null) amount = limiter.allow(attacker.getUniqueId(), amount, age);
        if (amount <= 0) return;
        if (fighter == boss) {
            hurtBoss(attacker, amount);
        } else if (fighter.health > 0) {
            hurtElite(fighter, attacker, amount);
        }
    }

    private void hurtBoss(Player attacker, double amount) {
        Location at = boss.position().add(0, 1.2 * boss.scale, 0);
        // a threshold crossed a moment ago holds the next one until its transition has played
        health.hold(health.phase() > shownPhase);
        double dealt = health.damage(amount);
        if (attacker != null && dealt > 0) {
            damage.merge(attacker.getUniqueId(), dealt, Double::sum);
            finalBlow = attacker.getUniqueId();
        }
        // every hit reacts, also one that only reaches the end of a phase
        boss.flinch();
        vfx.sound(at, Sound.ENTITY_HORSE_HURT, 1.2f, .6f);
        if (dealt <= 0 && health.reduction() > 0) {
            // while he is pinned at the end of the elite phase, hits on him wear the clones down
            Fighter weakest = elites.stream().filter(f -> f.health > 0)
                    .min((a, b) -> Double.compare(a.health, b.health)).orElse(null);
            if (weakest != null) hurtElite(weakest, attacker, amount * (1 - health.reduction()));
            vfx.particle(Particle.ENCHANTED_HIT, at, 10, 1, .1);
            return;
        }
        if (health.reduction() > 0) vfx.particle(Particle.ENCHANTED_HIT, at, 10, 1, .1);
        else vfx.cloud(Vfx.GOLD, at, 6, .6);
        show(attacker, dealt, health.health(), health.max());
        if (health.dead()) die();
    }

    private void hurtElite(Fighter fighter, Player attacker, double amount) {
        Location at = fighter.position().add(0, 1.2 * fighter.scale, 0);
        double dealt = Math.min(amount, fighter.health);
        fighter.health -= dealt;
        if (attacker != null) damage.merge(attacker.getUniqueId(), dealt, Double::sum);
        fighter.flinch();
        vfx.sound(at, Sound.ENTITY_HORSE_HURT, 1f, 1f);
        vfx.cloud(Vfx.GOLD, at, 5, .4);
        show(attacker, dealt, fighter.health, 0);
    }

    /** What the hit did, over the hotbar. */
    private void show(Player attacker, double dealt, double left, double max) {
        if (attacker == null) return;
        attacker.sendActionBar(plugin.lang().get(attacker, max > 0 ? "fight.hit" : "fight.hit-clone",
                String.format(Locale.ROOT, "%.1f", dealt), String.valueOf((long) Math.ceil(left)),
                String.valueOf(Math.round(max))));
    }

    public void playerDied(Player player) {
        if (state == State.INTRO || state == State.DYING || state == State.DONE) return;
        if (!counted.contains(player.getUniqueId()) && !damage.containsKey(player.getUniqueId())) return;
        if (!player.getWorld().equals(centre.getWorld())
                || flatDistance(player.getLocation(), centre) > radius() + 16) return;
        if (health.heal(healing.claim()) > 0) {
            if (settings.combatTexts) {
                for (Player p : audience()) plugin.lang().send(p, "fight.heal", player.getName());
            }
            vfx.cloud(Vfx.GOLD, boss.position().add(0, 2 * boss.scale, 0), 60, boss.scale);
            vfx.sound(boss.position(), Sound.ENTITY_ZOMBIE_VILLAGER_CURE, 2f, .6f);
        }
    }

    private int players() {
        return Math.max(1, counted.size());
    }

    /** Once a second: newcomers who stay five seconds make him bigger; the frenzy timer runs. */
    private void scale() {
        fightTicks += 20;
        for (Player p : targets()) {
            if (presence.merge(p.getUniqueId(), 20, Integer::sum) >= 100) counted.add(p.getUniqueId());
        }
        if (players() > scaledFor) {
            double elite = 1 + difficulty.eliteHealthPerPlayer();
            double ratio = Scaling.eliteHealth(difficulty, elite, players())
                    / Scaling.eliteHealth(difficulty, elite, scaledFor);
            elites.forEach(f -> f.health *= ratio);
            scaledFor = players();
            health.grow(Scaling.health(difficulty, scaledFor));
        }
        double now = Scaling.enrage(fightTicks / 20, difficulty.enrageSeconds());
        if (frenzy == 1 && now > 1) {
            announce("fight.softenrage", null, 60);
            vfx.sound(boss.position(), Sound.ENTITY_WARDEN_ROAR, 4f, .5f);
        }
        frenzy = now;
    }

    /** Once a second: he regrows, much faster when nobody has hit him for six seconds. */
    private void regenerate() {
        if (state != State.FIGHT && state != State.STAGGERED || targets().isEmpty()) return;
        boolean idle = age - lastHurt > 120;
        double healed = health.heal(idle ? difficulty.regenIdle() : difficulty.regenCombat());
        if (healed > 0 && idle) {
            vfx.particle(Particle.HAPPY_VILLAGER, boss.position().add(0, 2 * boss.scale, 0), 15, boss.scale, 0);
            vfx.sound(boss.position(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1.5f, .6f);
        }
    }

    private void transition() {
        shownPhase = health.phase();
        surgeTicks = 0;
        attack = null;
        if (team != null) teamEnded = age;
        team = null;
        eliteAttacks.clear();
        clearEffects();
        enter(State.ENRAGING);
        boss.play(Clip.ENRAGE);
        boss.skin(LOOKS[(shownPhase - 1) % LOOKS.length]);
        if (settings.phaseTitles) {
            for (Player p : audience()) {
                plugin.lang().title(p, "fight.phase-title", "name.phase." + shownPhase, 40);
            }
        }
        vfx.sound(boss.position(), Sound.ENTITY_WARDEN_ROAR, 4f, .5f + shownPhase * .1f);
        vfx.sound(boss.position(), Sound.ITEM_TOTEM_USE, 2f, .6f);
    }

    private void aura() {
        var dust = new Particle.DustOptions(AURAS[(health.phase() - 1) % AURAS.length], 2f);
        vfx.cloud(dust, boss.position().add(0, 1.3 * boss.scale, 0), 3 + health.phase(), .6 * boss.scale);
    }

    /** Anything that overlaps him is pushed clear, and standing inside him hurts. */
    private void trample() {
        Location at = boss.position();
        for (Player p : targets()) {
            Location l = p.getLocation();
            if (flatDistance(l, at) < .7 * boss.scale && l.getY() - at.getY() < 2 * boss.scale
                    && l.getY() > at.getY() - 1.5) {
                hit(p, boss, 4, at, 1.4);
            }
        }
    }

    /** Somebody flying, falling from a smash or sitting on a pillar. */
    private boolean someoneHigh(List<Player> targets) {
        double base = boss.position().getY();
        for (Player p : targets) {
            Location l = dev.bobbyboss.combat.Waves.feet(p);
            double floor = Ground.height(l.getWorld(), l.getX(), l.getZ(), l.getY());
            if (l.getY() - base > 3.5 || p.isGliding() || (Double.isNaN(floor) && l.getY() - base > 2)) return true;
        }
        return false;
    }

    /* main loop */

    public boolean done() {
        return state == State.DONE;
    }

    public State state() {
        return state;
    }

    public void tick() {
        // nobody near enough to see him: nothing to animate or send
        if ((state == State.FIGHT || state == State.STAGGERED) && audience().isEmpty()) {
            age++;
            if (settings.timeoutSeconds > 0 && ++emptyTicks > settings.timeoutSeconds * 20) finish(Outcome.ABORTED);
            return;
        }
        if (state == State.DONE) return;
        age++;
        stateTicks++;
        if (boss.modelLost()) boss.restore(); // /kill and clean-up plugins do not remove him
        if (state != State.INTRO && state != State.DYING && boss.hitboxLost()) boss.spawnHitbox();
        switch (state) {
            case INTRO -> intro();
            case FIGHT -> fight();
            case SUMMONING -> summoning();
            case ENRAGING -> {
                if (stateTicks % 4 == 0) {
                    vfx.spiral(boss.position(), 2.5 * boss.scale, 2.5 * boss.scale, age, Vfx.ORANGE);
                    aura();
                }
                if (stateTicks == 36) {
                    Waves.spawn(this, boss, boss.position(), 10, 5, 1.8, .9);
                    vfx.sound(boss.position(), Sound.ENTITY_GENERIC_EXPLODE, 2f, .5f);
                    vfx.particle(Particle.EXPLOSION_EMITTER, boss.position().add(0, 2, 0), 1, 0, 0);
                }
                if (stateTicks >= 56) enter(State.FIGHT);
            }
            case STAGGERED -> {
                if (stateTicks % 5 == 0) {
                    vfx.particle(Particle.CRIT, boss.position().add(0, 2 * boss.scale, 0), 8, .8, .1);
                }
                if (stateTicks >= 60) enter(State.FIGHT);
            }
            case DYING -> dying();
            default -> {
            }
        }
        if (state == State.DONE) return;
        if (state != State.INTRO && state != State.DYING) {
            if (age % 20 == 0) {
                // /kill or another plugin's clean-up must not make him vanish
                boss.restore();
                elites.forEach(Fighter::restore);
                scale();
                regenerate();
            }
            if (age % 5 == 0) aura();
            if (age % 100 == 40) explainHarmless();
            if (age % 10 == 0) {
                if (state == State.FIGHT && (attack == null || attack instanceof SprintMove)
                        && boss.unstuck(centre, radius())) {
                    poof(boss.position());
                }
                if (state == State.FIGHT) trample();
                for (Fighter f : elites) {
                    if (!eliteAttacks.containsKey(f) && state != State.SUMMONING) f.unstuck(centre, radius());
                }
            }
            elites();
            if (age % 2 == 0) {
                boss.ease(centre, radius());
                elites.forEach(f -> f.ease(centre, radius()));
            }
            phases();
            pace();
            if (age % 100 == 0 && !test) {
                remember();
                plugin.store().save();
            }
            empty();
        }
        if (state == State.DONE) return;
        if (age % 10 == 1) standIns();
        boss.tick();
        elites.forEach(Fighter::tick);
        tickEffects();
        if (age % 5 == 0) bars();
    }

    private void enter(State next) {
        state = next;
        stateTicks = 0;
        if (next == State.FIGHT) {
            boss.play(Clip.IDLE);
            recovery = 25;
        }
    }

    private void intro() {
        int t = stateTicks;
        if (t == 1) announce("fight.intro-title", "fight.intro-sub", 70);
        ritual.tick(t);
        if (t == 212 + Clip.SLAM_IMPACT) announce("fight.title", "fight.subtitle", 50);
        if (t >= INTRO_TICKS) {
            ritual.remove();
            targets().forEach(p -> counted.add(p.getUniqueId()));
            scaledFor = players();
            health = newPool(scaledFor);
            resume();
            lastHurt = age;
            boss.place(centre);
            boss.reveal(1);
            boss.spawnHitbox();
            enter(State.FIGHT);
        }
    }

    private SavedFight saved() {
        return test ? null : plugin.store().state().fight;
    }

    /** Carries on where an interrupted real fight stopped. */
    private void resume() {
        SavedFight saved = saved();
        if (saved == null) return;
        // sized for who came back, but leaving most of the raid at home does not make it trivial
        scaledFor = Math.max(scaledFor, (saved.participants + 1) / 2);
        health = newPool(scaledFor);
        health.restore(saved.phase, saved.fraction, saved.elitesDefeated);
        healing.restore(saved.healed);
        fightTicks = saved.seconds * 20;
        damage.putAll(saved.damage);
        shownPhase = health.phase();
        if (health.fraction() < midpoint(shownPhase)) surgedPhase = shownPhase;
        boss.skin(LOOKS[(shownPhase - 1) % LOOKS.length]);
        announce("fight.resumed", null, 60);
    }

    /** Writes the real fight into the state; the caller decides how soon it reaches the disk. */
    public void remember() {
        if (test || state == State.INTRO || state == State.DYING || state == State.DONE) return;
        var progress = plugin.store().state();
        if (!id.equals(progress.encounterId)) return;
        SavedFight f = progress.fight == null ? progress.fight = new SavedFight() : progress.fight;
        f.fraction = health.fraction();
        f.phase = health.phase();
        f.elitesDefeated = health.phase() == PhasePlan.ELITE_PHASE && !health.summonPending() && elites.isEmpty()
                && state != State.SUMMONING;
        f.participants = players();
        f.seconds = fightTicks / 20;
        f.healed = healing.used();
        if (age - lastHurt < 200) f.idleSeconds = 0;
        f.damage.clear();
        f.damage.putAll(damage);
    }

    private double midpoint(int phase) {
        double[] t = settings.thresholds;
        double high = phase <= 1 ? 1 : t[phase - 2];
        double low = phase > t.length ? 0 : t[phase - 1];
        return (high + low) / 2;
    }

    /** Halfway through each phase: a furious stretch, then a short opening to hit him. */
    private void pace() {
        if (state != State.FIGHT) return;
        int phase = health.phase();
        if (surgeTicks > 0 && --surgeTicks == 0) {
            attack = null;
            boss.play(Clip.STAGGER);
            recovery = 160;
            announce(null, "fight.breather", 50);
        }
        if (surgedPhase >= phase || phase == PhasePlan.ELITE_PHASE || health.fraction() > midpoint(phase)) return;
        surgedPhase = phase;
        surgeTicks = 500;
        announce("fight.surge", null, 40);
        vfx.sound(boss.position(), Sound.ENTITY_WARDEN_ANGRY, 4f, .6f);
        // later phases call one clone back to help him
        if (phase > PhasePlan.ELITE_PHASE && elites.isEmpty() && players() >= 4) {
            Variant v = ELITES[random.nextInt(ELITES.length)];
            var cfg = settings.elites.get(v);
            Fighter f = new Fighter(plugin.tags(), v, eliteSpot(0), cfg.scale(),
                    Math.min(1, settings.quality.detail), 70, false);
            f.health = Scaling.eliteHealth(difficulty, cfg.health(), players());
            f.busy = 30;
            f.spawnHitbox();
            elites.add(f);
            EliteFx.arrive(this, f);
        }
    }

    private Player target() {
        List<Player> targets = targets();
        if (targets.isEmpty()) return null;
        Player current = targetId == null ? null : Bukkit.getPlayer(targetId);
        // switch occasionally, preferring whoever is close
        if (current == null || !targets.contains(current) || age % 70 == 0) {
            Location at = boss.position();
            current = random.nextInt(targets.size() >= 4 ? 2 : 4) == 0 ? targets.get(random.nextInt(targets.size())) : targets.stream()
                    .min((a, b) -> Double.compare(a.getLocation().distanceSquared(at), b.getLocation().distanceSquared(at)))
                    .orElseThrow();
            targetId = current.getUniqueId();
        }
        return current;
    }

    private void fight() {
        int phase = health.phase();
        float speed = (float) (Math.min(1.35, 1.05 + .045 * (phase - 1)) * Math.min(1.2, frenzy));
        if (punish > 0) punish--;
        if (attack != null) {
            boolean movement = attack.movementOnly();
            if (attack.tick()) {
                attack = null;
                if (state != State.FIGHT) return;
                if (movement) {
                    recovery = 3;
                } else {
                    recovery = Math.max(6, (int) ((28 - 2 * phase) * difficulty.recoveryFactor() * (surgeTicks > 0 ? .4 : 1)));
                    punish = Math.min(12, recovery); // always at least this long to hit back
                    sprintNext |= random.nextDouble() < difficulty.sprintChance();
                }
                boss.play(Clip.IDLE);
            }
            return;
        }
        Player target = target();
        if (target == null) {
            boss.play(Clip.IDLE);
            return;
        }
        Location at = boss.position();
        Location to = target.getLocation();
        double distance = flatDistance(at, to);
        List<Player> targets = targets();
        boolean behind = false;
        List<Player> close = new ArrayList<>();
        for (Player p : targets) {
            Location l = p.getLocation();
            double dx = l.getX() - at.getX();
            double dz = l.getZ() - at.getZ();
            if (Math.hypot(dx, dz) < 7 && dx * boss.forwardX() + dz * boss.forwardZ() < -1.5) behind = true;
            if (Math.hypot(dx, dz) < 3 + boss.scale) close.add(p);
        }
        behindTicks = behind ? behindTicks + 1 : 0;

        if (punish == 0) {
            var dodge = dodges.poll(age, players(), close.size());
            if (dodge != null) {
                attack = DodgeMove.plan(this, boss, dodge, close.isEmpty() ? List.of(target) : close);
                if (attack != null) return;
            }
        }
        if (recovery > 0) {
            recovery--;
            boss.face(to, 8);
            return; // the punish window: Bobby stands still
        }
        boolean high = antiAir || someoneHigh(targets);
        if (high && selector.ready(AttackType.SKY_KICK, age) && begin(AttackType.SKY_KICK, target, speed)) {
            antiAir = false;
            return;
        }
        double run = settings.runSpeed * 1.5 * Math.min(1.3, frenzy);
        if ((sprintNext && distance > 4) || distance > 16) {
            sprintNext = false;
            attack = new SprintMove(this, boss, target, run);
            return;
        }
        var allowed = settings.phaseAttacks.get(phase);
        AttackType type = selector.choose(age, distance, allowed, behindTicks > 20,
                close.size() >= Math.max(3, players() / 4), false);
        boolean aimed = type == AttackType.HOOF_SLAM || type == AttackType.STAMPEDE || type == AttackType.FRACTURE
                || type == AttackType.BITE;
        // moving behind him must be punished by the kick, so only turn when not about to kick
        if (type != AttackType.REAR_KICK) boss.face(to, 16);
        if (type != null && (!aimed || facing(to)) && begin(type, target, speed)) return;
        approach(to, distance);
    }

    private boolean facing(Location to) {
        Location at = boss.position();
        double dx = to.getX() - at.getX();
        double dz = to.getZ() - at.getZ();
        double len = Math.hypot(dx, dz);
        return len < 2 || (dx * boss.forwardX() + dz * boss.forwardZ()) / len > .9;
    }

    private void approach(Location to, double distance) {
        if (distance <= 2.2 * boss.scale) {
            // nothing ready and already close: circle his target instead of standing about
            double side = (age / 80 % 2 == 0 ? 1 : -1) * settings.walkSpeed * .6;
            boolean circled = facing(to) && boss.move(-boss.forwardZ() * side, boss.forwardX() * side, centre, radius());
            boss.play(circled ? Clip.WALK : Clip.TURN);
            return;
        }
        boolean run = distance > 7 || health.phase() >= 5;
        double pace = (run ? settings.runSpeed : settings.walkSpeed) * Math.min(1.3, frenzy);
        if (move(pace)) {
            boss.play(distance > 16 ? Clip.GALLOP : run ? Clip.TROT : Clip.WALK);
            stuckTicks = 0;
            if (age % (run ? 6 : 12) == 0) vfx.sound(boss.position(), Sound.ENTITY_HORSE_STEP, 1.5f, .5f);
        } else if (++stuckTicks > 100) {
            stuckTicks = 0;
            poof(boss.position());
            boss.place(centre);
            poof(centre);
        }
    }

    /** Straight ahead, else try to slide around the obstacle. */
    private boolean move(double pace) {
        for (double turn : new double[] {0, .7, -.7, 1.4, -1.4}) {
            double x = boss.forwardX() * Math.cos(turn) - boss.forwardZ() * Math.sin(turn);
            double z = boss.forwardX() * Math.sin(turn) + boss.forwardZ() * Math.cos(turn);
            if (boss.move(x * pace, z * pace, centre, radius())) return true;
        }
        return false;
    }

    private void poof(Location at) {
        vfx.particle(Particle.POOF, at.clone().add(0, 2, 0), 40, 1.5, .1);
        vfx.sound(at, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 2f, .6f);
    }

    /** Turns him to the player an admin asked him to attack. */
    public void aim(Player target, AttackType type) {
        if (state != State.FIGHT || (attack != null && !attack.movementOnly())) return;
        Location to = target.getLocation();
        // the kick comes out of his back end
        if (type == AttackType.REAR_KICK || type == AttackType.TAIL_WHIP) to = boss.position().multiply(2).subtract(to);
        boss.face(to, 180);
    }

    /** Also used by the admin command. */
    public boolean begin(AttackType type, Player target, float speed) {
        if (type.team()) return state == State.FIGHT && team == null && beginTeam(type, target);
        if (type.owner() != Variant.ORIGINAL) { // elites act independently of him
            if (state != State.FIGHT || team != null) return false;
            for (Fighter f : elites) {
                if (f.variant == type.owner() && target != null) return beginElite(f, type, target);
            }
            return false;
        }
        if (state != State.FIGHT || (attack != null && !attack.movementOnly())) return false;
        if (type == AttackType.SUMMON) {
            startSummon();
            return true;
        }
        var cfg = settings.attacks.get(type);
        Attack next = switch (type) {
            case HOOF_SLAM -> new SlamAttack(this, boss, cfg.damage(), cfg.knockback(), cfg.range(),
                    health.phase() >= 5 ? 6 : 16, speed);
            case STAMPEDE -> new ChargeAttack(this, boss, target, cfg.damage(), cfg.knockback(), cfg.range(),
                    settings.runSpeed * 2.6, health.phase() >= 5 ? 8 : 18, true, speed);
            case REAR_KICK -> new KickAttack(this, boss, cfg.damage(), cfg.knockback(), cfg.range(), speed);
            case FRACTURE -> new FractureAttack(this, boss, target, cfg.damage(), cfg.knockback(), cfg.range(),
                    Scaling.cracks(players()), speed);
            case CYCLONE -> new CycloneAttack(this, boss, cfg.damage(), cfg.knockback(), cfg.range(), speed);
            case METEORS -> new MeteorAttack(this, boss, cfg.damage(), cfg.knockback(), cfg.range(),
                    Scaling.meteors(players()), speed);
            case CHAIN_DASH -> new ChainDashAttack(this, boss, cfg.damage(), cfg.knockback(), cfg.range(),
                    Scaling.dashes(players(), health.phase()), speed);
            case NEIGH -> new NeighAttack(this, boss, cfg.damage(), cfg.knockback(), cfg.range(), speed);
            case CORRAL -> new CorralAttack(this, boss, target, cfg.damage(), cfg.knockback(), cfg.range(), speed);
            case LEAP -> LeapAttack.plan(this, boss, target, cfg.damage(), cfg.knockback(), cfg.range(), speed);
            case SUMMON -> null;
            default -> Arsenal.create(type, this, boss, target, cfg.damage(), cfg.knockback(), cfg.range(), speed);
        };
        selector.used(type, age);
        if (next == null) return false;
        attack = next;
        signature(boss, type, speed);
        behindTicks = 0;
        return true;
    }

    private void phases() {
        if (state != State.FIGHT) return;
        // a new phase interrupts whatever he was doing, except a jump in mid-air
        if (health.phase() > shownPhase && !(attack instanceof LeapAttack || attack instanceof DodgeMove)) {
            transition();
        } else if (health.summonPending() && elites.isEmpty()) {
            startSummon();
        }
    }

    /** Gives an attack its own body motion and particle signature around whoever performs it. */
    private void signature(Fighter f, AttackType type, float speed) {
        Signature look = Signature.of(type);
        f.flourish(look, speed);
        effect(new Flair(vfx, look, f::position, f::yaw, f.scale, (int) (look.hit() / speed),
                at -> spikes(at, look.colour(), f.scale)));
    }

    /** A ring of spikes in the attack's own colour bursts out of the ground as it lands. */
    private void spikes(Location at, int rgb, double scale) {
        int red = rgb >> 16 & 255, green = rgb >> 8 & 255, blue = rgb & 255;
        Material stone = Math.max(red, Math.max(green, blue)) < 90 ? Material.BLACKSTONE
                : red > 200 && green > 200 && blue > 200 ? Material.SEA_LANTERN
                : blue > red && blue > green ? (red > 100 ? Material.PURPUR_BLOCK : Material.PACKED_ICE)
                : green > red ? Material.MOSS_BLOCK
                : green > 160 ? Material.GOLD_BLOCK
                : green > 80 ? Material.SHROOMLIGHT : Material.MAGMA_BLOCK;
        int life = 16;
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7 + scale;
            double r = (1.9 + (i % 2) * .7) * scale;
            double height = (1.1 + (i % 3) * .45) * scale;
            effect(new dev.bobbyboss.vfx.Prop(tags(), at, stone, life, t -> {
                double up = Math.min(1, t / 4.0) * Math.min(1, (life - t) / 5.0);
                return dev.bobbyboss.vfx.Prop.box(Math.cos(a) * r, -.15, Math.sin(a) * r, .34 * scale * up,
                        height * up, .34 * scale * up, -a, 0);
            }));
        }
    }

    private void startSummon() {
        if (!elites.isEmpty()) return;
        attack = null;
        enter(State.SUMMONING);
        boss.play(Clip.SUMMON);
        signature(boss, AttackType.SUMMON, 1f);
        warn("summon");
        announce("fight.elites-title", "fight.elites-sub", 60);
        vfx.sound(boss.position(), Sound.ENTITY_EVOKER_PREPARE_SUMMON, 3f, .6f);
    }

    private Location eliteSpot(int index) {
        for (double distance = 6; distance >= 0; distance -= 2) {
            double a = Math.PI / 4 + index * Math.PI / 2;
            Location b = boss.position();
            double x = b.getX() + Math.cos(a) * distance;
            double z = b.getZ() + Math.sin(a) * distance;
            double y = Ground.height(b.getWorld(), x, z, b.getY());
            if (!Double.isNaN(y) && Ground.clear(b.getWorld(), x, y, z, 1, 2.5)) {
                Location spot = new Location(b.getWorld(), x, y, z);
                spot.setYaw(boss.yaw());
                return spot;
            }
        }
        return boss.position();
    }

    private void summoning() {
        for (int i = 0; i < ELITES.length; i++) {
            Location spot = eliteSpot(i);
            int start = 14 + i * 14;
            if (stateTicks < start + 24 && stateTicks % 2 == 0) vfx.spiral(spot, 2, 3.5, age + i * 9, Vfx.GOLD);
            if (stateTicks == start + 10 && elites.size() == i) {
                var cfg = settings.elites.get(ELITES[i]);
                Fighter f = new Fighter(plugin.tags(), ELITES[i], spot, cfg.scale(),
                        Math.min(1, settings.quality.detail), 70, false);
                f.health = Scaling.eliteHealth(difficulty, cfg.health(), players());
                f.busy = 120;
                f.reveal(0);
                elites.add(f);
                vfx.sound(spot, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 2f, .7f + i * .15f);
            }
        }
        for (int i = 0; i < elites.size(); i++) {
            if (stateTicks == 24 + i * 14) EliteFx.arrive(this, elites.get(i));
            float reveal = Math.clamp((stateTicks - 24 - i * 14) / 16f, 0, 1);
            elites.get(i).reveal(reveal);
        }
        if (stateTicks >= 90) {
            for (Fighter f : elites) {
                f.reveal(1);
                f.spawnHitbox();
                f.busy = 30;
            }
            reportElites();
            enter(State.FIGHT);
        }
    }

    private void reportElites() {
        health.elites(elites.size(), elites.stream().anyMatch(f -> f.variant == Variant.GUARDIAN));
    }

    private void elites() {
        if (state == State.SUMMONING || elites.isEmpty()) return;
        for (var it = elites.iterator(); it.hasNext();) {
            Fighter f = it.next();
            if (f.health > 0) continue;
            Location at = f.position().add(0, f.scale, 0);
            vfx.particle(Particle.POOF, at, 30, .8, .1);
            EliteFx.death(this, f);
            eliteAttacks.remove(f);
            f.remove();
            it.remove();
            reportElites();
            if (elites.isEmpty()) announce(null, "fight.vulnerable", 50);
        }
        for (Fighter f : elites) {
            if (f.hitboxLost()) f.spawnHitbox();
        }
        if (team == null && state == State.FIGHT && elites.size() > 1 && teamDue() && eliteAttacks.isEmpty()) {
            List<AttackType> choices = java.util.Arrays.stream(AttackType.values())
                    .filter(t -> t.team() && t != lastTeam).toList();
            beginTeam(choices.get(random.nextInt(choices.size())), null);
        }
        if (team != null) {
            if (age % 5 == 0) elites.forEach(f -> EliteFx.aura(this, f, age));
            if (team.tick()) {
                team = null;
                teamEnded = age;
                elites.forEach(f -> {
                    f.busy = 24;
                    f.play(Clip.IDLE);
                });
            }
            return;
        }
        // whoever has waited longest chooses first, so no clone is ever starved of its turn
        elites.stream().sorted(java.util.Comparator.comparingLong((Fighter f) -> specialAt.getOrDefault(f, -1L)))
                .toList().forEach(this::elite);
    }

    private boolean teamDue() {
        return age - teamEnded >= 400 * difficulty.cooldownFactor();
    }

    private boolean beginTeam(AttackType type, Player target) {
        if (elites.isEmpty() || targets().isEmpty()) return false;
        var cfg = settings.attacks.get(type);
        team = TeamArsenal.create(type, this, elites, target, cfg.damage(), cfg.knockback(), cfg.range());
        lastTeam = type;
        eliteAttacks.clear();
        elites.forEach(f -> signature(f, type, 1f));
        return true;
    }

    private void elite(Fighter f) {
        var cfg = settings.elites.get(f.variant);
        if (age % 5 == 0) EliteFx.aura(this, f, age);
        Attack current = eliteAttacks.get(f);
        if (current != null) {
            if (current.tick()) {
                eliteAttacks.remove(f);
                f.busy = 20;
                f.play(Clip.IDLE);
            }
            return;
        }
        if (f.busy > 0) return;
        List<Player> targets = targets();
        if (targets.isEmpty()) return;
        Location at = f.position();
        Player p = targets.stream()
                .min((a, b) -> Double.compare(a.getLocation().distanceSquared(at), b.getLocation().distanceSquared(at)))
                .orElseThrow();
        double distance = flatDistance(at, p.getLocation());
        f.face(p.getLocation(), 10);
        // few elites wind up at once, and never two in the same moment, so warnings stay readable
        long specials = eliteAttacks.keySet().stream().filter(x -> age - jabAt.getOrDefault(x, -100L) > 28).count();
        if (specials < Scaling.eliteTokens(players()) && age - lastEliteStart >= 14
                && !(elites.size() > 1 && teamDue())) {
            AttackType type = selector(f.variant).choose(age, distance, AttackType.of(f.variant), false, false, false);
            Player victim = targets.get(random.nextInt(targets.size()));
            if (type != null && beginElite(f, type, flatDistance(at, victim.getLocation()) <= type.maxRange
                    ? victim : p)) {
                return;
            }
        }
        // between specials every clone still bites whoever stands next to it
        if (distance <= 2 + 1.2 * f.scale && age - jabAt.getOrDefault(f, -100L) >= 50
                && !(elites.size() > 1 && teamDue())) {
            jabAt.put(f, (long) age);
            var bite = settings.attacks.get(AttackType.BLADE_DASH);
            eliteAttacks.put(f, EliteArsenal.jab(this, f, bite.damage() * .6, bite.knockback()));
            return;
        }
        if (f.variant == Variant.TRICKSTER && age % 60 == 0) blink(f, p);
        Location goal = f.variant == Variant.GUARDIAN
                // stand between the original and the attacker
                ? boss.position().add(p.getLocation().toVector().subtract(boss.position().toVector()).multiply(.45))
                : p.getLocation();
        if (flatDistance(at, goal) > 3) {
            f.face(goal, 10);
            if (f.move(f.forwardX() * cfg.speed(), f.forwardZ() * cfg.speed(), centre, radius())) {
                f.play(cfg.speed() > .3 ? Clip.GALLOP : Clip.WALK);
                return;
            }
        }
        // waiting for its turn: prowl around the target instead of standing about
        double side = (elites.indexOf(f) % 2 == 0 ? 1 : -1) * Math.min(.18, cfg.speed() * .6);
        boolean moved = f.move(-f.forwardZ() * side, f.forwardX() * side, centre, radius());
        f.play(moved ? Clip.WALK : Clip.IDLE);
    }

    private AttackSelector selector(Variant variant) {
        return eliteSelectors.computeIfAbsent(variant, v -> new AttackSelector(
                t -> (int) (settings.attacks.get(t).cooldownTicks() * difficulty.cooldownFactor()), random));
    }

    private boolean beginElite(Fighter f, AttackType type, Player target) {
        var cfg = settings.attacks.get(type);
        Attack next = EliteArsenal.create(type, this, f, target, cfg.damage(), cfg.knockback(), cfg.range(), 1f);
        selector(f.variant).used(type, age);
        if (next == null) return false;
        eliteAttacks.put(f, next);
        signature(f, type, 1f);
        lastEliteStart = age;
        specialAt.put(f, (long) age);
        return true;
    }

    public boolean alive(Variant variant) {
        return elites.stream().anyMatch(f -> f.variant == variant);
    }

    /** The trickster jumps beside its target, leaving a short-lived glass afterimage. */
    private void blink(Fighter f, Player p) {
        double a = random.nextDouble() * Math.PI * 2;
        Location l = p.getLocation();
        double x = l.getX() + Math.cos(a) * 7;
        double z = l.getZ() + Math.sin(a) * 7;
        double y = Ground.height(l.getWorld(), x, z, l.getY());
        if (Double.isNaN(y) || Math.hypot(x - centre.getX(), z - centre.getZ()) > radius()
                || !Ground.clear(l.getWorld(), x, y, z, 1, 2.5)) {
            return;
        }
        effect(new Afterimage(plugin.tags(), f));
        poof(f.position());
        f.place(new Location(l.getWorld(), x, y, z));
        f.face(l, 180);
        f.busy = 15;
    }

    /** Someone in creative or spectator would otherwise just wonder why nothing hurts. */
    private void explainHarmless() {
        boolean peaceful = centre.getWorld().getDifficulty() == org.bukkit.Difficulty.PEACEFUL;
        for (Player p : audience()) {
            if (!p.isDead() && (peaceful || p.getGameMode() == org.bukkit.GameMode.CREATIVE
                    || p.getGameMode() == org.bukkit.GameMode.SPECTATOR || p.isInvulnerable() || immune(p))) {
                p.sendActionBar(plugin.lang().get(p, "fight.harmless"));
            }
        }
    }

    /** Resistance V cancels every hit completely. */
    private static boolean immune(Player p) {
        var resistance = p.getPotionEffect(org.bukkit.potion.PotionEffectType.RESISTANCE);
        return resistance != null && resistance.getAmplifier() >= 4;
    }

    private void empty() {
        emptyTicks = targets().isEmpty() ? emptyTicks + 1 : 0;
        if (settings.timeoutSeconds > 0 && emptyTicks > settings.timeoutSeconds * 20) finish(Outcome.ABORTED);
    }

    /** May run inside a damage event (Thorns, mid-iteration), so teardown waits for the next tick. */
    private void die() {
        enter(State.DYING);
        attack = null;
        boss.play(Clip.STAGGER);
        vfx.sound(boss.position(), Sound.ENTITY_HORSE_DEATH, 3f, .5f);
    }

    /** Where he is when he dies; the reward appears there. */
    public Location deathSpot() {
        return boss.position();
    }

    /** Records the victory once, early in the collapse, so no restart can bring him back or lose the reward. */
    private void settle() {
        if (settled) return;
        settled = true;
        plugin.bosses().killed(this, new HashMap<>(damage), finalBlow);
    }

    private void dying() {
        Location at = boss.position();
        if (stateTicks == 1) {
            settle();
            eliteAttacks.clear();
            boss.removeHitbox();
            elites.forEach(Fighter::remove);
            elites.clear();
            clearEffects();
        }
        if (stateTicks == 30) boss.play(Clip.DEATH);
        if (stateTicks % 4 == 0 && stateTicks < 130) {
            vfx.particle(Particle.WAX_ON, at.clone().add(0, boss.scale, 0), 20, boss.scale, .5);
            vfx.cloud(Vfx.GOLD, at.clone().add(0, boss.scale, 0), 15, boss.scale);
        }
        if (stateTicks == 98) {
            vfx.sound(at, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, .4f);
            Waves.spawn(this, boss, at, 12, 0, 0, .7);
        }
        if (stateTicks >= 130 && stateTicks <= 150 && stateTicks % 4 == 0) {
            vfx.ring(at, (stateTicks - 128) * .7, Vfx.GOLD);
        }
        if (stateTicks == 130) {
            vfx.sound(at, Sound.UI_TOAST_CHALLENGE_COMPLETE, 3f, 1f);
            for (Player p : settings.combatTexts ? audience() : List.<Player>of()) {
                p.showTitle(net.kyori.adventure.title.Title.title(plugin.lang().get(p, "fight.victory-title"),
                        plugin.lang().get(p, "fight.victory-sub", plugin.lang().plain(p, "name.encounter"))));
            }
        }
        if (stateTicks >= 160) finish(Outcome.DEFEATED);
    }

    private void tickEffects() {
        effects.addAll(incoming);
        incoming.clear();
        for (var it = effects.iterator(); it.hasNext();) {
            Effect e = it.next();
            if (!e.tick()) {
                e.remove();
                it.remove();
            }
        }
    }

    private void clearEffects() {
        effects.forEach(Effect::remove);
        incoming.forEach(Effect::remove);
        effects.clear();
        incoming.clear();
    }

    private void announce(String titleKey, String subtitleKey, int ticks) {
        if (!settings.combatTexts) return;
        for (Player p : audience()) plugin.lang().title(p, titleKey, subtitleKey, ticks);
    }

    private void bars() {
        if (state == State.INTRO && stateTicks < 212 + Clip.SLAM_IMPACT) return;
        List<Player> audience = audience();
        bars.entrySet().removeIf(e -> {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p != null && audience.contains(p)) return false;
            if (p != null) p.hideBossBar(e.getValue());
            return true;
        });
        String phase = state == State.INTRO ? "hud.intro" : state == State.DYING ? "hud.dying" : "name.phase." + health.phase();
        for (Player p : audience) {
            var name = plugin.lang().get(p, "hud.boss", plugin.lang().plain(p, phase));
            if (!elites.isEmpty()) {
                name = name.append(net.kyori.adventure.text.Component.text("  ")).append(plugin.lang().get(p,
                        "hud.elites", elites.size(), (int) Math.round(health.reduction() * 100)));
            }
            if (frenzy > 1) {
                name = name.append(net.kyori.adventure.text.Component.text("  "))
                        .append(plugin.lang().get(p, "hud.frenzy"));
            }
            var colour = health.reduction() > 0 ? BossBar.Color.PURPLE : health.phase() >= 7 ? BossBar.Color.RED
                    : health.phase() >= 5 ? BossBar.Color.PINK : health.phase() >= 3 ? BossBar.Color.WHITE
                    : BossBar.Color.YELLOW;
            BossBar bar = bars.get(p.getUniqueId());
            if (bar == null) {
                bar = BossBar.bossBar(name, health.fraction(), colour, BossBar.Overlay.NOTCHED_20);
                bars.put(p.getUniqueId(), bar);
                p.showBossBar(bar);
            }
            bar.name(name);
            bar.progress(health.fraction());
            bar.color(colour);
        }
    }


    public boolean shows(Player p) {
        return bars.containsKey(p.getUniqueId());
    }

    public void forcePhase(int phase) {
        if (state == State.INTRO) {
            stateTicks = INTRO_TICKS;
            intro();
        }
        if (state == State.DYING || state == State.DONE) return;
        attack = null;
        team = null;
        teamEnded = age;
        eliteAttacks.clear();
        elites.forEach(Fighter::remove);
        elites.clear();
        ritual.remove();
        health.forcePhase(phase);
        surgeTicks = 0;
        surgedPhase = 0;
        clearEffects();
        boss.place(centre);
        boss.unstuck(centre, radius());
        lastHurt = age;
        shownPhase = health.phase() - 1;
        enter(State.FIGHT);
    }

    public String debug() {
        int parts = boss.parts() + elites.stream().mapToInt(Fighter::parts).sum();
        return "state=" + state + " phase=" + health.phase() + " hp=" + Math.round(health.health()) + "/"
                + Math.round(health.max()) + " players=" + players() + " frenzy=" + frenzy + " elites=" + elites.size() + " modelDisplays=" + parts
                + " effects=" + effects.size() + " targets=" + targets().size() + (test ? " (test)" : "");
    }

    /** Removes everything this encounter created. Safe to call more than once. */
    public void dispose() {
        Bedrock.viewers(List.of());
        Bedrock.watching(false);
        ritual.remove();
        clearEffects();
        boss.remove();
        elites.forEach(Fighter::remove);
        elites.clear();
        eliteAttacks.clear();
        bars.forEach((id, bar) -> {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.hideBossBar(bar);
        });
        bars.clear();
        chunkTickets(false);
        state = State.DONE;
    }

    public void finish(Outcome outcome) {
        if (state == State.DONE) return;
        // once he is falling he has been killed: no despawn, unload or shutdown brings him back
        if (state == State.DYING) outcome = Outcome.DEFEATED;
        if (outcome == Outcome.ABORTED) remember();
        else settle();
        List<Player> audience = audience();
        dispose();
        plugin.bosses().ended(this, outcome, audience);
    }
}
