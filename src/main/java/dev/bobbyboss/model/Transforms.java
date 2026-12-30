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
}
