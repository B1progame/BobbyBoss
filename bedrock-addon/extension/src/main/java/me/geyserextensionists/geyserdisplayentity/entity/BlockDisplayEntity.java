package me.geyserextensionists.geyserdisplayentity.entity;

import me.geyserextensionists.geyserdisplayentity.GeyserDisplayEntity;
import me.geyserextensionists.geyserdisplayentity.blocks.BlockMeshIndex;
import me.geyserextensionists.geyserdisplayentity.blocks.BlockTransform;
import me.geyserextensionists.geyserdisplayentity.blocks.FallbackHelper;
import me.geyserextensionists.geyserdisplayentity.blocks.Glide;
import me.geyserextensionists.geyserdisplayentity.blocks.MeshProps;
import org.cloudburstmc.math.imaginary.Quaternionf;
import org.cloudburstmc.math.vector.Vector3f;
import org.cloudburstmc.protocol.bedrock.data.entity.EntityDataTypes;
import org.cloudburstmc.protocol.bedrock.data.entity.EntityFlag;
import org.cloudburstmc.protocol.bedrock.packet.MoveEntityAbsolutePacket;
import org.geysermc.geyser.api.util.Identifier;
import org.geysermc.geyser.entity.VanillaEntities;
import org.geysermc.geyser.entity.properties.type.FloatProperty;
import org.geysermc.geyser.entity.properties.type.IntProperty;
import org.geysermc.geyser.entity.spawn.EntitySpawnContext;
import org.geysermc.geyser.entity.type.Entity;
import org.geysermc.geyser.entity.type.FallingBlockEntity;
import org.geysermc.geyser.entity.type.Tickable;
import org.geysermc.geyser.level.block.type.BlockState;
import org.geysermc.mcprotocollib.protocol.data.game.entity.metadata.EntityMetadata;
import org.geysermc.mcprotocollib.protocol.data.game.entity.metadata.type.IntEntityMetadata;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Java block_display drawn with a baked mesh from displays.mcpack. Everything
 * is sent in Java space as entity properties of geyser:block_display. The pack
 * turns it into bones, so axis fixes never need a new jar.
 * Bedrock yaw, pitch and head yaw stay 0: Java yaw and pitch travel as byaw/bpitch,
 * so Bedrock's body-rotation smoothing never turns the mesh.
 */
public class BlockDisplayEntity extends Entity implements Tickable {

    public static final String[] FLOATS = {"bt_x", "bt_y", "bt_z", "bs_x", "bs_y", "bs_z", "bl_x", "bl_y", "bl_z",
            "br_x", "br_y", "br_z", "byaw", "bpitch", "bd"};

    protected Vector3f translation = Vector3f.ZERO;
    protected Vector3f scale = Vector3f.ONE;
    protected Quaternionf left = Quaternionf.IDENTITY;
    protected Quaternionf right = Quaternionf.IDENTITY;
    protected float javaYaw;
    protected float javaPitch;
    protected int interpolationTicks;
    protected int posRotTicks;
    protected int changeCounter;
    protected boolean transformDirty;
    protected int javaStateId;
    protected BlockMeshIndex.Resolved resolved = BlockMeshIndex.Resolved.NONE;

    // teleport_duration glide: Geyser's position is the target, Bedrock is stepped toward it
    protected Glide glide;
    protected int glideTick;
    protected Vector3f shown;

    // falling_block stand-in for states with no mesh
    protected final FallbackHelper fallback = new FallbackHelper();
    protected FallingBlockEntity helper;

    public BlockDisplayEntity(EntitySpawnContext context) {
        super(context);
    }

    @Override
    protected void initializeMetadata() {
        super.initializeMetadata();
        translation = Vector3f.ZERO;
        scale = Vector3f.ONE;
        left = Quaternionf.IDENTITY;
        right = Quaternionf.IDENTITY;
        changeCounter = 0;
        transformDirty = true;
        resolved = BlockMeshIndex.Resolved.NONE; // field initializers have not run yet
        pushMesh();
        pushTransform();
    }

    @Override
    public void spawnEntity() {
        javaYaw = yaw;
        javaPitch = pitch;
        yaw = pitch = headYaw = 0;
        pushTransform();
        super.spawnEntity();
        shown = position;
        onMeshChanged();
    }

    @Override
    public void despawnEntity() {
        removeHelper();
        glide = null;
        super.despawnEntity();
    }

