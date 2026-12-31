package dev.bobbyboss.armor;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.bedrock.Bedrock;
import dev.bobbyboss.core.progress.Drop;
import dev.bobbyboss.core.progress.ProgressState;
import dev.bobbyboss.core.text.Catalog.Language;
import dev.bobbyboss.vfx.Vfx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    private final BobbyPlugin plugin;
    private final Vfx vfx;
    private final Map<String, Show> shows = new HashMap<>();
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
        shows.put(drop.item, new Show(drop, -delay));
    }

    public void tick() {
        tick++;
        List<Drop> drops = plugin.store().state().drops;
        if (drops.isEmpty()) {
            if (!shows.isEmpty()) shutdown();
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
        show.remove();
        shows.remove(drop.item);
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
                while (shafts.size() < 6) shafts.add(block(mid, Material.YELLOW_STAINED_GLASS));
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
            if (pillar == null) pillar = block(base, Material.YELLOW_STAINED_GLASS);
            shape(pillar, new Vector3f(-.15f, 3.6f, -.15f), new Quaternionf(), new Vector3f(.3f, 24, .3f));
            // four little horseshoes circling
            while (shoes.size() < 12) shoes.add(block(mid, Material.GOLD_BLOCK));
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
                    vfx.cloud(dust(s < 0 ? GOLD : PALE, 1.2f), base.clone().add(Math.cos(a) * r, .2 + h * 3.4,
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
