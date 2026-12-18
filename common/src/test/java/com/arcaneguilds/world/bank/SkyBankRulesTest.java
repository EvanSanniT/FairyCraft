package com.arcaneguilds.world.bank;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkyBankRulesTest {
    @Test
    void theDefaultHeightFitsAnOverworld() {
        assertEquals(SkyBankRules.DEFAULT_WALK_Y, SkyBankRules.walkY(SkyBankRules.DEFAULT_WALK_Y, -64, 320));
        int top = SkyBankRules.DEFAULT_WALK_Y + SkyBankRules.ABOVE;
        assertTrue(top < 320, "the spires stay under the build limit");
    }

    @Test
    void tooHighOrTooLowIsPulledIn() {
        assertEquals(320 - 1 - SkyBankRules.ABOVE, SkyBankRules.walkY(400, -64, 320));
        assertEquals(-64 + SkyBankRules.BELOW, SkyBankRules.walkY(-200, -64, 320));
    }

    @Test
    void theBoxIsInclusive() {
        int[] lo = {-80, -90, -84}, hi = {80, 70, 84};
        assertTrue(SkyBankRules.inBox(0, 0, 0, lo, hi));
        assertTrue(SkyBankRules.inBox(80, 70, 84, lo, hi));
        assertFalse(SkyBankRules.inBox(81, 0, 0, lo, hi));
        assertFalse(SkyBankRules.inBox(0, -91, 0, lo, hi));
    }

    @Test
    void onlyARealFallIsCaught() {
        assertTrue(SkyBankRules.catches(-20, 15, false));
        assertFalse(SkyBankRules.catches(-20, 15, true), "flyers and gliders are left alone");
        assertFalse(SkyBankRules.catches(-20, 3, false), "a short hop isn't a fall");
        assertFalse(SkyBankRules.catches(-5, 30, false), "nor is a drop onto the lower lawn");
    }

    @Test
    void thePadCountsDown() {
        assertEquals("Returning to spawn in 3s. Step off to stay.", SkyBankRules.padCountdown(0));
        assertEquals("Returning to spawn in 1s. Step off to stay.", SkyBankRules.padCountdown(SkyBankRules.RETURN_TICKS - 5));
        assertNull(SkyBankRules.padCountdown(SkyBankRules.RETURN_TICKS));
    }
}
