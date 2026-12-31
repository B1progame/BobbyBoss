package me.geyserextensionists.geyserdisplayentity.blocks;

public final class MeshProps {

    private MeshProps() {}

    /** [bm, bv, bk] for a resolved state. Null means no mesh: it happens while the entity is still being built. */
    public static int[] values(BlockMeshIndex.Resolved r) {
        if (r == null) r = BlockMeshIndex.Resolved.NONE;
        return new int[]{r.mesh(), r.variantRot(), r.partMask()};
    }
}
