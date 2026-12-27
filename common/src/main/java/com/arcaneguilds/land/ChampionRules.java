package com.arcaneguilds.land;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Pure rules for the monthly duel Champion: whoever won the most tournament duels in a calendar month (UTC). */
public final class ChampionRules {
    private ChampionRules() {}

    public static final int GEMS = 500;

    /** One player's month. {@code last}: when they won their latest duel, in milliseconds. */
    public record Tally(UUID who, int wins, int losses, long last) {}

    /** "2026-12". */
    public static String month(long millis) {
        return YearMonth.from(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC)).toString();
    }

    /** Most wins first; between equals fewer losses, then whoever got there first. Players without a win aren't listed. */
    public static List<Tally> ranking(java.util.Collection<Tally> all) {
        return all.stream().filter(t -> t.wins() > 0).sorted(Comparator.comparingInt((Tally t) -> -t.wins())
                .thenComparingInt(Tally::losses).thenComparingLong(Tally::last).thenComparing(Tally::who)).toList();
    }
}
