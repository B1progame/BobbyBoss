package dev.bobbyboss.combat;

import dev.bobbyboss.boss.Fighter;
import dev.bobbyboss.core.model.Variant;
import dev.bobbyboss.vfx.Prop;
import dev.bobbyboss.vfx.Vfx;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;

/** Each elite's signature: colour, particle, idle aura, arrival and death. */
public final class EliteFx {
    private static final Particle.DustOptions SWIFT = dust(190, 240, 255);
    private static final Particle.DustOptions HEAVY = dust(125, 100, 80);
    private static final Particle.DustOptions GUARDIAN = dust(255, 235, 140);
    private static final Particle.DustOptions TRICKSTER = dust(170, 60, 255);

    private EliteFx() {
    }

    private static Particle.DustOptions dust(int r, int g, int b) {
        return new Particle.DustOptions(Color.fromRGB(r, g, b), 1.7f);
    }

    public static Particle.DustOptions colour(Variant v) {
        return switch (v) {
            case SWIFT -> SWIFT;
            case HEAVY -> HEAVY;
            case GUARDIAN -> GUARDIAN;
            case TRICKSTER -> TRICKSTER;
            default -> Vfx.GOLD;
        };
    }

    private static Particle mote(Variant v) {
        return switch (v) {
            case SWIFT -> Particle.CLOUD;
            case HEAVY -> Particle.LARGE_SMOKE;
            case GUARDIAN -> Particle.END_ROD;
            default -> Particle.WITCH;
        };
    }

    private static Material shard(Variant v) {
        return switch (v) {
            case SWIFT -> Material.LIGHT_BLUE_STAINED_GLASS;
            case HEAVY -> Material.COBBLED_DEEPSLATE;
            case GUARDIAN -> Material.GOLD_BLOCK;
            default -> Material.PURPLE_STAINED_GLASS;
        };
    }

    /** Every five ticks while it lives. */
    public static void aura(Battlefield field, Fighter f, int age) {
        Vfx vfx = field.vfx();
        Location at = f.position();
        double a = age * .12;
        for (int i = 0; i < 3; i++) {
            double angle = a + i * Math.PI * 2 / 3;
            double height = f.variant == Variant.HEAVY ? .2 : f.variant == Variant.SWIFT ? .9 : 1.4;
            vfx.cloud(colour(f.variant), at.clone().add(Math.cos(angle) * f.scale, height * f.scale,
                    Math.sin(angle) * f.scale), 2, .08);
        }
        vfx.particle(mote(f.variant), at.clone().add(0, f.scale, 0), 1, .5 * f.scale, .01);
    }

    public static void arrive(Battlefield field, Fighter f) {
        burst(field, f, Sound.ENTITY_EVOKER_CAST_SPELL);
        field.vfx().ring(f.position(), 3, colour(f.variant));
    }

    public static void death(Battlefield field, Fighter f) {
        burst(field, f, switch (f.variant) {
            case SWIFT -> Sound.ENTITY_BREEZE_DEATH;
            case HEAVY -> Sound.ENTITY_IRON_GOLEM_DEATH;
            case GUARDIAN -> Sound.BLOCK_BEACON_DEACTIVATE;
            default -> Sound.ENTITY_ILLUSIONER_DEATH;
        });
        field.vfx().sound(f.position(), Sound.ENTITY_HORSE_DEATH, 1.5f, 1.2f);
    }

    private static void burst(Battlefield field, Fighter f, Sound sound) {
        Vfx vfx = field.vfx();
        Location at = f.position().add(0, f.scale, 0);
        vfx.cloud(colour(f.variant), at, 50, f.scale);
        vfx.particle(mote(f.variant), at, 30, .8, .15);
        vfx.sound(at, sound, 2f, 1f);
        Material material = shard(f.variant);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            field.effect(new Prop(field.tags(), at, material, 18, t -> Prop.box(Math.cos(a) * t * .18,
                    t * .22 - t * t * .012, Math.sin(a) * t * .18, .35, .35, .35, t * .4, t * .3)));
        }
    }
}
