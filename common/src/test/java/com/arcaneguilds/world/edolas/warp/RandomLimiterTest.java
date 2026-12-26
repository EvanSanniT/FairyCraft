package com.arcaneguilds.world.edolas.warp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RandomLimiterTest {
    @Test
    void threeInFiveMinutes() {
        var limiter = new RandomLimiter();
        for (long at : new long[]{1000, 1200, 1400}) {
            assertNull(limiter.refusal(at));
            limiter.arrived(at);
        }
        assertEquals(6000, RandomLimiter.WINDOW_TICKS);
        assertEquals("You've used all 3 random teleports for now. The next one is ready in 4m 40s.", limiter.refusal(1400));
        assertEquals("You've used all 3 random teleports for now. The next one is ready in 1s.", limiter.refusal(6999));
        assertNull(limiter.refusal(7000), "five minutes after the first");
        limiter.arrived(7000);
        assertEquals(200, limiter.waitLeft(7000), "and then after the second");
    }
}
