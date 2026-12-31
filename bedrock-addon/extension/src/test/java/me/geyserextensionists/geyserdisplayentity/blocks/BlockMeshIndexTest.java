package me.geyserextensionists.geyserdisplayentity.blocks;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class BlockMeshIndexTest {

    static BlockMeshIndex index;

    @BeforeAll
    static void load() throws Exception {
        index = BlockMeshIndex.load(Path.of(BlockMeshIndexTest.class.getResource("/block_meshes_fixture.json").toURI()));
    }

    @Test
    void resolve_variant() {
        BlockMeshIndex.Resolved r = index.resolve("minecraft:oak_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
        assertEquals(812, r.mesh());
        assertEquals(0, r.variantRot());
    }

    @Test
    void resolve_ignores_property_order() {
        assertEquals(812, index.resolve("minecraft:oak_stairs[waterlogged=false,shape=straight,half=bottom,facing=east]").mesh());
    }

    @Test
    void resolve_partial_key() {
        assertEquals(812, index.resolve("minecraft:oak_stairs[facing=east,half=bottom,shape=straight,waterlogged=true]").mesh());
    }

    @Test
    void resolve_no_properties() {
        assertEquals(5, index.resolve("minecraft:stone").mesh());
    }

    @Test
    void resolve_multipart_mask() {
        BlockMeshIndex.Resolved r = index.resolve("minecraft:oak_fence[east=false,north=true,south=false,waterlogged=false,west=false]");
        assertEquals(4100, r.mesh());
        assertEquals(0b11, r.partMask());
    }

    @Test
    void resolve_multipart_or_and_pipe() {
        assertEquals(0b1001, index.resolve("minecraft:oak_fence[west=tall]").partMask());
        assertEquals(0b0001, index.resolve("minecraft:oak_fence[west=none]").partMask());
    }

    @Test
    void resolve_missing_is_none() {
        assertEquals(BlockMeshIndex.Resolved.NONE, index.resolve("minecraft:chest[facing=north,type=single,waterlogged=false]"));
        assertEquals(BlockMeshIndex.Resolved.NONE, index.resolve("minecraft:oak_stairs[facing=south,half=bottom,shape=straight]"));
    }

    @Test
    void variant_rot_encoding() {
        assertEquals(6, index.resolve("minecraft:oak_stairs[facing=north,half=top,shape=straight]").variantRot());
    }

    @Test
    void header() {
        assertEquals("1.0.3", index.packVersion());
        assertEquals(4512, index.meshCount());
    }

    @Test
    void bad_format_throws() throws IOException {
        Path p = Files.createTempFile("bad", ".json");
        Files.writeString(p, "{\"format_version\": 2, \"blocks\": {}}");
        assertThrows(IOException.class, () -> BlockMeshIndex.load(p));
        Files.writeString(p, "not json");
        assertThrows(IOException.class, () -> BlockMeshIndex.load(p));
    }
}
