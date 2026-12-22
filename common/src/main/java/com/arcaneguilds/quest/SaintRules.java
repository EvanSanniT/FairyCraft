package com.arcaneguilds.quest;

/** Step 4.15: the Ten Wizard Saints as pure rules (Evan, Dec 18: 10 seats from Prestige V, won by duels, after Tartaros). */
public final class SaintRules {
    private SaintRules() {}

    public static final int SEATS = 10, PRESTIGE = 5;
    /** Days a challenge stands, and days a seat rests after a duel for it. */
    public static final int DAYS = 7, REST_DAYS = 3;
    /** Minutes both must have been online together for an unanswered challenge to count against the holder. */
    public static final int OVERLAP_MINUTES = 30;

    /** The seats' titles: the first four are the Four Gods of Ishgar (canon). */
    public static String title(int seat) {
        return seat <= 4 ? "God of Ishgar" : "Wizard Saint";
    }

    /** Why a mage can't sit among the Saints, or null. */
    public static String ineligible(int prestige, boolean beatKing) {
        if (prestige < PRESTIGE) return "The Saints' Register is for Prestige V mages.";
        if (!beatKing) return "Only mages who have beaten the Underworld King can sign the Register.";
        return null;
    }

    /** Why this seat can't be challenged, or null. {@code own}: the challenger's seat, 0 for none. */
    public static String challengeRefusal(int seat, int own, boolean taken, boolean pending, boolean challengerBusy, long restsUntil, long today) {
        if (seat < 1 || seat > SEATS) return "There are seats 1 to " + SEATS + ".";
        if (!taken) return "Seat " + seat + " is empty. /saints claim takes the best empty seat.";
        if (own == seat) return "That's your own seat.";
        if (own > 0 && own < seat) return "You already hold a higher seat.";
        if (pending) return "Someone has already challenged that seat.";
        if (challengerBusy) return "You already have a challenge out.";
        if (today < restsUntil) return "That seat was just fought for. Try again in " + (restsUntil - today) + (restsUntil - today == 1 ? " day." : " days.");
        return null;
    }

    /**
     * A week went by with no duel: whether the seat passes to the challenger. It does when the holder had the chance and
     * let it go, or never came back. If the challenger was the one who stayed away, the challenge lapses.
     */
    public static boolean passes(int overlapMinutes, int holderMinutes) {
        return overlapMinutes >= OVERLAP_MINUTES || holderMinutes == 0;
    }
}
