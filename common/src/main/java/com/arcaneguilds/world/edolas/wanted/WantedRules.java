package com.arcaneguilds.world.edolas.wanted;

/**
 * E3.2: the Wanted level's numbers, kept apart from the world so they can be unit-tested.
 * 0–5 stars. An offence adds a star, at most once a minute per kind of offence. Ten minutes out of sight
 * of the Royal Army takes one away. A fine at the black market takes one away too.
 */
public final class WantedRules {
    public static final int MAX_STARS = 5;
    /** Ticks out of sight before a star drops (10 minutes). */
    public static final long DECAY_TICKS = 20L * 60 * 10;
    /** Ticks before the same kind of offence can add another star (1 minute). */
    public static final long OFFENCE_COOLDOWN = 20L * 60;
    /** Stars at which a Fairy Hunter squad joins the patrol. */
    public static final int HUNTER_STARS = 4;
    /** Blocks within which a soldier who can see you counts as "seen". */
    public static final double SIGHT = 24;

    private WantedRules() {}

    public enum Offence {
        X_BALL_IN_CITY("an X-Ball working in the Royal City"),
        ILLEGAL_ITEM("seen with an illegal item"),
        OVERCLOCKED_ENGINE("an overclocked engine on Royal roads"),
        ASSAULT("attacking a Royal soldier"),
        ASSAULT_CITIZEN("attacking someone who lives in Edolas");

        public final String why;

        Offence(String why) {
            this.why = why;
        }
    }

    public static int clamp(int stars) {
        return Math.max(0, Math.min(MAX_STARS, stars));
    }

    /** True if an offence of a kind last counted at {@code last} (or never: Long.MIN_VALUE) counts again at {@code now}. */
    public static boolean counts(long last, long now) {
        return last == Long.MIN_VALUE || now - last >= OFFENCE_COOLDOWN;
    }

    /** Stars left after time out of sight: one star per full DECAY_TICKS since last seen. */
    /** Blocks around a player killed by the Army within which their own thrown contraband is taken too. */
    public static final double THROWN_REACH = 24;

    /** "Last seen" moved on by the time spent offline (logged out at {@code logout}, back at {@code now}). */
    public static long afterAbsence(long lastSeen, long logout, long now) {
        return Math.min(now, lastSeen + Math.max(0, now - logout));
    }

    public static int decayed(int stars, long lastSeen, long now) {
        if (stars <= 0 || now <= lastSeen) return clamp(stars);
        return clamp(stars - (int) Math.min(MAX_STARS, (now - lastSeen) / DECAY_TICKS));
    }

    /** Share of the decay timer left until the next star drops, 1 = just seen. */
    public static float timerLeft(long lastSeen, long now) {
        if (now <= lastSeen) return 1;
        long into = (now - lastSeen) % DECAY_TICKS;
        return 1f - (float) into / DECAY_TICKS;
    }

    /** Royal soldiers sent after a player at this many stars. */
    public static int soldiers(int stars) {
        return switch (clamp(stars)) {
            case 0 -> 0;
            case 1 -> 1;
            case 2 -> 2;
            case 3, 4 -> 3;
            default -> 4;
        };
    }

    /** Fairy Hunters in the squad at this many stars. */
    public static int hunters(int stars) {
        return stars >= MAX_STARS ? 2 : stars >= HUNTER_STARS ? 1 : 0;
    }

    /** Shards to pay off one star at the black market. */
    public static int fine(int stars) {
        return stars <= 0 ? 0 : 4 + 4 * clamp(stars);
    }

    /** Shards to buy back one confiscated stack. */
    public static final int BUY_BACK = 6;

    public static String label(int stars) {
        stars = clamp(stars);
        return "★".repeat(stars) + "☆".repeat(MAX_STARS - stars);
    }

    public static String clock(long ticks) {
        long s = Math.max(0, ticks) / 20;
        return s / 60 + ":" + String.format("%02d", s % 60);
    }
}
