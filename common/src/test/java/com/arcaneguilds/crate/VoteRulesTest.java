package com.arcaneguilds.crate;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VoteRulesTest {
    private static VoteRules.State vote(VoteRules.State s, long day, String site, int sites, boolean counts) {
        var r = VoteRules.vote(s, day, site, sites);
        assertEquals(counts, r.counted(), "day " + day + " " + site);
        if (!counts) assertSame(s, r.state());
        return r.state();
    }

    @Test
    void eachSiteCountsOnceADay() {
        var s = vote(VoteRules.State.NONE, 100, "A", 2, true);
        s = vote(s, 100, "a", 2, false);
        s = vote(s, 100, "B", 2, true);
        assertTrue(s.votedAt("A", 100) && s.votedAt("b", 100) && !s.votedAt("A", 101));
        s = vote(s, 100, "", 2, false);
        s = vote(s, 101, "A", 2, true);
        assertEquals(2, s.streak());
    }

    /** Modded Votifier doesn't say which site it was. */
    @Test
    void votesWithoutASiteStopAtTheNumberOfSites() {
        var s = VoteRules.State.NONE;
        for (int i = 0; i < 3; i++) s = vote(s, 5, "", 3, true);
        s = vote(s, 5, "", 3, false);
        assertEquals(3, s.on(5));
        assertEquals(1, s.streak());
        assertEquals(0, s.on(6));
        vote(VoteRules.State.NONE, 5, "", 0, false);
    }

    @Test
    void aStreakPaysOnThe7thAnd14thDayAndStartsOverAfterAMissedDay() {
        var s = VoteRules.State.NONE;
        for (int day = 1; day <= 28; day++) {
            var r = VoteRules.vote(s, day, "", 2);
            var want = new ArrayList<CrateKind>();
            if (day % 7 == 0) want.add(CrateKind.RARE);
            if (day % 14 == 0) want.add(CrateKind.COSMETIC);
            assertEquals(want, r.bonuses().stream().map(VoteRules.Bonus::kind).toList(), "day " + day);
            s = r.state();
            r = VoteRules.vote(s, day, "", 2);
            assertTrue(r.counted() && r.bonuses().isEmpty(), "the second vote of a day pays no second bonus");
            s = r.state();
        }
        assertEquals(28, s.streakOn(29));
        assertEquals(0, s.streakOn(30));
        assertEquals(1, vote(s, 30, "", 2, true).streak());
        assertEquals(7, VoteRules.nextDay(VoteRules.BONUSES.get(0), 6));
        assertEquals(14, VoteRules.nextDay(VoteRules.BONUSES.get(0), 7));
    }

    @Test
    void aWrongClockNeitherRepeatsNorBlocksVotes() {
        var s = vote(VoteRules.State.NONE, 100, "", 1, true);
        vote(s, 99, "", 1, false);
        assertEquals(1, vote(s, 50, "", 1, true).streak());
    }

    @Test
    void theSiteListIsChecked() {
        var wrong = new ArrayList<String>();
        var good = VoteSites.read(JsonParser.parseString("{\"sites\":[{\"name\":\"One\",\"url\":\"https://one.example/vote\",\"service\":\"one.example\"},{\"name\":\"Two\",\"url\":\"http://two.example\"}]}").getAsJsonObject(), wrong);
        assertTrue(wrong.isEmpty() && good.size() == 2, wrong.toString());
        assertTrue(good.get(0).is("ONE.example") && good.get(0).is("one") && !good.get(1).is(""));
        for (String bad : List.of("{}", "{\"sites\":[{\"name\":\"One\"}]}", "{\"sites\":[{\"name\":\"\",\"url\":\"https://a.b\"}]}",
                "{\"sites\":[{\"name\":\"One\",\"url\":\"file:///etc\"}]}", "{\"sites\":[{\"name\":\"One\",\"url\":\"one.example\"}]}",
                "{\"sites\":[{\"name\":\"One\",\"url\":\"https://a.b\"},{\"name\":\"one\",\"url\":\"https://c.d\"}]}")) {
            wrong.clear();
            VoteSites.read(JsonParser.parseString(bad).getAsJsonObject(), wrong);
            assertFalse(wrong.isEmpty(), bad);
        }
    }
}
