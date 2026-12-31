package dev.bobbyboss.boss;

import dev.bobbyboss.bedrock.Bedrock;
import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.core.anim.AnimationController;
import dev.bobbyboss.core.anim.Clip;
import dev.bobbyboss.core.anim.Signature;
import dev.bobbyboss.core.anim.Pose;
import dev.bobbyboss.core.model.BossModel;
import dev.bobbyboss.core.model.HorseModel;
import dev.bobbyboss.core.model.Variant;
import dev.bobbyboss.model.Rig;
import dev.bobbyboss.util.Tags;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Interaction;
import org.bukkit.event.entity.CreatureSpawnEvent;

/**
 * One combatant: the animated model plus its invisible hitbox. The hitbox is a silent, AI-less
 * horse (normal melee and projectile damage) and an Interaction box on the head for melee.
 */
public final class Fighter {
    public final Variant variant;
    public final double scale;
    private final Tags tags;
    private Rig rig;
    private org.bukkit.Material accent;
    private final BossModel model;
    private final AnimationController animation = new AnimationController();
    private final Location position;
    private Horse body;
    private Interaction head;
    private Horse standIn;
    private float yaw;
    private float reveal = 1;
    private int age;
    private Pose pose = new Pose();

    /* elite state */
    public double health;
    public int busy;

    public Fighter(Tags tags, Variant variant, Location at, double scale, int detail, int budget, boolean hittable) {
        this.tags = tags;
        this.variant = variant;
        this.scale = scale;
        this.position = at.clone();
        this.yaw = at.getYaw();
        BossModel model = HorseModel.create(variant).reduced(detail, budget);
        this.model = model;
        this.rig = new Rig(tags, position, model, (float) scale, null);
        if (hittable) spawnHitbox();
    }

    public void spawnHitbox() {
        removeHitbox();
        body = position.getWorld().spawn(position, Horse.class, CreatureSpawnEvent.SpawnReason.CUSTOM, h -> {
            tags.mark(h);
            h.customName(net.kyori.adventure.text.Component.text("Bobby")); // for death messages
            h.setAdult();
            h.setInvisible(true);
            h.setSilent(true);
            h.setAI(false);
            h.setGravity(false);
            h.setCollidable(false);
            h.setPersistenceRequired(true); // never despawns, and is still not saved
            h.setCanPickupItems(false);
            h.setMaximumNoDamageTicks(0); // several players must be able to land hits together
            set(h.getAttribute(Attribute.SCALE), scale);
            set(h.getAttribute(Attribute.KNOCKBACK_RESISTANCE), 1);
            set(h.getAttribute(Attribute.MAX_HEALTH), 1000);
            h.setHealth(h.getAttribute(Attribute.MAX_HEALTH).getValue());
        });
        head = position.getWorld().spawn(headSpot(), Interaction.class, i -> {
            tags.mark(i);
            i.setInteractionWidth((float) (.75 * scale));
            i.setInteractionHeight((float) (.75 * scale));
            i.setResponsive(true);
        });
    }

    private static void set(AttributeInstance attribute, double value) {
        if (attribute != null) attribute.setBaseValue(value);
    }

    private Location headSpot() {
        return position.clone().add(forwardX() * scale, 1.25 * scale, forwardZ() * scale);
    }

    public Location position() {
        return position.clone();
    }

    public float yaw() {
        return yaw;
    }

    public double forwardX() {
        return -Math.sin(Math.toRadians(yaw));
    }

    public double forwardZ() {
        return Math.cos(Math.toRadians(yaw));
    }

    public Horse body() {
        return body;
    }

    public boolean owns(org.bukkit.entity.Entity e) {
        return (body != null && body.equals(e)) || (head != null && head.equals(e))
                || (standIn != null && standIn.equals(e));
    }

    public int parts() {
        return rig.size();
    }

    public void play(Clip clip) {
        animation.play(clip);
    }

    public void play(Clip clip, float speed) {
        animation.play(clip, speed);
    }

    /** The body part of an attack's signature. */
    public void flourish(Signature look, float speed) {
        animation.flourish(look.flourish(), speed);
    }

    public void flinch() {
        animation.flinch();
    }

    public void reveal(float value) {
        reveal = value;
    }

    public Pose pose() {
        return pose;
    }

