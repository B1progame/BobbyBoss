package dev.bobbyboss.core.anim;

/** Easing curves over 0..1. */
public enum Ease {
    LINEAR, IN, OUT, IN_OUT, BACK_OUT, SNAP;

    public float apply(float t) {
        t = Math.clamp(t, 0f, 1f);
        return switch (this) {
            case LINEAR -> t;
            case IN -> t * t;
            case OUT -> 1 - (1 - t) * (1 - t);
            case IN_OUT -> t * t * (3 - 2 * t);
            case BACK_OUT -> {
                float u = t - 1;
                yield 1 + u * u * (2.7f * u + 1.7f);
            }
            case SNAP -> t * t * t;
        };
    }
}
