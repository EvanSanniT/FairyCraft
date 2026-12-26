package com.arcaneguilds.law;

import static com.arcaneguilds.law.LawRules.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LawRulesTest {
    @Test
    void theSameCrimeCostsMoreEachTime() {
        assertEquals(5_000, price(Crime.ASSAULT, 0));
        assertEquals(7_500, price(Crime.ASSAULT, 1));
        assertEquals(10_000, price(Crime.ASSAULT, 2));
        assertEquals(price(Crime.KILLING, 20), price(Crime.KILLING, 500), "it stops somewhere");
    }

    @Test
    void starsComeWithTheBounty() {
        assertEquals(0, stars(24_999));
        assertEquals(1, stars(price(Crime.TOWNSFOLK, 0)));
        assertEquals(2, stars(price(Crime.KILLING, 0)));
        assertEquals(3, stars(price(Crime.NEWCOMER, 0)));
        assertEquals(5, stars(9_000_000));
        assertEquals("★★☆☆☆", label(2));
    }

    @Test
    void aRecordFadesByOneADay() {
        assertEquals(3, faded(3, 0, DAY - 1));
        assertEquals(2, faded(3, 0, DAY));
        assertEquals(0, faded(3, 0, DAY * 9));
        assertEquals(3, faded(3, DAY, 0), "a clock set back forgives nothing");
    }

    @Test
    void peopleHaveANameForEveryReputation() {
        assertEquals(Name.UNKNOWN, name(0));
        assertEquals(Name.UNKNOWN, name(-49));
        assertEquals(Name.TROUBLE, name(-50));
        assertEquals(Name.ENEMY, name(WORST));
        assertEquals(Name.KNOWN, name(50));
        assertEquals(Name.LEGEND, name(BEST));
    }

    @Test
    void guildsRiseAndEachStepIsWorthMore() {
        assertEquals(GuildRank.UNKNOWN, guildRank(-400));
        assertEquals(GuildRank.LEGENDARY, guildRank(1_000_000));
        assertNull(GuildRank.LEGENDARY.next());
        for (var r : GuildRank.values()) if (r.next() != null) {
            assertTrue(r.next().from > r.from);
            assertTrue(r.next().xpPercent() > r.xpPercent());
        }
        assertTrue(GuildRank.LEGENDARY.xpPercent() <= 10);
    }

    @Test
    void moreStarsBringMoreAndStrongerKnightsSooner() {
        for (int s = 1; s < 5; s++) {
            assertTrue(squad(s + 1) > squad(s));
            assertTrue(knightRating(100, s + 1) > knightRating(100, s));
            assertTrue(respite(s + 1) < respite(s));
        }
        assertTrue(respite(5) >= 20 * 60 * 3);
    }

    @Test
    void losingToTheKnightsIsCheaperThanPayingInFull() {
        assertEquals(75_000, fine(100_000));
    }
}
