package com.arcaneguilds.world.edolas.warp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WarpLimiterTest {
    @Test
    void theTenthTryInFortyFiveSecondsIsOneTooMany() {
        var limiter = new WarpLimiter();
        for (int i = 1; i < 10; i++) assertTrue(limiter.attempt(i * 80L) < WarpLimiter.MAX_ATTEMPTS, "try " + i);
        assertEquals(WarpLimiter.MAX_ATTEMPTS, limiter.attempt(899), "the 10th");
        assertEquals(900, WarpLimiter.WINDOW_TICKS);
    }

    @Test
    void oldTriesStopCounting() {
        var limiter = new WarpLimiter();
        for (int i = 0; i < 100; i++) assertTrue(limiter.attempt(i * 100L) < WarpLimiter.MAX_ATTEMPTS, "one every 5 seconds, forever");
    }

    @Test
    void warpingAsFastAsTheRulesAllowNeverKicks() {
        var limiter = new WarpLimiter();
        long now = 0;
        for (int i = 0; i < 100; i++) {
            assertEquals(0, limiter.waitLeft(now));
            assertTrue(limiter.attempt(now) < WarpLimiter.MAX_ATTEMPTS, "warp " + i);
            now += 20;                      // the warm-up
            limiter.arrived(now);
            now += WarpLimiter.COOLDOWN_TICKS;
        }
    }

    @Test
    void fiveSecondsBetweenTeleports() {
        var limiter = new WarpLimiter();
        assertEquals(0, limiter.waitLeft(0));
        limiter.arrived(1000);
        assertEquals(100, limiter.waitLeft(1000));
        assertEquals(1, limiter.waitLeft(1099));
        assertEquals(0, limiter.waitLeft(1100));
    }
}
