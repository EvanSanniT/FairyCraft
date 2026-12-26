package com.arcaneguilds.crate;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** How votes are counted (docs/crates/DESIGN.md, section 2): plain Java, so JUnit can check it without the game. Days are UTC days since 1970. */
public final class VoteRules {
    private VoteRules() {}

    /** Fragments for keeping a streak: this many, of this crate, on every {@code days}th day in a row. */
    public record Bonus(int days, CrateKind kind, int fragments) {}

    public static final List<Bonus> BONUSES = List.of(new Bonus(7, CrateKind.RARE, 6), new Bonus(14, CrateKind.COSMETIC, 6));

    /**
     * One player's votes. {@code sites}: those the listener named on {@code day}; {@code count}: all votes on that day,
     * named or not.
     */
    public record State(long day, int streak, int count, Set<String> sites) {
        public static final State NONE = new State(Long.MIN_VALUE, 0, 0, Set.of());

        public State {
            sites = Set.copyOf(sites);
        }

        /** How many votes count for {@code today} so far. */
        public int on(long today) {
            return day >= today ? count : 0;
        }

        /** The streak as it stands today: it lives on until a whole day passes without a vote. */
        public int streakOn(long today) {
            return day != Long.MIN_VALUE && day >= today - 1 ? streak : 0;
        }

        public boolean votedAt(String site, long today) {
            return day >= today && sites.contains(site.toLowerCase(Locale.ROOT));
        }
    }

    /** What a vote did. {@code counted} is false when it was one too many, and then nothing changed. */
    public record Result(boolean counted, State state, List<Bonus> bonuses) {}

    /**
     * One vote. Each site counts once a day. A listener that can't say which site it was (empty {@code site}) counts up
     * to as many votes a day as there are sites.
     */
    public static Result vote(State old, long today, String site, int siteCount) {
        String id = site.toLowerCase(Locale.ROOT);
        if (old.day > today + 1) old = State.NONE;                     // the clock was far ahead once: don't block votes until then
        long day = Math.max(today, old.day);                           // a clock a little back doesn't start a day over
        boolean fresh = old.day != day;
        int count = fresh ? 0 : old.count;
        Set<String> sites = new HashSet<>(fresh ? Set.of() : old.sites);
        if (count >= siteCount || !id.isEmpty() && !sites.add(id)) return new Result(false, old, List.of());
        int streak = fresh ? old.streakOn(day) + 1 : old.streak;
        return new Result(true, new State(day, streak, count + 1, sites),
                fresh ? BONUSES.stream().filter(b -> streak % b.days == 0).toList() : List.of());
    }

    /** The next day of the streak that pays this bonus. */
    public static int nextDay(Bonus b, int streak) {
        return (streak / b.days + 1) * b.days;
    }
}
