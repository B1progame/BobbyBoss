package dev.bobbyboss.core.anim;

/** Plays one clip at a time, cross-fading from whatever was on screen before. */
public final class AnimationController {
    private static final int BLEND_TICKS = 5;

    private Clip clip = Clip.IDLE;
    private Animation animation = Clip.IDLE.animation();
    private Pose from = new Pose();
    private Pose current = new Pose();
    private float time;
    private float age;
    private float speed = 1;
    private float hurt = -1;
    private Animation flourish;
    private float flourishTime;
    private float flourishSpeed = 1;

    public void play(Clip next) {
        play(next, 1);
    }

    public void play(Clip next, float playbackSpeed) {
        speed = playbackSpeed;
        if (next == clip && animation.loops()) return;
        from = current;
        clip = next;
        animation = next.animation();
        time = 0;
        age = 0;
    }

    /** Additive flinch that does not interrupt the running clip. */
    public void flinch() {
        if (hurt < 0) hurt = 0;
    }

    /** Additive attack signature on top of the running clip. */
    public void flourish(Animation added, float playbackSpeed) {
        flourish = added;
        flourishSpeed = playbackSpeed;
        flourishTime = 0;
    }

    /** Clips that already act big only get a touch of the signature, so the two never fold him up. */
    public static float weight(Clip under) {
        return switch (under) {
            case IDLE, WALK, TROT, TURN, STAGGER -> 1f;
            case GALLOP, CHARGE -> .4f;
            default -> .3f;
        };
    }

    public Pose tick(float ticks) {
        time += ticks * speed;
        age += ticks;
        Pose target = animation.sample(time);
        current = age >= BLEND_TICKS ? target : Pose.lerp(from, target, Ease.IN_OUT.apply(age / BLEND_TICKS));
        Pose shown = current;
        if (flourish != null) {
            shown = new Pose().add(current)
                    .add(Pose.blend(flourish.sample(flourishTime), weight(clip)));
            flourishTime += ticks * flourishSpeed;
            if (flourishTime >= flourish.length()) flourish = null;
        }
        if (hurt < 0) return shown;
        Animation flinch = Clip.HURT.animation();
        Pose out = new Pose().add(shown).add(flinch.sample(hurt));
        hurt += ticks;
        if (hurt >= flinch.length()) hurt = -1;
        return out;
    }

    public Clip clip() {
        return clip;
    }

    public boolean finished() {
        return !animation.loops() && time >= animation.length();
    }
}
