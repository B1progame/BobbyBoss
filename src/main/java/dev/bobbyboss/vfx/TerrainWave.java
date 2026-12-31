package dev.bobbyboss.vfx;

import dev.bobbyboss.core.combat.WaveMath;
import dev.bobbyboss.model.Transforms;
import dev.bobbyboss.util.Tags;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.joml.Matrix4f;

/**
 * Temporary copies of surface blocks that hop up as the wave front passes. Real blocks are never
 * touched. The copy is 2% larger than its original to avoid z-fighting while it sits on it.
 */
public final class TerrainWave implements Effect {
    public interface Front {
        /** Called once per tick so damage uses the same clock as the blocks. */
        void at(int tick);
    }

    private static final class Piece {
        final BlockDisplay display;
        final float axis;
        int age;

        Piece(BlockDisplay display, float axis) {
            this.display = display;
            this.axis = axis;
        }
    }

    private final Tags tags;
    private final Vfx vfx;
    private final Location centre;
    private final double speed;
    private final double max;
    private final double amplitude;
    private final int limit;
    private final List<WaveMath.Cell> cells;
    private final List<Piece> pieces = new ArrayList<>();
    private final Front front;
    private int next;
    private int tick;

    public TerrainWave(Tags tags, Vfx vfx, Location centre, double speed, double max, double amplitude,
                       int limit, int spacing, Front front) {
        this.tags = tags;
        this.vfx = vfx;
        this.centre = centre.clone();
        this.speed = speed;
        this.max = max;
        this.amplitude = amplitude;
        this.limit = limit;
        this.front = front;
        this.cells = WaveMath.disc(centre.getX(), centre.getZ(), Math.min(3.5, max - 1), max, spacing);
    }

    @Override
    public boolean tick() {
        double radius = WaveMath.radius(speed, tick);
        if (front != null && radius <= max + speed) front.at(tick);
        if (radius <= max) vfx.ring(centre, Math.max(.5, radius), Vfx.GOLD);
        while (next < cells.size() && cells.get(next).distance() <= radius) {
            WaveMath.Cell cell = cells.get(next++);
            if (pieces.size() < limit) lift(cell);
        }
        for (var it = pieces.iterator(); it.hasNext();) {
            Piece p = it.next();
            p.age++;
            if (p.age > WaveMath.BLOCK_LIFE + 1 || !p.display.isValid()) {
                p.display.remove();
                it.remove();
                continue;
            }
            pose(p);
        }
        tick++;
        return radius <= max + speed || !pieces.isEmpty();
    }

    private void lift(WaveMath.Cell cell) {
        Block block = surface(centre.getWorld(), cell.x(), cell.z(), centre.getBlockY());
        if (block == null) return;
        Location at = block.getLocation();
        BlockDisplay display = at.getWorld().spawn(at, BlockDisplay.class, d -> {
            tags.mark(d);
            d.setBlock(block.getBlockData());
            d.setTransformation(Transforms.of(new Matrix4f().translation(-.01f, -.01f, -.01f).scale(1.02f)));
            d.setInterpolationDuration(2);
            // the display sits inside a solid block, so borrow the light from above
            d.setBrightness(new org.bukkit.entity.Display.Brightness(
                    block.getRelative(0, 1, 0).getLightFromBlocks(), block.getRelative(0, 1, 0).getLightFromSky()));
        });
        float axis = (float) Math.atan2(at.getZ() + .5 - centre.getZ(), at.getX() + .5 - centre.getX());
        pieces.add(new Piece(display, axis));
        if (cell.distance() % 3 < 1) vfx.debris(at.clone().add(.5, 1.1, .5), block.getBlockData(), 6, .3);
    }

    private void pose(Piece p) {
        float lift = (float) WaveMath.lift(p.age, amplitude);
        float tilt = lift * .35f;
        Matrix4f m = new Matrix4f()
                .translation(.5f, .5f + lift, .5f)
                .rotate(tilt, (float) Math.sin(p.axis), 0, (float) -Math.cos(p.axis))
                .scale(1.02f)
                .translate(-.5f, -.5f, -.5f);
        p.display.setInterpolationDelay(0);
        p.display.setTransformation(Transforms.of(m));
    }

    /** Highest full block with open space above, near the given height. */
    private static Block surface(World world, int x, int z, int y) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
        for (int dy = 2; dy >= -3; dy--) {
            Block b = world.getBlockAt(x, y + dy, z);
            if (b.getType().isOccluding() && !b.getRelative(0, 1, 0).getType().isSolid()) return b;
        }
        return null;
    }

    @Override
    public void remove() {
        pieces.forEach(p -> p.display.remove());
        pieces.clear();
    }
}
