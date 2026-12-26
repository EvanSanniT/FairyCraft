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
    /** Listings on one page of the menu: four rows. */
    public static final int PAGE = 36;
    /** Largest saved item, so a page of written-in books can never outgrow a network packet. */
    public static final int MAX_ITEM_BYTES = 64 * 1024;

    /** The item types the tabs filter by, in tab order. */
    public enum Category {
        ALL("All items"), WEAPONS("Weapons"), TOOLS("Tools"), ARMOUR("Armour"), MAGIC("Magic"),
        BLOCKS("Blocks"), FOOD("Food & potions"), OTHER("Everything else");

        public final String label;

        Category(String label) {
            this.label = label;
        }
    }

    public enum Sort {
        NEWEST("Newest first"), PRICE_LOW("Price: low to high"), PRICE_HIGH("Price: high to low"),
        EACH_LOW("Price per item: low to high"), TYPE("Item type"), ENDING("Ending soon");

        public final String label;

        Sort(String label) {
            this.label = label;
        }

        public Sort step(int by) {
            return values()[Math.floorMod(ordinal() + by, values().length)];
        }
    }

    /** What sorting needs to know about a listing. */
    public interface Entry {
        int id();

        long price();

        int count();

        long expiresAt();

        Category category();

        String itemId();
    }

    /** The order for a sort; equal listings keep the older one first, so pages never shuffle. */
    public static Comparator<Entry> order(Sort sort) {
        Comparator<Entry> c = switch (sort) {
            case NEWEST -> Comparator.comparingInt(Entry::id).reversed();
            case PRICE_LOW -> Comparator.comparingLong(Entry::price);
            case PRICE_HIGH -> Comparator.comparingLong(Entry::price).reversed();
            case EACH_LOW -> Comparator.comparingDouble(AuctionRules::each);
            case TYPE -> Comparator.comparing(Entry::category).thenComparing(Entry::itemId).thenComparingLong(Entry::price);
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
        return Math.max(1, (listings + PAGE - 1) / PAGE);
    }

    /** A page number that exists, whatever was asked for (listings sell while the menu is open). */
    public static int clampPage(int page, int listings) {
        return Math.max(0, Math.min(page, pages(listings) - 1));
    }

    public static <T> List<T> page(List<T> all, int page) {
        int from = clampPage(page, all.size()) * PAGE;
        return all.subList(from, Math.min(all.size(), from + PAGE));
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
