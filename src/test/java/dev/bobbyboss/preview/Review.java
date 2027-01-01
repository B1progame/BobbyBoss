package dev.bobbyboss.preview;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Contact sheets from attacks recorded on the test server: every block display and particle call of an
 * attack, tick by tick, with the players standing around it (blue, red on the tick they are hit).
 * A software renderer with flat colours, not Minecraft. Args: recordings folder, output folder.
 */
public final class Review {
    static final int SIZE = 320;
    private static final Map<String, Integer> BLOCKS = Map.ofEntries(Map.entry("BROWN_WOOL", 0x724829),
            Map.entry("BROWN_TERRACOTTA", 0x4D3324), Map.entry("DARK_OAK_PLANKS", 0x432B14), Map.entry("BROWN_CONCRETE", 0x603C20),
            Map.entry("BLACK_TERRACOTTA", 0x251710), Map.entry("BLACK_WOOL", 0x15161A), Map.entry("BLACK_CONCRETE", 0x080A0F),
            Map.entry("GOLD_BLOCK", 0xF6D03D), Map.entry("OBSIDIAN", 0x15101F), Map.entry("PACKED_ICE", 0x8DB4F0), Map.entry("SMOOTH_STONE", 0x9E9E9E), Map.entry("MOSS_BLOCK", 0x5E8F2E), Map.entry("PURPUR_BLOCK", 0xA97BA9), Map.entry("BLACKSTONE", 0x2E2A31), Map.entry("CRYING_OBSIDIAN", 0x3B1670), Map.entry("GILDED_BLACKSTONE", 0x6B5426), Map.entry("RAW_GOLD_BLOCK", 0xDDA92E), Map.entry("YELLOW_WOOL", 0xF9C628),
            Map.entry("SPRUCE_PLANKS", 0x735531), Map.entry("LIGHT_GRAY_CONCRETE", 0x7D7D73), Map.entry("WHITE_CONCRETE", 0xCFD5D6),
            Map.entry("PURPLE_CONCRETE", 0x64209C), Map.entry("NETHERITE_BLOCK", 0x423D3F), Map.entry("SEA_LANTERN", 0xACC7BE),
            Map.entry("MAGMA_BLOCK", 0xB0471F), Map.entry("SHROOMLIGHT", 0xF29A48), Map.entry("REDSTONE_BLOCK", 0xAF1805),
            Map.entry("PURPLE_STAINED_GLASS", 0x9B4FC4), Map.entry("WHITE_STAINED_GLASS", 0xF0F0F0),
            Map.entry("LIGHT_BLUE_STAINED_GLASS", 0x7FB4E8), Map.entry("YELLOW_STAINED_GLASS", 0xF0E060),
            Map.entry("HAY_BLOCK", 0xC9A824), Map.entry("DIRT", 0x866043), Map.entry("DEEPSLATE", 0x505052));
    private static final Map<String, Integer> PARTICLES = Map.ofEntries(Map.entry("FLAME", 0xFF8C1A), Map.entry("CLOUD", 0xEFEFEF),
            Map.entry("CRIT", 0xC9B184), Map.entry("END_ROD", 0xFFFFFF), Map.entry("ELECTRIC_SPARK", 0xBDEBFF),
            Map.entry("LARGE_SMOKE", 0x3A3A3A), Map.entry("SMOKE", 0x3A3A3A), Map.entry("CAMPFIRE_COSY_SMOKE", 0xAAAAAA),
            Map.entry("WHITE_ASH", 0xBBBBBB), Map.entry("EXPLOSION", 0xF5F5F5), Map.entry("EXPLOSION_EMITTER", 0xFFFFFF),
            Map.entry("SWEEP_ATTACK", 0xE8E8E8), Map.entry("POOF", 0xDDDDDD), Map.entry("SOUL", 0x6FD6D6),
            Map.entry("SOUL_FIRE_FLAME", 0x35E0E0), Map.entry("WITCH", 0xA23BD8), Map.entry("REVERSE_PORTAL", 0x8A2BE2),
            Map.entry("PORTAL", 0x8A2BE2), Map.entry("HAPPY_VILLAGER", 0x50E050), Map.entry("WAX_ON", 0xFFB030),
            Map.entry("NOTE", 0x40E0A0), Map.entry("DUST_PLUME", 0x9A8A7A), Map.entry("GLOW", 0x60F0D0),
            Map.entry("FIREWORK", 0xFFFFE0), Map.entry("SMALL_GUST", 0xCFE8FF), Map.entry("DAMAGE_INDICATOR", 0x8B0000),
            Map.entry("SCULK_CHARGE_POP", 0x20B0C0), Map.entry("LAVA", 0xFF6000), Map.entry("BLOCK", 0x8A6A45),
            Map.entry("ENCHANTED_HIT", 0x55AAFF), Map.entry("ANGRY_VILLAGER", 0xCC3030), Map.entry("SONIC_BOOM", 0x80E0E0));

    private record Block(int colour, Matrix4f matrix) {
    }

