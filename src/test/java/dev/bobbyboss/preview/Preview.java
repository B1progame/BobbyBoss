package dev.bobbyboss.preview;

import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.anim.Pose;
import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.model.BossModel;
import dev.bobbyboss.core.model.Cube;
import dev.bobbyboss.core.model.HorseModel;
import dev.bobbyboss.core.model.Variant;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.Map;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Software z-buffer renderer with approximate flat block colours. Not Minecraft's renderer. */
public final class Preview {
    private static final Map<String, Integer> COLORS = Map.ofEntries(
            Map.entry("BROWN_WOOL", 0x724829), Map.entry("BROWN_TERRACOTTA", 0x4D3324), Map.entry("DARK_OAK_PLANKS", 0x432B14), Map.entry("BROWN_CONCRETE", 0x603C20),
            Map.entry("BLACK_TERRACOTTA", 0x251710), Map.entry("BLACK_WOOL", 0x15161A),
            Map.entry("BLACK_CONCRETE", 0x080A0F), Map.entry("GOLD_BLOCK", 0xF6D03D),
            Map.entry("RAW_GOLD_BLOCK", 0xDDA92E), Map.entry("YELLOW_WOOL", 0xF9C628),
            Map.entry("SPRUCE_PLANKS", 0x735531), Map.entry("LIGHT_GRAY_CONCRETE", 0x7D7D73),
            Map.entry("WHITE_CONCRETE", 0xCFD5D6), Map.entry("PURPLE_CONCRETE", 0x64209C),
            Map.entry("NETHERITE_BLOCK", 0x423D3F), Map.entry("SEA_LANTERN", 0xACC7BE));
    private static final int[][] FACES = {
            {0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        out.mkdirs();
        BossModel model = HorseModel.create(Variant.ORIGINAL);
        sheet(new File(out, "bobby-angles.png"), 3, 2, 520,
                tile("reference angle", model, new Pose(), 40, 14),
                tile("front", model, new Pose(), 0, 8), tile("left side", model, new Pose(), 90, 5),
                tile("rear", model, new Pose(), 180, 12), tile("rear three-quarter", model, new Pose(), 145, 18),
                tile("top", model, new Pose(), 90, 80));
        sheet(new File(out, "bobby-slam.png"), 4, 2, 400, frames(model, Clip.SLAM, 0, 7, 22, 31, 36, 40, 46, 58));
        sheet(new File(out, "bobby-gallop.png"), 4, 2, 400, frames(model, Clip.GALLOP, 0, 1, 3, 4, 6, 7, 8, 10));
        sheet(new File(out, "bobby-death.png"), 4, 2, 400, frames(model, Clip.DEATH, 0, 14, 30, 48, 56, 68, 74, 80));
        sheet(new File(out, "bobby-attacks.png"), 4, 2, 400,
                clipTile(model, Clip.CHARGE_WINDUP, 13), clipTile(model, Clip.CHARGE, 3),
                clipTile(model, Clip.KICK, 12), clipTile(model, Clip.KICK, 18),
                clipTile(model, Clip.SUMMON, 40), clipTile(model, Clip.JUMP, 24),
                clipTile(model, Clip.STAGGER, 8), clipTile(model, Clip.ENRAGE, 28));
        sheet(new File(out, "bobby-new-moves.png"), 4, 2, 400,
                clipTile(model, Clip.SPIN, 0), clipTile(model, Clip.SPIN, 6),
                clipTile(model, Clip.NEIGH, 26), clipTile(model, Clip.NEIGH, 40),
                clipTile(model, Clip.SIDE_HOP, 7), clipTile(model, Clip.SIDE_HOP, 12),
                clipTile(model, Clip.BACKSTEP, 7), clipTile(model, Clip.BACKSTEP, 12));
        BufferedImage[] elites = new BufferedImage[4];
        for (int i = 0; i < 4; i++) {
            Variant v = Variant.values()[i + 1];
            elites[i] = tile(v.name(), HorseModel.create(v).reduced(1, 70), new Pose(), 40, 14);
        }
        sheet(new File(out, "bobby-elites.png"), 4, 1, 400, elites);
        AttackType[] attacks = AttackType.values();
        BufferedImage[] signed = new BufferedImage[attacks.length];
        for (int i = 0; i < attacks.length; i++) {
            var look = dev.bobbyboss.core.anim.Signature.of(attacks[i]);
            signed[i] = tile(attacks[i].key(), model, look.flourish().sample(look.hit()), 60, 10);
        }
        sheet(new File(out, "bobby-signatures.png"), 10, (attacks.length + 9) / 10, 220, signed);
        System.out.println("cubes: " + model.cubes().size() + " -> " + out);
    }

    private static BufferedImage[] frames(BossModel m, Clip c, int... ticks) {
        return Arrays.stream(ticks).mapToObj(t -> clipTile(m, c, t)).toArray(BufferedImage[]::new);
    }

    private static BufferedImage clipTile(BossModel m, Clip c, int tick) {
        return tile(c.name() + " t=" + tick, m, c.animation().sample(tick), 75, 8);
    }

    private static void sheet(File file, int cols, int rows, int size, BufferedImage... tiles) throws Exception {
        BufferedImage img = new BufferedImage(cols * size, rows * size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        for (int i = 0; i < tiles.length; i++) {
            g.drawImage(tiles[i], (i % cols) * size, (i / cols) * size, size, size, null);
        }
        g.dispose();
        ImageIO.write(img, "png", file);
    }

    private static BufferedImage tile(String label, BossModel model, Pose pose, double yaw, double pitch) {
        int size = 600;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        float[] depth = new float[size * size];
        Arrays.fill(depth, Float.MAX_VALUE);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) img.setRGB(x, y, 0x8FA8C8);
        }
        Matrix4f view = new Matrix4f().rotateX((float) Math.toRadians(pitch))
                .rotateY((float) Math.toRadians(-yaw)).translate(0, -18, -4);
        Matrix4f[] parts = model.pose(pose, true);
        // ground slab for reference
        raster(img, depth, view, new Matrix4f().translate(-16, -1, -16).scale(32, 1, 40), 0x5E8A3C);
        for (int i = 0; i < parts.length; i++) {
            Cube c = model.cubes().get(i);
            raster(img, depth, view, parts[i], COLORS.get(c.material()));
        }
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        g.drawString(label, 14, 34);
        g.dispose();
        return img;
    }

