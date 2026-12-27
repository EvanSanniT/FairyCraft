package com.arcaneguilds.law;

/**
 * Reputation, crimes and bounties: pure rules (Evan, Dec 25 2026; the numbers are Claude's,
 * a fifth less than at first since Dec 26: "slightly below what we initially had"). A crime puts Jewel on the
 * offender's head, and more each time they do it again. The Magic Council's Rune Knights come for whoever carries stars.
 */
public final class LawRules {
    private LawRules() {}

    /** What counts as a crime, what it puts on a first offender's head, and what it is called in a sentence. */
    public enum Crime {
        ASSAULT(4_000, "Attack", "attacking somebody who wasn't fighting"),
        TOWNSFOLK(25_000, "Attack on townspeople", "attacking townspeople"),
        KILLING(120_000, "Murder", "killing somebody who didn't fight back"),
        KNIGHT(16_000, "Fought off the Knights", "beating the Rune Knights sent for you"),
        DARK_JOB(20_000, "Seen at a dark job", "being seen at a dark guild's work"),
        OFFICER(200_000, "Murder of a Council officer", "killing an officer of the Magic Council"),
        NEWCOMER(320_000, "Murder of a new mage", "killing a new mage");

        public final long price;
        public final String title, what;

        Crime(long price, String title, String what) {
            this.price = price;
            this.title = title;
            this.what = what;
        }
    }

    /** Every earlier offence of a kind adds half the first price again, up to this many. */
    static final int MOST_PRIORS = 20;
    /** What it takes to be hunted at one to five stars. */
    public static final long[] STARS = {20_000, 80_000, 240_000, 600_000, 1_200_000};
    public static final long DAY = 24L * 60 * 60 * 1000;
    /** The Council's fine for those its Rune Knights bring down. The bounty stays: only another player takes it by force, and gets all of it (Evan, Dec 26 2026). */
    public static final double KNIGHT_FINE = .25;
    /** How long the Rune Knights leave somebody alone whom they brought in, in ticks. */
    public static final int RELEASED = 20 * 60 * 30;
    /** Whoever was hit may hit back this long without breaking the law, in ticks. */
    public static final int DEFENCE = 20 * 60;
    /** Blows on the same person count at most this often, in ticks. */
    public static final int BLOW = 20 * 5;
    /** Players who put up at least this much make bringing somebody down lawful; less, and it is a killing for a handful of Jewel. */
    public static final long HIRED = 160_000;
    /** Below this level, and never prestiged, a mage is new. */
    public static final int NEW_LEVEL = 20;
    /** A Guild Master and guildmates within this many blocks deal this much more spell damage. */
    public static final double MASTER_REACH = 24;
    public static final float MASTER_BOOST = 1.05f;

    /** What a crime adds to the bounty of somebody who did the same {@code priors} times before. */
    public static long price(Crime c, int priors) {
        return c.price + c.price / 2 * Math.clamp(priors, 0, MOST_PRIORS);
    }

    public static int stars(long bounty) {
        int n = 0;
        while (n < STARS.length && bounty >= STARS[n]) n++;
        return n;
    }

    /** "★★☆☆☆" */
    public static String label(int stars) {
        return "★".repeat(Math.clamp(stars, 0, 5)) + "☆".repeat(5 - Math.clamp(stars, 0, 5));
    }

    /** What is left of a record after some days without a crime: one offence of each kind is forgotten a day. */
    public static int faded(int priors, long since, long now) {
        return (int) Math.max(0, priors - Math.max(0, now - since) / DAY);
    }

    public static long fine(long bounty) {
        return Math.round(bounty * KNIGHT_FINE);
    }

    // ---- a player's name ----

    public static final int WORST = -10_000, BEST = 10_000;

