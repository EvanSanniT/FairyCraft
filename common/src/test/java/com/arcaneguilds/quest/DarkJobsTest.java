package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.TaskType;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class DarkJobsTest {
    private static void playable(com.google.gson.JsonObject q, HashSet<String> kinds) {
        assertTrue(q.getAsJsonArray("tasks").size() > 0);
        for (var e : q.getAsJsonArray("tasks")) {
            var t = e.getAsJsonObject();
            if (TaskType.of(t.get("type").getAsString()) != TaskType.SCENE) continue;
            kinds.add(t.get("target").getAsString());
            assertTrue(QuestScenes.KINDS.contains(t.get("target").getAsString()), t.toString());
        }
        int jewel = q.getAsJsonObject("rewards").get("jewel").getAsInt();
        assertTrue(jewel >= QuestRating.PAY_MIN && jewel <= QuestRating.PAY_MAX, "pays " + jewel);
    }

    @Test
    void everyWrittenJobOfEverySizeAndStrengthCanBePlayed() {
        var kinds = new HashSet<String>();
        for (int place = 0; place < DarkJobs.PLACES; place++) {
            int tier = DarkJobs.tierOf(place), stories = DarkJobs.stories(tier);
            var seen = new HashSet<String>();
            for (int n = 0; n < stories; n++) {
                var q = DarkJobs.paper(DarkJobs.story(tier, n), new Random(n), place, n % 2 == 0 && tier < DarkJobs.REDEMPTION);
                seen.add(q.get("title").getAsString());
                playable(q, kinds);
            }
            assertEquals(stories, seen.size(), "each story gets its turn");
        }
        assertTrue(kinds.contains("vault") && kinds.contains("smuggle") && kinds.contains("escort"), kinds.toString());
    }

    /** Evan, Dec 25 2026: "they should be unlimited and automatic just like the normal guild quests". */
    @Test
    void theyNeverRunOut() {
        var kinds = new HashSet<String>();
        for (int tier = 0; tier < DarkJobs.REDEMPTION; tier++) {
            var tales = new HashSet<String>();
            var titles = new HashSet<String>();
            int rare = 0;
            for (int n = 0; n < 3000; n++) {
                boolean special = QuestGen.rare(QuestGen.DARK + DarkJobs.first(tier) + n % 10, n);
                if (special) rare++;
                var q = DarkJobs.request(new Random(n * 7919L), DarkJobs.first(tier) + n % 10, n, special);
                playable(q, kinds);
                assertEquals(special, q.get("summary").getAsString().startsWith("RARE JOB"));
                tales.add(q.get("summary").getAsString());
                titles.add(q.get("title").getAsString());
            }
            assertTrue(tales.size() > 1200 && titles.size() > 1000, tales.size() + " tales, " + titles.size() + " titles");
            assertTrue(rare > 100 && rare < 400, "now and then a rare one: " + rare);
        }
    }

    @Test
    void sRankJobsAreForTheSameMagesAsSRankQuests() {
        var titles = new HashSet<String>();
        for (int at = 0; at < SRankQuests.PLACES; at++) for (int n = 0; n < 3; n++) {
            var q = DarkJobs.request(new Random(n), DarkJobs.PLACES + at, n, false);
            playable(q, new HashSet<>());
            titles.add(q.get("title").getAsString());
            String id = QuestGen.CHAPTER + "/" + QuestGen.id(QuestGen.DARK_S + at, n);
            int rating = q.get("rating").getAsInt();
            assertEquals(DarkJobs.SRANK, DarkJobs.tier(id));
            assertEquals(SRankQuests.tierOf(at), QuestGen.sRank(id));
            assertTrue(DarkJobs.offered(id, 0, false, rating), "whatever the guild's infamy");
            assertFalse(DarkJobs.offered(id, 2, true, 60) || QuestGen.shown(id, rating));
            assertTrue(DarkJobs.crooked(id));
        }
        assertEquals(3 * SRankQuests.TIERS, titles.size(), "three of their own for every prestige");
    }

    @Test
    void onlyDarkGuildsAreOfferedThemAndOnlyTheMasterTheWayBack() {
        var chapter = QuestGen.chapter(29_700_000).getAsJsonArray("quests");
        int[] up = new int[3];
        int back = 0;
        for (var e : chapter) {
            String id = QuestGen.CHAPTER + "/" + e.getAsJsonObject().get("id").getAsString();
            if (DarkJobs.tier(id) < 0) {
                assertFalse(DarkJobs.offered(id, 2, true, 80));
                continue;
            }
            assertFalse(QuestGen.shown(id, 100), "not on every board");
            assertEquals(-1, CouncilMissions.tier(id));
            assertEquals(DarkJobs.tier(id) == DarkJobs.SRANK, QuestGen.sRank(id) >= 0);
            assertEquals(DarkJobs.tier(id) != DarkJobs.REDEMPTION, DarkJobs.crooked(id));
            for (int most = 0; most < 3; most++) if (DarkJobs.offered(id, most, false, 80)) up[most]++;
            if (DarkJobs.offered(id, 0, true, 80) && !DarkJobs.offered(id, 0, false, 80)) back++;
        }
        assertArrayEquals(new int[]{9, 18, 24}, up, "in one's own strength, one easier and one harder");
        assertEquals(1, back, "and the way back for the Guild Master");
    }

    /** New ones go up all the time, and nobody can say when. */
    @Test
    void theyComeAtRandomTimes() {
        var minutes = new HashSet<Long>();
        long from = 29_700_000;
        for (int slot = QuestGen.DARK; slot < QuestGen.DARK_S; slot++) {
            long n = QuestGen.current(slot, from);
            assertTrue(QuestGen.posted(slot, n) <= from && QuestGen.posted(slot, n + 1) > from);
            minutes.add(QuestGen.posted(slot, n + 1) - from);
        }
        assertTrue(minutes.size() > 40, "spread over " + minutes.size() + " minutes");
    }

    @Test
    void aLockCanBeOpenedButNotByClickingAtRandom() {
        for (int lock = -50; lock < 50; lock++) for (int tumbler = 0; tumbler < 3; tumbler++) {
            int open = 0, all = 0, run = 0, longest = 0;
            for (int age = 0; age < 2 * QuestSceneRules.LOCK * QuestScenes.STEP; age += QuestScenes.STEP, all++) {
                run = QuestSceneRules.opens(lock, tumbler, age) ? run + 1 : 0;
                if (run > 0) open++;
                longest = Math.max(longest, run);
            }
            assertTrue(open < all * .45, "luck alone won't do: " + open + " of " + all);
            assertTrue(longest * QuestScenes.STEP >= 12, "time enough to click: " + longest);
        }
    }
}
