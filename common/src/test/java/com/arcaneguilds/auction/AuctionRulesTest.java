package com.arcaneguilds.auction;

import com.arcaneguilds.auction.AuctionRules.Category;
import com.arcaneguilds.auction.AuctionRules.Sort;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class AuctionRulesTest {
    private record E(int id, long price, int count, long expiresAt, Category category, String itemId) implements AuctionRules.Entry {}

    @Test
    void pricesCanBeTypedShortOrInFull() {
        assertEquals(500, AuctionRules.parsePrice("500"));
        assertEquals(10_000, AuctionRules.parsePrice("10k"));
        assertEquals(1_500_000, AuctionRules.parsePrice("1.5M"));
        assertEquals(AuctionRules.MAX_PRICE, AuctionRules.parsePrice("1b"));
    }

    @Test
    void listingsGrowWithMageRank() {
        int[][] want = {{1, 0, 10}, {49, 0, 10}, {50, 0, 12}, {60, 0, 14}, {70, 0, 17}, {85, 0, 20}, {1, 1, 20}};
        for (int[] w : want) assertEquals(w[2], AuctionRules.maxListings(w[0], w[1]), "level " + w[0] + ", prestige " + w[1]);
    }

    /** A double click on a listing must not land on the button that buys it. */
    @Test
    void theBuyButtonIsNeverWhereAListingWas() {
        for (int slot : new int[] {AuctionMenu.YES, AuctionMenu.NO})
            assertTrue(slot >= AuctionMenu.FIRST + AuctionRules.PAGE, "slot " + slot + " holds a listing");
    }

    @Test
    void badPricesAreRefused() {
        for (String s : new String[] {null, "", "0", "-5", "abc", "k", "1.5", "0.0001k", "1.1b", "10kk", "1e9", "99999999999999999999"})
            assertEquals(-1, AuctionRules.parsePrice(s), "refused: " + s);
    }

    @Test
    void sortsByPriceTypeAndTime() {
        List<E> all = new ArrayList<>(List.of(
                new E(1, 300, 1, 50, Category.TOOLS, "a:pick"),
                new E(2, 100, 1, 90, Category.WEAPONS, "a:sword"),
                new E(3, 640, 64, 10, Category.BLOCKS, "a:stone"),
                new E(4, 300, 1, 70, Category.WEAPONS, "a:bow")));
        assertEquals(List.of(2, 1, 4, 3), ids(all, Sort.PRICE_LOW), "a tie keeps the older one first");
        assertEquals(List.of(3, 1, 4, 2), ids(all, Sort.PRICE_HIGH));
        assertEquals(List.of(3, 2, 1, 4), ids(all, Sort.EACH_LOW));
        assertEquals(List.of(4, 3, 2, 1), ids(all, Sort.NEWEST));
        assertEquals(List.of(3, 1, 4, 2), ids(all, Sort.ENDING));
        assertEquals(List.of(4, 2, 1, 3), ids(all, Sort.TYPE));
    }

    private static List<Integer> ids(List<E> all, Sort sort) {
        return all.stream().sorted(AuctionRules.order(sort)).map(E::id).toList();
    }

    @Test
    void theSortButtonGoesRoundBothWays() {
        assertEquals(Sort.PRICE_LOW, Sort.NEWEST.step(1));
        assertEquals(Sort.ENDING, Sort.NEWEST.step(-1));
        assertEquals(Sort.NEWEST, Sort.ENDING.step(1));
    }

    @Test
    void pagesStayInRange() {
        List<Integer> all = IntStream.range(0, 80).boxed().toList();
        assertEquals(3, AuctionRules.pages(80));
        assertEquals(1, AuctionRules.pages(0));
        assertEquals(8, AuctionRules.page(all, 2).size());
        assertEquals(8, AuctionRules.page(all, 99).size(), "past the end shows the last page");
        assertEquals(0, AuctionRules.page(all, -1).get(0));
        assertTrue(AuctionRules.page(List.of(), 3).isEmpty());
    }

    @Test
    void thePriceOfOneReadsWell() {
        assertEquals("100 J each", AuctionRules.each(1_000, 10));
        assertEquals("1,250 J each", AuctionRules.each(2_500, 2));
        assertEquals("33.3 J each", AuctionRules.each(100, 3));
    }

    @Test
    void timeLeftReadsWell() {
        assertEquals("2d 0h", AuctionRules.timeLeft(AuctionRules.DURATION));
        assertEquals("5h 12m", AuctionRules.timeLeft(5 * AuctionRules.HOUR + 12 * 60_000));
        assertEquals("under a minute", AuctionRules.timeLeft(-1));
    }
}
