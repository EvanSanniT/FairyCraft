package com.arcaneguilds.world.edolas.warp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WarpRulesTest {
    private static final String GATE = "The ring is dark.";

    @Test
    void anUnlockedPlayerCanWarp() {
        assertNull(WarpRules.edolas(false, true, false, null, false, 0, 0));
    }

    @Test
    void notFromInsideEdolas() {
        assertEquals(WarpRules.ALREADY_THERE, WarpRules.edolas(true, true, true, null, false, 0, 0));
    }

    @Test
    void theGateUnlockStillCounts() {
        assertEquals(GATE, WarpRules.edolas(false, true, false, GATE, false, 0, 0));
    }

    @Test
    void staffCanCloseIt() {
        assertEquals(WarpRules.CLOSED, WarpRules.edolas(false, false, false, null, false, 0, 0));
        assertEquals(WarpRules.CLOSED, WarpRules.edolas(false, false, false, GATE, false, 0, 0), "closed is said first");
    }

    @Test
    void staffSkipTheGateAndTheSwitch() {
        assertNull(WarpRules.edolas(false, false, true, GATE, false, 0, 0));
    }

    @Test
    void fightsAndCooldownsBlockEveryone() {
        assertTrue(WarpRules.edolas(false, true, true, null, false, 40, 0).contains("fight (2s)"));
        assertTrue(WarpRules.edolas(false, true, false, null, false, 0, 21).contains("recharging (2s)"));
        assertTrue(WarpRules.edolas(false, true, false, null, true, 0, 0).contains("on your way"));
        assertNull(WarpRules.edolas(false, true, false, null, false, -5, -1), "expired timers don't count");
    }

    @Test
    void listsBothWarps() {
        assertEquals(java.util.List.of("edolas", "earthland"), WarpRules.names());
    }
}
