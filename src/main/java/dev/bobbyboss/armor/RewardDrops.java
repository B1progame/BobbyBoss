package dev.bobbyboss.armor;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.bedrock.Bedrock;
import dev.bobbyboss.core.progress.Drop;
import dev.bobbyboss.core.progress.ProgressState;
import dev.bobbyboss.core.text.Catalog.Language;
import dev.bobbyboss.vfx.Prop;
import dev.bobbyboss.vfx.Vfx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The reward lying in the world: the saved {@link Drop} is the truth, everything seen is rebuilt from it
 * and removed again when nobody is near. The record leaves the disk before the item is handed out.
 */
public final class RewardDrops implements Listener {
    /** Ticks of the reveal: streams gather, a hush, the armour rises, then the burst. */
    private static final int HUSH = 40;
    private static final int BORN = 52;
    private static final int BURST = 112;
    private static final int SETTLED = 180;
    private static final double VIEW = 80;
    private static final double HOVER = 2.2;
    private static final Color GOLD = Color.fromRGB(255, 200, 40);
    private static final Color PALE = Color.fromRGB(255, 240, 170);
    private static final Color VIOLET = Color.fromRGB(170, 70, 255);
    private static final Color AQUA = Color.fromRGB(90, 220, 255);
    private static final Material[] RUNES = {Material.GOLD_BLOCK, Material.CRYING_OBSIDIAN, Material.SEA_LANTERN,
            Material.GILDED_BLACKSTONE};
    private static final Material[] SHARDS = {Material.RAW_GOLD_BLOCK, Material.SEA_LANTERN, Material.SHROOMLIGHT,
            Material.PURPUR_BLOCK};
    private static final Material[] BURSTING = {Material.GOLD_BLOCK, Material.CRYING_OBSIDIAN, Material.SEA_LANTERN,
            Material.PURPUR_BLOCK, Material.SHROOMLIGHT, Material.BLACK_CONCRETE};

    private final BobbyPlugin plugin;
    private final Vfx vfx;
    private final Map<String, Show> shows = new HashMap<>();
    /** Effects that outlive their drop, like the shards that follow a claim. */
    private final List<Prop> loose = new ArrayList<>();
    private long tick;

    public RewardDrops(BobbyPlugin plugin) {
        this.plugin = plugin;
        this.vfx = new Vfx(plugin.settings());
    }

    /** The death spot, moved to solid ground if he fell over a void, in lava or inside blocks. */
    static Location safeSpot(Location from) {
        World world = from.getWorld();
        world.getChunkAt(from); // height checks never load chunks, and an unloaded one would send it to spawn
        for (int r = 0; r <= 16; r++) {
            for (int i = 0; i < Math.max(1, r * 6); i++) {
                double a = Math.PI * 2 * i / Math.max(1, r * 6);
                double x = from.getX() + Math.cos(a) * r;
                double z = from.getZ() + Math.sin(a) * r;
                double y = Ground.height(world, x, z, Math.max(world.getMinHeight() + 1, from.getY()));
                if (!Double.isNaN(y) && Ground.clear(world, x, y, z, .5, 3)) return new Location(world, x, y, z);
            }
        }
        // nothing to stand on nearby: the world spawn always has
        Location spawn = world.getSpawnLocation();
        int top = world.getHighestBlockYAt(spawn.getBlockX(), spawn.getBlockZ());
        return new Location(world, spawn.getBlockX() + .5, Math.max(top, spawn.getBlockY() - 1) + 1,
                spawn.getBlockZ() + .5);
    }

    /** Called for a drop made just now: the reveal waits for the boss to finish collapsing. */
    public void announce(Drop drop, int delay) {
        Show old = shows.put(drop.item, new Show(drop, -delay));
        if (old != null) old.remove();
    }

