package com.arcaneguilds.guild;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WarRulesTest {
    @Test
    void landIsOpenOnlyWhileSomebodyCanDefendIt() {
        assertTrue(WarRules.open(true, 0, Long.MAX_VALUE), "somebody is online");
        assertTrue(WarRules.open(false, 1000, 1000 + WarRules.GRACE - 1), "logging out in the middle of a raid saves nothing");
        assertFalse(WarRules.open(false, 1000, 1000 + WarRules.GRACE), "nobody wakes up to a ruin");
    }

    @Test
    void aStagedWarMakesNoName() {
        assertFalse(WarRules.counts(WarRules.REAL - 1, WarRules.AGAIN), "surrendering at once");
        assertFalse(WarRules.counts(WarRules.REAL, WarRules.AGAIN - 1), "beating the same guild all day");
        assertTrue(WarRules.counts(WarRules.REAL, WarRules.AGAIN));
        assertEquals(WarRules.GLORY, WarRules.glory(0));
        assertEquals(WarRules.glory(WarRules.MOST_KILLS), WarRules.glory(10_000), "killing friends over and over ends somewhere");
    }
}
