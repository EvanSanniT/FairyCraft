package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.TaskType;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class DarkJobsTest {
    @Test
    void everyJobOfEverySizeAndStrengthCanBePlayed() {
        var kinds = new HashSet<String>();
        for (int place = 0; place < DarkJobs.PLACES; place++) {
            int tier = DarkJobs.tierOf(place), stories = DarkJobs.stories(tier);
            var seen = new HashSet<String>();
            for (int n = 0; n < stories; n++) {
                var q = DarkJobs.request(new Random(n), place, n);
                seen.add(q.get("title").getAsString());
                for (var e : q.getAsJsonArray("tasks")) {
                    var t = e.getAsJsonObject();
                    if (TaskType.of(t.get("type").getAsString()) != TaskType.SCENE) continue;
                    kinds.add(t.get("target").getAsString());
                    assertTrue(QuestScenes.KINDS.contains(t.get("target").getAsString()), t.toString());
                }
                int jewel = q.getAsJsonObject("rewards").get("jewel").getAsInt();
                assertTrue(jewel >= QuestRating.PAY_MIN && jewel <= QuestRating.PAY_MAX, "pays " + jewel);
            }
            assertEquals(stories, seen.size(), "each story gets its turn");
        }
        assertTrue(kinds.contains("vault") && kinds.contains("smuggle") && kinds.contains("escort"), kinds.toString());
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
            assertEquals(-1, QuestGen.sRank(id));
            assertFalse(QuestGen.rare(id));
            assertEquals(DarkJobs.tier(id) != DarkJobs.REDEMPTION, DarkJobs.crooked(id));
            for (int most = 0; most < 3; most++) if (DarkJobs.offered(id, most, false, 80)) up[most]++;
            if (DarkJobs.offered(id, 0, true, 80) && !DarkJobs.offered(id, 0, false, 80)) back++;
        }
        assertArrayEquals(new int[]{2, 4, 6}, up, "two of each size at a time");
        assertEquals(2, back, "and the way back for the Guild Master");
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
