package com.arcaneguilds.world.spirit;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

/** S1.5: the Silver Garden's chores, the silver key's pity, the feast, and the garden's place in the layout. */
class GardenRulesTest {
    @Test
    void choresAreTheSameAllDayAndChangeDayToDay() {
        var a = GardenRules.chores(20_000, 42);
        assertEquals(a, GardenRules.chores(20_000, 42), "the same all day");
        assertEquals(GardenRules.CHORES, a.size());
        assertEquals(GardenRules.CHORES, new HashSet<>(a).size(), "distinct");
        for (int i : a) assertTrue(i >= 0 && i < GardenRules.SPOTS);
        for (int i = 1; i < a.size(); i++) assertTrue(a.get(i - 1) < a.get(i), "ascending");
        int differ = 0;
        for (int d = 0; d < 30; d++) if (!GardenRules.chores(20_000 + d, 42).equals(GardenRules.chores(20_001 + d, 42))) differ++;
        assertTrue(differ > 25, "a new set most days: " + differ);
        assertNotEquals(GardenRules.chores(20_000, 42), GardenRules.chores(20_000, 7), "players differ");
        assertEquals(GardenRules.day(GardenRules.DAY_MILLIS * 3 + 5), 3);
    }

    @Test
    void keysAndFeast() {
        assertTrue(GardenRules.keyFound(0.1, 0));
        assertFalse(GardenRules.keyFound(0.9, 0));
        assertFalse(GardenRules.keyFound(0.9, GardenRules.PITY - 1));
        assertTrue(GardenRules.keyFound(0.9, GardenRules.PITY), "the fourth day is certain");
        assertEquals(1.25, GardenRules.boost(10, 20));
        assertEquals(1.0, GardenRules.boost(20, 20));
        assertEquals(1.0, GardenRules.boost(10, 0));
        assertEquals("60 min", GardenRules.feastLeft(0, GardenRules.FEAST_MILLIS));
        assertEquals("1 min", GardenRules.feastLeft(0, 1));
        assertNull(GardenRules.feastLeft(5, 5));
        assertEquals("2 of 6 tended", GardenRules.progress(2));
    }

    @Test
    void theGardenLiesSouthAcrossTheStarBridge() throws Exception {
        var l = SpiritLayoutTest.real();
        assertTrue(l.pieces().containsKey("silver_garden") && l.pieces().containsKey("star_bridge"));
        var arrive = l.spot("garden_arrive");
        assertEquals(101, arrive.getY(), "level with the plaza");
        assertTrue(arrive.getZ() > 100, "far south of the plaza: " + arrive);
        for (String s : new String[] {"gardener", "steward"}) assertNotNull(l.spot(s), s);
        for (int i = 0; i < GardenRules.SPOTS; i++) assertNotNull(l.spot("tend_" + i), "tend_" + i);
        assertTrue(l.spot("steward").getX() > l.spot("gardener").getX(), "the terrace is east of the beds");
    }
}
