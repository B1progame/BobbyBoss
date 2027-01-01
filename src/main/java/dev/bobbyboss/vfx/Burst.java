package dev.bobbyboss.vfx;

import dev.bobbyboss.core.anim.Signature;
import dev.bobbyboss.util.Tags;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Material;

/**
 * The block show of an attack as it lands. The attack's colour picks a theme of several blocks and its
 * shape picks how they move: crystals in a ring, a fan ahead of him, a rising spiral or a rain of shards.
 */
public final class Burst {
    /** Dark foot, body, glowing part, glass shell. */
    private enum Theme {
        FIRE(Material.BLACKSTONE, Material.MAGMA_BLOCK, Material.SHROOMLIGHT, Material.YELLOW_STAINED_GLASS),
        GOLD(Material.GILDED_BLACKSTONE, Material.GOLD_BLOCK, Material.SHROOMLIGHT, Material.YELLOW_STAINED_GLASS),
        FROST(Material.PACKED_ICE, Material.LIGHT_BLUE_STAINED_GLASS, Material.SEA_LANTERN,
                Material.WHITE_STAINED_GLASS),
        VOID(Material.OBSIDIAN, Material.CRYING_OBSIDIAN, Material.PURPUR_BLOCK, Material.PURPLE_STAINED_GLASS),
        NATURE(Material.DEEPSLATE, Material.MOSS_BLOCK, Material.SEA_LANTERN, Material.WHITE_STAINED_GLASS),
        BLOOD(Material.BLACK_CONCRETE, Material.REDSTONE_BLOCK, Material.MAGMA_BLOCK, Material.PURPLE_STAINED_GLASS),
        STEEL(Material.DEEPSLATE, Material.SMOOTH_STONE, Material.SEA_LANTERN, Material.LIGHT_BLUE_STAINED_GLASS);

        final Material foot;
        final Material body;
        final Material glow;
        final Material glass;

        Theme(Material foot, Material body, Material glow, Material glass) {
            this.foot = foot;
            this.body = body;
            this.glow = glow;
            this.glass = glass;
        }

        static Theme of(int rgb) {
            int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
            int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
            if (max < 90) return VOID;
            if (max - min < 45) return STEEL;
            if (b >= r && b >= g) return r > 100 ? VOID : FROST;
            if (g > r) return b > 150 ? FROST : NATURE;
            if (b > 120 && r > 150 && g < 150) return VOID;
            if (g > 160) return GOLD;
            return g > 70 ? FIRE : BLOOD;
        }
    }

    private static final int LIFE = 20;

    private final Consumer<Effect> field;
    private final Tags tags;
    private final Location at;
    private final Theme theme;

    private Burst(Consumer<Effect> field, Tags tags, Location at, Theme theme) {
        this.field = field;
        this.tags = tags;
        this.at = at;
        this.theme = theme;
    }

    /** yaw: where the performer looks, in degrees. */
    public static void spawn(Consumer<Effect> field, Tags tags, Location at, Signature look, float yaw,
                             double scale) {
        Burst b = new Burst(field, tags, at, Theme.of(look.colour()));
        double facing = Math.toRadians(yaw + 90);
        b.heart(scale);
        switch (look.shape()) {
            case CONE, FAN, WALL, LINE, CHEVRON, EYE, CRESCENT, ARCH -> b.fan(facing, scale);
            case VORTEX, HELIX, ORBIT, DOTS, WAVES -> b.spiral(scale);
            case RAIN, STAR, CROWN, GRID -> b.rain(scale);
            default -> b.ring(scale);
        }
    }

    private void add(Material material, int life, java.util.function.IntFunction<org.joml.Matrix4f> shape) {
        field.accept(Prop.plain(tags, at, material, life, shape));
    }

    /** Up fast, hold, sink away. */
    private static double pulse(int t, int life) {
        return t <= 0 || t >= life ? 0 : Math.min(1, t / 4.0) * Math.min(1, (life - t) / 6.0);
    }

    /** A flash of the theme above him: a spinning core in a glass shell. */
    private void heart(double scale) {
        add(theme.glow, 14, t -> {
            double s = .55 * scale * pulse(t, 14);
            return Prop.box(0, 3 * scale - s / 2, 0, s, s, s, t * .4, t * .25);
        });
        add(theme.glass, 14, t -> {
            double s = 1.1 * scale * pulse(t, 14);
            return Prop.box(0, 3 * scale - s / 2, 0, s, s, s, -t * .25, t * .15);
        });
    }

    /** One carved crystal: dark foot, coloured shaft, glowing tip, leaning away from the middle. */
    private void crystal(double x, double z, double yaw, double height, double width, int delay) {
        int life = LIFE + delay;
        Material[] kinds = {theme.foot, theme.body, theme.glow};
        double[] from = {0, .22, .82};
        double[] length = {.22, .6, .3};
        double[] wide = {1.7, 1, .55};
        for (int i = 0; i < 3; i++) {
            int n = i;
            add(kinds[i], life, t -> {
                double up = pulse(t - delay, LIFE);
                double w = width * wide[n] * up;
                return Prop.box(x, -.1 + height * from[n] * up, z, w, height * length[n] * up, w, yaw, 0);
            });
        }
    }

    private void ring(double scale) {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            double r = (2 + (i % 2) * .8) * scale;
            crystal(Math.cos(a) * r, Math.sin(a) * r, -a, (1.3 + (i % 3) * .55) * scale, .3 * scale, i % 2 * 2);
        }
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            add(i % 2 == 0 ? theme.body : theme.foot, 14, t -> {
                double out = 1 - Math.pow(1 - t / 14.0, 3);
                double r = (1 + 4.5 * out) * scale;
                double fade = pulse(t, 14);
                return Prop.box(Math.cos(a) * r, .02, Math.sin(a) * r, .25 * fade, .18 * fade, .9 * fade, -a, 0);
            });
        }
    }

    private void fan(double facing, double scale) {
        for (int row = 0; row < 4; row++) {
            for (int i = -1; i <= 1; i++) {
                double a = facing + i * (.28 + row * .03);
                double r = (1.8 + row * 1.25) * scale;
                crystal(Math.cos(a) * r, Math.sin(a) * r, -a, (.9 + row * .4) * scale, (.22 + row * .04) * scale,
                        row * 2);
            }
        }
    }

    private void spiral(double scale) {
        Material[] kinds = {theme.body, theme.glow, theme.foot, theme.glass};
        for (int i = 0; i < 22; i++) {
            int n = i;
            add(kinds[i % 4], LIFE + 4, t -> {
                double a = n * .75 + t * .28;
                double r = (2.6 - n * .07) * scale;
                double s = (.36 - n * .008) * scale * pulse(t - n / 4, LIFE);
                return Prop.box(Math.cos(a) * r, n * .17 * scale + t * .05, Math.sin(a) * r, s, s * 1.8, s, -a, .6);
            });
        }
    }

    private void rain(double scale) {
        Material[] kinds = {theme.body, theme.glow, theme.foot};
        for (int i = 0; i < 18; i++) {
            int n = i;
            add(kinds[i % 3], LIFE, t -> {
                double a = n * 2.4;
                double r = (.9 + (n % 6) * .55) * scale;
                double fall = Math.max(0, (4.5 + (n % 4) * .7) * scale - t * .45 * scale);
                double s = .28 * scale * pulse(t, LIFE);
                return Prop.box(Math.cos(a) * r, fall, Math.sin(a) * r, s, s * (fall > 0 ? 3 : .6), s, a, 0);
            });
        }
    }
}
