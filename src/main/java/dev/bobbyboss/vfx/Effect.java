package dev.bobbyboss.vfx;

/** A timed effect owned by an encounter and ticked by it. */
public interface Effect {
    /** Returns false once finished; remove() is then called. */
    boolean tick();

    default void remove() {
    }
}
