package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public enum School {
    ICE_MAKE(
            Path.CASTER,
            "Frostforge",
            "Beasts and walls of ice",
            "Frostforge",
            "Move 1: a flock of ice eagles swoops onto one foe. Move 2: an ice wall (hold for wider); solid, stands until two hits break it."),
    WATER(
            Path.CASTER,
            "Water",
            "Water traps and blades",
            "Water Magic",
            "Move 1: trap one foe in a sphere of water. Move 2: sweep a broad lane with water blades."),
    FIRE(
            Path.CASTER,
            "Fire",
            "Blasts and nets of fire",
            "Purple Flare",
            "Move 1: a big blast of fire at one foe. Move 2: a net of fire traps foes around you."),
    WIND(
            Path.CASTER,
            "Wind",
            "Cutting gales and wind armour",
            "Wind Magic",
            "Move 1: two cutting wind blades at one foe. Move 2: wind armour turns arrows and throws back attackers."),
    LIGHTNING(
            Path.CASTER,
            "Lightning Magic",
            "Bolts and rings of lightning",
            "Lightning Magic",
            "Move 1: a lightning bolt at one foe. Move 2: four lacrima orbs strike everything in a ring."),
    EARTH(
            Path.CASTER,
            "Earth",
            "Stone spikes and walls",
            "Earth Magic",
            "Move 1: spikes pin one foe (aim at the ground under it). Move 2: a solid rock wall rises in front of you (hold for wider)."),
    SWORD_MAGIC(
            Path.HOLDER,
            "Requip Magic",
            "Swords and changing armour",
            "Requip: The Knight",
            "Armour and weapons bring their own spells, and {key:swap_item} changes them. Plain Steel Armour cuts one foe with a cross slash. Knight's Halberd cleaves everyone in front of you."),
    CARD_MAGIC(
            Path.HOLDER,
            "Card Magic",
            "Enchanted cards",
            "Card Magic",
            "Each card has its own spells, and {key:swap_item} draws the next. Ember Card: a flame burst at one foe. Spark Card: lightning onto a group."),
    GUNS_MAGIC(
            Path.HOLDER,
            "Guns Magic",
            "Magic pistols and rifles",
            "Guns Magic",
            "Each gun has its own spells, and {key:swap_item} draws the next. Iron Flintlock: a curving shot at one foe. Brass Revolver: a whirlwind down a lane."),
    BEAST(
            Path.TRANSFORMATION,
            "Beast",
            "Beast arms and full beast forms",
            "Caster · Beast Soul Take Over",
            "Move 1: an iron arm, bare-handed punches hit hard. Move 2: Lizardman scales shrug off blows. Burn Mana, {key:exit_form} to end."),
    DEMON(
            Path.TRANSFORMATION,
            "Demon",
            "Demon forms and dark blasts",
            "Caster · Satan Soul Take Over",
            "Move 2 enters Satan Soul (burns Mana, {key:exit_form} to end). Move 1 then fires one Soul Extinctor."),
    CELESTIAL_SPIRIT(
            Path.HOLDER,
            "Celestial Spirit",
            "Keys that call star spirits",
            "Celestial Spirit Magic",
            "{key:swap_item} takes your next key and calls its spirit to fight beside you. Taurus: a kick, and the bull's axe. Canis Minor: a little dog who cheers you on."),
    SOLID_SCRIPT(
            Path.MISC,
            "Solid Script",
            "Words that turn solid",
            "Solid Script",
            "Move 1: hurls blazing FIRE letters at one foe. Move 2: GUARD solidifies into a solid letter wall (hold for wider)."),
    SCRIPT_MAGIC(
            Path.MISC,
            "Dark Runes",
            "Dark runes and wards",
            "Letter Magic · Dark Runes",
            "Move 1: Pain pulses damage over 2 s on one foe. Move 2: Reflection raises a solid wall that returns projectiles and spells (hold for wider)."),
    ANIMAL_SOUL(
            Path.TRANSFORMATION,
            "Animal Soul",
            "Quick animal forms",
            "Take Over · Animal Soul",
            "Move 1: Cat lands a fast three-claw combo. Move 2: Penguin leaps and slams nearby foes. {key:exit_form} exits early."),
    SEITH_MAGIC(
            Path.HOLDER,
            "Seith Magic",
            "Floating soul dolls",
            "Seith Magic",
            "Each totem and doll has its own spells, and {key:swap_item} draws the next. Threaded Wood Totem: a crescent beam. Carved Soul Spools: a solid doll wall (hold for wider)."),
    EDOLAS_STAVES(
            Path.HOLDER,
            "Wayfarer Staves",
            "Five spell staves",
            "Wayfarer Staves",
            "Each staff has its own spells, and {key:swap_item} draws the next. Lacrima Reed Staff: waves erupt under one foe. Lacrima Fork Staff: Sacred Song blasts through five circles."),
    GRAVITY_SWORD(
            Path.HOLDER,
            "Gravity Sword",
            "A sheathed sword and gravity",
            "Gravity & Undrawn Sword",
            "Each blade has its own spells, and {key:swap_item} draws the next. Weighted Practice Blade: a cut too fast to see. Stone-Weighted Scabbard: Gravity Change crushes nearby foes."),
    HEAVENLY_BODY(
            Path.MISC,
            "Heavenly Body",
            "Falling stars",
            "Heavenly Body Magic",
            "Move 1: Altairis hurls a dark starlight orb. Move 2: Grand Chariot drops seven star strikes on an area."),
    HIGH_SPEED(
            Path.MISC,
            "High Speed",
            "Rushes too fast to see",
            "High Speed Magic",
            "Move 1: Falcon Heavenward dashes in and launches one foe skyward. Move 2: High Speed: Rush slices through a line of foes."),
    TELEPORT(
            Path.MISC,
            "Teleport",
            "Warps and swaps",
            "Teleportation Magic",
            "Move 1: Direct Line warps behind a foe for a sudden strike. Move 2: Direct Line: Rescue swaps an ally out of danger or blinks clear."),
    TITAN(
            Path.MISC,
            "Titan",
            "Giant fists and feet",
            "Giant Magic",
            "Move 1: Giant: Fist enlarges an arm for a heavy punch. Move 2: Giant: Stomp unleashes a shockwave ring around your feet."),
    SENSORY_LINK(
            Path.MISC,
            "Sensory Link",
            "Shared pain and light blades",
            "Maguilty Sense",
            "Move 1: Maguilty Sodom hurls curved teal pain blades. Move 2: Maguilty Rays rains golden blade volleys across an area."),
    ARC_OF_EMBODIMENT("Arc of Embodiment"),
    ARC_OF_TIME("Arc of Time"),
    CRASH("Crash"),
    FIRE_DRAGON_SLAYER("Fire Dragon"),
    FIRE_GOD_SLAYER("Fire God"),
    ICE_DEVIL_SLAYER("Ice Devil Slayer"),
    IRON_DRAGON_SLAYER("Iron Dragon"),
    LIGHTNING_DRAGON_SLAYER("Lightning Dragon"),
    LIGHTNING_GOD_SLAYER("Lightning God"),
    MEMORY_MAKE("Memory Forge"),
    POISON_DRAGON_SLAYER("Poison Dragon"),
    SHADOW_DRAGON_SLAYER("Shadow Dragon"),
    SKY_DRAGON_SLAYER("Sky Dragon"),
    SKY_GOD_SLAYER("Sky God"),
    WHITE_DRAGON_SLAYER("White Dragon");

    public enum Path {
        CASTER,
        HOLDER,
        TRANSFORMATION,
        MISC
    }

    public final boolean lostMagic;
    public final Path path;

    School(String label) {
        this(Path.CASTER, label, "", "Lost Magic", "", true);
    }
    /** {@code style} is the short line beside the school's name: what its magic does. */
    public final String label, style, family, help, id;

    School(Path path, String label, String style, String family, String help) {
        this(path, label, style, family, help, false);
    }

    School(Path path, String label, String style, String family, String help, boolean lostMagic) {
        this.lostMagic = lostMagic;
        this.path = path;
        this.label = label;
        this.style = style;
        this.family = family;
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

    /** What a new mage of a Holder school starts with, by name; empty for every other magic. */
    public List<String> startGear() {
        var s = MagicKits.active().schools().get(id);
        if (s == null) return List.of();
        return s.startItems().stream().map(s::arsenalEntry).filter(java.util.Objects::nonNull).map(com.arcaneguilds.magic.kit.ArsenalEntry::title).toList();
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
