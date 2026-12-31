package me.geyserextensionists.geyserdisplayentity.blocks;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class BlockTransformTest {

    static double[][] quatMatrix(double x, double y, double z, double w) {
        double n = Math.sqrt(x * x + y * y + z * z + w * w);
        x /= n; y /= n; z /= n; w /= n;
        return new double[][]{
                {1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)},
                {2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)},
                {2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)}};
    }

    static double[][] mul(double[][] a, double[][] b) {
        double[][] c = new double[3][3];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) for (int k = 0; k < 3; k++) c[i][j] += a[i][k] * b[k][j];
        return c;
    }

    static double[][] rot(int axis, double deg) {
        double r = Math.toRadians(deg), c = Math.cos(r), s = Math.sin(r);
        return switch (axis) {
            case 0 -> new double[][]{{1, 0, 0}, {0, c, -s}, {0, s, c}};
            case 1 -> new double[][]{{c, 0, s}, {0, 1, 0}, {-s, 0, c}};
            default -> new double[][]{{c, -s, 0}, {s, c, 0}, {0, 0, 1}};
        };
    }

    static void assertSameRotation(float qx, float qy, float qz, float qw) {
        float[] e = BlockTransform.eulerXYZ(qx, qy, qz, qw);
        double[][] rebuilt = mul(mul(rot(0, e[0]), rot(1, e[1])), rot(2, e[2]));
        double[][] expected = quatMatrix(qx, qy, qz, qw);
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                assertEquals(expected[i][j], rebuilt[i][j], 1e-4, "m" + i + j + " for " + qx + "," + qy + "," + qz + "," + qw);
        for (float a : e) assertTrue(a >= -180 && a <= 180);
    }

    @Test
    void identity_is_zero() {
        assertArrayEquals(new float[]{0, 0, 0}, BlockTransform.eulerXYZ(0, 0, 0, 1), 1e-6f);
    }

    @Test
    void single_axis() {
        float s = (float) Math.sin(Math.toRadians(22.5)), c = (float) Math.cos(Math.toRadians(22.5));
        assertArrayEquals(new float[]{45, 0, 0}, BlockTransform.eulerXYZ(s, 0, 0, c), 1e-3f);
        assertArrayEquals(new float[]{0, 45, 0}, BlockTransform.eulerXYZ(0, s, 0, c), 1e-3f);
        assertArrayEquals(new float[]{0, 0, 45}, BlockTransform.eulerXYZ(0, 0, s, c), 1e-3f);
    }

    @Test
    void random_roundtrip() {
        Random r = new Random(42);
        for (int i = 0; i < 1000; i++) {
            assertSameRotation((float) r.nextGaussian(), (float) r.nextGaussian(), (float) r.nextGaussian(), (float) r.nextGaussian());
        }
    }

    @Test
    void gimbal_lock_defined() {
        float h = (float) Math.sqrt(0.5);
        float[] e = BlockTransform.eulerXYZ(0, h, 0, h); // 90 about Y
        assertEquals(0, e[0], 1e-6f);
        assertEquals(90, e[1], 1e-3f);
        assertSameRotation(0, h, 0, h);
        assertSameRotation(0.5f, 0.5f, -0.5f, 0.5f);
    }

    @Test
    void scale_is_ignored() {
        assertArrayEquals(BlockTransform.eulerXYZ(0, 0, 0.3826834f, 0.9238795f),
                BlockTransform.eulerXYZ(0, 0, 0.7653668f, 1.847759f), 1e-3f);
    }
}
