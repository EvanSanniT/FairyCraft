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
            Move.SATAN_SOUL),
    CELESTIAL_SPIRIT(
            Path.HOLDER,
            "Celestial Spirit",
            "Lucy Heartfilia",
            "Celestial Spirit Magic",
            "E27 · Leo stands before the King.",
            "Keep Leo & Aquarius keys in inventory. Move 1: Leo's light punch. Move 2: Aquarius's wave (splashes you for 1).",
            Move.OPEN_GATE_LEO,
            Move.OPEN_GATE_AQUARIUS),
    SOLID_SCRIPT(
            Path.CASTER,
            "Solid Script",
            "Levy McGarden",
            "Solid Script",
            "E21 · Levy fights with written words.",
            "Move 1: hurls blazing FIRE letters at one foe. Move 2: GUARD solidifies into a protective letter barrier.",
            Move.SOLID_SCRIPT_FIRE,
            Move.SOLID_SCRIPT_GUARD),
    SCRIPT_MAGIC(
            Path.CASTER,
            "Dark Écriture",
            "Freed Justine",
            "Letter Magic · Dark Écriture",
            "E45 · Freed carves runes into combat.",
            "Move 1: Pain pulses damage over 2 s on one foe. Move 2: Reflection returns projectiles and spells.",
            Move.DARK_ECRITURE_PAIN,
            Move.DARK_ECRITURE_REFLECTION),
    ANIMAL_SOUL(
            Path.TRANSFORMATION,
            "Animal Soul",
            "Lisanna Strauss",
            "Take Over · Animal Soul",
            "E96 · Lisanna springs back into fight.",
            "Move 1: Cat lands a fast three-claw combo. Move 2: Penguin leaps and slams nearby foes. V exits early.",
            Move.ANIMAL_SOUL_CAT,
            Move.ANIMAL_SOUL_PENGUIN),
    SEITH_MAGIC(
            Path.HOLDER,
            "Seith Magic",
            "Bickslow",
            "Seith Magic",
            "E44 · Bickslow arrays his soul dolls.",
            "Hold soul dolls. Move 1: Line Formation fires a crescent beam. Move 2: X Formation raises a doll shield.",
            Move.LINE_FORMATION,
            Move.X_FORMATION),
    EDOLAS_STAVES(
            Path.HOLDER,
            "Edolas Staves",
            "Mystogan",
            "Edolas Staves",
            "E43 · Mystogan plants five staves.",
            "Hold Edolas staves. Move 1: purple waves erupt under one foe. Move 2: Sacred Song blasts through five circles.",
            Move.GROUND_SHATTERING_WAVE,
            Move.FIVE_LAYERED_SACRED_SONG),
    DYNAMIC_ICE_MAKE(
            Path.CASTER,
            "Dynamic Ice-Make",
            "Lyon Vastia",
            "Ice-Make (Dynamic)",
            "E17 · Lyon shapes living ice beasts.",
            "Move 1: a flock of ice eagles swoops onto one foe. Move 2: a serpentine snow dragon sweeps the lane.",
            Move.ICE_MAKE_EAGLE,
            Move.ICE_MAKE_SNOW_DRAGON),
    GRAVITY_SWORD(
            Path.HOLDER,
            "Gravity Sword",
            "Kagura Mikazuchi",
            "Gravity & Undrawn Sword",
            "E182 · Kagura steps with Archenemy sheathed.",
            "Hold Archenemy. Move 1: blink-fast sheathed cut pushes one foe down. Move 2: Gravity Change crushes nearby foes.",
            Move.UNDRAWN_SLICE_KATA,
            Move.GRAVITY_CHANGE),
    HEAVENLY_BODY(
            Path.CASTER,
            "Heavenly Body",
            "Jellal Fernandes",
            "Heavenly Body Magic",
            "E39 · Jellal raises seven stars.",
            "Move 1: Altairis hurls a dark starlight orb. Move 2: Grand Chariot drops seven star strikes on an area.",
            Move.ALTAIRIS,
            Move.GRAND_CHARIOT);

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
