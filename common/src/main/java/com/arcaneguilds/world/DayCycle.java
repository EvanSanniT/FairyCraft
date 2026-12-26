package com.arcaneguilds.world;

/**
 * Long days and short nights, 5 to 1. A full cycle still lasts 20 real minutes, so anything counted in whole days
 * keeps its pace: about 16:40 of day, then 3:20 of night. Night is when vanilla lets players sleep in clear weather.
 *
 * <p>The clock keeps its usual 24,000 steps and only the speed changes: each loader's mixin asks {@link #next} for the
 * following time of day. The step comes from the game time, which the server already syncs, so server and client
 * agree without a packet and the sun moves smoothly. Plain Java, no game classes.
 */
public final class DayCycle {
    private DayCycle() {}

    public static final int CYCLE = 24000;
    /** Night runs from here (inclusive) to {@link #NIGHT_END} (exclusive), in steps of the day clock. */
    public static final int NIGHT_START = 12542, NIGHT_END = 23460;
    /** Real ticks each part lasts: 5 to 1. */
    public static final int DAY_TICKS = 20000, NIGHT_TICKS = 4000;
    /** Vanilla rolls for a village siege only at exactly this time, so the fast night never jumps over it. */
    public static final int MIDNIGHT = 18000;

    private static final int NIGHT_STEPS = NIGHT_END - NIGHT_START, DAY_STEPS = CYCLE - NIGHT_STEPS;

    public static boolean night(long dayTime) {
        long t = Math.floorMod(dayTime, (long) CYCLE);
        return t >= NIGHT_START && t < NIGHT_END;
    }

    /** The day time that follows {@code dayTime} on the tick numbered {@code gameTime}. */
    public static long next(long dayTime, long gameTime) {
        if (!night(dayTime)) return dayTime + steps(gameTime, DAY_STEPS, DAY_TICKS);
        long next = dayTime + steps(gameTime, NIGHT_STEPS, NIGHT_TICKS);
        long midnight = dayTime - Math.floorMod(dayTime, (long) CYCLE) + MIDNIGHT;
        return dayTime < midnight && next > midnight ? midnight : next;
    }

    /** This tick's share when {@code steps} are spread evenly over {@code ticks}. */
    private static long steps(long gameTime, int steps, int ticks) {
        long i = Math.floorMod(gameTime, (long) ticks);
        return (i + 1) * steps / ticks - i * steps / ticks;
    }
}
