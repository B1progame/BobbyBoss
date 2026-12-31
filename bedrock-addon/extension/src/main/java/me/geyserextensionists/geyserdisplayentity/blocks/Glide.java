package me.geyserextensionists.geyserdisplayentity.blocks;

/** A straight-line move over a number of ticks, like Java's teleport_duration. */
public record Glide(Vector3 from, Vector3 to, int ticks) {

    public record Vector3(float x, float y, float z) {}

    public Vector3 position(int tick) {
        if (ticks <= 0 || tick >= ticks) return to;
        if (tick <= 0) return from;
        float t = (float) tick / ticks;
        return new Vector3(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t, from.z + (to.z - from.z) * t);
    }

    public boolean done(int tick) {
        return tick >= ticks;
    }
}
