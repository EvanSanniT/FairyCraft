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
    /** What the Gate of Keys says to somebody it doesn't know. */
    public static final String VEIL_SHUT = "The veil holds you back. It opens to Celestial Spirit magic, or to those the Key Bearer's story has led here.";
    public static final String ALREADY_THERE = "You are already in the Spirit World.";
    public static final String NOT_THERE = "You aren't in the Spirit World.";

    /** Why this player can't go in, or null if they can. Staff always may. */
    public static String entryRefusal(boolean staff, boolean celestialMage, boolean open, boolean inside) {
        return entryRefusal(staff, celestialMage, false, open, inside);
    }

    /** As above; a mage whose story leads here ({@code summoned}) may come whatever magic they use. */
    public static String entryRefusal(boolean staff, boolean celestialMage, boolean summoned, boolean open, boolean inside) {
        if (inside) return ALREADY_THERE;
        if (staff) return null;
        if (!open) return CLOSED;
        if (!celestialMage && !summoned) return NOT_CELESTIAL;
        return null;
    }

    /** Why the Gate of Keys holds somebody back, or null: it opens to key magic and to those whose quests lead through it. */
    public static String entranceRefusal(boolean staff, boolean celestialMage, boolean questLine, boolean open, boolean inside) {
        if (inside) return ALREADY_THERE;
        if (staff) return null;
        if (!open) return CLOSED;
        return celestialMage || questLine ? null : VEIL_SHUT;
    }

    /**
     * The Spirit World is a place of peace (Phase 5, step 5.8): nothing is hurt there. Only the kill command
     * still works, so staff can always clear a stuck mob.
     */
    public static boolean blocksDamage(boolean inSpiritWorld, boolean killCommand) {
        return inSpiritWorld && !killCommand;
    }

    // ---- S1.3: the training stay ----

    /** The training bundle is worth this many levels of XP at the mage's current level (Claude's number). */
    public static final double STAY_LEVELS = 1.5;

    /** The real week (Monday to Sunday, UTC) a moment falls in, counted from the epoch. */
    public static long week(long epochMillis) {
        long day = Math.floorDiv(epochMillis, 86_400_000L);
        return Math.floorDiv(day + 3, 7); // epoch day 0 was a Thursday
    }

    /**
     * Training ticks after adding {@code add} more this week: a new week starts again from zero.
     * {@code savedWeek} is the week the saved ticks belong to.
     */
    public static long stayTicks(long savedWeek, long savedTicks, long nowWeek, long add) {
        return (savedWeek == nowWeek ? savedTicks : 0) + Math.max(0, add);
    }

    /** Whether the week's training is complete and not yet paid. */
    public static boolean stayDue(long ticks, long claimedWeek, long nowWeek) {
        return ticks >= SPIRIT_DAY_TICKS && claimedWeek != nowWeek;
    }

    /** XP for a completed stay, given the XP between the mage's level and the next one. */
    public static long stayXp(long xpToNextLevel) {
        return xpToNextLevel <= 0 ? 0 : (long) Math.ceil(xpToNextLevel * STAY_LEVELS);
    }

    /** The progress line: whole minutes of the 20 done. */
    public static String stayProgress(long ticks) {
        long done = Math.min(SPIRIT_DAY_TICKS, Math.max(0, ticks)) / 1200, of = SPIRIT_DAY_TICKS / 1200;
        return "Spirit Day: " + done + " of " + of + " minutes of training";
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
