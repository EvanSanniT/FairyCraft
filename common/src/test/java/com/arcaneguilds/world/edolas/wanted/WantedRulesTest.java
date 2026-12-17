package com.arcaneguilds.world.edolas.wanted;

import org.junit.jupiter.api.Test;

import static com.arcaneguilds.world.edolas.wanted.WantedRules.*;
import static org.junit.jupiter.api.Assertions.*;

class WantedRulesTest {
    @Test
    void starsStayZeroToFive() {
        assertEquals(0, clamp(-3));
        assertEquals(5, clamp(9));
        assertEquals("★★☆☆☆", label(2));
        assertEquals("☆☆☆☆☆", label(0));
    }

    @Test
    void offencesCountOncePerMinutePerKind() {
        assertTrue(counts(Long.MIN_VALUE, 0));
        assertFalse(counts(1000, 1000 + OFFENCE_COOLDOWN - 1));
        assertTrue(counts(1000, 1000 + OFFENCE_COOLDOWN));
    }

    @Test
    void oneStarFadesPerTenMinutesOutOfSight() {
        assertEquals(DECAY_TICKS, 12000);
        assertEquals(3, decayed(3, 0, DECAY_TICKS - 1));
        assertEquals(2, decayed(3, 0, DECAY_TICKS));
        assertEquals(1, decayed(3, 0, 2 * DECAY_TICKS + 5));
        assertEquals(0, decayed(3, 0, 50 * DECAY_TICKS));
        assertEquals(0, decayed(0, 0, DECAY_TICKS));
        assertEquals(4, decayed(4, 500, 100));  // clock behind: nothing fades
        assertEquals(1f, timerLeft(100, 100));
        assertEquals(0.5f, timerLeft(0, DECAY_TICKS / 2), 1e-6);
        assertEquals(1f, timerLeft(0, DECAY_TICKS), 1e-6);  // a star just faded: the next one's timer is full
    }

    @Test
    void patrolsGrowWithStarsAndHuntersJoinAtFour() {
        int[] soldiers = {0, 1, 2, 3, 3, 4};
        int[] hunters = {0, 0, 0, 0, 1, 2};
        for (int s = 0; s <= 5; s++) {
            assertEquals(soldiers[s], soldiers(s), "soldiers at " + s);
            assertEquals(hunters[s], hunters(s), "hunters at " + s);
            if (s > 0) assertTrue(soldiers(s) + hunters(s) > soldiers(s - 1) + hunters(s - 1), "patrol grows at " + s);
        }
    }

    @Test
    void finesRiseWithStars() {
        assertEquals(0, fine(0));
        assertEquals(8, fine(1));
        assertEquals(24, fine(5));
        assertEquals("10:00", clock(DECAY_TICKS));
        assertEquals("0:05", clock(100));
    }

    @Test
    void timeOfflineIsAddedBackToLastSeen() {
        assertEquals(900, WantedRules.afterAbsence(100, 1000, 1800), "seen at 100, out from 1000 to 1800");
        assertEquals(1800, WantedRules.afterAbsence(1500, 1000, 1800), "never later than now");
        assertEquals(100, WantedRules.afterAbsence(100, 2000, 1800), "a logout stamp from the future changes nothing");
    }
}
