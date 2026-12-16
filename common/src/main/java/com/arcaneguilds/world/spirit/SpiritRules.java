package com.arcaneguilds.world.spirit;

/**
 * Pure rules for the Celestial Spirit World (docs/spirit-world/PLAN.md, step S1.1). No Minecraft types, so
 * JUnit can check them.
 *
 * <p>Canon (Ch. 262 / Ep. 153): one day in the Spirit World is three months in the human world. The server
 * clock can't run faster for one player, so a stay is measured in "Spirit Days" of 20 real minutes, and the
 * time that "passed outside" is only told to the player when they leave.
 */
public final class SpiritRules {
    private SpiritRules() {}

    /** One Spirit Day: 20 real minutes, in ticks. */
    public static final long SPIRIT_DAY_TICKS = 24_000;
    /** Days that pass in the human world for each Spirit Day (one day = three months). */
    public static final int OUTSIDE_DAYS_PER_SPIRIT_DAY = 90;
    /** Below this height a falling player is caught and brought back to the Gate Plaza. */
    public static final int RESCUE_Y = 40;

    public static final String CLOSED = "The Spirit World's gates are closed for now.";
    public static final String NOT_CELESTIAL = "Only a Celestial Spirit mage can open the way to the Spirit World.";
    public static final String ALREADY_THERE = "You are already in the Spirit World.";
    public static final String NOT_THERE = "You aren't in the Spirit World.";

    /** Why this player can't go in, or null if they can. Staff always may. */
    public static String entryRefusal(boolean staff, boolean celestialMage, boolean open, boolean inside) {
        if (inside) return ALREADY_THERE;
        if (staff) return null;
        if (!open) return CLOSED;
        if (!celestialMage) return NOT_CELESTIAL;
        return null;
    }

    /**
     * The Spirit World is a place of peace (Phase 5, step 5.8): nothing is hurt there. Only the kill command
     * still works, so staff can always clear a stuck mob.
     */
    public static boolean blocksDamage(boolean inSpiritWorld, boolean killCommand) {
        return inSpiritWorld && !killCommand;
    }

    /** Human-world days that "passed" during a stay of this many ticks (whole days, rounded down). */
    public static long outsideDays(long ticksInside) {
        if (ticksInside <= 0) return 0;
        return ticksInside * OUTSIDE_DAYS_PER_SPIRIT_DAY / SPIRIT_DAY_TICKS;
    }

    /** What the player is told on leaving: how much human-world time slipped by. */
    public static String timePassed(long ticksInside) {
        long days = outsideDays(ticksInside);
        if (days < 1) return "Barely any time passed outside.";
        if (days < 30) return "About " + days + (days == 1 ? " day" : " days") + " passed outside.";
        long months = Math.round(days / 30.0);
        return "About " + months + (months == 1 ? " month" : " months") + " passed outside.";
    }
}
