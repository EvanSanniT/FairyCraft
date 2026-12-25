package com.arcaneguilds.quest;

import com.arcaneguilds.law.CouncilRules;
import com.arcaneguilds.law.CouncilRules.Rank;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class CouncilMissionsTest {
    @Test
    void everyMissionOfEveryRankAndStrengthCanBePlayed() {
        assertEquals(CouncilMissions.TIERS, Rank.values().length, "every rank has missions");
        for (int place = 0; place < CouncilMissions.PLACES; place++) {
            var seen = new HashSet<String>();
            int stories = CouncilMissions.stories(CouncilMissions.tierOf(place));
            for (int n = 0; n < stories; n++) {
                var q = CouncilMissions.request(new Random(n), place, n);
                seen.add(q.get("title").getAsString());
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
            assertEquals(stories, seen.size(), "each story gets its turn");
        }
    }

    @Test
    void onlyOfficersSeeThemAndOnlyUpToTheirRank() {
        long now = 29_700_000;
        var chapter = QuestGen.chapter(now).getAsJsonArray("quests");
        int[] up = new int[4];
        for (var e : chapter) {
            String id = QuestGen.CHAPTER + "/" + e.getAsJsonObject().get("id").getAsString();
            if (CouncilMissions.tier(id) < 0) continue;
            assertFalse(QuestGen.shown(id, 100), "not on a guild's board");
            assertEquals(-1, QuestGen.sRank(id));
            assertFalse(QuestGen.rare(id));
            for (int rank = 0; rank < 4; rank++) if (CouncilMissions.shown(id, rank, 80)) up[rank]++;
        }
        assertArrayEquals(new int[]{2, 4, 6, 8}, up, "two of each rank at a time, in the officer's own strength");
    }

    @Test
    void theTwoOfARankAreNeverTheSame() {
        for (int tier = 0; tier < CouncilMissions.TIERS; tier++)
            for (int n = 0; n < 10; n++) {
                int a = tier * CouncilMissions.EACH * QuestGen.BANDS.length, b = a + QuestGen.BANDS.length;
                assertNotEquals(CouncilMissions.request(new Random(1), a, n).get("title"), CouncilMissions.request(new Random(1), b, n).get("title"));
            }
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
        assertTrue(CouncilRules.arrest(5) > CouncilRules.arrest(1));
    }
}
