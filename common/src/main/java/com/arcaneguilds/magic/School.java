package com.arcaneguilds.magic;

import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

public enum School {
    ICE_MAKE(
            Path.CASTER,
            "Ice-Make",
            "Gray Fullbuster",
            "Ice-Make",
            "E25 · Gray guards against Juvia.",
            "Hold and release for a wider ice wall. Solid: blocks foes, projectiles and spells.",
            Move.ICE_MAKE_SHIELD),
    WATER(
            Path.CASTER,
            "Water",
            "Juvia Lockser",
            "Water Magic",
            "E25 · Juvia fights Gray.",
            "Sweep a broad lane with a single wave of water blades.",
            Move.WATER_SLICER),
    FIRE(
            Path.CASTER,
            "Fire",
            "Macao Conbolt",
            "Purple Flare",
            "E43 · Macao faces Wakaba.",
            "Scatter violet flame. Pellets overlap at close range.",
            Move.PURPLE_RAIN),
    WIND(
            Path.CASTER,
            "Wind",
            "Erigor",
            "Wind Magic",
            "E8 · Erigor fights Natsu.",
            "Send staggered cutting pulses through a narrow lane.",
            Move.STORM_SHRED),
    LIGHTNING(
            Path.CASTER,
            "Lightning Magic",
            "Yuri Dreyar",
            "Lightning Magic",
            "Zerø E273 · Blue Skull, before the Jade.",
            "Release a short, forward electrical discharge.",
            Move.YURI_LIGHTNING_MAGIC),
    EARTH(
            Path.CASTER,
            "Earth",
            "Jura Neekis",
            "Earth Magic",
            "E55 · Jura pins his opponent.",
            "Aim at solid ground under a foe to raise restraining spikes.",
            Move.IRON_ROCK_SPIKES),
    SWORD_MAGIC(
            Path.HOLDER,
            "Sword Magic",
            "Erza Scarlet",
            "Sword Magic",
            "E26 · Heaven’s Wheel against Aria.",
            "Blitz up to sixteen blocks and slash every foe on the way.",
            Move.HEAVENS_WHEEL_BLUMENBLATT),
    CARD_MAGIC(
            Path.HOLDER,
            "Card Magic",
            "Cana Alberona",
            "Card Magic",
            "E22 · Cana combines three cards.",
            "Stack Lightning, Reverse Tower and Lovers to call a bolt onto a foe.",
            Move.THUNDERBOLTS_FATE),
    GUNS_MAGIC(
            Path.HOLDER,
            "Guns Magic",
            "Alzack & Bisca Connell",
            "Guns Magic",
            "E42–43 · Alzack’s whirlwind / E21 · Bisca’s lock.",
            "Hold Alzack’s paired focus for a whirlwind or Bisca’s for a curved shot.",
            Move.TORNADO_SHOT,
            Move.HOMING_SHOT),
    BEAST(
            Path.TRANSFORMATION,
            "Beast",
            "Elfman Strauss",
            "Caster · Beast Soul Take Over",
            "E24 · Iron Bull arm against Sol.",
            "Morph one arm. Bare-handed punches hit hard; burns Ethernano, X to end.",
            Move.BEAST_ARM_IRON_BULL),
    DEMON(
            Path.TRANSFORMATION,
            "Demon",
            "Mirajane Strauss",
            "Caster · Satan Soul Take Over",
            "E45 · Mirajane faces Freed.",
            "Enter Satan Soul (burns Ethernano, X to end). Cast again for one Soul Extinctor.",
            Move.SATAN_SOUL,
            Move.SOUL_EXTINCTOR);

    public enum Path {
        CASTER,
        HOLDER,
        TRANSFORMATION
    }

    public final Path path;
    public final String label, character, family, scene, help, id;
    public final List<Move> moves;

    School(
            Path path,
            String label,
            String character,
            String family,
            String scene,
            String help,
            Move... moves) {
        this.path = path;
        this.label = label;
        this.character = character;
        this.family = family;
        this.scene = scene;
        this.help = help;
        this.moves = List.of(moves);
        id = "arcaneguilds:" + name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatableWithFallback("school." + id.replace(':', '.'), label);
    }

    public static School find(String id) {
        for (School s : values()) if (s.id.equals(id)) return s;
        return null;
    }
}
