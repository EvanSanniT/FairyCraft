package com.arcaneguilds.world.spirit;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** S1.4: the Zodiac Isles' rules, and the generated layout's isles and shrines. */
class ZodiacRulesTest {
    @Test
    void twelveSignsTitlesAndTrials() {
        assertEquals(12, ZodiacRules.IDS.size());
        assertEquals(12, ZodiacRules.TITLES.size());
        assertEquals(12, ZodiacRules.COLOURS.length);
        for (int i = 0; i < 12; i++) {
            assertEquals(ZodiacRules.IDS.get(i), SkyChart.SIGNS.get(i).toLowerCase(), "same order as the sky");
            assertTrue(ZodiacRules.TITLES.get(i).startsWith("Keeper of the "), "a descriptive title");
            assertFalse(ZodiacRules.greeting(i).isBlank());
        }
        int climbs = 0;
        for (int i = 0; i < 12; i++) {
            if (ZodiacRules.kind(i) != ZodiacRules.Kind.CLIMB) continue;
            climbs++;
            assertFalse(ZodiacRules.climbRule(i).isBlank(), "a climbing keeper adds a rule");
        }
        assertEquals(4, climbs, "eight games and four climbs");
        assertEquals(4, ZodiacRules.index("leo"));
        assertEquals(4, ZodiacRules.index("Leo"));
        assertEquals(-1, ZodiacRules.index("ophiuchus"));
    }

    @Test
    void geometry() {
        assertTrue(ZodiacRules.struck(1, 1));
        assertFalse(ZodiacRules.struck(1.5, 1.5));
        assertTrue(ZodiacRules.onLawn(6, 0));
        assertFalse(ZodiacRules.onLawn(5, 5));
        assertTrue(ZodiacRules.gathers(1, .5, .5));
        assertFalse(ZodiacRules.gathers(1.5, 0, 0));
    }

    @Test
    void twinStonesTakeTurnsWithAnOverlap() {
        int both = 0;
        for (long t = 0; t < 400; t++) {
            assertTrue(ZodiacRules.twinStands(4, t) || ZodiacRules.twinStands(5, t), "one of two neighbours always stands");
            if (ZodiacRules.twinStands(4, t) && ZodiacRules.twinStands(5, t)) both++;
        }
        assertEquals(400 / ZodiacRules.TWIN_TURN * ZodiacRules.TWIN_BOTH, both, "and there is time to cross (a jump takes 12 ticks)");
    }

    @Test
    void marksSaveAndRead() {
        var m = ZodiacRules.parseMarks("leo,aries,bogus,,leo");
        assertEquals(Set.of("aries", "leo"), m);
        assertEquals("aries,leo", ZodiacRules.formatMarks(m));
        assertEquals(Set.of(), ZodiacRules.parseMarks(null));
        assertEquals(Set.of(), ZodiacRules.parseMarks(""));
        assertTrue(ZodiacRules.marksLine(m).contains("Aries, Leo (2 of 12)"));
        assertTrue(ZodiacRules.marksLine(Set.of()).startsWith("No star marks"));
        assertEquals("1:07.5", ZodiacRules.time(1350));
    }

    @Test
    void everyIsleHasItsSpotsAndAShrine() throws Exception {
        var l = SpiritLayoutTest.real();
        for (int k = 0; k < 12; k++) {
            String id = ZodiacRules.IDS.get(k);
            assertNotNull(l.pieces().get("isle_" + id), id);
            for (String s : new String[] {"arrive", "return", "host", "lawn"}) assertNotNull(l.spot(id + "_" + s), id + "_" + s);
            for (int i = 0; i < ZodiacRules.MOTES; i++) assertNotNull(l.spot(id + "_mote" + i), id + " mote " + i);
            var shrine = l.spot("shrine_" + k);
            assertNotNull(shrine, "shrine " + k);
            assertEquals(19, Math.hypot(shrine.getX(), shrine.getZ()), 1, "the shrines ring the plaza");
            var arrive = l.spot(id + "_arrive");
            var back = l.spot(id + "_return");
            assertTrue(arrive.distSqr(back) >= 9, "arriving must not put you in the way home");
            assertTrue(Math.hypot(arrive.getX(), arrive.getZ()) > 60, id + " floats well away from the plaza");
            var lawn = l.spot(id + "_lawn");
            assertEquals(lawn.getY(), arrive.getY(), "the arrival is on the isle's ground");
        }
    }
}
