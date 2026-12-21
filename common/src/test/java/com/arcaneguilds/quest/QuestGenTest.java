package com.arcaneguilds.quest;

import com.arcaneguilds.magic.MagicKits;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

/** Step 4.11: the daily contracts. */
class QuestGenTest {
    static QuestCatalog day(long day) {
        var chapters = new TreeMap<String, com.google.gson.JsonObject>();
        chapters.put(QuestGen.CHAPTER, QuestGen.chapter(day));
        var npcs = new TreeMap<String, com.google.gson.JsonObject>();
        var errors = new ArrayList<String>();
        MagicKits.readClasspath("data/arcaneguilds/quest_npcs", errors, npcs::put);
        return QuestCatalog.build(chapters, npcs, errors);
    }

    @Test
    void everyDayPostsEightWorkingContractsAcrossTheBands() {
        for (long d = 20_000; d < 20_060; d++) {
            var c = day(d);
            assertEquals(List.of(), c.errors(), "day " + d);
            var quests = c.quests(c.chapter(QuestGen.CHAPTER));
            assertEquals(8, quests.size());
            for (int i = 0; i < quests.size(); i++) {
                var q = quests.get(i);
                assertEquals(QuestGen.BANDS[i], q.rating());
                assertTrue(q.title().contains("'s Request: "), q.title());
                assertFalse(q.tasks().isEmpty());
                assertTrue(q.reward().jewel() > 0, "a contract pays Jewel");
                assertTrue(q.rating() <= QuestRating.MAX);
            }
            assertEquals(QuestCatalog.Kind.DAILY, c.chapter(QuestGen.CHAPTER).kind(), "contracts reset every UTC day");
        }
    }

    @Test
    void theSameDayGivesTheSameContractsAndDaysDiffer() {
        assertEquals(QuestGen.chapter(20_100).toString(), QuestGen.chapter(20_100).toString());
        int same = 0;
        for (long d = 20_100; d < 20_130; d++)
            if (QuestGen.chapter(d).get("quests").toString().replaceAll("d\\d+_", "")
                    .equals(QuestGen.chapter(d + 1).get("quests").toString().replaceAll("d\\d+_", ""))) same++;
        assertEquals(0, same, "every day has new contracts");
    }

    @Test
    void theBundledCatalogHasTodaysContracts() {
        var c = QuestCatalog.bundled();
        assertNotNull(c.chapter(QuestGen.CHAPTER));
        assertEquals(List.of(), c.errors());
    }
}
