package dev.bobbyboss.core.model;

/**
 * One block display: centre and size in model pixels, relative to the pivot of its bone.
 * detail 0 is essential, 3 is Ultra-only trim. accent parts are retinted when enraged.
 */
public record Cube(int bone, float cx, float cy, float cz, float sx, float sy, float sz,
                   String material, int detail, boolean accent) {
}