    // ---- metadata (slot order follows Java's display metadata) ----

    public void setTransformInterpolationDuration(IntEntityMetadata m) {
        interpolationTicks = m.getPrimitiveValue();
    }

    public void setPosRotInterpolationDuration(IntEntityMetadata m) {
        posRotTicks = m.getPrimitiveValue();
    }

    public void setTranslation(EntityMetadata<Vector3f, ?> m) {
        translation = m.getValue();
        transformDirty = true;
    }

    public void setScale(EntityMetadata<Vector3f, ?> m) {
        scale = m.getValue();
        transformDirty = true;
    }

    public void setLeftRotation(EntityMetadata<Quaternionf, ?> m) {
        left = m.getValue();
        transformDirty = true;
    }

    public void setRightRotation(EntityMetadata<Quaternionf, ?> m) {
        right = m.getValue();
        transformDirty = true;
    }

    public void setDisplayedBlockState(IntEntityMetadata m) {
        javaStateId = m.getPrimitiveValue();
        BlockMeshIndex index = GeyserDisplayEntity.getExtension().blockIndex();
        resolved = index == null ? BlockMeshIndex.Resolved.NONE : index.resolve(BlockState.of(javaStateId).toString());
        pushMesh();
        onMeshChanged();
    }

    protected void onMeshChanged() {
        if (!valid) return;
        switch (fallback.update(resolved, javaStateId == 0)) {
            case SPAWN -> spawnHelper();
            case REMOVE -> removeHelper();
            case NONE -> {
                if (helper != null) refreshHelper(); // another no-mesh state: show the new block
            }
        }
    }

    protected Vector3f helperPosition() {
        Vector3f base = shown != null ? shown : position;
        float s = Math.max(scale.getX(), Math.max(scale.getY(), scale.getZ()));
        // falling_block stands on its bottom centre; the display's block starts at its corner
        return base.add(translation).add(s / 2F, 0, s / 2F);
    }

    protected void spawnHelper() {
        FallingBlockEntity fb = new FallingBlockEntity(
                EntitySpawnContext.inherited(session, VanillaEntities.FALLING_BLOCK, this, helperPosition()), javaStateId);
        fb.setFlag(EntityFlag.HAS_GRAVITY, false);
        fb.getMetadata().put(EntityDataTypes.SCALE, Math.max(scale.getX(), Math.max(scale.getY(), scale.getZ())));
        // Bedrock-only: not in EntityCache, where every helper would share Java id -1
        fb.spawnEntity();
        helper = fb;
        fallback.spawned(fb.geyserId());
    }

    protected void removeHelper() {
        if (helper != null) {
            helper.despawnEntity();
            helper = null;
        }
        fallback.removed();
    }

    protected void refreshHelper() {
        removeHelper();
        spawnHelper();
    }

    protected void moveHelper() {
        if (helper != null) {
            helper.getMetadata().put(EntityDataTypes.SCALE, Math.max(scale.getX(), Math.max(scale.getY(), scale.getZ())));
            helper.updateBedrockMetadata();
            helper.moveAbsoluteRaw(helperPosition(), 0, 0, 0, false, false);
        }
    }

    @Override
    public void updateBedrockMetadata() {
        if (transformDirty) {
            pushTransform();
            moveHelper();
        }
        updateBedrockEntityProperties();
        super.updateBedrockMetadata();
    }

    // ---- rotation: Java yaw/pitch go to properties, Bedrock gets 0 ----

    @Override
    public void moveRelativeRaw(double relX, double relY, double relZ, float yaw, float pitch, float headYaw, boolean isOnGround) {
        rememberRotation(yaw, pitch);
        if (startGlide(position.add(relX, relY, relZ))) return;
        super.moveRelativeRaw(relX, relY, relZ, 0, 0, 0, isOnGround);
        shown = position;
        moveHelper();
    }

    @Override
    public void moveAbsoluteRaw(Vector3f position, float yaw, float pitch, float headYaw, boolean isOnGround, boolean teleported) {
        rememberRotation(yaw, pitch);
        if (startGlide(position)) return;
        super.moveAbsoluteRaw(position, 0, 0, 0, isOnGround, teleported);
        shown = position;
        moveHelper();
    }

