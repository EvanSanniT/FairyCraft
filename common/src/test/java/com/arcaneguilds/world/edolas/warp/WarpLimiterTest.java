package com.arcaneguilds.world.edolas.warp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WarpLimiterTest {
    @Test
    void fifteenAttemptsInAMinuteAreFineAndTheNextWaits() {
        var limiter = new WarpLimiter();
        for (int i = 0; i < 15; i++) {
            limiter.attempt(1000 + i);
            assertEquals(0, limiter.blockedFor(1000 + i), "attempt " + (i + 1));
        }
        limiter.attempt(1020);
        assertEquals(1200, limiter.blockedFor(1020), "the 16th starts a 60-second wait");
    }

    @Test
    void spammingDuringTheWaitDoesNotExtendIt() {
        var limiter = new WarpLimiter();
        for (int i = 0; i < 16; i++) limiter.attempt(0);
        for (int t = 1; t < 1200; t++) limiter.attempt(t);
        assertEquals(1, limiter.blockedFor(1199));
        limiter.attempt(1200);
        assertEquals(0, limiter.blockedFor(1200), "free again after 60 seconds");
    }

    @Test
    void oldAttemptsStopCounting() {
        var limiter = new WarpLimiter();
        for (int i = 0; i < 100; i++) {
            limiter.attempt(i * 80L);  // 15 a minute, forever
            assertEquals(0, limiter.blockedFor(i * 80L), "attempt " + (i + 1));
        }
    }
}
