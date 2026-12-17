package com.arcaneguilds.world.edolas.raid;

import com.arcaneguilds.world.edolas.raid.RaidRules.Phase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RaidRulesTest {
    @Test
    void healthIsForTenToTwenty() {
        assertEquals(RaidRules.HEALTH, RaidRules.health(1), 1e-9);
        assertEquals(RaidRules.HEALTH, RaidRules.health(10), 1e-9);
        assertEquals(RaidRules.HEALTH * 1.8, RaidRules.health(20), 1e-9);
        assertEquals(RaidRules.health(20), RaidRules.health(60), 1e-9);
        assertEquals(RaidRules.SHIELD_HITS, RaidRules.shieldHits(3));
        assertEquals(RaidRules.SHIELD_HITS + 2, RaidRules.shieldHits(20));
    }

    @Test
    void theBlackSkyIsTheSecondHalf() {
        assertEquals(Phase.HANGAR, Phase.of(100, 100));
        assertEquals(Phase.HANGAR, Phase.of(51, 100));
        assertEquals(Phase.BLACK_SKY, Phase.of(50, 100));
        assertEquals(Phase.BLACK_SKY, Phase.of(1, 100));
        assertTrue(RaidRules.period(Phase.BLACK_SKY) < RaidRules.period(Phase.HANGAR));
    }

    @Test
    void drainAndNodesStayWithinTheItem() {
        assertEquals(0, RaidRules.drained(1));
        assertEquals(8, RaidRules.drained(10));
        assertEquals(24, RaidRules.recharged(20, 24));
        assertEquals(RaidRules.NODE_CHARGES, RaidRules.recharged(0, 48));
    }

    @Test
    void theCannonIsAStraightBeam() {
        assertTrue(RaidRules.inBeam(0, 0, 0, 0, 0, 1, 0.5, 0.5, 20));
        assertFalse(RaidRules.inBeam(0, 0, 0, 0, 0, 1, 3, 0, 20));
        assertFalse(RaidRules.inBeam(0, 0, 0, 0, 0, 1, 0, 0, -2));
        assertFalse(RaidRules.inBeam(0, 0, 0, 0, 0, 1, 0, 0, RaidRules.CANNON_LENGTH + 1));
    }

    @Test
    void theLockoutIsOneClaimAWeekFromMonday() {
        long monday = 1767571200000L;  // 2026-01-05 00:00 UTC, a Monday
        long w = RaidRules.week(monday);
        assertEquals(w, RaidRules.week(monday + RaidRules.WEEK_MS - 1), "Sunday night is the same week");
        assertEquals(w - 1, RaidRules.week(monday - 1), "the Sunday before is the week before");
        assertFalse(RaidRules.lockedOut(-1, w));
        assertTrue(RaidRules.lockedOut(w, w));
        assertFalse(RaidRules.lockedOut(w - 1, w));
    }
}
