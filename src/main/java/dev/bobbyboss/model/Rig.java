package dev.bobbyboss.model;

import dev.bobbyboss.core.anim.Pose;
import dev.bobbyboss.core.model.BossModel;
import dev.bobbyboss.core.model.Cube;
import dev.bobbyboss.util.Tags;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.joml.Matrix4f;

/**
 * The block displays of one model. Every display sits at the model origin with no rotation of its
 * own; its matrix carries yaw, scale and pose, and the client interpolates between updates.
 */
public final class Rig {
    private static final int INTERPOLATION = 2;

    private final BossModel model;
    private final float scale;
    private final List<BlockDisplay> parts = new ArrayList<>();
    private final Matrix4f[] last;
    private final String material;
    private Location at;

    /** material overrides every block (afterimages); null keeps the model's palette. */
    public Rig(Tags tags, Location origin, BossModel model, float scale, String material) {
        this.model = model;
        this.scale = scale;
        this.material = material;
        this.at = flat(origin);
        this.last = new Matrix4f[model.cubes().size()];
        for (Cube cube : model.cubes()) {
            var data = block(material != null ? material : cube.material()).createBlockData();
            parts.add(at.getWorld().spawn(at, BlockDisplay.class, d -> {
                tags.mark(d);
                d.setBlock(data);
                d.setTransformationMatrix(new Matrix4f().scale(0));
                d.setTeleportDuration(INTERPOLATION);
                d.setInterpolationDuration(INTERPOLATION);
                d.setViewRange(2f);
                // generous culling box: parts are offset far from the entity position
                d.setDisplayWidth(8 * scale);
                d.setDisplayHeight(6 * scale);
            }));
        }
    }

    private static Material block(String name) {
        Material m = Material.matchMaterial(name);
        return m != null && m.isBlock() ? m : Material.BROWN_TERRACOTTA;
    }

    private static Location flat(Location l) {
        Location out = l.clone();
        out.setYaw(0);
        out.setPitch(0);
        return out;
    }

    /** reveal below 1 assembles the model from the ground up. */
    public void render(Location origin, float yaw, Pose pose, float reveal) {
        Location target = flat(origin);
        boolean moved = !target.equals(at);
        at = target;
        Matrix4f[] matrices = model.pose(pose, true);
        Matrix4f base = new Matrix4f().rotateY((float) Math.toRadians(-yaw)).scale(scale / 16f);
        for (int i = 0; i < parts.size(); i++) {
            BlockDisplay d = parts.get(i);
            if (!d.isValid()) continue;
            if (moved) d.teleport(at);
            Matrix4f m = new Matrix4f(base).mul(matrices[i]);
            if (reveal < 1) {
                float height = m.getTranslation(new org.joml.Vector3f()).y / (3f * scale);
                if (height > reveal * 1.3f) m = new Matrix4f().scale(0);
            }
            if (last[i] != null && last[i].equals(m, 1e-4f)) continue;
            last[i] = m;
            d.setInterpolationDelay(0);
            d.setTransformation(Transforms.of(m));
        }
    }

    public void enrage() {
        if (material != null) return;
        for (int i = 0; i < parts.size(); i++) {
            if (model.cubes().get(i).accent() && parts.get(i).isValid()) {
                parts.get(i).setBlock(Material.SHROOMLIGHT.createBlockData());
            }
        }
    }

    public int size() {
        return parts.size();
    }

    public boolean intact() {
        return parts.stream().allMatch(BlockDisplay::isValid);
    }

    public void remove() {
        parts.forEach(BlockDisplay::remove);
        parts.clear();
    }
}
