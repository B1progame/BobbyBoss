package me.geyserextensionists.geyserdisplayentity.blocks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GlideTest {

    static final Glide.Vector3 A = new Glide.Vector3(0, 0, 0);
    static final Glide.Vector3 B = new Glide.Vector3(10, -4, 2);

    @Test
    void glide_midpoint() {
        Glide g = new Glide(A, B, 40);
        assertEquals(new Glide.Vector3(5, -2, 1), g.position(20));
        assertFalse(g.done(20));
    }

    @Test
    void glide_clamps_end() {
        Glide g = new Glide(A, B, 40);
        assertEquals(B, g.position(40));
        assertEquals(B, g.position(500));
        assertTrue(g.done(40));
        assertEquals(A, g.position(-3));
    }

    @Test
    void glide_zero_ticks_is_instant() {
        Glide g = new Glide(A, B, 0);
        assertEquals(B, g.position(0));
        assertTrue(g.done(0));
    }

    @Test
    void helper_removed_on_mesh() {
        FallbackHelper h = new FallbackHelper();
        assertEquals(FallbackHelper.Action.SPAWN, h.update(BlockMeshIndex.Resolved.NONE, false));
        h.spawned(7L);
        assertTrue(h.has());
        assertEquals(FallbackHelper.Action.NONE, h.update(BlockMeshIndex.Resolved.NONE, false));
        assertEquals(FallbackHelper.Action.REMOVE, h.update(new BlockMeshIndex.Resolved(5, 0, 0), false));
        h.removed();
        assertFalse(h.has());
        assertEquals(FallbackHelper.Action.NONE, h.update(new BlockMeshIndex.Resolved(5, 0, 0), false));
    }

    @Test
    void air_never_spawns_a_helper() {
        FallbackHelper h = new FallbackHelper();
        assertEquals(FallbackHelper.Action.NONE, h.update(BlockMeshIndex.Resolved.NONE, true));
        h.spawned(3L);
        assertEquals(FallbackHelper.Action.REMOVE, h.update(BlockMeshIndex.Resolved.NONE, true));
    }
}
