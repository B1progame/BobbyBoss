package me.geyserextensionists.geyserdisplayentity.blocks;

public final class BlockTransform {

    private BlockTransform() {}

    /**
     * Degrees [x, y, z] with R(q) = Rx(x) * Ry(y) * Rz(z), each in -180..180.
     * At gimbal lock (y = +-90) x is 0 and z carries the whole turn.
     * The quaternion does not need to be normalized.
     */
    public static float[] eulerXYZ(float qx, float qy, float qz, float qw) {
        double n = Math.sqrt(qx * qx + qy * qy + qz * qz + qw * qw);
        if (n == 0) return new float[]{0, 0, 0};
        double x = qx / n, y = qy / n, z = qz / n, w = qw / n;

        double m00 = 1 - 2 * (y * y + z * z);
        double m01 = 2 * (x * y - z * w);
        double m02 = 2 * (x * z + y * w);
        double m10 = 2 * (x * y + z * w);
        double m11 = 1 - 2 * (x * x + z * z);
        double m12 = 2 * (y * z - x * w);
        double m22 = 1 - 2 * (x * x + y * y);

        double ry = Math.asin(Math.max(-1, Math.min(1, m02)));
        double rx, rz;
        if (Math.abs(m02) < 0.9999999) {
            rx = Math.atan2(-m12, m22);
            rz = Math.atan2(-m01, m00);
        } else {
            rx = 0;
            rz = Math.atan2(m10, m11);
        }
        return new float[]{wrap(Math.toDegrees(rx)), wrap(Math.toDegrees(ry)), wrap(Math.toDegrees(rz))};
    }

    static float wrap(double deg) {
        double d = deg % 360;
        if (d > 180) d -= 360;
        if (d < -180) d += 360;
        return (float) d;
    }
}
