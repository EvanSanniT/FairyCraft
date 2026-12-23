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
    void fightsAndSpamBlockEveryone() {
        assertTrue(WarpRules.edolas(false, true, true, null, false, 40, 0).contains("fight (2s)"));
        assertTrue(WarpRules.edolas(false, true, false, null, false, 0, 21).contains("Too many warps. Try again in 2s"));
        assertTrue(WarpRules.edolas(false, true, false, null, true, 0, 0).contains("on your way"));
        assertNull(WarpRules.edolas(false, true, false, null, false, -5, -1), "expired timers don't count");
    }

    @Test
    void spawnWorksWhereItShould() {
        assertNull(WarpRules.spawn(true, false, false, 0, 0));
        assertEquals(WarpRules.NO_SPAWN_HERE, WarpRules.spawn(false, false, false, 0, 0));
        assertEquals(WarpRules.PRACTICING, WarpRules.spawn(true, true, false, 0, 0));
        assertTrue(WarpRules.spawn(true, false, false, 40, 0).contains("fight (2s)"));
        assertTrue(WarpRules.spawn(true, false, false, 0, 21).contains("Too many warps"));
    }

    @Test
    void listsEveryWarp() {
        assertEquals(java.util.List.of("edolas", "earthland", "bank", "training", "quests"), WarpRules.names());
    }

    @Test
    void theBankMustBeBuiltAndYouInEarthLand() {
        assertEquals(WarpRules.BANK_NOT_BUILT, WarpRules.bank(false, true, false, false, 0, 0));
        assertEquals(WarpRules.BANK_FROM_EARTH, WarpRules.bank(true, false, false, false, 0, 0));
        assertEquals(WarpRules.AT_BANK, WarpRules.bank(true, true, true, false, 0, 0));
        assertNull(WarpRules.bank(true, true, false, false, 0, 0));
    }

    @Test
    void theBankWarpHasTheSameTimers() {
        assertTrue(WarpRules.bank(true, true, false, false, 40, 0).contains("fight (2s)"));
        assertTrue(WarpRules.bank(true, true, false, false, 0, 21).contains("Too many warps. Try again in 2s"));
        assertTrue(WarpRules.bank(true, true, false, true, 0, 0).contains("on your way"));
    }
}
