package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public enum School {
    ICE_MAKE(
            Path.CASTER,
            "Ice-Make",
            "Gray Fullbuster & Lyon Vastia",
            "Ice-Make",
            "E17 · Lyon shapes living ice beasts; E25 · Gray guards against Juvia.",
            "Move 1: a flock of ice eagles swoops onto one foe. Move 2: an ice wall (hold for wider); solid, stands until two hits break it."),
    WATER(
            Path.CASTER,
            "Water",
            "Juvia Lockser",
            "Water Magic",
            "E25 · Juvia fights Gray.",
            "Move 1: trap one foe in a sphere of water. Move 2: sweep a broad lane with water blades."),
    FIRE(
            Path.CASTER,
            "Fire",
            "Macao Conbolt",
            "Purple Flare",
            "E43 · Macao faces Wakaba.",
            "Move 1: violet flame bullets at one foe. Move 2: a net of fire traps foes around you."),
    WIND(
            Path.CASTER,
            "Wind",
            "Erigor",
            "Wind Magic",
            "E8 · Erigor fights Natsu.",
            "Move 1: two cutting wind blades at one foe. Move 2: wind armor turns arrows and throws back attackers."),
    LIGHTNING(
            Path.CASTER,
            "Lightning Magic",
            "Yuri Dreyar",
            "Lightning Magic",
            "Zerø E273 · Blue Skull, before the Jade.",
            "Move 1: a lightning bolt at one foe. Move 2: four lacrima orbs strike everything in a ring."),
    EARTH(
            Path.CASTER,
            "Earth",
            "Jura Neekis",
            "Earth Magic",
            "E55 · Jura pins his opponent.",
            "Move 1: spikes pin one foe (aim at the ground under it). Move 2: a solid rock wall rises in front of you (hold for wider)."),
    SWORD_MAGIC(
            Path.HOLDER,
            "Requip Magic",
            "Erza Scarlet",
            "Requip: The Knight",
            "E26 · Heaven’s Wheel against Aria.",
            "Move 1: dash and cut one foe with a cross slash. Move 2: blitz up to sixteen blocks, slashing every foe."),
    CARD_MAGIC(
            Path.HOLDER,
            "Card Magic",
            "Cana Alberona",
            "Card Magic",
            "E22 · Cana combines three cards.",
            "Move 1: a curve of cards fires a flame burst at one foe. Move 2: three cards call lightning onto a group."),
    GUNS_MAGIC(
            Path.HOLDER,
            "Guns Magic",
            "Alzack & Bisca Connell",
            "Guns Magic",
            "E42–43 · Alzack’s whirlwind / E21 · Bisca’s lock.",
            "Either focus. Move 1: a curving shot at one foe. Move 2: a whirlwind down a lane."),
    BEAST(
            Path.TRANSFORMATION,
            "Beast",
            "Elfman Strauss",
            "Caster · Beast Soul Take Over",
            "E24 · Iron Bull arm against Sol.",
            "Move 1: an iron arm, bare-handed punches hit hard. Move 2: Lizardman scales shrug off blows. Burn Mana, {key:exit_form} to end."),
    DEMON(
            Path.TRANSFORMATION,
            "Demon",
            "Mirajane Strauss",
            "Caster · Satan Soul Take Over",
            "E45 · Mirajane faces Freed.",
            "Move 2 enters Satan Soul (burns Mana, {key:exit_form} to end). Move 1 then fires one Soul Extinctor."),
    CELESTIAL_SPIRIT(
            Path.HOLDER,
            "Celestial Spirit",
            "Lucy Heartfilia",
            "Celestial Spirit Magic",
            "E27 · Leo stands before the King.",
            "Keep Leo & Aquarius keys in inventory. Move 1: Leo's light punch. Move 2: Aquarius's wave (splashes you too until it reaches Lv 5)."),
    SOLID_SCRIPT(
            Path.MISC,
            "Solid Script",
            "Levy McGarden",
            "Solid Script",
            "E21 · Levy fights with written words.",
            "Move 1: hurls blazing FIRE letters at one foe. Move 2: GUARD solidifies into a solid letter wall (hold for wider)."),
    SCRIPT_MAGIC(
            Path.MISC,
            "Dark Écriture",
            "Freed Justine",
            "Letter Magic · Dark Écriture",
            "E45 · Freed carves runes into combat.",
            "Move 1: Pain pulses damage over 2 s on one foe. Move 2: Reflection raises a solid wall that returns projectiles and spells (hold for wider)."),
    ANIMAL_SOUL(
            Path.TRANSFORMATION,
            "Animal Soul",
            "Lisanna Strauss",
            "Take Over · Animal Soul",
            "E96 · Lisanna springs back into fight.",
            "Move 1: Cat lands a fast three-claw combo. Move 2: Penguin leaps and slams nearby foes. {key:exit_form} exits early."),
    SEITH_MAGIC(
            Path.HOLDER,
            "Seith Magic",
            "Bickslow",
            "Seith Magic",
            "E44 · Bickslow arrays his soul dolls.",
            "Hold soul dolls. Move 1: Line Formation fires a crescent beam. Move 2: X Formation raises a solid doll wall (hold for wider)."),
    EDOLAS_STAVES(
            Path.HOLDER,
            "Edolas Staves",
            "Mystogan",
            "Edolas Staves",
            "E43 · Mystogan plants five staves.",
            "Hold Edolas staves. Move 1: purple waves erupt under one foe. Move 2: Sacred Song blasts through five circles."),
    GRAVITY_SWORD(
            Path.HOLDER,
            "Gravity Sword",
            "Kagura Mikazuchi",
            "Gravity & Undrawn Sword",
            "E182 · Kagura steps with Archenemy sheathed.",
            "Hold Archenemy. Move 1: blink-fast sheathed cut pushes one foe down. Move 2: Gravity Change crushes nearby foes."),
    HEAVENLY_BODY(
            Path.MISC,
            "Heavenly Body",
            "Jellal Fernandes",
            "Heavenly Body Magic",
            "E39 · Jellal raises seven stars.",
            "Move 1: Altairis hurls a dark starlight orb. Move 2: Grand Chariot drops seven star strikes on an area."),
    HIGH_SPEED(
            Path.MISC,
            "High Speed",
            "Jet",
            "High Speed Magic",
            "E12 · Jet blurs down the courtyard.",
            "Move 1: Falcon Heavenward dashes in and launches one foe skyward. Move 2: High Speed: Rush slices through a line of foes."),
    TELEPORT(
            Path.MISC,
            "Teleport",
            "Mest Gryder",
            "Teleportation Magic",
            "E100 · Mest blinks across the battlefield.",
            "Move 1: Direct Line warps behind a foe for a sudden strike. Move 2: Direct Line: Rescue swaps an ally out of danger or blinks clear."),
    TITAN(
            Path.MISC,
            "Titan",
            "Makarov Dreyar",
            "Giant Magic",
            "E105 · Makarov enlarges one iron-strong fist.",
            "Move 1: Giant: Fist enlarges an arm for a heavy punch. Move 2: Giant: Stomp unleashes a shockwave ring around your feet."),
    SENSORY_LINK(
            Path.MISC,
            "Sensory Link",
            "Meredy",
            "Maguilty Sense",
            "E108 · Meredy summons teal and gold blades.",
            "Move 1: Maguilty Sodom hurls curved teal pain blades. Move 2: Maguilty Rays rains golden blade volleys across an area."),
    ARC_OF_EMBODIMENT("Arc of Embodiment"),
    ARC_OF_TIME("Arc of Time"),
    CRASH("Crash"),
    FIRE_DRAGON_SLAYER("Fire Dragon Slayer"),
    FIRE_GOD_SLAYER("Fire God Slayer"),
    ICE_DEVIL_SLAYER("Ice Devil Slayer"),
    IRON_DRAGON_SLAYER("Iron Dragon Slayer"),
    LIGHTNING_DRAGON_SLAYER("Lightning Dragon Slayer"),
    LIGHTNING_GOD_SLAYER("Lightning God Slayer"),
    MEMORY_MAKE("Memory-Make"),
    POISON_DRAGON_SLAYER("Poison Dragon Slayer"),
    SHADOW_DRAGON_SLAYER("Shadow Dragon Slayer"),
    SKY_DRAGON_SLAYER("Sky Dragon Slayer"),
    SKY_GOD_SLAYER("Sky God Slayer"),
    WHITE_DRAGON_SLAYER("White Dragon Slayer");

    public enum Path {
        CASTER,
        HOLDER,
        TRANSFORMATION,
        MISC
    }

    public final boolean lostMagic;
    public final Path path;

    School(String label) {
        this(Path.CASTER, label, "", "Lost Magic", "", "", true);
    }
    public final String label, character, family, scene, help, id;

    School(Path path, String label, String character, String family, String scene, String help) {
        this(path, label, character, family, scene, help, false);
    }

    School(Path path, String label, String character, String family, String scene, String help, boolean lostMagic) {
        this.lostMagic = lostMagic;
        this.path = path;
        this.label = label;
        this.character = character;
        this.family = family;
        this.scene = scene;
        this.help = help;
        id = "arcaneguilds:" + name().toLowerCase(Locale.ROOT);
    }

    /** The starter MoveDefs for this school from {@link MagicKits#active()}, in slot order. */
    public List<MoveDef> starterDefs() {
        var catalog = MagicKits.active();
        var s = catalog.schools().get(id);
        if (s == null) return List.of();
        var out = new ArrayList<MoveDef>(2);
        for (String moveId : s.starterMoves()) {
            MoveDef d = catalog.move(moveId);
            if (d != null) out.add(d);
        }
        return List.copyOf(out);
    }

    /** The items a Holder school's moves need, each once, in slot order (Guns: both foci). */
    public List<String> foci() {
        return starterDefs().stream().flatMap(m -> m.focusPaths().stream()).distinct().toList();
    }

    public Component title() {
        return Component.translatableWithFallback("school." + id.replace(':', '.'), label);
    }

    public static School find(String id) {
        // Dynamic Ice-Make merged into Ice-Make (Evan, 2026-12-08); its players keep their magic.
        if ("arcaneguilds:dynamic_ice_make".equals(id)) return ICE_MAKE;
        for (School s : values()) if (s.id.equals(id)) return s;
        return null;
    }
}
