package me.geyserextensionists.geyserdisplayentity.blocks;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * block_meshes.json: Java block state to the baked Bedrock mesh that draws it.
 * Variant keys and multipart "when" clauses follow Java blockstate rules: a key
 * matches when every property it names matches, "a|b" means either value, and
 * OR / AND combine clauses.
 */
public final class BlockMeshIndex {

    public record Resolved(int mesh, int variantRot, int partMask) {
        public static final Resolved NONE = new Resolved(0, 0, 0);
    }

    private record Variant(Map<String, String> cond, int mesh, int rot) {}

    private record Multipart(int mesh, List<JsonElement> whens) {}

    private final Map<String, List<Variant>> variants = new HashMap<>();
    private final Map<String, Multipart> multiparts = new HashMap<>();
    private final Map<String, Resolved> cache = new ConcurrentHashMap<>();
    private final String packVersion;
    private final int meshCount;

    private BlockMeshIndex(JsonObject root) {
        JsonArray pv = root.getAsJsonArray("pack_version");
        List<String> parts = new ArrayList<>();
        if (pv != null) pv.forEach(e -> parts.add(e.getAsString()));
        this.packVersion = String.join(".", parts);
        this.meshCount = root.has("mesh_count") ? root.get("mesh_count").getAsInt() : 0;

        for (Map.Entry<String, JsonElement> block : root.getAsJsonObject("blocks").entrySet()) {
            JsonObject entry = block.getValue().getAsJsonObject();
            if (entry.has("multipart")) {
                JsonObject mp = entry.getAsJsonObject("multipart");
                List<JsonElement> whens = new ArrayList<>();
                mp.getAsJsonArray("parts").forEach(p -> whens.add(p.getAsJsonObject().get("when")));
                multiparts.put(block.getKey(), new Multipart(mp.get("mesh").getAsInt(), whens));
            } else {
                List<Variant> list = new ArrayList<>();
                for (Map.Entry<String, JsonElement> v : entry.getAsJsonObject("variants").entrySet()) {
                    JsonObject o = v.getValue().getAsJsonObject();
                    int x = o.has("x") ? o.get("x").getAsInt() : 0;
                    int y = o.has("y") ? o.get("y").getAsInt() : 0;
                    list.add(new Variant(parseProps(v.getKey()), o.get("mesh").getAsInt(), variantRot(x, y)));
                }
                variants.put(block.getKey(), list);
            }
        }
    }

    public static BlockMeshIndex load(Path path) throws IOException {
        try (Reader r = Files.newBufferedReader(path)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            if (!root.has("format_version") || root.get("format_version").getAsInt() != 1) {
                throw new IOException(path + ": unsupported format_version, expected 1");
            }
            return new BlockMeshIndex(root);
        } catch (RuntimeException e) {
            throw new IOException(path + ": not a valid block mesh index", e);
        }
    }

    /** (x/90)*4 + (y/90), the encoding of geyser:bv. */
    public static int variantRot(int x, int y) {
        return (Math.floorMod(x, 360) / 90) * 4 + Math.floorMod(y, 360) / 90;
    }

    /** javaState is "ns:id" or "ns:id[k=v,...]", the format of Geyser's BlockState#toString. */
    public Resolved resolve(String javaState) {
        return cache.computeIfAbsent(javaState, this::compute);
    }

    private Resolved compute(String javaState) {
        int open = javaState.indexOf('[');
        String id = open < 0 ? javaState : javaState.substring(0, open);
        Map<String, String> props = open < 0 ? Map.of() : parseProps(javaState.substring(open + 1, javaState.length() - 1));

        Multipart mp = multiparts.get(id);
        if (mp != null) {
            int mask = 0;
            for (int i = 0; i < mp.whens().size(); i++) {
                if (whenMatches(mp.whens().get(i), props)) mask |= 1 << i;
            }
            return new Resolved(mp.mesh(), 0, mask);
        }
        List<Variant> list = variants.get(id);
        if (list != null) {
            for (Variant v : list) {
                if (condMatches(v.cond(), props, false)) return new Resolved(v.mesh(), v.rot(), 0);
            }
        }
        return Resolved.NONE;
    }

    private static Map<String, String> parseProps(String s) {
        Map<String, String> m = new HashMap<>();
        for (String kv : s.split(",")) {
            int eq = kv.indexOf('=');
            if (eq > 0) m.put(kv.substring(0, eq).trim(), kv.substring(eq + 1).trim());
        }
        return m;
    }

    private static boolean condMatches(Map<String, String> cond, Map<String, String> props, boolean pipes) {
        for (Map.Entry<String, String> c : cond.entrySet()) {
            String have = props.get(c.getKey());
            if (have == null) return false;
            if (pipes) {
                boolean any = false;
                for (String opt : c.getValue().split("\\|")) any |= opt.equals(have);
                if (!any) return false;
            } else if (!c.getValue().equals(have)) {
                return false;
            }
        }
        return true;
    }

    static boolean whenMatches(JsonElement when, Map<String, String> props) {
        if (when == null || when.isJsonNull()) return true;
        JsonObject o = when.getAsJsonObject();
        if (o.has("OR")) {
            for (JsonElement w : o.getAsJsonArray("OR")) if (whenMatches(w, props)) return true;
            return false;
        }
        if (o.has("AND")) {
            for (JsonElement w : o.getAsJsonArray("AND")) if (!whenMatches(w, props)) return false;
            return true;
        }
        Map<String, String> cond = new HashMap<>();
        o.entrySet().forEach(e -> cond.put(e.getKey(), e.getValue().getAsString()));
        return condMatches(cond, props, true);
    }

    public String packVersion() {
        return packVersion;
    }

    public int meshCount() {
        return meshCount;
    }
}
