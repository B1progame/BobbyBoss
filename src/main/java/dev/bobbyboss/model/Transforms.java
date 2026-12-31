package dev.bobbyboss.model;

import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Splits a rotate-and-scale matrix into explicit translation, rotation and scale. Handing raw
 * matrices to the client makes it guess (SVD), which can spin parts during interpolation.
 */
public final class Transforms {
    private Transforms() {
    }

    public static Transformation of(Matrix4f m) {
        Vector3f scale = m.getScale(new Vector3f());
        Quaternionf rotation = new Quaternionf();
        if (scale.x > 1e-5f && scale.y > 1e-5f && scale.z > 1e-5f) m.getUnnormalizedRotation(rotation);
        return new Transformation(m.getTranslation(new Vector3f()), rotation, scale, new Quaternionf());
    }

    /**
     * Sends a new shape only if it differs. Restarting the interpolation of an unchanged shape makes the
     * client replay the last movement over and over, which looks like bouncing.
     */
    public static void apply(org.bukkit.entity.Display display, org.bukkit.util.Transformation next) {
        if (display.getTransformation().equals(next)) return;
        display.setInterpolationDelay(0);
        display.setTransformation(next);
    }
}
