package com.arcaneguilds.quest;

import com.arcaneguilds.law.CouncilRules;
import com.arcaneguilds.law.CouncilRules.Rank;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class CouncilMissionsTest {
    private static void playable(com.google.gson.JsonObject q) {
        boolean special = false;
        for (var e : q.getAsJsonArray("tasks")) {
            var t = e.getAsJsonObject();
            if (TaskType.of(t.get("type").getAsString()) != TaskType.SCENE) continue;
            special = true;
            assertTrue(QuestScenes.KINDS.contains(t.get("target").getAsString()), t.toString());
        }
        assertTrue(special || q.getAsJsonArray("tasks").size() > 2, "more than one plain fight: " + q);
        int jewel = q.getAsJsonObject("rewards").get("jewel").getAsInt();
        assertTrue(jewel >= QuestRating.PAY_MIN && jewel <= QuestRating.PAY_MAX, "pays " + jewel);
    }

    @Test
    void everyWrittenMissionOfEveryRankAndStrengthCanBePlayed() {
        assertEquals(CouncilMissions.TIERS, Rank.values().length, "every rank has missions");
        for (int place = 0; place < CouncilMissions.PLACES; place++) {
            var seen = new HashSet<String>();
            int tier = CouncilMissions.tierOf(place), stories = CouncilMissions.stories(tier);
            for (int n = 0; n < stories; n++) {
                var q = CouncilMissions.paper(CouncilMissions.story(tier, n), new Random(n), place, n % 2 == 0);
                seen.add(q.get("title").getAsString());
                playable(q);
            }
            assertEquals(stories, seen.size(), "each story gets its turn");
        }
    }

    /** As endless as the boards of the guilds (Evan, Dec 25 2026), with a rare one now and then. */
    @Test
    void theyNeverRunOut() {
        for (int tier = 0; tier < CouncilMissions.TIERS; tier++) {
            var tales = new HashSet<String>();
            var titles = new HashSet<String>();
            int rare = 0, first = tier * CouncilMissions.EACH * QuestGen.BANDS.length;
            for (int n = 0; n < 3000; n++) {
                boolean special = QuestGen.rare(QuestGen.COUNCIL + first + n % 10, n);
                if (special) rare++;
                var q = CouncilMissions.request(new Random(n * 7919L), first + n % 10, n, special);
                playable(q);
                assertEquals(special, q.get("summary").getAsString().startsWith("RARE MISSION"));
                tales.add(q.get("summary").getAsString());
                titles.add(q.get("title").getAsString());
            }
            assertTrue(tales.size() > 1500 && titles.size() > 1500, tales.size() + " tales, " + titles.size() + " titles");
            assertTrue(rare > 100 && rare < 400, "now and then a rare one: " + rare);
        }
    }

    @Test
    void sRankMissionsAreForTheSameMagesAsSRankQuests() {
        var titles = new HashSet<String>();
        for (int at = 0; at < SRankQuests.PLACES; at++) for (int n = 0; n < 3; n++) {
            var q = CouncilMissions.request(new Random(n), CouncilMissions.PLACES + at, n, false);
            playable(q);
            titles.add(q.get("title").getAsString());
            String id = QuestGen.CHAPTER + "/" + QuestGen.id(QuestGen.COUNCIL_S + at, n);
            int rating = q.get("rating").getAsInt();
            assertEquals(CouncilMissions.SRANK, CouncilMissions.tier(id));
            assertEquals(-1, DarkJobs.tier(id));
            assertEquals(SRankQuests.tierOf(at), QuestGen.sRank(id));
            assertTrue(CouncilMissions.shown(id, 0, rating) && CouncilMissions.news(id, 0, rating), "whatever the officer's rank");
            assertFalse(CouncilMissions.shown(id, 3, 60) || QuestGen.shown(id, rating) || DarkJobs.offered(id, 2, true, rating));
        }
        assertEquals(3 * SRankQuests.TIERS, titles.size(), "three of their own for every prestige");
    }

    @Test
    void onlyOfficersSeeThemAndOnlyUpToTheirRank() {
        var chapter = QuestGen.chapter(29_700_000).getAsJsonArray("quests");
        int[] up = new int[4], told = new int[4];
        for (var e : chapter) {
            String id = QuestGen.CHAPTER + "/" + e.getAsJsonObject().get("id").getAsString();
            if (CouncilMissions.tier(id) < 0) continue;
            assertFalse(QuestGen.shown(id, 100), "not on a guild's board");
            assertEquals(CouncilMissions.tier(id) == CouncilMissions.SRANK, QuestGen.sRank(id) >= 0);
            for (int rank = 0; rank < 4; rank++) {
                if (CouncilMissions.shown(id, rank, 80)) up[rank]++;
                if (CouncilMissions.news(id, rank, 80)) told[rank]++;
            }
        }
        assertArrayEquals(new int[]{6, 12, 18, 24}, up, "two of each rank, in one's own strength, one easier and one harder");
        assertTrue(told[3] >= 8 && told[3] < 16, "chat doesn't tell of every one: " + told[3]);
    }

    /** New ones go up all the time, and nobody can say when. */
    @Test
    void theyComeAtRandomTimes() {
        var minutes = new HashSet<Long>();
        long from = 29_700_000;
        for (int slot = QuestGen.COUNCIL; slot < QuestGen.DARK; slot++) minutes.add(QuestGen.posted(slot, QuestGen.current(slot, from) + 1) - from);
        assertTrue(minutes.size() > 40, "spread over " + minutes.size() + " minutes");
    }

    @Test
    void theCluesFitTheOneWhoDidItAndNobodyElse() {
        for (int i = 0; i < 500; i++) {
            var file = CaseFile.of("contracts/n51_" + i);
            assertEquals(3, new HashSet<>(file.suspects()).size());
            var who = file.suspects().get(file.culprit());
            for (var s : file.suspects()) if (s != who) assertNotEquals(who.trace(), s.trace());
            assertTrue(file.clue(1).equals(who.trace()) && file.clue(2).contains(who.note()));
            assertEquals(file, CaseFile.of("contracts/n51_" + i), "the same for everybody");
        }
    }

    @Test
    void guardsNoticeWhoRunsAndCastsNotWhoSneaks() {
        assertEquals(0, QuestSceneRules.notice(8, 1, true, true, false, false), "sneaking in front of them, not too close");
        assertEquals(0, QuestSceneRules.notice(5, -1, true, false, false, false), "walking behind their back");
        assertEquals(0, QuestSceneRules.notice(3, 1, false, false, true, false), "behind a wall");
        assertTrue(QuestSceneRules.notice(5, 1, true, false, false, false) > 0);
        assertTrue(QuestSceneRules.notice(5, 1, true, false, true, false) > QuestSceneRules.notice(5, 1, true, false, false, false));
        assertTrue(QuestSceneRules.notice(12, -1, true, true, false, true) > 50, "magic");
    }

    @Test
    void ranksComeWithTrust() {
        assertEquals(Rank.RECRUIT, CouncilRules.rank(0));
        assertEquals(Rank.KNIGHT, CouncilRules.rank(Rank.KNIGHT.trust));
        assertEquals(Rank.MEMBER, CouncilRules.rank(100_000));
        assertTrue(CouncilRules.mission(0, true) > CouncilRules.mission(0, false));
        assertTrue(CouncilRules.mission(CouncilMissions.SRANK, false) > CouncilRules.mission(3, true));
        assertTrue(CouncilRules.arrest(5) > CouncilRules.arrest(1));
    }
}