    private record Dot(int colour, float x, float y, float z, int count, float spread, float size) {
    }

    private record Person(float x, float y, float z, boolean hit) {
    }

    private static final class Frame {
        final List<Block> blocks = new ArrayList<>();
        final List<Dot> dots = new ArrayList<>();
        final List<Person> people = new ArrayList<>();
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args[1]);
        out.mkdirs();
        File[] files = new File(args[0]).listFiles((d, n) -> n.endsWith(".txt"));
        Arrays.sort(files);
        List<BufferedImage> rows = new ArrayList<>();
        for (File file : files) {
            List<Frame> frames = read(file);
            String name = file.getName().replace(".txt", "").toLowerCase(java.util.Locale.ROOT);
            BufferedImage row = row(name, frames);
            ImageIO.write(row, "png", new File(out, name + ".png"));
            rows.add(row);
        }
        for (int i = 0; i < rows.size(); i += 8) {
            List<BufferedImage> part = rows.subList(i, Math.min(rows.size(), i + 8));
            BufferedImage sheet = new BufferedImage(part.getFirst().getWidth(), SIZE * part.size(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = sheet.createGraphics();
            for (int k = 0; k < part.size(); k++) g.drawImage(part.get(k), 0, k * SIZE, null);
            g.dispose();
            ImageIO.write(sheet, "png", new File(out, String.format("_overview-%02d.png", i / 8 + 1)));
        }
        System.out.println(files.length + " attacks -> " + out);
    }

    private static List<Frame> read(File file) throws Exception {
        List<Frame> frames = new ArrayList<>();
        Frame f = null;
        for (String line : Files.readAllLines(file.toPath())) {
            String[] s = line.split(" ");
            switch (s[0]) {
                case "T" -> frames.add(f = new Frame());
                case "D" -> {
                    float[] v = new float[12];
                    for (int i = 0; i < 12; i++) v[i] = Float.parseFloat(s[2 + i]);
                    f.blocks.add(new Block(BLOCKS.getOrDefault(s[1], 0x909090), new Matrix4f(v[0], v[1], v[2], 0,
                            v[3], v[4], v[5], 0, v[6], v[7], v[8], 0, v[9], v[10], v[11], 1)));
                }
                case "F" -> f.people.add(new Person(Float.parseFloat(s[1]), Float.parseFloat(s[2]), Float.parseFloat(s[3]),
                        s[4].equals("1")));
                case "P" -> {
                    int colour = s[1].equals("DUST") ? Integer.parseInt(s[2]) : PARTICLES.getOrDefault(s[1], 0xFF00FF);
                    f.dots.add(new Dot(colour, Float.parseFloat(s[3]), Float.parseFloat(s[4]), Float.parseFloat(s[5]),
                            Integer.parseInt(s[6]), Float.parseFloat(s[7]), Float.parseFloat(s[8])));
                }
                default -> {
                }
            }
        }
        return frames;
    }

    private static BufferedImage row(String name, List<Frame> frames) {
        int impact = -1;
        for (int t = 6; t < frames.size() && impact < 0; t++) {
            if (frames.get(t).people.stream().anyMatch(Person::hit)) impact = t;
        }
        boolean harmless = impact < 0;
        if (harmless) impact = Math.min(30, frames.size() - 1);
        Vector3f performer = new Vector3f();
        List<Dot> first = frames.size() > 1 ? frames.get(0).dots : List.of();
        for (Dot d : first) performer.add(d.x, 0, d.z);
        if (!first.isEmpty()) performer.div(first.size());
        if (name.equals("ritual")) {
            return strip(frames, "ritual", new int[] {30, 55, 90, 125, 160, 188, 196, 214, 228, 250}, 2, 27, 30, 20);
        }
        if (name.equals("drop")) {
            return strip(frames, "drop", new int[] {14, 30, 48, 66, 100, 116, 130, 170, 205, 230}, 2, 13, 30, 18);
        }
        BufferedImage[] tiles = {
                tile(frames, 4, performer, 9, 55, 12, "start"),
                tile(frames, impact / 2, performer, 9, 55, 12, "wind-up"),
                tile(frames, Math.max(0, impact - 4), new Vector3f(), 30, 0, 89, "warning, from above"),
                tile(frames, impact, performer, 9, 55, 12, "strike"),
                tile(frames, impact, new Vector3f(), 26, 35, 32, harmless ? "strike (nobody hit)" : "strike, wide"),
                tile(frames, impact + 8, new Vector3f(), 26, 35, 32, "after"),
                tile(frames, impact + 20, new Vector3f(), 26, 35, 32, "after")};
        BufferedImage row = new BufferedImage(SIZE * tiles.length, SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = row.createGraphics();
        for (int i = 0; i < tiles.length; i++) g.drawImage(tiles[i], i * SIZE, 0, null);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        g.drawString(name, 6, SIZE - 8);
        g.dispose();
        return row;
    }

    /** A long effect as a film strip, two rows of five. */
    private static BufferedImage strip(List<Frame> frames, String name, int[] ticks, float height, float blocks,
                                       double yaw, double pitch) {
        BufferedImage sheet = new BufferedImage(SIZE * 5, SIZE * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        for (int i = 0; i < ticks.length; i++) {
            g.drawImage(tile(frames, ticks[i], new Vector3f(0, height, 0), blocks, yaw, pitch, name),
                    i % 5 * SIZE, i / 5 * SIZE, null);
        }
        g.dispose();
        return sheet;
    }

    private static BufferedImage tile(List<Frame> frames, int t, Vector3f centre, float blocks, double yaw, double pitch,
                                      String label) {
        BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x3F5A2E));
        g.fillRect(0, 0, SIZE, SIZE);
        t = Math.max(0, Math.min(frames.size() - 1, t));
        float scale = SIZE / blocks;
        Matrix4f view = new Matrix4f().rotateX((float) Math.toRadians(pitch)).rotateY((float) Math.toRadians(-yaw))
                .translate(-centre.x, -1.6f, -centre.z);
        float[] depth = new float[SIZE * SIZE];
        Arrays.fill(depth, Float.MAX_VALUE);
        if (!frames.isEmpty()) {
            Frame f = frames.get(t);
            for (Block b : f.blocks) box(img, depth, view, b.matrix, b.colour, scale);
            for (Person p : f.people) {
                box(img, depth, view, new Matrix4f().translation(p.x - .3f, p.y, p.z - .3f).scale(.6f, 1.8f, .6f),
                        p.hit ? 0xFF2020 : 0x3060FF, scale);
            }
            Random random = new Random(7);
            // particles linger a few ticks on a client; older ones are drawn smaller
            for (int age = 3; age >= 0; age--) {
                if (t - age < 0) continue;
                for (Dot d : frames.get(t - age).dots) {
                    for (int i = 0; i < Math.min(d.count, 24); i++) {
                        Vector3f v = view.transformPosition(new Vector3f(
                                d.x + (float) random.nextGaussian() * d.spread,
                                d.y + (float) random.nextGaussian() * d.spread,
                                d.z + (float) random.nextGaussian() * d.spread));
                        int px = (int) (SIZE / 2f + v.x * scale);
                        int py = (int) (SIZE / 2f - v.y * scale);
                        int r = Math.max(2, Math.round(d.size * .09f * scale * (1 - age * .18f)));
                        g.setColor(new Color(d.colour));
                        g.fillRect(px - r / 2, py - r / 2, r, r);
                    }
                }
            }
        }
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        g.drawString(label + "  t=" + t, 6, 16);
        g.setColor(Color.BLACK);
        g.drawRect(0, 0, SIZE - 1, SIZE - 1);
        g.dispose();
        return img;
    }

    private static final int[][] FACES = {
            {0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

    static void box(BufferedImage img, float[] depth, Matrix4f view, Matrix4f model, int colour, float scale) {
        Vector3f[] c = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            Vector3f v = view.transformPosition(model.transformPosition(new Vector3f(i >> 2 & 1, i >> 1 & 1, i & 1)));
            c[i] = new Vector3f(SIZE / 2f + v.x * scale, SIZE / 2f - v.y * scale, -v.z);
        }
        for (int[] face : FACES) {
            Vector3f normal = new Vector3f(c[face[1]]).sub(c[face[0]]).cross(new Vector3f(c[face[3]]).sub(c[face[0]]));
            float light = normal.lengthSquared() == 0 ? 1 : .55f + .45f * Math.abs(normal.normalize().z);
            int rgb = (int) ((colour >> 16 & 255) * light) << 16 | (int) ((colour >> 8 & 255) * light) << 8
                    | (int) ((colour & 255) * light);
            triangle(img, depth, c[face[0]], c[face[1]], c[face[2]], rgb);
            triangle(img, depth, c[face[0]], c[face[2]], c[face[3]], rgb);
        }
    }

    private static void triangle(BufferedImage img, float[] depth, Vector3f a, Vector3f b, Vector3f c, int rgb) {
        int minX = (int) Math.max(0, Math.min(a.x, Math.min(b.x, c.x)));
        int maxX = (int) Math.min(SIZE - 1, Math.ceil(Math.max(a.x, Math.max(b.x, c.x))));
        int minY = (int) Math.max(0, Math.min(a.y, Math.min(b.y, c.y)));
        int maxY = (int) Math.min(SIZE - 1, Math.ceil(Math.max(a.y, Math.max(b.y, c.y))));
        float area = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x);
        if (Math.abs(area) < 1e-6) return;
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                float u = ((b.x - x) * (c.y - y) - (b.y - y) * (c.x - x)) / area;
                float v = ((c.x - x) * (a.y - y) - (c.y - y) * (a.x - x)) / area;
                float w = 1 - u - v;
                if (u < 0 || v < 0 || w < 0) continue;
                float z = u * a.z + v * b.z + w * c.z;
                if (z >= depth[y * SIZE + x]) continue;
                depth[y * SIZE + x] = z;
                img.setRGB(x, y, rgb);
            }
        }
    }
}
