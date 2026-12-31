package dev.bobbyboss.core.anim;

/** A clip sampled in ticks. airborne clips are not snapped to the ground. */
public interface Animation {
    Pose sample(float tick);

    /** Length in ticks; loops report their cycle length. */
    int length();

    boolean loops();
}
