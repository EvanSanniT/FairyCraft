package com.arcaneguilds.world.edolas.boss;

import com.arcaneguilds.world.edolas.boss.BossRules.Boss;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BossRulesTest {
    @Test
    void healthScalesWithChallengersButIsCapped() {
        assertEquals(Boss.ROSE_CAPTAIN.health, BossRules.health(Boss.ROSE_CAPTAIN, 1), 1e-9);
        assertEquals(Boss.ROSE_CAPTAIN.health * 2.2, BossRules.health(Boss.ROSE_CAPTAIN, 3), 1e-9);
        assertEquals(BossRules.health(Boss.ROSE_CAPTAIN, BossRules.MAX_PLAYERS), BossRules.health(Boss.ROSE_CAPTAIN, 50), 1e-9);
        assertEquals(BossRules.health(Boss.ROSE_CAPTAIN, 1), BossRules.health(Boss.ROSE_CAPTAIN, 0), 1e-9);
    }

    @Test
    void phasesAreHealthThirdsAndQuickenTheMechanic() {
        assertEquals(0, BossRules.phase(100, 100));
        assertEquals(1, BossRules.phase(60, 100));
        assertEquals(2, BossRules.phase(30, 100));
        for (Boss b : Boss.values())
            assertTrue(BossRules.period(b, 2) < BossRules.period(b, 1) && BossRules.period(b, 1) < BossRules.period(b, 0), b.id);
    }

    @Test
    void wavesCatchOnlyThoseOnTheGroundAtTheEdge() {
        double r = BossRules.waveRadius(8);
        assertEquals(4, r, 1e-9);
        assertTrue(BossRules.waveHits(4.5, r, true));
        assertFalse(BossRules.waveHits(4.5, r, false), "jumping dodges");
        assertFalse(BossRules.waveHits(8, r, true), "not yet reached");
        assertEquals(BossRules.WAVE_MAX, BossRules.waveRadius(1000), 1e-9);
    }

    @Test
    void slicesAreThinLinesOfFixedLength() {
        assertTrue(BossRules.inSlice(0, 0, 0, 1, 0.3, 5));
        assertFalse(BossRules.inSlice(0, 0, 0, 1, 2, 5), "beside it");
        assertFalse(BossRules.inSlice(0, 0, 0, 1, 0, -1), "behind the captain");
        assertFalse(BossRules.inSlice(0, 0, 0, 1, 0, BossRules.SLICE_LENGTH + 1), "past its end");
        assertEquals(6, BossRules.reach(2), 1e-9);
        assertEquals(3, BossRules.slices(2));
    }

    @Test
    void dropsAndEarningAShare() {
        assertNull(Boss.CHIEF_OF_STAFF.drop, "the Chief of Staff gives a blueprint instead");
        for (Boss b : Boss.values()) if (b.drop != null) assertTrue(b.drop.legendary, b.id);
        assertTrue(BossRules.earned(13, 260));
        assertFalse(BossRules.earned(12, 260));
        assertEquals(Boss.PANTHER_CAPTAIN, Boss.byId("panther_captain"));
    }
}