    /** Turns at most maxDegrees towards the point. */
    public void face(Location target, float maxDegrees) {
        double dx = target.getX() - position.getX();
        double dz = target.getZ() - position.getZ();
        if (dx * dx + dz * dz < 1e-4) return;
        float wanted = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float diff = ((wanted - yaw) % 360 + 540) % 360 - 180;
        yaw += Math.clamp(diff, -maxDegrees, maxDegrees);
    }

    /** Spins in place. */
    public void turn(float degrees) {
        yaw += degrees;
    }

    /** Moves along the ground if the way is free and inside the leash. */
    public boolean move(double dx, double dz, Location centre, double leash) {
        double x = position.getX() + dx;
        double z = position.getZ() + dz;
        if (Math.hypot(x - centre.getX(), z - centre.getZ()) > leash) return false;
        double y = Ground.height(position.getWorld(), x, z, position.getY());
        if (Double.isNaN(y) || y < position.getY() - 3) return false;
        if (!Ground.clear(position.getWorld(), x, y, z, .6 * scale, 1.7 * scale)) return false;
        // never walk the head or tail into something; once overlapping, still allow backing out
        if (!Ground.fitsModel(position.getWorld(), x, y, z, scale, forwardX(), forwardZ())
                && Ground.fitsModel(position.getWorld(), position.getX(), position.getY(), position.getZ(), scale,
                forwardX(), forwardZ())) {
            return false;
        }
        position.set(x, y, z);
        return true;
    }

    /** Turning in place can swing the head or tail into something: shuffle away from it. */
    public void ease(Location centre, double leash) {
        double x = position.getX();
        double y = position.getY();
        double z = position.getZ();
        double floor = Ground.height(position.getWorld(), x, z, y);
        if (Double.isNaN(floor) || Math.abs(floor - y) > .1 || roomFor(x, y, z, true)) return; // airborne or fine
        for (double r = .3; r <= 1.5; r += .4) {
            for (int i = 0; i < 8; i++) {
                double nx = x + Math.cos(i * Math.PI / 4) * r;
                double nz = z + Math.sin(i * Math.PI / 4) * r;
                double ny = Ground.height(position.getWorld(), nx, nz, y);
                if (!Double.isNaN(ny) && Math.abs(ny - y) <= .6 && Math.hypot(nx - centre.getX(), nz - centre.getZ()) <= leash
                        && roomFor(nx, ny, nz, true)) {
                    position.set(nx, ny, nz);
                    return;
                }
            }
        }
    }

    private boolean roomFor(double x, double y, double z, boolean wholeModel) {
        return wholeModel ? Ground.fitsModel(position.getWorld(), x, y, z, scale, forwardX(), forwardZ())
                : Ground.fits(position.getWorld(), x, y, z, scale);
    }

    /**
     * If blocks overlap anything that is drawn, or he is stranded well above the arena floor, moves to
     * the nearest spot with room for the whole model: at floor level first. In a place too tight for
     * that, room for legs and trunk has to do.
     */
    public boolean unstuck(Location centre, double leash) {
        boolean stranded = position.getY() > centre.getY() + 3.5;
        if (!stranded && roomFor(position.getX(), position.getY(), position.getZ(), true)) return false;
        if (moveToFree(centre, leash, centre.getY(), 0, true)) return true;
        if (!stranded && roomFor(position.getX(), position.getY(), position.getZ(), false)) return false;
        return moveToFree(centre, leash, centre.getY(), 0, false)
                || moveToFree(centre, leash, position.getY(), 12, false);
    }

