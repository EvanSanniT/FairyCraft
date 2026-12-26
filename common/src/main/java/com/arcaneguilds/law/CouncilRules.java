package com.arcaneguilds.law;

import org.jetbrains.annotations.Nullable;

/** The ranks of the Magic Council's officers and what they ask for: pure rules (Evan, Dec 25 2026; the numbers are Claude's). */
public final class CouncilRules {
    private CouncilRules() {}

    /** Trust is earned with missions and by bringing in the wanted. Every rank opens missions of its own. */
    public enum Rank {
        RECRUIT(0, "Council Recruit"), KNIGHT(15, "Council Rune Knight"), CAPTAIN(60, "Council Captain"), MEMBER(160, "Council Member");

        public final int trust;
        public final String title;

        Rank(int trust, String title) {
            this.trust = trust;
            this.title = title;
        }

        public @Nullable Rank next() {
            return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
        }
    }

    /** Whoever was thrown out can't come back for this long, in milliseconds. */
    static final long OUT = 3 * LawRules.DAY;
    /** What an officer gets of the bounty of somebody they bring in; others get {@link LawRules#HUNTER_SHARE}. */
    public static final double OFFICER_SHARE = .75;

    public static Rank rank(int trust) {
        var out = Rank.RECRUIT;
        for (var r : Rank.values()) if (trust >= r.trust) out = r;
        return out;
    }

    /** Trust for a mission of a rank: more for one without a hitch, and most for an S-rank one. */
    public static int mission(int tier, boolean clean) {
        return (tier > Rank.MEMBER.ordinal() ? 10 : 3 + tier) + (clean ? 2 : 0);
    }

    /** Trust for bringing in somebody with this many stars. */
    public static int arrest(int stars) {
        return 2 + 2 * stars;
    }

    /** Why the Council won't have somebody, or null when it will. */
    static @Nullable String refuses(boolean newcomer, long bounty, long debt, int remembered, int reputation, long left) {
        if (left > 0) return "The Council threw you out. Come back in " + Math.max(1, (left + 3_599_999) / 3_600_000) + " hours.";
        if (bounty > 0) return "There is a bounty on you. The Council arrests people like you.";
        if (debt > 0) return "You still owe the Council money.";
        if (remembered > 0) return "The Council remembers what you did. Come back after some days without a crime.";
        if (reputation < 0) return "Your name is not good enough yet. Finish some quests first.";
        if (newcomer) return "You are too new. Come back at level " + LawRules.NEW_LEVEL + ".";
        return null;
    }
}
