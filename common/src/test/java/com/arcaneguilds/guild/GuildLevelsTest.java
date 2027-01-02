package com.arcaneguilds.guild;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GuildLevelsTest {
    @Test
    void guildXpRaisesTheLevelAndItsPerks() {
        assertEquals(1, GuildLevels.level(0));
        assertEquals(1, GuildLevels.level(299));
        assertEquals(2, GuildLevels.level(300));
        assertEquals(GuildLevels.MAX, GuildLevels.level(Long.MAX_VALUE / 4));
        for (int l = 1; l < GuildLevels.MAX; l++) {
            long a = GuildLevels.from(l), b = GuildLevels.from(l + 1);
            assertTrue(b > a && GuildLevels.level(b) == l + 1 && GuildLevels.level(b - 1) == l);
            assertTrue(GuildLevels.xpPercent(b) >= GuildLevels.xpPercent(a) && GuildLevels.goalPercent(b) > GuildLevels.goalPercent(a));
        }
        assertEquals("nothing yet", GuildLevels.perks(0));
    }

    @Test
    void biggerGuildsHaveBiggerGoals() {
        assertEquals(80, GuildGoals.Goal.MONSTERS.need(1));
        assertEquals(8, GuildGoals.Goal.QUESTS.need(2));
        assertEquals(2, GuildGoals.Goal.EVENTS.need(1));
        assertEquals(200, GuildGoals.Goal.MONSTERS.need(3));
        assertEquals(200, GuildGoals.Goal.MONSTERS.need(5));
        assertEquals(400, GuildGoals.Goal.MONSTERS.need(6));
        assertEquals(20, GuildGoals.Goal.QUESTS.need(3));
    }
}
