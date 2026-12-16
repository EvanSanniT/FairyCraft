package com.arcaneguilds.world.tartaros;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.world.BuildLayout;
import org.junit.jupiter.api.Test;

/** T1.4: the gate bosses' titles, health, Curses, marks and seals, and their arenas in the Cube's layout. */
class GateBossRulesTest {
    @Test
    void titlesAreDescriptive() {
        assertEquals(GateBossRules.KINDS, GateBossRules.TITLES.size());
        assertEquals("Bomb Demon", GateBossRules.title(GateBossRules.BOMB));
        assertEquals("Underworld King", GateBossRules.title(GateBossRules.KING));
        assertTrue(GateBossRules.devilSlayer("arcaneguilds:ice_devil_slayer"));
        assertFalse(GateBossRules.devilSlayer("arcaneguilds:fire_dragon_slayer"));
        assertFalse(GateBossRules.devilSlayer(null));
    }

    @Test
    void healthGrowsWithTheParty() {
        double one = GateBossRules.health(0, 1);
        assertEquals(one, GateBossRules.health(0, 0));
        assertEquals(one * 1.5, GateBossRules.health(0, 2), 1e-9);
        assertEquals(one * 2.5, GateBossRules.health(0, 4), 1e-9);
        assertTrue(GateBossRules.health(GateBossRules.KING, 1) > 1.5 * one, "the King is the hardest");
        assertTrue(GateBossRules.enraged(50, 100));
        assertFalse(GateBossRules.enraged(51, 100));
    }

    @Test
    void cursesAreMarkedLongEnoughToDodge() {
        for (int k = 0; k < GateBossRules.KINDS; k++) {
            assertFalse(GateBossRules.curses(k).isEmpty());
            for (var c : GateBossRules.curses(k)) {
                assertTrue(GateBossRules.windup(c, true) >= 18, "even enraged, 0.9 s to step out: " + c);
                assertTrue(c.share() > 0 && c.share() <= .3, "no Curse takes a third of your health: " + c);
                assertFalse(c.name().isBlank());
            }
            assertTrue(GateBossRules.gap(k, true) < GateBossRules.gap(k, false));
        }
        var c = GateBossRules.curses(0).get(0);
        assertEquals(4f, GateBossRules.damage(c, 20), 1e-6);
        assertEquals(2f, GateBossRules.damage(c, 1), 1e-6, "never below a heart");
    }

    @Test
    void marks() {
        assertTrue(GateBossRules.inCircle(1, 1, 1.5));
        assertFalse(GateBossRules.inCircle(2, 0, 1.5));
        assertTrue(GateBossRules.inRing(4, 0, 3, 5));
        assertFalse(GateBossRules.inRing(1, 0, 3, 5), "safe inside the ring");
        assertFalse(GateBossRules.inRing(6, 0, 3, 5), "and outside it");
        assertTrue(GateBossRules.inLine(5, .5, 0, 10, 1));
        assertFalse(GateBossRules.inLine(5, 1.5, 0, 10, 1));
        assertFalse(GateBossRules.inLine(-3, 0, 0, 10, 1), "a line runs one way");
        assertTrue(GateBossRules.inLine(0, 5, Math.PI / 2, 10, 1), "aimed along +z");
        assertEquals(0, GateBossRules.sector(5, 0));
        assertEquals(2, GateBossRules.sector(0, 5));
        assertEquals(4, GateBossRules.sector(-5, 0));
        assertEquals(6, GateBossRules.sector(0, -5));
        for (long seed = 0; seed < 200; seed++)
            for (int n = 1; n <= 7; n++) {
                int m = GateBossRules.sectors(seed, n);
                assertEquals(n, Integer.bitCount(m));
                assertTrue(m < 256);
            }
        assertEquals(7, Integer.bitCount(GateBossRules.sectors(1, 9)), "never all eight: somewhere is always safe");
    }

    @Test
    void sealsAndRewards() {
        assertFalse(GateBossRules.kingAwaits(0b01111));
        assertTrue(GateBossRules.kingAwaits(0b11111));
        assertTrue(GateBossRules.hasSeal(0b100, 2));
        assertTrue(GateBossRules.reward(0, true) > GateBossRules.reward(0, false));
        assertTrue(GateBossRules.reward(GateBossRules.KING, true) > GateBossRules.reward(0, true));
        assertTrue(GateBossRules.sealsLine(0b1).startsWith("■ Bomb Demon"));
        assertTrue(GateBossRules.inChamber(6, -1, -6));
        assertFalse(GateBossRules.inChamber(7, -1, 0), "the wall");
        assertFalse(GateBossRules.inChamber(0, -10, 0), "the floor below");
        assertTrue(GateBossRules.onCrown(20, 0, 10));
    }

    @Test
    void everyArenaIsInTheCube() throws Exception {
        var l = BuildLayout.parse(TartarosRulesTest.json());
        var nine = l.spot("floor_2");
        for (int k = 0; k < GateBossRules.GATES; k++) {
            var s = l.spot("keeper_" + k);
            assertNotNull(s, "keeper_" + k);
            assertEquals(nine.getY() + 1, s.getY(), "on the Nine Gates' daises (a step up)");
            for (int j = 0; j < k; j++) {
                var o = l.spot("keeper_" + j);
                assertTrue(Math.abs(o.getX() - s.getX()) > 14 || Math.abs(o.getZ() - s.getZ()) > 14, "arenas never overlap");
            }
        }
        var crown = l.spot("crown");
        assertEquals(l.spot("floor_5").getY(), crown.getY(), "the King's arena is the roof");
        assertTrue(crown.getY() > l.spot("keeper_0").getY() + 20);
    }

    @Test
    void nineGatesAndTheirKeepers() {
        for (int g = 1; g <= GateBossRules.GATES; g++) {
            int k = GateBossRules.keeperOf(g);
            assertNotEquals(GateBossRules.KING, k, "no gate is the King's");
            assertEquals(g, GateBossRules.gate(k));
            assertEquals("keeper_" + (g - 1), GateBossRules.spot(k));
        }
        assertEquals("crown", GateBossRules.spot(GateBossRules.KING));
        assertEquals(GateBossRules.FROST, GateBossRules.keeperOf(6));
        assertEquals(GateBossRules.NECRO, GateBossRules.keeperOf(9));
        assertEquals("Necromancer Demon", GateBossRules.title(GateBossRules.NECRO));
        assertTrue(GateBossRules.kingAwaits(0b11111), "the King still asks for the first five seals only");
        int nine = 0;
        for (int g = 1; g <= 9; g++) nine |= 1 << GateBossRules.keeperOf(g);
        assertFalse(GateBossRules.hasSeal(nine, GateBossRules.KING));
        String line = GateBossRules.sealsLine(nine);
        assertTrue(line.indexOf("Frost Demon") > line.indexOf("Many-Armed Demon") && line.endsWith("□ Underworld King"),
                "seals listed in gate order, the King last: " + line);
    }
}
