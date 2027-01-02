package com.arcaneguilds.quest;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Steps 4.14 and 4.15: the rules behind themes, seasons, the Magic Cup and the Wizard Saints. */
class Step414RulesTest {
    @Test
    void seasonsAreFourWeeksFromTheirFirstMonday() {
        long first = LocalDate.of(2026, 12, 28).toEpochDay();
        long week = com.arcaneguilds.core.launch.LaunchRules.week(first);
        assertEquals(SeasonRules.FIRST_WEEK, week);
        assertEquals(1, SeasonRules.season(week));
        assertEquals(1, SeasonRules.season(week + 3));
        assertEquals(2, SeasonRules.season(week + 4));
        assertEquals(0, SeasonRules.season(week - 1));
        assertEquals(28, SeasonRules.daysLeft(first));
        assertEquals(1, SeasonRules.daysLeft(first + 27));
        assertEquals("Season of the Harvest Festival", SeasonRules.seasonName(1));
        assertEquals("Season of the Harvest Festival", SeasonRules.seasonName(5));
        assertNotNull(SeasonRules.seasonName(0));
    }

    @Test
    void everyThemeComesOnceInSixWeeks() {
        var seen = new HashSet<SeasonRules.Theme>();
        for (long w = 3000; w < 3006; w++) seen.add(SeasonRules.theme(w));
        assertEquals(6, seen.size());
    }

    @Test
    void everyPayingThemeCoversSomeRefreshingQuest() {
        var catalog = QuestCatalog.bundled();
        for (var t : SeasonRules.Theme.values()) {
            if (t == SeasonRules.Theme.WORLD_IN_PERIL) continue;
            assertTrue(catalog.chapters().values().stream().filter(QuestCatalog.Chapter::repeats)
                    .flatMap(c -> catalog.quests(c).stream()).anyMatch(t::covers), t + " covers something that refreshes");
        }
    }

    @Test
    void marksReachTiersInOrderAndEasyQuestsGiveNone() {
        assertEquals(0, SeasonRules.tier(19));
        assertEquals(1, SeasonRules.tier(20));
        assertEquals(5, SeasonRules.tier(300));
        assertEquals(-1, SeasonRules.nextAt(9999));
        assertEquals(SeasonRules.TIERS.size(), SeasonRules.tier(Integer.MAX_VALUE));
        assertEquals(0, SeasonRules.marksFor(true, false, 1, .1, true), "far too easy");
        assertEquals(0, SeasonRules.marksFor(false, false, 3, 1, false), "a story quest done again");
        assertEquals(12, SeasonRules.marksFor(false, true, 3, 1, false));
    }

    @Test
    void theCupIsEverySaturdayEvening() {
        long sat = LocalDateTime.of(2027, 1, 2, 20, 0).toEpochSecond(ZoneOffset.UTC);
        assertEquals(0, CupRules.secondsToStart(sat));
        assertEquals(1800, CupRules.secondsToStart(sat - 1800));
        assertEquals(7 * 86400 - 1, CupRules.secondsToStart(sat + 1));
    }

    @Test
    void littleCupsAreOnTwoEveningsAWeek() {
        long wed = LocalDateTime.of(2027, 1, 6, 1, 0).toEpochSecond(ZoneOffset.UTC);
        assertEquals(0, CupRules.secondsToLittle(wed));
        assertEquals(2 * 86400 - 1, CupRules.secondsToLittle(wed + 1), "then Friday");
        assertEquals("in 2 days", CupRules.when(2 * 86400));
        assertEquals("in 1 minute", CupRules.when(30));
    }

    @Test
    void everyBracketSizeEndsWithOneWinner() {
        for (int n = CupRules.MIN; n <= CupRules.MAX; n++) {
            var all = new ArrayList<UUID>();
            for (int i = 0; i < n; i++) all.add(new UUID(0, i));
            var pairs = CupRules.draw(all, new Random(n));
            var seen = new HashSet<UUID>();
            int fights = 0;
            for (var p : pairs) {
                assertNotNull(p.a());
                assertTrue(seen.add(p.a()));
                if (p.b() != null) assertTrue(seen.add(p.b()));
            }
            assertEquals(n, seen.size(), "everyone is drawn once with " + n);
            while (true) {
                var winners = new ArrayList<UUID>();
                for (var p : pairs) {
                    if (p.b() != null) fights++;
                    winners.add(p.a());
                }
                if (winners.size() == 1) break;
                pairs = CupRules.next(winners);
                for (var p : pairs) assertNotNull(p.b(), "only the first round has free places");
            }
            assertEquals(n - 1, fights, "a knockout of " + n + " has one fight fewer");
        }
        assertEquals("Grand Final", CupRules.roundName(1));
    }

    @Test
    void aTimedOutFightGoesToTheHealthierMage() {
        assertTrue(CupRules.firstAhead(30, 40, 50, 100, false));
        assertFalse(CupRules.firstAhead(10, 40, 50, 100, true));
        assertTrue(CupRules.firstAhead(20, 40, 50, 100, true));
    }

    @Test
    void saintSeatsHaveTheirRules() {
        assertNotNull(SaintRules.ineligible(4, true));
        assertNotNull(SaintRules.ineligible(5, false));
        assertNull(SaintRules.ineligible(5, true));
        assertEquals("God of Ishgar", SaintRules.title(4));
        assertEquals("Wizard Saint", SaintRules.title(5));
        assertNull(SaintRules.challengeRefusal(3, 7, true, false, false, 0, 100));
        assertNotNull(SaintRules.challengeRefusal(7, 3, true, false, false, 0, 100), "no fighting downwards");
        assertNotNull(SaintRules.challengeRefusal(3, 0, false, false, false, 0, 100), "an empty seat is claimed");
        assertNotNull(SaintRules.challengeRefusal(3, 0, true, true, false, 0, 100));
        assertNotNull(SaintRules.challengeRefusal(3, 0, true, false, false, 102, 100));
        assertTrue(SaintRules.passes(30, 300), "had the chance");
        assertTrue(SaintRules.passes(0, 0), "never came back");
        assertFalse(SaintRules.passes(5, 300), "the challenger stayed away");
    }

    @Test
    void aSaintWhoWinsAHigherSeatSwapsWithItsHolder() {
        var d = new Saints.Data();
        UUID a = new UUID(0, 1), b = new UUID(0, 2), c = new UUID(0, 3);
        d.sit(2, a, "A");
        d.sit(6, b, "B");
        d.seats[2].challenger = b;
        d.seats[2].challengerName = "B";
        d.seats[6].challenger = c;
        d.pass(2);
        assertEquals(2, d.seatOf(b));
        assertEquals(6, d.seatOf(a));
        assertEquals(c, d.seats[6].challenger, "a challenge for the lower seat still stands");
        var back = Saints.Data.load(d.save(new net.minecraft.nbt.CompoundTag(), null), null);
        assertEquals(2, back.seatOf(b));
        assertEquals("A", back.seats[6].name);
    }

    @Test
    void enoughFacesRiseForTheQuest() {
        assertEquals(3, FaceCountdown.count(1));
        assertEquals(6, FaceCountdown.count(20));
    }
}