    private static void raster(BufferedImage img, float[] depth, Matrix4f view, Matrix4f part, int color) {
        int size = img.getWidth();
        Vector3f[] p = new Vector3f[8];
        for (int k = 0; k < 8; k++) {
            p[k] = view.transformPosition(part.transformPosition(new Vector3f((k >> 2) & 1, (k >> 1) & 1, k & 1)));
        }
        for (int[] f : FACES) {
            Vector3f n = new Vector3f(p[f[1]]).sub(p[f[0]]).cross(new Vector3f(p[f[3]]).sub(p[f[0]])).normalize();
            double light = .5 + .5 * Math.abs(n.dot(new Vector3f(.35f, .65f, .67f).normalize()));
            int r = (int) (((color >> 16) & 255) * light);
            int gr = (int) (((color >> 8) & 255) * light);
            int b = (int) ((color & 255) * light);
            int rgb = r << 16 | gr << 8 | b;
            triangle(img, depth, size, p[f[0]], p[f[1]], p[f[2]], rgb);
            triangle(img, depth, size, p[f[0]], p[f[2]], p[f[3]], rgb);
        }
    }

    private static void triangle(BufferedImage img, float[] depth, int size, Vector3f a, Vector3f b, Vector3f c, int rgb) {
        float[][] s = new float[3][];
        Vector3f[] v = {a, b, c};
        for (int i = 0; i < 3; i++) {
            float dist = 110 - v[i].z;
            float scale = 1350f / dist;
            s[i] = new float[] {size / 2f + v[i].x * scale, size / 2f - v[i].y * scale, dist};
        }
        float area = (s[1][0] - s[0][0]) * (s[2][1] - s[0][1]) - (s[2][0] - s[0][0]) * (s[1][1] - s[0][1]);
        if (Math.abs(area) < 1e-6) return;
        int minX = (int) Math.max(0, Math.min(s[0][0], Math.min(s[1][0], s[2][0])));
        int maxX = (int) Math.min(size - 1, Math.ceil(Math.max(s[0][0], Math.max(s[1][0], s[2][0]))));
        int minY = (int) Math.max(0, Math.min(s[0][1], Math.min(s[1][1], s[2][1])));
        int maxY = (int) Math.min(size - 1, Math.ceil(Math.max(s[0][1], Math.max(s[1][1], s[2][1]))));
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                float px = x + .5f;
                float py = y + .5f;
                float w0 = ((s[1][0] - px) * (s[2][1] - py) - (s[2][0] - px) * (s[1][1] - py)) / area;
                float w1 = ((s[2][0] - px) * (s[0][1] - py) - (s[0][0] - px) * (s[2][1] - py)) / area;
                float w2 = 1 - w0 - w1;
                if (w0 < 0 || w1 < 0 || w2 < 0) continue;
                float z = 1 / (w0 / s[0][2] + w1 / s[1][2] + w2 / s[2][2]);
                if (z < depth[y * size + x]) {
                    depth[y * size + x] = z;
                    img.setRGB(x, y, rgb);
                }
            }
        }
    }
}
