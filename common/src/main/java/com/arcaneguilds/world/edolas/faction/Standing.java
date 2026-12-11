package com.arcaneguilds.world.edolas.faction;

/** E3.1: reputation tiers. {@link #floor} is the lowest reputation in the tier. */
public enum Standing {
    HOSTILE("Hostile", Reputation.MIN, 0xC03030),
    UNFRIENDLY("Unfriendly", -3000, 0xE07030),
    NEUTRAL("Neutral", -500, 0xC0C0C0),
    FRIENDLY("Friendly", 1000, 0x60D060),
    HONOURED("Honoured", 4000, 0x40B0E0),
    EXALTED("Exalted", 10000, 0xC070F0);

    public final String title;
    public final int floor;
    public final int colour;

    Standing(String title, int floor, int colour) {
        this.title = title;
        this.floor = floor;
        this.colour = colour;
    }

    public static Standing of(int rep) {
        Standing s = HOSTILE;
        for (Standing t : values()) if (rep >= t.floor) s = t;
        return s;
    }

    public boolean atLeast(Standing other) {
        return ordinal() >= other.ordinal();
    }

    /** Reputation needed for the next tier, or -1 at Exalted. */
    public int nextFloor() {
        return this == EXALTED ? -1 : values()[ordinal() + 1].floor;
    }
}
