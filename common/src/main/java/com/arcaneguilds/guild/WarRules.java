package com.arcaneguilds.guild;

/** The numbers of guild wars (Evan, Dec 25 2026: "both guilds have to accept, then you can grief, destroy, raid and fight each other till one party claims defeat"; the numbers are Claude's). */
public final class WarRules {
    private WarRules() {}

    /** How long a challenge or an offer of peace stands. */
    public static final long OFFER = 10 * 60_000L;
    /** A guild's land can be raided while one of its members is online, and this long after the last one left: nobody wakes up to a ruin. */
    public static final long GRACE = 10 * 60_000L;
    /** A guild none of whose members show up for this long has lost. */
    public static final long ABSENT = 3 * 24 * 60 * 60_000L;
    /** What each Guild Master puts in the pot when nothing else is said, and the most they may (Evan, Jan 2 2027). The winner gets both halves. */
    public static final long POT = 10_000, MOST_POT = 1_000_000;
    /** Striking the same enemy down again only counts after this long. */
    public static final long SAME_FOE = 3 * 60_000L;
    /** The first guild with this many kills has won (Evan, Jan 2 2027: "surrender and 50 kills"). */
    public static final int WIN = 50;
    /** A victory only makes a guild's name when the war lasted this long, and once a day against the same guild. */
    public static final long REAL = 15 * 60_000L, AGAIN = 24 * 60 * 60_000L;
    public static final int GLORY = 100, PER_KILL = 5, MOST_KILLS = WIN, SHAME = -50;

    /** What the winner's name gains. */
    public static int glory(int kills) {
        return GLORY + PER_KILL * Math.clamp(kills, 0, MOST_KILLS);
    }

    public static boolean counts(long lasted, long sinceLastVictory) {
        return lasted >= REAL && sinceLastVictory >= AGAIN;
    }

    public static boolean open(boolean online, long lastSeen, long now) {
        return online || now - lastSeen < GRACE;
    }
}
