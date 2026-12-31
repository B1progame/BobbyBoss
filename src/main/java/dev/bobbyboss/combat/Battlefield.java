package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.config.Settings;
import dev.bobbyboss.util.Tags;
import dev.bobbyboss.vfx.Effect;
import dev.bobbyboss.vfx.Vfx;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** What an attack may see and do. Implemented by the encounter. */
public interface Battlefield {
    Settings settings();

    Tags tags();

    Vfx vfx();

    /** Survival or adventure players alive inside the arena. */
    List<Player> targets();

    Location centre();

    /** The original, for attacks that act together with him. */
    Fighter boss();

    double radius();

    void effect(Effect effect);

    /** Damage through normal armour and shields, with knockback away from the given origin. */
    void hit(Player player, Fighter source, double damage, Location origin, double knockback);

    void warn(String attackKey);

    /** Short instruction on how to survive the attack. */
    void hint(String langKey);

    /** Heals the boss by a fraction of maximum health. */
    void heal(double fraction);

    /** The charge ran into terrain. */
    void stagger(Fighter fighter);
}
