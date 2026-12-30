package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.combat.HitTracker;
import dev.bobbyboss.model.Transforms;
import dev.bobbyboss.vfx.Effect;
import dev.bobbyboss.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.joml.Matrix4f;

/** One falling hoof: ring on the ground, a single interpolated drop, damage on landing. */
final class HoofMeteor implements Effect {
    private static final int IMPACT = 30;
    private static final int FALL = 14;
    private static final float HEIGHT = 16;

    private final Battlefield field;
    private final Fighter source;
    private final Location spot;
    private final double radius;
    private final double damage;
    private final double knockback;
    private final HitTracker struck;
    private final List<BlockDisplay> parts = new ArrayList<>();
    private final float size;
    private int age;

    HoofMeteor(Battlefield field, Fighter source, Location spot, double radius, double damage, double knockback,
               HitTracker struck) {
        this.field = field;
        this.source = source;
        this.spot = spot.clone();
        this.spot.setYaw(0);
        this.spot.setPitch(0);
        this.radius = radius;
        this.damage = damage;
        this.knockback = knockback;
        this.struck = struck;
        this.size = (float) radius;
        part(Material.BLACK_CONCRETE, 0, .6f, 1f);
        part(Material.GOLD_BLOCK, .6f, .35f, .9f);
        part(Material.BLACK_TERRACOTTA, .95f, .8f, .65f);
    }

    private Matrix4f shape(float height, float bottom, float tall, float wide) {
        return new Matrix4f().translation(-size * wide / 2, height + bottom * size, -size * wide / 2)
                .scale(size * wide, size * tall, size * wide);
    }

    private final List<float[]> shapes = new ArrayList<>();

    private void part(Material material, float bottom, float tall, float wide) {
        shapes.add(new float[] {bottom, tall, wide});
        parts.add(spot.getWorld().spawn(spot, BlockDisplay.class, d -> {
            field.tags().mark(d);
            d.setBlock(material.createBlockData());
            d.setTransformation(Transforms.of(shape(HEIGHT, bottom, tall, wide)));
            d.setDisplayWidth(size * 2);
            d.setDisplayHeight(HEIGHT + size * 2);
        }));
    }

    @Override
    public boolean tick() {
        age++;
        Vfx vfx = field.vfx();
        if (age < IMPACT && age % 3 == 0) {
            vfx.ring(spot, radius, age > IMPACT - 9 ? Vfx.DANGER : Vfx.ORANGE);
            vfx.ring(spot, Math.max(.3, radius * age / IMPACT), Vfx.ORANGE);
        }
        if (age == IMPACT - FALL) {
            for (int i = 0; i < parts.size(); i++) {
                float[] s = shapes.get(i);
                BlockDisplay d = parts.get(i);
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(FALL);
                d.setTransformation(Transforms.of(shape(0, s[0], s[1], s[2])));
            }
        }
        if (age == IMPACT) {
            vfx.sound(spot, Sound.ITEM_MACE_SMASH_GROUND, 2f, .6f);
            vfx.particle(Particle.EXPLOSION, spot.clone().add(0, .5, 0), 2, .5, 0);
            vfx.cloud(Vfx.GOLD, spot.clone().add(0, .4, 0), 25, radius * .5);
            vfx.debris(spot.clone().add(0, .2, 0), spot.clone().subtract(0, .5, 0).getBlock().getBlockData(), 20,
                    radius * .5);
            for (Player p : field.targets()) {
                Location l = p.getLocation();
                if (Math.hypot(l.getX() - spot.getX(), l.getZ() - spot.getZ()) <= radius
                        && Math.abs(l.getY() - spot.getY()) < 3 && struck.first(p.getUniqueId())) {
                    field.hit(p, source, damage, spot, knockback);
                }
            }
        }
        return age < IMPACT + 8;
    }

    @Override
    public void remove() {
        parts.forEach(BlockDisplay::remove);
        parts.clear();
    }
}
