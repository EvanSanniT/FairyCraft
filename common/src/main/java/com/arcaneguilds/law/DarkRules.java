package com.arcaneguilds.law;

import com.arcaneguilds.law.LawRules.GuildRank;

/** The numbers of dark guilds (Evan, Dec 25 2026: "dark guilds available to make"; the numbers are Claude's). */
public final class DarkRules {
    private DarkRules() {}

    /** What people whisper after a job nobody was seen at is worth on a mage's head. */
    public static final long RUMOUR = 10_000;
    /** What a job costs a mage's own reputation when nobody saw them. */
    static final int WHISPER = -5;
    /** A guild that came back to the law stays there at least this long. */
    public static final long BACK = 7 * LawRules.DAY;

    /** What a job adds to the guild's infamy, by its size. Being seen at it is the smaller part of fame. */
    public static int infamy(int tier, boolean clean) {
        return (clean ? 15 : 10) << Math.clamp(tier, 0, 2);
    }

    /** The biggest jobs a guild of this infamy is trusted with: small ones for any, then serious and grand ones. */
    public static int jobs(int infamy) {
        return Math.min(2, LawRules.guildRank(infamy).ordinal());
    }

    /** What it takes to be trusted with jobs of a size. */
    public static int from(int tier) {
        return GuildRank.values()[Math.clamp(tier, 0, 2)].from;
    }

    // ---- the black market ----

    /** Its stock changes this often. */
    public static final long STOCK = 6L * 60 * 60 * 1000;
    /** Forged papers halve a bounty, once a day. */
    public static final long PAPERS_AGAIN = LawRules.DAY;

    public static long papersPrice(long bounty) {
        return Math.max(10_000, Math.round(bounty * .2 / 500) * 500);
    }

    public static long papersOff(long bounty) {
        return bounty / 2;
    }

    /** Sends the Rune Knights the wrong way for this long, in ticks. */
    public static final int MISLED = 20 * 60 * 30;

    public static long misleadPrice(int stars) {
        return 15_000L * Math.max(1, stars);
    }
}
