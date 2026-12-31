package dev.bobbyboss.core.model;

/** A joint. Pivot is relative to the parent pivot; restX is the rest pitch in degrees. */
public record Bone(int index, String name, int parent, float px, float py, float pz, float restX) {
}