    public void tick() {
        tick++;
        loose.removeIf(prop -> {
            if (prop.tick()) return false;
            prop.remove();
            return true;
        });
        List<Drop> drops = plugin.store().state().drops;
        if (drops.isEmpty()) {
            if (!shows.isEmpty()) {
                shows.values().forEach(Show::remove);
                shows.clear();
            }
            return;
        }
        for (Drop drop : List.copyOf(drops)) {
            Show show = shows.get(drop.item);
            if (show == null) shows.put(drop.item, show = new Show(drop, drop.revealed ? SETTLED : 0));
            if (show.age >= 0 && tick % 2 != 0) continue;
            show.tick();
        }
        shows.entrySet().removeIf(e -> {
            if (drops.stream().anyMatch(d -> d.item.equals(e.getKey()))) return false;
            e.getValue().remove();
            return true;
        });
    }

    public void shutdown() {
        shows.values().forEach(Show::remove);
        shows.clear();
        loose.forEach(Prop::remove);
        loose.clear();
    }

    @EventHandler
    public void onUse(PlayerInteractEntityEvent event) {
        for (Show show : List.copyOf(shows.values())) {
            if (!event.getRightClicked().equals(show.click)) continue;
            event.setCancelled(true);
            claim(show, event.getPlayer());
            return;
        }
    }

