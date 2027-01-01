package dev.bobbyboss.vfx;

import dev.bobbyboss.model.Transforms;
import dev.bobbyboss.util.Tags;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.joml.Matrix4f;

/**
 * One short-lived block whose shape is a function of its age. Solid chunks and columns get extra pieces
 * that follow them (spikes, collars and a tip), so an effect never looks like one bare cube.
 */
public final class Prop implements Effect {
    private final BlockDisplay display;
    private final IntFunction<Matrix4f> shape;
    private final int life;
    private final Location origin;
    private int age;
    /** How many extra pieces may exist at once, so a busy fight stays light. */
    private static final int BUDGET = 150;
    private static int detailed;
    private final List<BlockDisplay> extra = new ArrayList<>();
    private final List<Matrix4f> local = new ArrayList<>();

    public Prop(Tags tags, Location origin, Material material, int life, IntFunction<Matrix4f> shape) {
        this(tags, origin, material, life, shape, true);
        detail(tags, material);
    }

    /** A block exactly as given, for shapes that are already built from several pieces. */
    public static Prop plain(Tags tags, Location origin, Material material, int life, IntFunction<Matrix4f> shape) {
        return new Prop(tags, origin, material, life, shape, false);
    }

    private Prop(Tags tags, Location origin, Material material, int life, IntFunction<Matrix4f> shape,
                 boolean unused) {
        this.shape = shape;
        this.life = life;
        Location at = origin.clone();
        at.setYaw(0);
        at.setPitch(0);
        this.origin = at;
        this.display = block(tags, at, material, shape.apply(0));
    }

    private static BlockDisplay block(Tags tags, Location at, Material material, Matrix4f first) {
        return at.getWorld().spawn(at, BlockDisplay.class, d -> {
            tags.mark(d);
            d.setBlock(material.createBlockData());
            d.setTransformation(Transforms.of(first));
            d.setInterpolationDuration(2);
            d.setViewRange(2f);
            d.setDisplayWidth(48);
            d.setDisplayHeight(40);
        });
    }

    private void detail(Tags tags, Material material) {
        if (material.name().contains("GLASS")) return;
        org.joml.Vector3f size = new org.joml.Vector3f();
        int span = Math.min(life, 60);
        for (int t : new int[] {0, span / 3, span / 2, span * 2 / 3}) {
            size.max(shape.apply(t).getScale(new org.joml.Vector3f()));
        }
        float wide = Math.max(size.x, size.z);
        float small = Math.min(size.y, Math.min(size.x, size.z));
        Material accent = switch (material) {
            case GOLD_BLOCK -> Material.BLACK_CONCRETE;
            case BLACKSTONE, BASALT, BLACK_CONCRETE -> Material.GILDED_BLACKSTONE;
            case MAGMA_BLOCK -> Material.SHROOMLIGHT;
            default -> Material.GOLD_BLOCK;
        };
        float[][] pieces; // x, y, z, width, height, depth inside the parent's unit cube
        if (wide >= .3f && size.y > wide * 1.8f) {
            pieces = new float[][] {{-.15f, .22f, -.15f, 1.3f, .07f, 1.3f}, {-.15f, .68f, -.15f, 1.3f, .07f, 1.3f},
                    {.3f, .95f, .3f, .4f, .25f, .4f}};
        } else if (small >= .3f && Math.max(wide, size.y) < small * 2.2f) {
            pieces = new float[][] {{-.3f, .38f, .38f, 1.6f, .24f, .24f}, {.38f, .38f, -.3f, .24f, .24f, 1.6f},
                    {.38f, -.3f, .38f, .24f, 1.6f, .24f}};
        } else {
            return;
        }
        if (detailed + pieces.length > BUDGET) return;
        for (float[] q : pieces) {
            Matrix4f m = new Matrix4f().translation(q[0], q[1], q[2]).scale(q[3], q[4], q[5]);
            local.add(m);
            extra.add(block(tags, origin, accent, shape.apply(0).mul(m)));
        }
        detailed += pieces.length;
    }

    /** A box of the given size, centred on x/z with its bottom at y, spun around its own middle. */
    public static Matrix4f box(double x, double y, double z, double w, double h, double d, double yaw, double tumble) {
        return new Matrix4f().translation((float) x, (float) (y + h / 2), (float) z)
                .rotateY((float) yaw).rotateX((float) tumble).rotateZ((float) (tumble * .7))
                .scale((float) w, (float) h, (float) d).translate(-.5f, -.5f, -.5f);
    }

    @Override
    public boolean tick() {
        age++;
        if (age % 2 == 0 && display.isValid()) {
            Matrix4f now = shape.apply(age);
            Transforms.apply(display, Transforms.of(now));
            for (int i = 0; i < extra.size(); i++) {
                Transforms.apply(extra.get(i), Transforms.of(new Matrix4f(now).mul(local.get(i))));
            }
        }
        if (age % 3 == 0) {
            Matrix4f m = shape.apply(age);
            var centre = m.transformPosition(new org.joml.Vector3f(.5f, .5f, .5f));
            dev.bobbyboss.bedrock.Bedrock.marker(origin.clone().add(centre.x, centre.y, centre.z),
                    m.getScale(new org.joml.Vector3f()).length());
        }
        return age < life;
    }

    @Override
    public void remove() {
        display.remove();
        extra.forEach(BlockDisplay::remove);
        detailed -= extra.size();
        extra.clear();
    }
}
