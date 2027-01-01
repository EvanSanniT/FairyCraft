package com.arcaneguilds.world.spirit;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

class StarTaskRulesTest {
    @Test
    void aDaysTasksStayTheSameAndDifferByDayAndPlayer() {
        assertEquals(StarTaskRules.today(20000, 7), StarTaskRules.today(20000, 7));
        var seen = new HashSet<>();
        for (long day = 0; day < 60; day++) {
            var tasks = StarTaskRules.today(20000 + day, 7);
            assertEquals(StarTaskRules.TASKS, tasks.size());
            assertEquals(StarTaskRules.Type.TRIAL, tasks.get(0).type());
            assertNotEquals(ZodiacRules.Kind.CLIMB, ZodiacRules.kind(tasks.get(0).sign()), "the trial is a game, the climb is its own task");
            assertNotEquals(tasks.get(0).sign(), tasks.get(1).sign(), "two different isles");
            for (var t : tasks) assertFalse(t.text().isBlank());
            seen.add(tasks);
        }
        assertTrue(seen.size() > 50, "most days are new: " + seen.size());
    }

    @Test
    void tasksTakeOnlyWhatTheyAskFor() {
        var leo = new StarTaskRules.Task(StarTaskRules.Type.CLIMB, 4);
        assertTrue(leo.takes(StarTaskRules.Type.CLIMB, 4));
        assertFalse(leo.takes(StarTaskRules.Type.CLIMB, 5));
        assertFalse(leo.takes(StarTaskRules.Type.TRIAL, 4));
        assertTrue(new StarTaskRules.Task(StarTaskRules.Type.TEND, -1).takes(StarTaskRules.Type.TEND, -1));
    }

    @Test
    void streaksGrowAndBreak() {
        assertEquals(1, StarTaskRules.streak(0, Long.MIN_VALUE, 100));
        assertEquals(4, StarTaskRules.streak(3, 99, 100));
        assertEquals(1, StarTaskRules.streak(3, 98, 100), "a missed day starts again");
        assertEquals(StarTaskRules.ALL_XP, StarTaskRules.bonus(1));
        assertTrue(StarTaskRules.bonus(5) > StarTaskRules.bonus(2));
        assertEquals(StarTaskRules.bonus(StarTaskRules.STREAK_MOST), StarTaskRules.bonus(99));
    }
}
