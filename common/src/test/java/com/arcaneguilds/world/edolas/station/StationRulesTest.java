package com.arcaneguilds.world.edolas.station;

import com.arcaneguilds.world.edolas.station.StationRules.Period;
import com.arcaneguilds.world.edolas.station.StationRules.Wish;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class StationRulesTest {
    @Test
    void dailyStationsRefillTheNextDay() {
        assertTrue(StationRules.ready(Period.DAILY, -1, 100), "never claimed");
        assertFalse(StationRules.ready(Period.DAILY, 100, 100));
        assertTrue(StationRules.ready(Period.DAILY, 100, 101));
    }

    @Test
    void weeklyStationsRefillOnMonday() {
        long sunday = LocalDate.of(2026, 12, 13).toEpochDay(), monday = LocalDate.of(2026, 12, 14).toEpochDay();
        long saturday = LocalDate.of(2026, 12, 19).toEpochDay();
        assertTrue(StationRules.ready(Period.WEEKLY, sunday, monday), "a new week on Monday");
        assertFalse(StationRules.ready(Period.WEEKLY, monday, saturday), "same week");
        assertEquals("in 6 days", StationRules.until(Period.WEEKLY, LocalDate.of(2026, 12, 15).toEpochDay()));
        assertEquals("tomorrow", StationRules.until(Period.WEEKLY, sunday));
    }

    @Test
    void onceMeansOnce() {
        assertTrue(StationRules.ready(Period.ONCE, -1, 5));
        assertFalse(StationRules.ready(Period.ONCE, 5, 5000));
    }

    @Test
    void theFountainIsMostlyKind() {
        assertEquals(Wish.X_BALL, StationRules.wish(0.01));
        assertEquals(Wish.REFINED_CORE, StationRules.wish(0.2));
        assertEquals(Wish.SHARDS, StationRules.wish(0.5));
        assertEquals(Wish.LUCK, StationRules.wish(0.99));
    }

    @Test
    void everyStationHasABlockState() {
        for (var k : StationRules.Kind.values()) assertEquals(k, StationBlock.KindProp.valueOf(k.name()).kind());
        assertEquals(StationRules.Kind.values().length, StationBlock.KindProp.values().length);
    }
}
