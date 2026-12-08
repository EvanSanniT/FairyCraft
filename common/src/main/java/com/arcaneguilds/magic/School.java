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
            "Move 1: three ice lances at one foe. Move 2: an ice wall (hold for wider); solid, stands until two hits break it.",
            Move.ICE_MAKE_LANCE,
            Move.ICE_MAKE_SHIELD),
    WATER(
            Path.CASTER,
            "Water",
            "Juvia Lockser",
            "Water Magic",
            "E25 · Juvia fights Gray.",
            "Move 1: trap one foe in a sphere of water. Move 2: sweep a broad lane with water blades.",
            Move.WATER_LOCK,
            Move.WATER_SLICER),
    FIRE(
            Path.CASTER,
            "Fire",
            "Macao Conbolt",
            "Purple Flare",
            "E43 · Macao faces Wakaba.",
            "Move 1: violet flame bullets at one foe. Move 2: a net of fire traps foes around you.",
            Move.PURPLE_RAIN,
            Move.PURPLE_NET),
    WIND(
            Path.CASTER,
            "Wind",
            "Erigor",
            "Wind Magic",
            "E8 · Erigor fights Natsu.",
            "Move 1: two cutting wind blades at one foe. Move 2: wind armor turns arrows and throws back attackers.",
            Move.STORM_SHRED,
            Move.STORM_MAIL),
    LIGHTNING(
            Path.CASTER,
            "Lightning Magic",
            "Yuri Dreyar",
            "Lightning Magic",
            "Zerø E273 · Blue Skull, before the Jade.",
            "Move 1: a lightning bolt at one foe. Move 2: four lacrima orbs strike everything in a ring.",
            Move.YURI_LIGHTNING_MAGIC,
            Move.THUNDER_PALACE),
    EARTH(
            Path.CASTER,
            "Earth",
            "Jura Neekis",
            "Earth Magic",
            "E55 · Jura pins his opponent.",
            "Move 1: spikes pin one foe (aim at the ground under it). Move 2: a solid rock wall rises in front of you.",
            Move.IRON_ROCK_SPIKES,
            Move.IRON_ROCK_WALL),
    SWORD_MAGIC(
            Path.HOLDER,
            "Requip Magic",
            "Erza Scarlet",
            "Requip: The Knight",
            "E26 · Heaven’s Wheel against Aria.",
            "Move 1: dash and cut one foe with a cross slash. Move 2: blitz up to sixteen blocks, slashing every foe.",
            Move.BLACK_WING_MOON_FLASH,
            Move.HEAVENS_WHEEL_BLUMENBLATT),
    CARD_MAGIC(
            Path.HOLDER,
            "Card Magic",
            "Cana Alberona",
            "Card Magic",
            "E22 · Cana combines three cards.",
            "Move 1: a curve of cards fires a flame burst at one foe. Move 2: three cards call lightning onto a group.",
            Move.EXPLOSION_CARDS,
            Move.THUNDERBOLTS_FATE),
    GUNS_MAGIC(
            Path.HOLDER,
            "Guns Magic",
            "Alzack & Bisca Connell",
            "Guns Magic",
            "E42–43 · Alzack’s whirlwind / E21 · Bisca’s lock.",
            "Either focus: Z a curving shot at one foe, X a whirlwind down a lane.",
            Move.HOMING_SHOT,
            Move.TORNADO_SHOT),
    BEAST(
            Path.TRANSFORMATION,
            "Beast",
            "Elfman Strauss",
            "Caster · Beast Soul Take Over",
            "E24 · Iron Bull arm against Sol.",
            "Move 1: an iron arm, bare-handed punches hit hard. Move 2: Lizardman scales shrug off blows. Burn Ethernano, V to end.",
            Move.BEAST_ARM_IRON_BULL,
            Move.BEAST_SOUL_LIZARDMAN),
    DEMON(
            Path.TRANSFORMATION,
            "Demon",
            "Mirajane Strauss",
            "Caster · Satan Soul Take Over",
            "E45 · Mirajane faces Freed.",
            "Move 2 enters Satan Soul (burns Ethernano, V to end). Move 1 then fires one Soul Extinctor.",
            Move.SOUL_EXTINCTOR,
            Move.SATAN_SOUL);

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

    /** The items a Holder school's moves need, each once, in slot order (Guns: both foci). */
    public List<String> foci() {
        return moves.stream().map(m -> m.focus).filter(f -> !f.isEmpty()).distinct().toList();
    }

    public Component title() {
        return Component.translatableWithFallback("school." + id.replace(':', '.'), label);
    }

    public static School find(String id) {
        for (School s : values()) if (s.id.equals(id)) return s;
        return null;
    }
}