    private void claim(Show show, Player p) {
        ProgressState state = plugin.store().state();
        Drop drop = show.drop;
        if (show.age < BURST || !state.drops.contains(drop)) return;
        if (!mine(drop, p)) {
            p.sendActionBar(plugin.lang().get(p, "drop.not-yours", state.names.getOrDefault(drop.winner, "?")));
            return;
        }
        if (p.isDead()) return;
        if (p.getInventory().firstEmpty() < 0) {
            p.sendActionBar(plugin.lang().get(p, "drop.full"));
            return;
        }
        state.drops.remove(drop);
        plugin.store().saveNow(); // at most once, even if the server dies right here
        p.getInventory().addItem(plugin.armor().create(drop.item));
        plugin.lang().send(p, "chat.armor-received");
        Location from = show.base.clone().add(0, HOVER, 0);
        for (int i = 1; i <= 12; i++) {
            Location at = from.clone().add(p.getLocation().add(0, 1, 0).toVector().subtract(from.toVector())
                    .multiply(i / 12.0));
            vfx.cloud(dust(GOLD, 1.8f), at, 4, .15);
        }
        vfx.particle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 40, .5, .15);
        vfx.particle(Particle.FIREWORK, from, 30, .2, .2);
        vfx.sound(from, Sound.ENTITY_PLAYER_LEVELUP, 1.5f, 1.2f);
        vfx.sound(from, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2f, 1.6f);
        celebrate(show.base, p);
        show.remove();
        shows.remove(drop.item);
    }

    /** Gold spirals up around the winner and a ring runs out from where the armour lay. */
    private void celebrate(Location base, Player p) {
        Location feet = p.getLocation();
        for (int i = 0; i < 18; i++) {
            int n = i;
            loose.add(new Prop(plugin.tags(), feet, i % 3 == 0 ? Material.SEA_LANTERN : Material.GOLD_BLOCK, 34, t -> {
                double a = n * Math.PI / 3 + t * .35;
                double r = 1.5 * ease((34 - t) / 30.0);
                double size = .22 * ease(t / 6.0) * ease((34 - t) / 10.0);
                return Prop.box(Math.cos(a) * r, n * .06 + t * .07, Math.sin(a) * r, size, size, size, a * 2, .7);
            }));
        }
        ring(loose, base, 24, 1, 7, 22);
    }

    private void ring(List<Prop> into, Location base, int parts, double from, double to, int life) {
        for (int i = 0; i < parts; i++) {
            double a = i * Math.PI * 2 / parts;
            into.add(new Prop(plugin.tags(), base, RUNES[i % 4], life, t -> {
                double r = from + (to - from) * ease(t / (double) life);
                double fade = ease((life - t) / 10.0);
                return Prop.box(Math.cos(a) * r, .05, Math.sin(a) * r, .35 * fade, .6 * fade,
                        r * Math.PI * 2 / parts * .7 * fade, -a, 0);
            }));
        }
    }

    /** 0 to 1, fast at first and settling without overshoot. */
    private static double ease(double x) {
        double p = 1 - Math.clamp(x, 0, 1);
        return 1 - p * p * p;
    }

    private static boolean mine(Drop drop, Player p) {
        return drop.winner.equals(Rewards.ANYONE) || drop.winner.equals(p.getUniqueId());
    }

    private static Particle.DustOptions dust(Color colour, float size) {
        return new Particle.DustOptions(colour, size);
    }

    /** The visible half of one drop. */
    private final class Show {
        private final Drop drop;
        private int age;
        private Location base;
        private ItemDisplay armour;
        private Interaction click;
        /** The armour built from blocks: Bedrock cannot draw an item display. */
        private final List<BlockDisplay> built = new ArrayList<>();
        private BlockDisplay pillar;
        private final List<BlockDisplay> shoes = new ArrayList<>();
        private final List<BlockDisplay> shafts = new ArrayList<>();
        private final Map<Language, TextDisplay> names = new HashMap<>();
        /** Short effects of the reveal, and the pieces that stay while the armour waits. */
        private final List<Prop> moments = new ArrayList<>();
        private final List<Prop> staying = new ArrayList<>();
        private boolean carved;
        private boolean resting;

        Show(Drop drop, int age) {
            this.drop = drop;
            this.age = age;
        }

        void tick() {
            if (age < 0) {
                age++;
                return;
            }
            World world = Bukkit.getWorld(drop.world);
            if (world == null) return;
            base = new Location(world, drop.x, drop.y, drop.z);
            List<Player> near = new ArrayList<>();
            for (Player p : world.getPlayers()) {
                if (p.getLocation().distanceSquared(base) < VIEW * VIEW) near.add(p);
            }
            if (near.isEmpty() || !world.isChunkLoaded(base.getBlockX() >> 4, base.getBlockZ() >> 4)) {
                remove();
                return;
            }
            // somebody else's cleanup took a part: build the whole thing again
            if (armour != null && !armour.isValid()) remove();
            int t = age;
            age += 2;
            moments.removeIf(prop -> {
                if (prop.tick() && prop.tick()) return false;
                prop.remove();
                return true;
            });
            staying.forEach(prop -> {
                prop.tick();
                prop.tick();
            });
            if (t == 0) {
                resting = false;
                obelisks();
                altar();
            }
            if (t == HUSH) core();
            if (t == BORN) orbits();
            if (t < HUSH) {
                gather(t);
                return;
            }
            if (t < BORN) {
                Location core = base.clone().add(0, .8, 0);
                vfx.cloud(dust(PALE, 1.2f), core, 8, .6 * (BORN - t) / (BORN - HUSH));
                return;
            }
            double rise = Math.min(1, (t - BORN) / (double) (BURST - BORN));
            armour(rise, t, near);
            if (t < BURST) {
                if (t % 10 == 2) vfx.sound(base, Sound.BLOCK_NOTE_BLOCK_CHIME, 2f, .6f + (float) rise * 1.2f);
                return;
            }
            if (t >= BURST && t < BURST + 2) burst();
            decorate(t, near);
            if (!drop.revealed && t >= SETTLED) {
                drop.revealed = true;
                plugin.store().save();
            }
            for (Player p : near) {
                if (p.isDead() || p.getGameMode() == org.bukkit.GameMode.SPECTATOR) continue;
                double flat = Math.hypot(p.getX() - base.getX(), p.getZ() - base.getZ());
                if (flat < 1.2 && Math.abs(p.getY() - base.getY()) < 2.5 && mine(drop, p)) {
                    claim(this, p);
                    return;
                }
                if (flat < 5 && t % 20 == 0 && mine(drop, p)) {
                    p.sendActionBar(plugin.lang().get(p, "drop.claim"));
                }
            }
        }

        private void moment(Material material, int life, IntFunction<org.joml.Matrix4f> shape) {
            moments.add(new Prop(plugin.tags(), base, material, life, shape));
        }

        /** Rune stones circle in on the spot while shards spiral up out of the ground. */
        private void altar() {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                moment(RUNES[i % 4], BURST, t -> {
                    double r = 5 - 3.2 * ease(t / (double) BURST);
                    double turn = a + t * .03 + t * t * .0002;
                    double grow = ease(t / 10.0) * ease((BURST - t) / 10.0);
                    return Prop.box(Math.cos(turn) * r, .03, Math.sin(turn) * r, .5 * grow, .1, .9 * grow, -turn, 0);
                });
            }
            for (int i = 0; i < 14; i++) {
                int n = i;
                moment(SHARDS[n % 4], HUSH + 8, t -> {
                    double f = ease((t - n) / (double) HUSH);
                    double a = n * 2.4 + t * .1;
                    double r = 4.5 * (1 - f);
                    double size = .28 * ease((t - n) / 8.0) * ease((HUSH + 8 - t) / 8.0);
                    return Prop.box(Math.cos(a) * r, .8 * f, Math.sin(a) * r, size, size, size, t * .2, t * .15);
                });
            }
            vfx.sound(base, Sound.BLOCK_BEACON_ACTIVATE, 2f, .7f);
        }

        /** A beating cube in a glass shell where the armour will be born. */
        private void core() {
            Material[] layers = {Material.SHROOMLIGHT, Material.PURPLE_STAINED_GLASS, Material.LIGHT_BLUE_STAINED_GLASS};
            for (int k = 0; k < 3; k++) {
                int layer = k;
                int life = BORN - HUSH + 8;
                moment(layers[k], life, t -> {
                    double size = (.55 + layer * .4) * ease(t / 14.0) * ease((life - t) / 6.0)
                            * (1 + .15 * Math.sin(t * .8 + layer));
                    return Prop.box(0, .8 - size / 2, 0, size, size, size, t * (layer == 1 ? -.2 : .3),
                            t * .17 + layer);
                });
            }
            vfx.sound(base, Sound.BLOCK_END_PORTAL_FRAME_FILL, 2f, .6f);
        }

        /** Three tilted rings wrap the rising armour like a gyroscope. */
        private void orbits() {
            int life = BURST - BORN;
            for (int ring = 0; ring < 3; ring++) {
                int axis = ring;
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5;
                    moment(ring == 0 ? Material.GOLD_BLOCK : ring == 1 ? Material.SEA_LANTERN
                            : Material.CRYING_OBSIDIAN, life, t -> {
                        double turn = a + t * (.14 + axis * .05) * (axis == 1 ? -1 : 1);
                        double rise = ease(t / (double) life);
                        double r = (2.4 - 1.1 * rise) * ease(t / 8.0);
                        double size = .22 * ease((life - t) / 6.0);
                        Vector3f v = new Vector3f((float) (Math.cos(turn) * r), 0, (float) (Math.sin(turn) * r));
                        v.rotateZ((float) (axis == 0 ? .35 : axis == 1 ? 1.15 : -1.15)).rotateY(axis * 1.1f);
                        return Prop.box(v.x, .8 + (HOVER - .8) * rise + v.y, v.z, size, size, size, turn * 2, .7);
                    });
                }
            }
        }

        /** What keeps moving for as long as the armour lies there. */
        /** Four small carved pillars of light round the reward, each with a crystal floating over it. */
        private void obelisks() {
            if (carved) return;
            carved = true;
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 4 + i * Math.PI / 2;
                double x = Math.cos(a) * 3.9;
                double z = Math.sin(a) * 3.9;
                Material jewel = i % 2 == 0 ? Material.PURPLE_STAINED_GLASS : Material.LIGHT_BLUE_STAINED_GLASS;
                part(x, z, a, Material.DEEPSLATE, 0, 1.3, .25);
                part(x, z, a, Material.GILDED_BLACKSTONE, .25, 1, .25);
                part(x, z, a, Material.BLACKSTONE, .5, .55, .9);
                part(x, z, a, Material.GOLD_BLOCK, 1.4, .8, .18);
                part(x, z, a, Material.CRYING_OBSIDIAN, 1.58, .45, .6);
                part(x, z, a, Material.GOLD_BLOCK, 2.18, .85, .2);
                part(x, z, a, Material.SHROOMLIGHT, 2.38, .4, .25);
                for (int k = 0; k < 2; k++) {
                    boolean shell = k == 1;
                    staying.add(Prop.plain(plugin.tags(), base, shell ? jewel : Material.SEA_LANTERN,
                            Integer.MAX_VALUE, t -> {
                        double size = (shell ? .6 : .3) * ease((t - 24) / 14.0);
                        double y = 3.25 + Math.sin(t * .09 + a) * .18 - size / 2;
                        return Prop.box(x, y, z, size, size, size, t * (shell ? -.08 : .12), .8);
                    }));
                }
            }
        }

        private void part(double x, double z, double yaw, Material material, double bottom, double width,
                          double height) {
            staying.add(Prop.plain(plugin.tags(), base, material, Integer.MAX_VALUE,
                    t -> Prop.box(x, bottom - 3 * (1 - ease(t / 30.0)), z, width, height, width, -yaw, 0)));
        }

        private void stay() {
            // a bright core inside the glass pillar, and collars of three kinds climbing it
            staying.add(new Prop(plugin.tags(), base, Material.SEA_LANTERN, Integer.MAX_VALUE,
                    t -> Prop.box(0, 3.6, 0, .16, 24, .16, 0, 0)));
            Material[] collars = {Material.GOLD_BLOCK, Material.SHROOMLIGHT, Material.RAW_GOLD_BLOCK,
                    Material.CRYING_OBSIDIAN};
            for (int c = 0; c < 8; c++) {
                int n = c;
                staying.add(Prop.plain(plugin.tags(), base, collars[c % 4], Integer.MAX_VALUE, t -> {
                    double h = ((t * .006 + n / 8.0) % 1.0);
                    // it jumps back to the bottom at no size, so the jump cannot be seen
                    double size = .95 * ease(h * 8) * ease((1 - h) * 8) * ease(t / 16.0);
                    return Prop.box(0, 3.8 + h * 20, 0, size, .14, size, t * .05 * (n % 2 == 0 ? 1 : -1), 0);
                }));
            }
            // a stepped foot under the armour
            Material[] steps = {Material.DEEPSLATE, Material.GILDED_BLACKSTONE, Material.GOLD_BLOCK};
            double[] width = {2.2, 1.6, 1};
            for (int s = 0; s < 3; s++) {
                int step = s;
                staying.add(Prop.plain(plugin.tags(), base, steps[s], Integer.MAX_VALUE, t -> {
                    double grow = ease((t - step * 4) / 14.0);
                    return Prop.box(0, step * .14, 0, width[step] * grow, .14 * grow, width[step] * grow,
                            Math.PI / 4 * (step % 2), 0);
                }));
            }
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6;
                staying.add(new Prop(plugin.tags(), base, RUNES[i % 4],
                        Integer.MAX_VALUE, t -> {
                    double turn = a + t * .012;
                    double grow = ease(t / 16.0);
                    return Prop.box(Math.cos(turn) * 2.7, .03, Math.sin(turn) * 2.7, .45 * grow, .08, .9 * grow,
                            -turn, 0);
                }));
            }
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI / 5;
                staying.add(new Prop(plugin.tags(), base, SHARDS[i % 4],
                        Integer.MAX_VALUE, t -> {
                    double turn = a - t * .06;
                    double size = .15 * ease(t / 16.0);
                    return Prop.box(Math.cos(turn) * 1.15, HOVER + Math.sin(turn + t * .02) * .55,
                            Math.sin(turn) * 1.15, size, size, size, t * .1, .7);
                }));
            }
        }

        /** Golden streams arc out of where he fell into one point. */
        private void gather(int t) {
            double f = t / (double) HUSH;
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI / 5 + f * 1.4;
                for (int k = 0; k < 3; k++) {
                    double g = Math.max(0, f - k * .05);
                    double r = 6 * (1 - g);
                    Location at = base.clone().add(Math.cos(a) * r, .8 + Math.sin(Math.PI * g) * (1.5 + i % 3),
                            Math.sin(a) * r);
                    vfx.cloud(dust(k == 0 ? PALE : GOLD, k == 0 ? 1.6f : 1.1f), at, 1, 0);
                }
            }
            if (t % 8 == 0) vfx.sound(base, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 2f, .6f + (float) f);
        }

        private void armour(double rise, int t, List<Player> near) {
            double eased = 1 - (1 - rise) * (1 - rise);
            double spin = t * .09;
            double r = 1.3 * (1 - eased) * Math.min(1, rise * 4);
            double bob = rise < 1 ? 0 : Math.sin(t * .07) * .15;
            Location at = base.clone().add(Math.cos(spin * 2.2) * r, .8 + (HOVER - .8) * eased + bob,
                    Math.sin(spin * 2.2) * r);
            if (armour == null) {
                armour = at.getWorld().spawn(at, ItemDisplay.class, d -> {
                    prepare(d);
                    ItemStack icon = new ItemStack(Material.GOLDEN_HORSE_ARMOR);
                    icon.editMeta(m -> m.setEnchantmentGlintOverride(true));
                    d.setItemStack(icon);
                    d.setGlowing(true);
                    d.setGlowColorOverride(GOLD);
                });
            }
            armour.teleport(at);
            float scale = (float) (.2 + 1.6 * eased);
            shape(armour, new Vector3f(), new Quaternionf().rotationY((float) spin), new Vector3f(scale));
            vfx.cloud(dust(PALE, 1f), at, 3, .25);
            if (rise < 1) vfx.particle(Particle.END_ROD, at.clone().add(0, -.4, 0), 2, .1, .01);
            bedrock(at, spin, scale, near);
        }

        private void burst() {
            Location mid = base.clone().add(0, HOVER, 0);
            vfx.particle(Particle.EXPLOSION, mid, 1, 0, 0);
            vfx.particle(Particle.FIREWORK, mid, 60, .3, .35);
            vfx.particle(Particle.END_ROD, mid, 60, .2, .3);
            vfx.sound(base, Sound.UI_TOAST_CHALLENGE_COMPLETE, 3f, 1f);
            vfx.sound(base, Sound.BLOCK_BELL_RESONATE, 2f, 1.4f);
            vfx.sound(base, Sound.ITEM_TRIDENT_THUNDER, 1.2f, 1.8f);
            base.getWorld().strikeLightningEffect(base);
            base.getWorld().spawnParticle(Particle.FLASH, mid, 1, Color.WHITE);
            ring(moments, base, 28, 1, 9, 24);
            for (int i = 0; i < 36; i++) {
                double a = i * Math.PI / 18;
                double v = .16 + (i % 4) * .05;
                double vy = .18 + (i % 3) * .1;
                moment(BURSTING[i % BURSTING.length], 36, t -> {
                    double size = .26 * ease((36 - t) / 14.0);
                    return Prop.box(Math.cos(a) * v * t, Math.max(0, HOVER + vy * t - .02 * t * t),
                            Math.sin(a) * v * t, size, size, size, t * .3, t * .25);
                });
            }
        }

        private void decorate(int t, List<Player> near) {
            Location mid = base.clone().add(0, HOVER, 0);
            int since = t - BURST;
            if (since <= 24) {
                double r = 1 + since * .35;
                for (int i = 0; i < 36; i++) {
                    double a = Math.PI * 2 * i / 36;
                    vfx.cloud(dust(i % 3 == 0 ? PALE : GOLD, 2f), base.clone().add(Math.cos(a) * r, .15,
                            Math.sin(a) * r), 1, 0);
                }
            }
            // light shafts turning around the armour while it is fresh
            if (t < SETTLED) {
                Material[] light = {Material.YELLOW_STAINED_GLASS, Material.PURPLE_STAINED_GLASS,
                        Material.LIGHT_BLUE_STAINED_GLASS};
                while (shafts.size() < 6) shafts.add(block(mid, light[shafts.size() % 3]));
                float length = (float) Math.min(3.5, .5 + since * .15);
                for (int i = 0; i < shafts.size(); i++) {
                    Quaternionf turn = new Quaternionf().rotationY((float) (i * Math.PI / 3 + t * .04))
                            .rotateZ((float) (.35 + .5 * (i % 2)));
                    shape(shafts.get(i), turn.transform(new Vector3f(0, -.06f, -.06f)), turn,
                            new Vector3f(length, .12f, .12f));
                }
            } else if (!shafts.isEmpty()) {
                shafts.forEach(Entity::remove);
                shafts.clear();
            }
            // a tall soft pillar that can be found from far away
            if (pillar == null) pillar = block(base, Material.PURPLE_STAINED_GLASS);
            shape(pillar, new Vector3f(-.24f, 3.6f, -.24f), new Quaternionf(), new Vector3f(.48f, 24, .48f));
            // four little horseshoes circling
            while (shoes.size() < 12) shoes.add(block(mid, shoes.size() % 3 == 2 ? Material.SEA_LANTERN : Material.GOLD_BLOCK));
            for (int i = 0; i < shoes.size(); i++) {
                int shoe = i / 3;
                int part = i % 3;
                double a = shoe * Math.PI / 2 + t * .05;
                Location centre = base.clone().add(Math.cos(a) * 1.8, HOVER + Math.sin(t * .08 + shoe) * .25,
                        Math.sin(a) * 1.8);
                shoes.get(i).teleport(centre);
                Quaternionf face = new Quaternionf().rotationY((float) (-a + Math.PI / 2));
                // two sides and the arch of a U
                Vector3f offset = part == 2 ? new Vector3f(-.2f, .14f, -.05f)
                        : new Vector3f(part == 0 ? -.2f : .1f, -.2f, -.05f);
                Vector3f size = part == 2 ? new Vector3f(.4f, .1f, .1f) : new Vector3f(.1f, .36f, .1f);
                shape(shoes.get(i), face.transform(offset), face, size);
            }
            // two helices turning against each other
            for (int s = -1; s <= 1; s += 2) {
                for (int i = 0; i < 2; i++) {
                    double h = ((t * .02 + i * .5) % 1.0);
                    double a = s * (t * .12 + h * 5) + i * Math.PI;
                    double r = 1.1 - h * .5;
                    vfx.cloud(dust(s < 0 ? (i == 0 ? GOLD : VIOLET) : (i == 0 ? PALE : AQUA), 1.3f), base.clone().add(Math.cos(a) * r, .2 + h * 3.4,
                            Math.sin(a) * r), 1, 0);
                }
            }
            if (t % 10 == 0) {
                for (int y = 5; y <= 26; y += 7) {
                    Location high = base.clone().add(0, y, 0);
                    high.getWorld().spawnParticle(Particle.END_ROD, high, 3, .1, 2, .1, 0, null, true);
                }
            }
            if (t % 100 == 0) vfx.sound(base, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.5f, .8f);
            if (!resting) {
                resting = true;
                obelisks();
                stay();
            }
            if (t % 60 == 0) {
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12;
                    vfx.cloud(dust(PALE, 1.4f), base.clone().add(Math.cos(a) * 2.7, .3, Math.sin(a) * 2.7), 2, .05);
                }
            }
            names(near);
        }

        private void names(List<Player> near) {
            if (click == null || !click.isValid()) {
                click = base.getWorld().spawn(base, Interaction.class, i -> {
                    plugin.tags().mark(i);
                    i.setInteractionWidth(1.8f);
                    i.setInteractionHeight(3.4f);
                    i.setResponsive(true);
                });
            }
            String winner = plugin.store().state().names.getOrDefault(drop.winner, "?");
            for (Language language : Language.values()) {
                TextDisplay text = names.get(language);
                if (text == null || !text.isValid()) {
                    Component label = Component.text(plugin.lang().raw(language, "item.armor.name"), NamedTextColor.GOLD)
                            .appendNewline().append(Component.text(plugin.lang().raw(language, "drop.owner")
                                    .replace("{0}", winner), NamedTextColor.YELLOW));
                    text = base.getWorld().spawn(base.clone().add(0, HOVER + 1.3, 0), TextDisplay.class, d -> {
                        prepare(d);
                        d.text(label);
                        d.setBillboard(Display.Billboard.CENTER);
                        d.setVisibleByDefault(false);
                    });
                    names.put(language, text);
                }
                for (Player p : near) {
                    if (plugin.lang().language(p) == language) p.showEntity(plugin, text);
                    else p.hideEntity(plugin, text);
                }
            }
        }

        /**
         * Bedrock cannot draw an item display, so its players get the armour built from gold blocks that
         * grows, turns and floats exactly like the item does for Java.
         */
        private void bedrock(Location at, double spin, float scale, List<Player> near) {
            List<Player> bedrock = near.stream()
                    .filter(p -> Bedrock.is(p, plugin.settings().bedrockNames)).toList();
            if (bedrock.isEmpty()) return;
            if (built.isEmpty() || built.stream().anyMatch(d -> !d.isValid())) {
                built.forEach(Entity::remove);
                built.clear();
                for (Material m : new Material[] {Material.GOLD_BLOCK, Material.GOLD_BLOCK, Material.GOLD_BLOCK,
                        Material.BLACK_CONCRETE, Material.GOLD_BLOCK, Material.GOLD_BLOCK}) {
                    BlockDisplay d = block(at, m);
                    d.setVisibleByDefault(false);
                    built.add(d);
                }
            }
            // {x, y, width, height, depth} of body, neck, head, saddle band and two leg guards
            float[][] shape = {{0, -.05f, .8f, .4f, .34f}, {.36f, .24f, .22f, .42f, .26f}, {.55f, .42f, .36f, .22f, .24f},
                    {0, -.05f, .16f, .44f, .38f}, {-.28f, -.34f, .18f, .3f, .36f}, {.28f, -.34f, .18f, .3f, .36f}};
            Quaternionf turn = new Quaternionf().rotationY((float) spin);
            for (int i = 0; i < built.size(); i++) {
                float[] q = shape[i];
                Vector3f corner = new Vector3f(q[0] - q[2] / 2, q[1] - q[3] / 2, -q[4] / 2).mul(scale);
                built.get(i).teleport(at);
                shape(built.get(i), turn.transform(corner), turn, new Vector3f(q[2], q[3], q[4]).mul(scale));
                for (Player p : bedrock) p.showEntity(plugin, built.get(i));
            }
        }

        private BlockDisplay block(Location at, Material material) {
            return at.getWorld().spawn(at, BlockDisplay.class, d -> {
                prepare(d);
                d.setBlock(material.createBlockData());
                d.setViewRange(3);
            });
        }

        private void prepare(Display d) {
            plugin.tags().mark(d);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setInterpolationDuration(2);
            d.setTeleportDuration(2);
        }

        private void shape(Display d, Vector3f offset, Quaternionf rotation, Vector3f scale) {
            dev.bobbyboss.model.Transforms.apply(d, new Transformation(offset, rotation, scale, new Quaternionf()));
        }

        void remove() {
            moments.forEach(Prop::remove);
            moments.clear();
            staying.forEach(Prop::remove);
            staying.clear();
            carved = false;
            resting = false;
            List<Entity> all = new ArrayList<>(shoes);
            all.addAll(shafts);
            all.addAll(names.values());
            all.add(armour);
            all.add(click);
            all.addAll(built);
            all.add(pillar);
            for (Entity e : all) {
                if (e != null) e.remove();
            }
            shoes.clear();
            shafts.clear();
            names.clear();
            armour = null;
            click = null;
            built.clear();
            pillar = null;
        }
    }
}
