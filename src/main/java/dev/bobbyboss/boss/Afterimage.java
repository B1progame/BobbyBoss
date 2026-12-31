package dev.bobbyboss.boss;

import dev.bobbyboss.core.model.HorseModel;
import dev.bobbyboss.model.Rig;
import dev.bobbyboss.util.Tags;
import dev.bobbyboss.vfx.Effect;

/** A frozen glass copy of a fighter that fades out after half a second. */
final class Afterimage implements Effect {
    private final Rig rig;
    private int age;

    Afterimage(Tags tags, Fighter source) {
        this.rig = new Rig(tags, source.position(), HorseModel.create(source.variant).reduced(0, 30),
                (float) source.scale, "YELLOW_STAINED_GLASS");
        rig.render(source.position(), source.yaw(), source.pose(), 1, 2);
    }

    @Override
    public boolean tick() {
        return ++age < 12;
    }

    @Override
    public void remove() {
        rig.remove();
    }
}
