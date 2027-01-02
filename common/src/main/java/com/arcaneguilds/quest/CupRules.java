package com.arcaneguilds.quest;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Step 4.14: the Magnolia Magic Cup as pure rules: when it is, how the bracket is drawn, and what it pays. */
public final class CupRules {
    private CupRules() {}

    public static final int MIN = 4, MAX = 16;
    /** Every Saturday at 20:00 UTC (early afternoon in the United States); joining opens half an hour before. */
    public static final int HOUR = 20, SIGN_UP_MINUTES = 30;
    /** Prize in "event pays" ({@link WorldEvents#jewel}) per mage who entered; the runner-up gets a third of it. */
    public static final double PAY_PER_ENTRANT = 0.5;

    /** One pairing; {@code b} is null when {@code a} goes through without a fight. */
    public record Pair(UUID a, UUID b) {}

    /**
     * The little cups (Evan, Jan 2 2027: more cups): Wednesday and Friday at 01:00 UTC, which is Tuesday and Thursday evening in
     * the United States. Three mages are enough, eight are the most, and the prizes are smaller.
     */
    public static final int LITTLE_HOUR = 1, LITTLE_MIN = 3, LITTLE_MAX = 8;
    public static final double LITTLE_PAY = 0.5;

    public static int min(boolean little) { return little ? LITTLE_MIN : MIN; }

    public static int max(boolean little) { return little ? LITTLE_MAX : MAX; }

    /** Seconds from {@code now} (epoch seconds) to the next big cup's start; 0 exactly at the start. */
    public static long secondsToStart(long now) {
        return secondsTo(now, DayOfWeek.SATURDAY, HOUR);
    }

    /** The same for the next little cup. */
    public static long secondsToLittle(long now) {
        return Math.min(secondsTo(now, DayOfWeek.WEDNESDAY, LITTLE_HOUR), secondsTo(now, DayOfWeek.FRIDAY, LITTLE_HOUR));
    }

    private static long secondsTo(long now, DayOfWeek day, int hour) {
        var t = LocalDateTime.ofInstant(Instant.ofEpochSecond(now), ZoneOffset.UTC);
        var start = t.with(TemporalAdjusters.nextOrSame(day)).toLocalDate().atTime(hour, 0);
        if (start.isBefore(t)) start = start.plusWeeks(1);
        return start.toEpochSecond(ZoneOffset.UTC) - now;
    }

    /** "in 2 days", "in 5 hours" or "in 20 minutes". */
    public static String when(long seconds) {
        long n = seconds >= 2 * 86400 ? seconds / 86400 : seconds >= 2 * 3600 ? seconds / 3600 : Math.max(1, seconds / 60);
        return "in " + n + (seconds >= 2 * 86400 ? " days" : seconds >= 2 * 3600 ? " hours" : n == 1 ? " minute" : " minutes");
    }

    /**
     * The first round, drawn at random. With 5 or 6 mages, say, the bracket is 8 wide: some go straight through, never
     * two empty places against each other.
     */
    public static List<Pair> draw(List<UUID> entrants, Random rng) {
        var order = new ArrayList<>(entrants);
        Collections.shuffle(order, rng);
        int size = Integer.highestOneBit(Math.max(2, order.size()) * 2 - 1);
        int free = size - order.size();
        var out = new ArrayList<Pair>();
        int i = 0;
        for (int k = 0; k < size / 2; k++)
            out.add(k < free ? new Pair(order.get(i++), null) : new Pair(order.get(i++), order.get(i++)));
        Collections.shuffle(out, rng);
        return out;
    }

    /** The next round from a round's winners, in order. */
    public static List<Pair> next(List<UUID> winners) {
        var out = new ArrayList<Pair>();
        for (int i = 0; i < winners.size(); i += 2)
            out.add(new Pair(winners.get(i), i + 1 < winners.size() ? winners.get(i + 1) : null));
        return out;
    }

    public static String roundName(int pairs) {
        return switch (pairs) {
            case 1 -> "Grand Final";
            case 2 -> "Semi-final";
            case 4 -> "Quarter-final";
            default -> "Opening Round";
        };
    }

    /** Time ran out: the mage with the larger share of their health left goes through; {@code true} for the first. */
    public static boolean firstAhead(double healthA, double maxA, double healthB, double maxB, boolean coin) {
        double a = healthA / Math.max(1, maxA), b = healthB / Math.max(1, maxB);
        return Math.abs(a - b) < .005 ? coin : a > b;
    }
}
