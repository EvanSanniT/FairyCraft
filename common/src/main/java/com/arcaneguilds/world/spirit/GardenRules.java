package com.arcaneguilds.world.spirit;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Step S1.5, the Silver Garden and the Banquet Terrace: pure rules.
 *
 * <ul>
 *   <li>Each real day (UTC) a player is given {@link #CHORES} of the garden's {@link #SPOTS} beds and lamps to tend:
 *       crouch at each for two seconds. The set is the player's own for the day.</li>
 *   <li>Finishing the day's chores pays {@link #CHORE_XP} and rolls a {@link #KEY_CHANCE} chance at a silver key; three
 *       days in a row without one make the fourth certain.</li>
 *   <li>The Banquet Steward serves one feast per stay: for an hour of real time afterwards, all progression XP is
 *       worth {@link #FEAST_BOOST} times as much.</li>
 * </ul>
 */
public final class GardenRules {
    private GardenRules() {}

    public static final int SPOTS = 14, BEDS = 10, CHORES = 6;
    /** Half-second pulses of crouching that tend one spot. */
    public static final int TEND_PULSES = 4;
    /** How near (blocks, feet to spot) a player must be to tend it. */
    public static final double TEND_REACH = 1.6;
    public static final long CHORE_XP = 200;
    public static final double KEY_CHANCE = 0.25;
    /** Days in a row without a key before the next is certain. */
    public static final int PITY = 3;
    public static final long FEAST_MILLIS = 60 * 60 * 1000L;
    public static final double FEAST_BOOST = 1.25;
    public static final long DAY_MILLIS = 24 * 60 * 60 * 1000L;

    public static final String GARDENER = "Head Gardener", STEWARD = "Banquet Steward";

    public static long day(long millis) {
        return Math.floorDiv(millis, DAY_MILLIS);
    }

    /** The spots a player tends on a day: {@link #CHORES} distinct indexes, ascending, the same all day. */
    public static List<Integer> chores(long day, long playerSeed) {
        var rng = new SplittableRandom(day * 0x9E3779B97F4A7C15L ^ playerSeed);
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < SPOTS; i++) all.add(i);
        List<Integer> out = new ArrayList<>();
        for (int k = 0; k < CHORES; k++) out.add(all.remove(rng.nextInt(all.size())));
        out.sort(null);
        return out;
    }

    /** Whether today's finished chores bring a key: a lucky roll, or a certainty after {@link #PITY} misses. */
    public static boolean keyFound(double roll, int misses) {
        return misses >= PITY || roll < KEY_CHANCE;
    }

    /** The XP multiplier for a player whose feast lasts until {@code until} (0 if none), at {@code now}. */
    public static double boost(long now, long until) {
        return now < until ? FEAST_BOOST : 1.0;
    }

    /** "bed" or "lamp", for the messages. */
    public static String kind(int spot) {
        return spot < BEDS ? "bed" : "lamp";
    }

    public static String tendLine(int spot) {
        return spot < BEDS ? "You water the starflowers. They lift their heads." : "You polish the lamp and it burns silver.";
    }

    /** "3 of 6 tended". */
    public static String progress(int done) {
        return done + " of " + CHORES + " tended";
    }

    /** "42 min" of feast left, or null if it is over. */
    public static String feastLeft(long now, long until) {
        if (now >= until) return null;
        return Math.max(1, (until - now + 59_999) / 60_000) + " min";
    }
}