    private boolean moveToFree(Location centre, double leash, double level, int climb, boolean wholeModel) {
        var world = position.getWorld();
        double px = position.getX();
        double pz = position.getZ();
        for (double r = 0; r <= leash * 2; r += 1) {
            int points = r == 0 ? 1 : 16;
            for (int i = 0; i < points; i++) {
                double a = i * Math.PI / 8;
                double x = px + Math.cos(a) * r;
                double z = pz + Math.sin(a) * r;
                if (Math.hypot(x - centre.getX(), z - centre.getZ()) > leash) continue;
                for (int up = 0; up <= climb; up++) {
                    double y = Ground.height(world, x, z, level + up);
                    if (!Double.isNaN(y) && roomFor(x, y, z, wholeModel)) {
                        position.set(x, y, z);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** World positions of the two pupils in the current pose. */
    public Location[] eyes() {
        var matrices = model.pose(pose, true);
        var base = new org.joml.Matrix4f().rotateY((float) Math.toRadians(-yaw)).scale((float) (scale / 16));
        Location[] out = new Location[2];
        int n = 0;
        for (int i = 0; i < model.cubes().size() && n < 2; i++) {
            var cube = model.cubes().get(i);
            if (!cube.material().equals("WHITE_CONCRETE") || model.bones().get(cube.bone()).parent() < 0
                    || !model.bones().get(cube.bone()).name().equals("head") || cube.sx() > .5f) continue;
            var v = new org.joml.Matrix4f(base).mul(matrices[i]).transformPosition(new org.joml.Vector3f(.5f, .5f, .5f));
            out[n++] = position.clone().add(v.x, v.y, v.z);
        }
        while (n < 2) out[n++] = headSpot().add(0, scale * .5, 0);
        return out;
    }

    /** Recolours the armour trim, which marks the phase. */
    public void skin(org.bukkit.Material material) {
        accent = material;
        rig.skin(material);
    }

    /** Scripted movement (leap); the caller has validated the path. */
    public void place(Location to) {
        position.set(to.getX(), to.getY(), to.getZ());
    }

    public void tick() {
        age++;
        if (busy > 0) busy--;
        pose = animation.tick(1);
        if (body != null && body.isValid()) {
            Location at = position();
            at.setYaw(yaw);
            body.teleport(at);
            body.setFireTicks(0);
            if (head != null && head.isValid()) head.teleport(headSpot());
        }
        if (standIn != null && standIn.isValid()) {
            Location at = position();
            at.setYaw(yaw);
            standIn.teleport(at);
            standIn.setFireTicks(0);
        }
        // Geyser translates every display update: half as many are sent while a Bedrock player watches
        // Bobby himself always moves 10 times a second; the clones drop to 5 while a Bedrock player watches
        int every = Bedrock.watching() && variant != Variant.ORIGINAL ? 4 : 2;
        if (age % every == 0) rig.render(position, yaw, pose, reveal, every);
    }

    public boolean hitboxLost() {
        return body != null && !body.isValid();
    }

    public boolean modelLost() {
        return !rig.intact();
    }

    public boolean isStandIn(org.bukkit.entity.Entity e) {
        return standIn != null && standIn.equals(e);
    }

    public boolean hasStandIn() {
        return standIn != null;
    }

    /** Shows exactly these players an ordinary horse in his place; nobody else ever sees it. */
    public void standIn(org.bukkit.plugin.Plugin plugin, java.util.List<org.bukkit.entity.Player> viewers) {
        if (viewers.isEmpty()) {
            removeStandIn();
            return;
        }
        if (standIn == null || standIn.isDead() || !standIn.isValid()) {
            removeStandIn();
            standIn = position.getWorld().spawn(position, Horse.class, CreatureSpawnEvent.SpawnReason.CUSTOM, h -> {
                tags.mark(h);
                h.setVisibleByDefault(false);
                h.addScoreboardTag("bobby_standin");
                h.customName(net.kyori.adventure.text.Component.text("Bobby"));
                h.setAdult();
                h.setColor(Horse.Color.BROWN);
                h.setStyle(Horse.Style.NONE);
                h.getInventory().setArmor(new org.bukkit.inventory.ItemStack(org.bukkit.Material.GOLDEN_HORSE_ARMOR));
                h.setSilent(true);
                h.setAI(false);
                h.setGravity(false);
                h.setCollidable(false);
                h.setPersistenceRequired(true);
                h.setCanPickupItems(false);
                h.setMaximumNoDamageTicks(0);
                set(h.getAttribute(Attribute.SCALE), scale);
                set(h.getAttribute(Attribute.KNOCKBACK_RESISTANCE), 1);
                set(h.getAttribute(Attribute.MAX_HEALTH), 1000);
                h.setHealth(h.getAttribute(Attribute.MAX_HEALTH).getValue());
            });
        }
        for (var viewer : viewers) viewer.showEntity(plugin, standIn);
    }

    private void removeStandIn() {
        if (standIn != null) standIn.remove();
        standIn = null;
    }

    /** Puts back whatever of his entities something else removed. */
    public void restore() {
        if (body != null && (body.isDead() || !body.isValid() || head == null || !head.isValid())) spawnHitbox();
        if (!rig.intact()) {
            rig.remove();
            rig = new Rig(tags, position, model, (float) scale, null);
            if (accent != null) rig.skin(accent);
        }
    }

    public void removeHitbox() {
        if (body != null) body.remove();
        if (head != null) head.remove();
        body = null;
        head = null;
    }

    public void remove() {
        removeStandIn();
        removeHitbox();
        rig.remove();
    }
}
