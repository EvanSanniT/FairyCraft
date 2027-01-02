package com.arcaneguilds.auction;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Pure rules for the auction house: prices, limits, sorting, categories and paging. No game classes. */
public final class AuctionRules {
    private AuctionRules() {}

    public static final long MIN_PRICE = 1, MAX_PRICE = 1_000_000_000L;
    /** Listings a D-Class mage can have up at once, expired ones they haven't taken back included. */
    public static final int MAX_LISTINGS = 10;
    /** What an S-Class mage, or anyone with a Prestige, can have. */
    public static final int TOP_LISTINGS = 20;
    /** Ticks after a fight before the auction house opens again, as for warps. */
    public static final int FIGHT_TICKS = 15 * 20;

    /** Listings grow with mage rank and stay grown after a Prestige (the crates design, Dec 25 2026). */
    public static int maxListings(int level, int prestige) {
        if (prestige > 0) return TOP_LISTINGS;
        return switch (com.arcaneguilds.magic.progress.MageRank.forLevel(level)) {
            case D -> MAX_LISTINGS;
            case C -> 12;
            case B -> 14;
            case A -> 17;
            case S -> TOP_LISTINGS;
        };
    }
    public static final long HOUR = 3_600_000L, DURATION = 48 * HOUR;
    /** How long a listing may stay up, and the choice a new one starts with ({@link #DURATION}). */
    public static final long[] DURATIONS = {HOUR, 6 * HOUR, 12 * HOUR, 24 * HOUR, DURATION};
    /** A bid in the last two minutes moves the end to two minutes from then, so nobody wins by bidding last. */
    public static final long SNIPE = 2 * 60_000L;
    /** A new bid beats the last one by at least this many percent. */
    public static final int RAISE = 15;
    /** Bids kept per auction; older ones are forgotten, never the top one. */
    public static final int MAX_BIDS = 100;
    /** Listings on one page of the browser: four rows of six. */
    public static final int PAGE = 24;
    /** Largest saved item, so a page of written-in books can never outgrow a network packet. */
    public static final int MAX_ITEM_BYTES = 64 * 1024;

    /** The item types of the browser's left column, top to bottom after {@link #ALL}, which no tab shows. */
    public enum Category {
        ALL("All items"), WEAPONS("Weapons"), ARMOUR("Armour"), MAGIC("Magic"), FOOD("Consumables"),
        BLOCKS("Blocks"), TOOLS("Tools & Misc");

        public final String label;

        Category(String label) {
            this.label = label;
        }
    }

    public enum Sort {
        PRICE_HIGH("Highest Bid"), PRICE_LOW("Lowest Bid"), ENDING("Ending Soon"), MOST_BIDS("Most Bids"),
        NEWEST("Newest"), EACH_LOW("Lowest Price Each");

        public final String label;

        Sort(String label) {
            this.label = label;
        }

        public Sort step(int by) {
            return values()[Math.floorMod(ordinal() + by, values().length)];
        }
    }

    /** Which kinds of sale the browser shows. */
    public enum Kind {
        ALL("Show All"), BIN("BIN Only"), AUCTION("Auctions Only");

        public final String label;

        Kind(String label) {
            this.label = label;
        }

        public Kind step(int by) {
            return values()[Math.floorMod(ordinal() + by, values().length)];
        }

        public boolean shows(boolean bin) {
            return this == ALL || bin == (this == BIN);
        }
    }

    /** The smallest bid that counts: the starting price, then {@link #RAISE} percent over the last, always at least one more. */
    public static long nextBid(long start, long top) {
        return top <= 0 ? start : Math.min(MAX_PRICE, top + Math.max(1, (top * RAISE + 99) / 100));
    }

    /** When an auction ends after a bid made now. */
    public static long endAfterBid(long expiresAt, long now) {
        return Math.max(expiresAt, now + SNIPE);
    }

    /** "1 hour", "6 hours" or "2 days". */
    public static String duration(long millis) {
        long h = millis / HOUR;
        return h == 1 ? "1 hour" : h < 48 ? h + " hours" : h / 24 + " days";
    }

    /** What sorting needs to know about a listing. */
    public interface Entry {
        int id();

        long price();

        int count();

        long expiresAt();

        Category category();

        String itemId();

        int bidCount();
    }

    /** The order for a sort; equal listings keep the older one first, so pages never shuffle. */
    public static Comparator<Entry> order(Sort sort) {
        Comparator<Entry> c = switch (sort) {
            case NEWEST -> Comparator.comparingInt(Entry::id).reversed();
            case PRICE_LOW -> Comparator.comparingLong(Entry::price);
            case PRICE_HIGH -> Comparator.comparingLong(Entry::price).reversed();
            case EACH_LOW -> Comparator.comparingDouble(AuctionRules::each);
            case MOST_BIDS -> Comparator.comparingInt(Entry::bidCount).reversed();
            case ENDING -> Comparator.comparingLong(Entry::expiresAt);
        };
        return c.thenComparingInt(Entry::id);
    }

    private static double each(Entry e) {
        return (double) e.price() / Math.max(1, e.count());
    }

    /**
     * A typed price: digits, or a short form like {@code 10k}, {@code 1.5m} or {@code 1b}. Returns -1 if it isn't
     * a whole number of Jewels between {@link #MIN_PRICE} and {@link #MAX_PRICE}.
     */
    public static long parsePrice(String typed) {
        if (typed == null) return -1;
        String s = typed.trim().toLowerCase(Locale.ROOT).replace("_", "");
        if (s.length() > 16 || !s.matches("\\d+(\\.\\d+)?[kmb]?")) return -1;
        long scale = switch (s.charAt(s.length() - 1)) {
            case 'k' -> 1_000L;
            case 'm' -> 1_000_000L;
            case 'b' -> 1_000_000_000L;
            default -> 1L;
        };
        if (scale > 1) s = s.substring(0, s.length() - 1);
        try {
            long n = new BigDecimal(s).multiply(BigDecimal.valueOf(scale)).longValueExact();
            return n < MIN_PRICE || n > MAX_PRICE ? -1 : n;
        } catch (ArithmeticException e) {
            return -1;
        }
    }

    public static int pages(int listings) {
        return pages(listings, PAGE);
    }

    public static int pages(int listings, int size) {
        return Math.max(1, (listings + size - 1) / size);
    }

    /** A page number that exists, whatever was asked for (listings sell while the menu is open). */
    public static int clampPage(int page, int listings, int size) {
        return Math.max(0, Math.min(page, pages(listings, size) - 1));
    }

    public static <T> List<T> page(List<T> all, int page) {
        return page(all, page, PAGE);
    }

    public static <T> List<T> page(List<T> all, int page, int size) {
        int from = clampPage(page, all.size(), size) * size;
        return all.subList(from, Math.min(all.size(), from + size));
    }

    /** What one of a stack costs: "100 J each", or "33.3 J each" when it doesn't come out even. */
    public static String each(long price, int count) {
        return price % count == 0 ? String.format(java.util.Locale.ROOT, "%,d J each", price / count)
                : String.format(java.util.Locale.ROOT, "%,.1f J each", (double) price / count);
    }

    /** Time left on a listing, rounded down: "1d 23h", "5h 12m", "3m" or "under a minute". */
    public static String timeLeft(long millis) {
        long min = Math.max(0, millis) / 60_000;
        if (min < 1) return "under a minute";
        if (min < 60) return min + "m";
        if (min < 24 * 60) return min / 60 + "h " + min % 60 + "m";
        return min / (24 * 60) + "d " + min / 60 % 24 + "h";
    }
}
