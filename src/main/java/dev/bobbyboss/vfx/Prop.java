package dev.bobbyboss.vfx;

import dev.bobbyboss.model.Transforms;
import dev.bobbyboss.util.Tags;
import java.util.function.IntFunction;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.joml.Matrix4f;

/** One short-lived block display whose shape is a function of its age. */
public final class Prop implements Effect {
    private final BlockDisplay display;
    private final IntFunction<Matrix4f> shape;
    private final int life;
    private final Location origin;
    private int age;

    public Prop(Tags tags, Location origin, Material material, int life, IntFunction<Matrix4f> shape) {
        this.shape = shape;
        this.life = life;
        Location at = origin.clone();
        at.setYaw(0);
        at.setPitch(0);
        this.origin = at;
        this.display = at.getWorld().spawn(at, BlockDisplay.class, d -> {
            tags.mark(d);
            d.setBlock(material.createBlockData());
            d.setTransformation(Transforms.of(shape.apply(0)));
            d.setInterpolationDuration(2);
            d.setViewRange(2f);
            d.setDisplayWidth(48);
            d.setDisplayHeight(40);
        });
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
            display.setInterpolationDelay(0);
            display.setTransformation(Transforms.of(shape.apply(age)));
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
    }
}
