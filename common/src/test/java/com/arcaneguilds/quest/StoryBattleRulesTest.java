package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Chapter;
import com.arcaneguilds.quest.QuestCatalog.Kind;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Part 1: pure JUnit checks for story battle slot rules, eligibility, and arena files. */
class StoryBattleRulesTest {
    @Test
    void slotMathAndLimits() {
        assertEquals(0, StoryBattleRules.originX(0));
        assertEquals(1024, StoryBattleRules.originX(1));
        assertEquals(15 * 1024, StoryBattleRules.originX(15));
        for (int s = 0; s < StoryBattleRules.MAX_SLOTS; s++) {
            assertEquals(s, StoryBattleRules.slotAt(StoryBattleRules.originX(s) + 32));
        }
        assertEquals(-1, StoryBattleRules.slotAt(-600));
        assertEquals(-1, StoryBattleRules.slotAt(StoryBattleRules.MAX_SLOTS * 1024 + 600));

        boolean[] busy = new boolean[StoryBattleRules.MAX_SLOTS];
        assertEquals(0, StoryBattleRules.freeSlot(busy));
        busy[0] = true;
        busy[1] = true;
        assertEquals(2, StoryBattleRules.freeSlot(busy));
        for (int i = 0; i < busy.length; i++) busy[i] = true;
        assertEquals(-1, StoryBattleRules.freeSlot(busy));
    }

    @Test
    void onlyStoryDefeatWithArenaIsInstanced() {
        Chapter story = new Chapter("hakobe", "Hakobe", Kind.STORY, 1, 1, 0, "", List.of(), List.of(), false);
        Chapter side = new Chapter("side", "Side", Kind.SIDE, 20, 1, 0, "", List.of(), List.of(), false);
        Task defeat = new Task(TaskType.DEFEAT, "minecraft:ravager", 1, "", "Boss", Role.BOSS, "hakobe_cave", 1.0, -1, "");
        Task talk = new Task(TaskType.TALK, "npc", 1, "", "", Role.MINION, "hakobe_cave", 1.0, -1, "");
        assertTrue(StoryBattleRules.isInstanced(story, defeat, true));
        assertFalse(StoryBattleRules.isInstanced(story, defeat, false));
        assertFalse(StoryBattleRules.isInstanced(side, defeat, true));
        assertFalse(StoryBattleRules.isInstanced(story, talk, true));
    }

    @Test
    void joinRefusalAndEmptyTimeout() {
        assertNull(StoryBattleRules.joinRefusal(true, false, 100, 0, 4));
        assertNull(StoryBattleRules.joinRefusal(false, true, 100, 200, 3));
        assertEquals(StoryBattleRules.NOT_INVITED, StoryBattleRules.joinRefusal(false, false, 100, 200, 1));
        assertEquals(StoryBattleRules.NOT_INVITED, StoryBattleRules.joinRefusal(false, true, 250, 200, 1));
        assertEquals(StoryBattleRules.FULL, StoryBattleRules.joinRefusal(false, true, 100, 200, 4));

        assertFalse(StoryBattleRules.emptyTimedOut(-1, 1000));
        assertFalse(StoryBattleRules.emptyTimedOut(100, 100 + StoryBattleRules.EMPTY_GRACE_TICKS - 1));
        assertTrue(StoryBattleRules.emptyTimedOut(100, 100 + StoryBattleRules.EMPTY_GRACE_TICKS));
    }

    @Test
    void bundledPartOneArenasLoadWithoutErrors() {
        var catalog = StoryArenas.bundled();
        assertEquals(List.of(), catalog.errors(), "arena JSON load errors");
        assertTrue(catalog.has("hakobe_cave"), "hakobe_cave arena loaded");
        assertTrue(catalog.has("eisenwald_station"), "eisenwald_station arena loaded");
        assertTrue(catalog.has("galuna_temple"), "galuna_temple arena loaded");
    }
}