    /** What people call a mage, by their reputation. */
    public enum Name {
        ENEMY(-2_500, "Public Enemy", 0xA01020), VILLAIN(-1_000, "Villain", 0xC03030), OUTLAW(-300, "Outlaw", 0xD86A3A),
        TROUBLE(-50, "Troublemaker", 0xC89A5A), UNKNOWN(-49, "Unknown Mage", 0x8C8478), KNOWN(50, "Known Mage", 0x4E8A5A),
        TRUSTED(300, "Trusted Mage", 0x3A8AA8), RENOWNED(1_000, "Renowned Mage", 0x4A68C8), HERO(2_500, "Hero of Brightmarch", 0xC8921E),
        LEGEND(6_000, "Living Legend", 0xB04AC8);

        public final int from;
        public final String title;
        public final int colour;

        Name(int from, String title, int colour) {
            this.from = from;
            this.title = title;
            this.colour = colour;
        }
    }

    public static Name name(int reputation) {
        if (reputation <= Name.ENEMY.from) return Name.ENEMY;
        if (reputation <= Name.VILLAIN.from) return Name.VILLAIN;
        if (reputation <= Name.OUTLAW.from) return Name.OUTLAW;
        if (reputation <= Name.TROUBLE.from) return Name.TROUBLE;
        var out = Name.UNKNOWN;
        for (var n : Name.values()) if (n.from > 0 && reputation >= n.from) out = n;
        return out;
    }

    /** What a crime costs in reputation. Dark jobs only bring a bounty: being a villain is hard enough (Evan, Dec 25 2026). */
    public static int shame(Crime c) {
        return switch (c) {
            case ASSAULT -> -3;
            case TOWNSFOLK -> -15;
            case KNIGHT -> -10;
            case DARK_JOB -> 0;
            case KILLING -> -75;
            case OFFICER -> -120;
            case NEWCOMER -> -200;
        };
    }

    // ---- a guild's name ----

    /** How far a guild's name carries. Each step makes quests from the board teach more and lets the guild hold more land. */
    public enum GuildRank {
        UNKNOWN(0, "Unknown Guild", "Dark Guild"), LOCAL(150, "Local Guild", "Wicked Guild"), KNOWN(600, "Known Guild", "Feared Guild"),
        RESPECTED(2_000, "Respected Guild", "Dreaded Guild"), RENOWNED(6_000, "Renowned Guild", "Infamous Guild"), LEGENDARY(15_000, "Legendary Guild", "Terror of Brightmarch");

        public final int from;
        private final String title, dark;

        GuildRank(int from, String title, String dark) {
            this.from = from;
            this.title = title;
            this.dark = dark;
        }

        /** What it is called; dark guilds have names of their own. */
        public String title(boolean dark) {
            return dark ? this.dark : title;
        }

        /** The next step up, or null at the top. */
        public GuildRank next() {
            return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
        }

        /** How much more XP quests other than the story give its members. */
        public int xpPercent() {
            return 2 * ordinal();
        }

        /** How many chunks of land it may hold beyond what its members allow. */
        public int land() {
            return 4 * ordinal();
        }

        public String perks() {
            return this == UNKNOWN ? "nothing yet" : "+" + xpPercent() + "% XP from quests, +" + land() + " chunks of land";
        }
    }

    public static GuildRank guildRank(int reputation) {
        var out = GuildRank.UNKNOWN;
        for (var r : GuildRank.values()) if (reputation >= r.from) out = r;
        return out;
    }

    // ---- the Rune Knights ----

    /** How many come at a number of stars. The last of three or more is their captain. */
    public static int squad(int stars) {
        return Math.clamp(stars, 0, 5);
    }

    /** How strong they are, against somebody of a rating: each star more makes them tougher. */
    public static int knightRating(int rating, int stars) {
        return Math.max(1, (int) Math.round(rating * (.95 + .07 * stars)));
    }

    /** How long the next squad takes after one was beaten, in ticks: 10 minutes at one star down to 4 at five. */
    public static int respite(int stars) {
        return 20 * 60 * (11 - Math.clamp(stars, 1, 5) - (stars >= 5 ? 2 : 0));
    }
}
