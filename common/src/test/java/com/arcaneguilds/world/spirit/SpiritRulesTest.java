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

    @Test
    void weeksStartOnMonday() {
        long mon = java.time.LocalDate.of(2026, 12, 14).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli();
        long sunLate = mon + 7 * 86_400_000L - 1;
        assertEquals(SpiritRules.week(mon), SpiritRules.week(sunLate));
        assertEquals(SpiritRules.week(mon) - 1, SpiritRules.week(mon - 1), "Sunday night belongs to the week before");
    }

    @Test
    void trainingStay() {
        assertEquals(500, SpiritRules.stayTicks(7, 300, 7, 200));
        assertEquals(200, SpiritRules.stayTicks(6, 300, 7, 200), "a new week starts from zero");
        assertFalse(SpiritRules.stayDue(SpiritRules.SPIRIT_DAY_TICKS - 1, -1, 7));
        assertTrue(SpiritRules.stayDue(SpiritRules.SPIRIT_DAY_TICKS, -1, 7));
        assertFalse(SpiritRules.stayDue(SpiritRules.SPIRIT_DAY_TICKS * 3, 7, 7), "once a week");
        assertEquals(150, SpiritRules.stayXp(100));
        assertEquals(0, SpiritRules.stayXp(0), "nothing at max level");
        assertEquals("Spirit Day: 7 of 20 minutes of training", SpiritRules.stayProgress(7 * 1200 + 5));
        assertEquals("Spirit Day: 20 of 20 minutes of training", SpiritRules.stayProgress(99_999));
    }
}
