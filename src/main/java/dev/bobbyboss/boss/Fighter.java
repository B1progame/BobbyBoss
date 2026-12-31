package dev.bobbyboss.boss;

import dev.bobbyboss.arena.Ground;
import dev.bobbyboss.core.anim.AnimationController;
import dev.bobbyboss.core.anim.Clip;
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
    private final Rig rig;
    private final AnimationController animation = new AnimationController();
    private final Location position;
    private Horse body;
    private Interaction head;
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
        this.rig = new Rig(tags, position, model, (float) scale, null);
        if (hittable) spawnHitbox();
    }

    public void spawnHitbox() {
        removeHitbox();
        body = position.getWorld().spawn(position, Horse.class, CreatureSpawnEvent.SpawnReason.CUSTOM, h -> {
            tags.mark(h);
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
        return (body != null && body.equals(e)) || (head != null && head.equals(e));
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
        position.set(x, y, z);
        return true;
    }

    /**
     * If blocks overlap the body, or he is stranded well above the arena floor, moves to the nearest
     * free spot: at floor level first, on top of things only if there is nothing else.
     */
    public boolean unstuck(Location centre, double leash) {
        var world = position.getWorld();
        boolean stranded = position.getY() > centre.getY() + 3.5;
        if (!stranded && Ground.fits(world, position.getX(), position.getY(), position.getZ(), scale)) return false;
        if (moveToFree(centre, leash, centre.getY(), 0)) return true;
        return !Ground.fits(world, position.getX(), position.getY(), position.getZ(), scale)
                && moveToFree(centre, leash, position.getY(), 12);
    }

    private boolean moveToFree(Location centre, double leash, double level, int climb) {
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
                    if (!Double.isNaN(y) && Ground.fits(world, x, y, z, scale)) {
                        position.set(x, y, z);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Recolours the armour trim, which marks the phase. */
    public void skin(org.bukkit.Material material) {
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
        if (age % 2 == 0) rig.render(position, yaw, pose, reveal);
    }

    public boolean hitboxLost() {
        return body != null && !body.isValid();
    }

    public boolean modelLost() {
        return !rig.intact();
    }

    public void removeHitbox() {
        if (body != null) body.remove();
        if (head != null) head.remove();
        body = null;
        head = null;
    }

    public void remove() {
        removeHitbox();
        rig.remove();
    }
}
