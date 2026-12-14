package com.arcaneguilds.world.edolas.rift;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RiftRulesTest {
    @Test
    void theWarningsCountDown() {
        assertNotNull(RiftRules.announce(RiftRules.WARN_TICKS));
        assertNotNull(RiftRules.announce(20 * 60));
        assertEquals("3", RiftRules.announce(60));
        assertNull(RiftRules.announce(61));
        assertNull(RiftRules.announce(20 * 60 * 3));
        assertNotNull(RiftRules.announce(0));
    }

    @Test
    void theSkyGreensTowardTZero() {
        assertEquals(0, RiftRules.sky(RiftRules.WARN_TICKS + 1));
        assertEquals(0.25f, RiftRules.sky(RiftRules.WARN_TICKS), 1e-6);
        assertTrue(RiftRules.sky(20 * 60) > RiftRules.sky(20 * 60 * 5));
        assertEquals(1, RiftRules.sky(0));
    }

    @Test
    void aStrugglingServerMovesFewerAtOnce() {
        assertEquals(4, RiftRules.perTick(20, 7));
        assertEquals(1, RiftRules.perTick(45, 7));
        assertEquals(0, RiftRules.perTick(70, 7));
        assertEquals(1, RiftRules.perTick(70, 10));
    }

    @Test
    void theRegionIsABlockInclusiveBox() {
        assertTrue(RiftRules.inBox(10, 60, 10, 0, 70, 0, 0.0, 60.0, 10.9));
        assertTrue(RiftRules.inBox(0, 60, 0, 10, 70, 10, 5, 65, 5));
        assertFalse(RiftRules.inBox(0, 60, 0, 10, 70, 10, 11.0, 65, 5));
        assertFalse(RiftRules.inBox(0, 60, 0, 10, 70, 10, 5, 59.9, 5));
    }
}
