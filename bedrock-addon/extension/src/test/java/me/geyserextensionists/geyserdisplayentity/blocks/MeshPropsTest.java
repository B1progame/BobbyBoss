package me.geyserextensionists.geyserdisplayentity.blocks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class MeshPropsTest {

    // Geyser's Entity constructor calls initializeMetadata() before BlockDisplayEntity's
    // field initializers run, so the resolved mesh can still be null there.
    @Test
    void null_resolved_is_no_mesh() {
        assertArrayEquals(new int[]{0, 0, 0}, MeshProps.values(null));
    }

    @Test
    void resolved_values_pass_through() {
        assertArrayEquals(new int[]{812, 6, 3}, MeshProps.values(new BlockMeshIndex.Resolved(812, 6, 3)));
    }
}
