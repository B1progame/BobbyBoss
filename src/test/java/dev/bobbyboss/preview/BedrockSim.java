package dev.bobbyboss.preview;

import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.anim.Pose;
import dev.bobbyboss.core.model.BossModel;
import dev.bobbyboss.core.model.HorseModel;
import dev.bobbyboss.core.model.Variant;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What the Bedrock pack draws for one Java block display, computed the way the parts work: the Geyser
 * extension splits the rotation into degrees with R = Rx*Ry*Rz, the pack's bone chain applies them.
 * A Bedrock model file is mirrored in z against the world, and its animation rotations [a, b, c] turn
 * the world by Rx(a), Ry(-b) and Rz(-c). The signs below must be the ones in make_pack.py.
 */
public final class BedrockSim {
    /** rx, ry, rz as shipped in pack 1.0.0, which a real client showed with the neck leaning back. */
    public static final int[] OLD = {-1, -1, 1};
    /** rx, ry, rz of pack 1.1.0. */
    public static final int[] NOW = {1, -1, -1};

    private BedrockSim() {
    }

    /** Degrees with R = Rx*Ry*Rz, as BlockTransform.eulerXYZ of the extension. */
    static float[] eulerXYZ(Quaternionf q) {
        double n = Math.sqrt(q.x * q.x + q.y * q.y + q.z * q.z + q.w * q.w);
        double x = q.x / n, y = q.y / n, z = q.z / n, w = q.w / n;
        double m02 = 2 * (x * z + y * w);
        double rx, rz;
        double ry = Math.asin(Math.max(-1, Math.min(1, m02)));
        if (Math.abs(m02) < 0.9999999) {
            rx = Math.atan2(-2 * (y * z - x * w), 1 - 2 * (x * x + y * y));
            rz = Math.atan2(-2 * (x * y - z * w), 1 - 2 * (y * y + z * z));
        } else {
            rx = 0;
            rz = Math.atan2(2 * (x * y + z * w), 1 - 2 * (x * x + z * z));
        }
        return new float[] {(float) Math.toDegrees(rx), (float) Math.toDegrees(ry), (float) Math.toDegrees(rz)};
    }

    /** The world matrix of the unit block a Bedrock client draws for a display with this Java matrix. */
    public static Matrix4f bedrock(Matrix4f java, int[] signs) {
        Vector3f translation = java.getTranslation(new Vector3f());
        Vector3f scale = java.getScale(new Vector3f());
        Quaternionf rotation = java.getUnnormalizedRotation(new Quaternionf());
        float[] e = eulerXYZ(rotation);
        float a = signs[0] * e[0], b = signs[1] * e[1], c = signs[2] * e[2];
        return new Matrix4f().translation(translation)
                .rotateX((float) Math.toRadians(a))
                .rotateY((float) Math.toRadians(-b))
                .rotateZ((float) Math.toRadians(-c))
                .scale(scale);
    }

    /** Java, pack 1.0.0 and pack 1.1.0 side by side. Args: output folder. */
    public static void main(String[] args) throws Exception {
        BossModel model = HorseModel.create(Variant.ORIGINAL);
        Pose[] poses = {new Pose(), Clip.STAGGER.animation().sample(8),
                new Pose().rot("neck", 20, 35, 25).rot("head", -15, -30, 20).rot("tail", 40, -45, 30)
                        .rot("front_left", -40, 20, 30)};
        BufferedImage sheet = new BufferedImage(Review.SIZE * 3, Review.SIZE * poses.length, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        for (int row = 0; row < poses.length; row++) {
            Matrix4f[] matrices = model.pose(poses[row], true);
            for (int column = 0; column < 3; column++) {
                BufferedImage img = tile(model, matrices, column == 0 ? null : column == 1 ? OLD : NOW);
                Graphics2D t = img.createGraphics();
                t.setColor(Color.WHITE);
                t.drawString(new String[] {"Java", "Bedrock pack 1.0.0", "Bedrock pack 1.1.0"}[column], 6, 16);
                t.dispose();
                g.drawImage(img, column * Review.SIZE, row * Review.SIZE, null);
            }
        }
        g.dispose();
        new File(args[0]).mkdirs();
        ImageIO.write(sheet, "png", new File(args[0], "bedrock-rotation.png"));
    }

    private static BufferedImage tile(BossModel model, Matrix4f[] matrices, int[] signs) {
        BufferedImage img = new BufferedImage(Review.SIZE, Review.SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x3F5A2E));
        g.fillRect(0, 0, Review.SIZE, Review.SIZE);
        g.dispose();
        float scale = Review.SIZE / 56f;
        // seen from his left, facing screen right like the client screenshot
        Matrix4f view = new Matrix4f().rotateX(.1f).rotateY((float) Math.toRadians(90)).translate(0, -18, 0);
        float[] depth = new float[Review.SIZE * Review.SIZE];
        Arrays.fill(depth, Float.MAX_VALUE);
        for (int i = 0; i < matrices.length; i++) {
            Matrix4f m = signs == null ? matrices[i] : bedrock(matrices[i], signs);
            Review.box(img, depth, view, m, colour(model.cubes().get(i).material()), scale);
        }
        return img;
    }

    private static int colour(String material) {
        if (material.contains("GOLD") || material.contains("YELLOW")) return 0xF6D03D;
        if (material.contains("BLACK")) return 0x15161A;
        if (material.contains("BROWN") || material.contains("OAK")) return 0x724829;
        if (material.contains("WHITE") || material.contains("LANTERN")) return 0xE8E8E8;
        return 0x8A8A8A;
    }
}
