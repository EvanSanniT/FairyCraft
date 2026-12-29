package com.arcaneguilds.quest;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class QuestRewardAuditTest {
    @Test void aWeekOfBoardRotationsHasNoSameResetReplays() {
        var seen = new HashSet<String>();
        for (int minute = 0; minute < 7 * 24 * 60; minute += 15) {
            var catalog = QuestGenTest.at(29_600_000L + minute);
            assertTrue(catalog.errors().isEmpty(), () -> catalog.errors().toString());
            var log = new CompoundTag();
            var done = new CompoundTag();
            log.put("done", done);
            for (var q : catalog.quests().values()) {
                if (!seen.add(q.id())) continue;
                assertTrue(Quests.available(log, catalog, q), q.id());
                assertFalse(q.tasks().isEmpty(), q.id());
                assertTrue(q.reward().jewel() >= 0, q.id());
                done.putLong(q.id(), Quests.stamp(catalog.chapter(q.chapter())));
                assertFalse(Quests.available(log, catalog, q), q.id());
            }
        }
        assertFalse(seen.isEmpty());
        System.out.println("Distinct rotating quest IDs checked: " + seen.size());
    }

    @Test void firstClearLabelsMatchBoxChoicesAndResetRules() {
        var catalog = QuestCatalog.bundled();
        var boss = catalog.quest("hakobe/the_ape_king");
        var first = Quests.rewardText(catalog, boss, false);
        assertTrue(first.contains("First clear only") && first.contains("Choose one"), first);
        var daily = catalog.quest("dailies/daily_spell_practice");
        var again = Quests.rewardText(catalog, daily, true);
        assertTrue(again.contains("Already earned") && !again.contains("Choose one"), again);
        var log = new CompoundTag();
        var done = new CompoundTag();
        log.put("done", done);
        for (var q : catalog.quests().values()) {
            if (q.chapter().equals(QuestGen.CHAPTER)) continue;
            var chapter = catalog.chapter(q.chapter());
            long now = Quests.stamp(chapter);
            done.putLong(q.id(), now);
            assertTrue(Quests.isDone(log, catalog, q), q.id());
            done.putLong(q.id(), now - 1);
            assertEquals(!chapter.repeats(), Quests.isDone(log, catalog, q), q.id());
            assertEquals(1, Quests.runs(log, q.id()), q.id());
        }
    }
}
