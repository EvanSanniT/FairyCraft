package com.arcaneguilds.curse;

import java.util.Locale;

/** The cursed treasures (docs/magic/cursed-treasures.md): each helps against monsters only, and each has its catch. */
public enum Curse {
    SWORD("The Loudmouth", 0xC3CCDC),
    GLOVES("Greedy Gloves", 0x7FCC6A),
    SPOON("The Hungry Spoon", 0xD6DBE6),
    CROWN("Crown of the Rooster", 0xF0605A),
    COIN("Two-Faced Coin", 0xC79AF0),
    BOOTS("The Frog King's Boots", 0x8CD86A);

    public final String title;
    public final int colour;

    Curse(String title, int colour) {
        this.title = title;
        this.colour = colour;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Curse of(String id) {
        for (var c : values()) if (c.id().equals(id)) return c;
        return null;
    }

    /** What a hit on a monster is multiplied with; {@code roll} is 0 to 1. */
    public double hit(double roll) {
        return switch (this) {
            case SWORD -> 1.25;
            case CROWN -> roll < .1 ? 3 : 1;           // one golden peck in ten
            case COIN -> roll < .5 ? 2 : .5;           // heads or tails
            case BOOTS -> 1.1;
            case GLOVES, SPOON -> 1;
        };
    }
}
