package com.arcaneguilds.land;

import java.util.Locale;

/** Pure rules for a duel event's sign-up sheet: what counts as signing up, and when the event has run out of rounds. */
public final class SignUpRules {
    private SignUpRules() {}

    public static final int MAX_ROUNDS = 5;
    /** Seconds the two drawn have to set up their moves; bets are open meanwhile. */
    public static final int SETUP_SECONDS = 120;
    public static final String JOIN = "event join", LEAVE = "event leave";

    /** A chat line in lower case with single spaces and no quotes or punctuation, to compare with the two above. */
    public static String said(String line) {
        return line == null ? "" : line.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}\\s]", "").trim().replaceAll("\\s+", " ");
    }

    /** With {@code names} left who haven't fought: over after the last round, or when they no longer make a pair. */
    public static boolean over(int done, int names) {
        return done >= MAX_ROUNDS || names < 2;
    }
}
