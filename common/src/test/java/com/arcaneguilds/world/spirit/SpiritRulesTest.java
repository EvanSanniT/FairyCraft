package com.arcaneguilds.world.spirit;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SpiritRulesTest {
    @Test
    void oneSpiritDayIsThreeMonths() {
        assertEquals(90, SpiritRules.outsideDays(SpiritRules.SPIRIT_DAY_TICKS));
        assertEquals("About 3 months passed outside.", SpiritRules.timePassed(SpiritRules.SPIRIT_DAY_TICKS));
    }

    @Test
    void shortStaysAreDays() {
        // One real minute is 1/20 of a Spirit Day: 4.5 days, rounded down.
        assertEquals(4, SpiritRules.outsideDays(1200));
        assertEquals("About 4 days passed outside.", SpiritRules.timePassed(1200));
        assertEquals("Barely any time passed outside.", SpiritRules.timePassed(100));
        assertEquals(0, SpiritRules.outsideDays(-5));
    }

    @Test
    void entryRules() {
        assertNull(SpiritRules.entryRefusal(false, true, true, false));
        assertEquals(SpiritRules.NOT_CELESTIAL, SpiritRules.entryRefusal(false, false, true, false));
        assertEquals(SpiritRules.CLOSED, SpiritRules.entryRefusal(false, true, false, false));
        assertNull(SpiritRules.entryRefusal(true, false, false, false), "staff always pass");
        assertEquals(SpiritRules.ALREADY_THERE, SpiritRules.entryRefusal(true, true, true, true));
    }

    @Test
    void placeOfPeace() {
        assertTrue(SpiritRules.blocksDamage(true, false));
        assertFalse(SpiritRules.blocksDamage(true, true), "the kill command still works");
        assertFalse(SpiritRules.blocksDamage(false, false));
    }
}
