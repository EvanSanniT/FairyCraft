package com.arcaneguilds.world.edolas.station;

import java.util.Locale;

/**
 * Every Edolas building has a purpose: a service station somewhere inside that gives each player something, once a
 * day, once a week or once ever. Pure, so JUnit can check the timing and the wishing well.
 */
public final class StationRules {
    private StationRules() {}

    public enum Period { DAILY, WEEKLY, ONCE }

    /** The stations, where they stand and how often they give. */
    public enum Kind {
        GUILD_TAP("Guild Tap", "guild hall bar", Period.DAILY, "A mug from the guild's tap: regeneration and a full belly."),
        ROYAL_FOUNTAIN("Wishing Fountain", "palace avenue", Period.DAILY, "Toss in a Lacrima Shard and make a wish."),
        ROYAL_THRONE("Queen's Audience", "palace throne", Period.WEEKLY, "Kneel before the throne once a week for a gift of lacrima."),
        PALACE_ARCHIVE("Sealed Shelf", "palace archive", Period.ONCE, "A chronicle of Edolas, yours to keep."),
        TOWER_LOOKOUT("Lookout's Table", "palace tower", Period.ONCE, "The lookout lends you a spyglass for good."),
        EXCEED_OVEN("Exstallian Oven", "Exstallian house", Period.DAILY, "Fresh fish and pie from an Exstallian kitchen."),
        MINING_WINCH("Mining Winch", "Lacrima crystal rig", Period.DAILY, "Crank the winch for a few shards of lacrima."),
        FARM_STALL("Farm Stall", "exiles' farm", Period.DAILY, "Bread and vegetables from the exiles' fields.");

        public final String title, where, blurb;
        public final Period period;

        Kind(String title, String where, Period period, String blurb) {
            this.title = title;
            this.where = where;
            this.period = period;
            this.blurb = blurb;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Monday-based week number of an epoch day (1970-01-01 was a Thursday). */
    public static long week(long epochDay) {
        return Math.floorDiv(epochDay + 3, 7);
    }

    /** Whether a player who last claimed on {@code last} (-1 for never) can claim again on {@code today}. */
    public static boolean ready(Period period, long last, long today) {
        if (last < 0) return true;
        return switch (period) {
            case DAILY -> last < today;
            case WEEKLY -> week(last) < week(today);
            case ONCE -> false;
        };
    }

    /** How long until the next claim, in words. */
    public static String until(Period period, long today) {
        return switch (period) {
            case DAILY -> "tomorrow";
            case WEEKLY -> {
                long days = (week(today) + 1) * 7 - 3 - today;
                yield days <= 1 ? "tomorrow" : "in " + days + " days";
            }
            case ONCE -> "never: it's yours already";
        };
    }

    /** What the fountain grants for a roll in [0, 1). */
    public enum Wish { X_BALL, REFINED_CORE, SHARDS, LUCK }

    public static Wish wish(double roll) {
        if (roll < 0.05) return Wish.X_BALL;
        if (roll < 0.25) return Wish.REFINED_CORE;
        if (roll < 0.60) return Wish.SHARDS;
        return Wish.LUCK;
    }
}
