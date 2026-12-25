package com.arcaneguilds.magic;

import java.util.List;

/**
 * Step 2.5: what the player menu says for each magic (Evan, Dec 9: "make sure it's specific for each
 * magic school"). Arsenals follow the Phase 2 plan's Arsenal table; full forms follow research R7
 * (docs: phase-2 plan, r7-form-timeline). Display text only: the systems behind them arrive in
 * 2.7/2.8 (Arsenal) and 2.11 (full forms), which read their real data, not this table.
 */
public final class SchoolMenu {
    private SchoolMenu() {}

    /** One magic's Arsenal: its name in the menu, what you collect, what it gives, and the step that builds it. */
    public record Arsenal(String name, String collects, String gives, String step) {}

    /** A full transformation that waits for a Prestige (and later its story quest). */
    public record FullForm(String name, int prestige) {}

    public static Arsenal arsenal(School s) {
        return switch (s) {
            case CELESTIAL_SPIRIT -> new Arsenal("Key Ring", "Silver keys first, then the twelve gold Zodiac keys.",
                    "A spirit to summon for each key, and its Star Dress at Prestige III.", "2.8");
            case SWORD_MAGIC -> new Arsenal("Armory", "Weapons and armour, Common to Legendary.",
                    "Weapons and single pieces from the start; full armour sets become forms by Prestige.", "2.8");
            case BEAST, ANIMAL_SOUL, DEMON -> new Arsenal("Soul Collection", "Souls of the creatures you defeat.",
                    "New Take Over forms, each placed at a Prestige.", "2.7");
            case CARD_MAGIC -> new Arsenal("Deck", "Magic cards, found, won and bought.", "Each card has its own spells: carry four.", "2.7");
            case GUNS_MAGIC -> new Arsenal("Gun Rack", "Guns, found, won and bought.", "Each gun has its own spells.", "2.7");
            case SOLID_SCRIPT -> new Arsenal("Lexicon", "Lost letters and words.", "Each word becomes a spell.", "2.7");
            case SCRIPT_MAGIC -> new Arsenal("Rune Book", "Dark runes copied from forbidden texts.",
                    "New runes to write: traps, barriers and self-enchantments.", "2.7");
            case SEITH_MAGIC -> new Arsenal("Doll Shelf", "Souls bound into dolls.", "More dolls and stronger possessions.", "2.7");
            case ICE_MAKE -> new Arsenal("Creature Studies", "Creatures you study or defeat.",
                    "Ice-Make that creature, as Lyon does.", "2.7");
            case HEAVENLY_BODY -> new Arsenal("Star Chart", "Constellations seen from high places at night.",
                    "New star spells.", "2.7");
            case EDOLAS_STAVES -> new Arsenal("Staff Rack", "Mystogan's staves.", "A new staff with its own spells.", "2.7");
            case TELEPORT -> new Arsenal("Waypoints", "Marks of places you've been.", "Direct Line jumps to them.", "2.7");
            case FIRE, WATER, WIND, LIGHTNING, EARTH -> new Arsenal("Places of Power",
                    "Trials at a volcano, ocean, storm and mountain.", "New spells and stronger passives.", "2.7");
            case GRAVITY_SWORD -> new Arsenal("Sword Arts", "Sword forms learned from masters you beat.",
                    "New sword techniques for your blade.", "2.7");
            case HIGH_SPEED -> new Arsenal("Speed Trials", "Courses you have run against the clock.",
                    "Faster rushes and new dash moves.", "2.7");
            case TITAN -> new Arsenal("Giant's Trophies", "Trophies from the giant foes you fell.",
                    "New Titan strikes and bigger giant forms.", "2.7");
            case SENSORY_LINK -> new Arsenal("Bonds", "Mages you have fought beside and linked.",
                    "New links: share sight, pain and strength.", "2.7");
            default -> new Arsenal("Lost Magic", "Awakened through a Lost source.", "", "3.1");
        };
    }

    /** Full forms in Prestige order; empty for magics without one. */
    public static List<FullForm> fullForms(School s) {
        return switch (s) {
            case SWORD_MAGIC -> List.of(new FullForm("Heaven's Wheel Armour", 1), new FullForm("Black Wing Armour", 1),
                    new FullForm("Flame Empress Armour", 1), new FullForm("Adamantine Armour", 1),
                    new FullForm("Clear Heart Clothing", 1), new FullForm("Armadura Fairy", 2),
                    new FullForm("Robe of Yuen", 2), new FullForm("Nakagami Armour", 3), new FullForm("Morning Star Armour", 5));
            case DEMON -> List.of(new FullForm("Satan Soul (full body)", 1), new FullForm("Satan Soul: Halphas", 2),
                    new FullForm("Satan Soul: Sitri", 3), new FullForm("Satan Soul: Mirajane Seilah", 4),
                    new FullForm("Satan Soul: Mirajane Alegria", 5));
            case BEAST -> List.of(new FullForm("Full-Body Take Over: Beast Soul", 1), new FullForm("Weretiger", 2),
                    new FullForm("Lizardman (full body)", 3));
            case ANIMAL_SOUL -> List.of(new FullForm("Animal Soul: Harpy", 1), new FullForm("Animal Soul: Cat (full body)", 2),
                    new FullForm("Animal Soul: Tigress", 3));
            case CELESTIAL_SPIRIT -> List.of(new FullForm("Star Dress (one for each gold Zodiac key)", 3));
            case SCRIPT_MAGIC -> List.of(new FullForm("Dark Écriture: Darkness", 1));
            case TITAN -> List.of(new FullForm("Giant (full body)", 1));
            case WIND -> List.of(new FullForm("Storm Mail (held)", 1));
            case HEAVENLY_BODY -> List.of(new FullForm("Meteor", 1));
            default -> List.of();
        };
    }

    /** "Caster", "Holder", "Transformation", "Misc". */
    public static String pathLabel(School s) {
        return switch (s.path) {
            case CASTER -> "Caster";
            case HOLDER -> "Holder";
            case TRANSFORMATION -> "Transformation";
            case MISC -> "Misc";
        };
    }
}