    /** With a pos/rot interpolation duration, step Bedrock to the target over that many ticks. */
    protected boolean startGlide(Vector3f target) {
        if (!valid || posRotTicks <= 0 || shown == null || target.equals(shown)) return false;
        glide = new Glide(vec(shown), vec(target), posRotTicks);
        glideTick = 0;
        setPosition(target);
        return true;
    }

    @Override
    public void tick() {
        if (glide == null || !valid) return;
        glideTick++;
        Glide.Vector3 p = glide.position(glideTick);
        shown = Vector3f.from(p.x(), p.y(), p.z());
        MoveEntityAbsolutePacket packet = new MoveEntityAbsolutePacket();
        packet.setRuntimeEntityId(geyserId);
        packet.setPosition(getOffset() == 0F ? shown : shown.up(getOffset()));
        packet.setRotation(Vector3f.ZERO);
        packet.setOnGround(false);
        packet.setTeleported(false);
        session.sendUpstreamPacket(packet);
        moveHelper();
        if (glide.done(glideTick)) glide = null;
    }

    private static Glide.Vector3 vec(Vector3f v) {
        return new Glide.Vector3(v.getX(), v.getY(), v.getZ());
    }

    protected void rememberRotation(float yaw, float pitch) {
        if (yaw != javaYaw || pitch != javaPitch) {
            javaYaw = yaw;
            javaPitch = pitch;
            pushTransform();
            updateBedrockEntityProperties();
        }
    }

    // ---- properties ----

    protected void pushMesh() {
        int[] m = MeshProps.values(resolved);
        intProp("bm", 0, 65535, m[0]);
        intProp("bv", 0, 15, m[1]);
        intProp("bk", 0, (1 << 24) - 1, m[2]);
    }

    protected void pushTransform() {
        float[] l = BlockTransform.eulerXYZ(left.getX(), left.getY(), left.getZ(), left.getW());
        float[] r = BlockTransform.eulerXYZ(right.getX(), right.getY(), right.getZ(), right.getW());
        // a non-unit quaternion also scales (Java normalizes nothing): fold |q|^2 into the scale
        float ls = norm2(left), rs = norm2(right);
        float[] v = {translation.getX(), translation.getY(), translation.getZ(),
                scale.getX() * ls * rs, scale.getY() * ls * rs, scale.getZ() * ls * rs,
                l[0], l[1], l[2], r[0], r[1], r[2],
                wrap(javaYaw), wrap(javaPitch), interpolationTicks / 20F};
        for (int i = 0; i < FLOATS.length; i++) {
            floatProp(FLOATS[i], v[i]);
        }
        changeCounter = (changeCounter + 1) % 1000000;
        intProp("bn", 0, 1000000, changeCounter);
        transformDirty = false;
    }

    private static float norm2(Quaternionf q) {
        return q.getX() * q.getX() + q.getY() * q.getY() + q.getZ() * q.getZ() + q.getW() * q.getW();
    }

    private static float wrap(float deg) {
        float d = deg % 360F;
        if (d > 180F) d -= 360F;
        if (d < -180F) d += 360F;
        return d;
    }

    // one property type per name: IntProperty warns on every construction past +-1M (bk is 24 bits)
    private static final Map<String, FloatProperty> FLOAT_TYPES = new ConcurrentHashMap<>();
    private static final Map<String, IntProperty> INT_TYPES = new ConcurrentHashMap<>();

    protected void floatProp(String name, float value) {
        float[] range = floatRange(name);
        FloatProperty type = FLOAT_TYPES.computeIfAbsent(name,
                n -> new FloatProperty(Identifier.of("geyser:" + n), range[1], range[0], 0F));
        propertyManager.addProperty(type, Math.max(range[0], Math.min(range[1], value)));
    }

    protected void intProp(String name, int min, int max, int value) {
        IntProperty type = INT_TYPES.computeIfAbsent(name, n -> new IntProperty(Identifier.of("geyser:" + n), max, min, 0));
        propertyManager.addProperty(type, Math.max(min, Math.min(max, value)));
    }

    public static float[] floatRange(String name) {
        if (name.startsWith("bl_") || name.startsWith("br_") || name.equals("byaw") || name.equals("bpitch")) {
            return new float[]{-180F, 180F};
        }
        if (name.equals("bd")) return new float[]{0F, 1000F};
        return new float[]{-1000000F, 1000000F};
    }
}
