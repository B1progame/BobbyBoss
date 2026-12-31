package me.geyserextensionists.geyserdisplayentity.blocks;

/**
 * Tracks the falling_block helper that stands in for a block display whose state
 * has no baked mesh. One helper at most; it goes away as soon as a mesh exists.
 */
public final class FallbackHelper {

    public enum Action { NONE, SPAWN, REMOVE }

    private Long helperId;

    public Action update(BlockMeshIndex.Resolved resolved, boolean air) {
        boolean wanted = resolved.mesh() == 0 && !air;
        if (wanted && helperId == null) return Action.SPAWN;
        if (!wanted && helperId != null) return Action.REMOVE;
        return Action.NONE;
    }

    public void spawned(long id) {
        helperId = id;
    }

    public void removed() {
        helperId = null;
    }

    public boolean has() {
        return helperId != null;
    }
}
