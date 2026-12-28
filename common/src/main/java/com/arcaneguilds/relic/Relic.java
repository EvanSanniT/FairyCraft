package com.arcaneguilds.relic;

/**
 * The ten relics. There are only {@link #COPIES} of each on a server, ever, numbered in the order they are found. They do
 * nothing but be shown off (docs/magic/relics.md). Each hides in one place; {@code chance} is for one try there.
 */
public enum Relic {
    CROWN("Crown of the Hundredth Beast", 0xD8374F, "Only for those who empty Pandemonium.", .10),
    COMPASS("The Keeper's Crooked Compass", 0xE8BD45, "It points to the end of the Sky Labyrinth.", .025),
    TOOTH("The Ape King's Toothache", 0xBFE6FA, "Hit a king of the snow until something falls out.", .02),
    FLUTE("The Flute That Won't Play", 0xC07AF0, "A reaper hums its tune, again and again.", .02),
    BOLT("Last Bolt of the Great Cannon", 0xFF9A4A, "The master of a guild that walks still looks for it.", .02),
    BELL("The Drowned Bell", 0x8CC9B0, "Marked on a treasure map, somewhere.", .015),
    BOOT("The Golden Boot", 0xFFD75A, "Everyone has fished up a boot. Not this one.", 1 / 700.0),
    MOON("Bottled Moonlight", 0xFFE9A0, "Something out there drank the moon. Look at night.", 1 / 2500.0),
    STAMP("The First Request Stamp", 0xE0705A, "It turns up on a finished job, if you finish enough.", 1 / 300.0),
    STAR("The Star That Fell Twice", 0xFFF3C0, "The great beasts of the wild swallow what falls from the sky.", .02);

    public static final int COPIES = 10;

    public final String title;
    public final int colour;
    /** Where to look, said in a riddle. */
    public final String clue;
    public final double chance;

    Relic(String title, int colour, String clue, double chance) {
        this.title = title;
        this.colour = colour;
        this.clue = clue;
        this.chance = chance;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public static Relic of(String id) {
        for (var r : values()) if (r.id().equals(id)) return r;
        return null;
    }

    /** The relic hidden with the boss of this rematch, or null. */
    public static Relic ofBoss(String quest) {
        return switch (quest) {
            case "hakobe/the_ape_king" -> TOOTH;
            case "eisenwald/reaper_of_eisenwald" -> FLUTE;
            case "phantom_lord/phantom_lord_master" -> BOLT;
            default -> null;
        };
    }
}
