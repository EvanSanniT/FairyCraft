package com.arcaneguilds.quest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Step 4.11: world event pay and wave sizes. */
class WorldEventsTest {
    @Test
    void helpersGetAtLeastHalfAndTheFairShareGetsAll() {
        assertEquals(0, WorldEvents.share(0, 100, 2));
        assertEquals(0.5, WorldEvents.share(0.001, 100, 2), 0.01);
        assertEquals(1.0, WorldEvents.share(50, 100, 2), 1e-9);
        assertEquals(1.0, WorldEvents.share(90, 100, 2), 1e-9);
        assertEquals(0.75, WorldEvents.share(25, 100, 2), 1e-9);
    }

    @Test
    void wavesGrowWithHelpersAndWaves() {
        assertEquals(2, WorldEvents.waveCount(2, 1, 1));
        assertTrue(WorldEvents.waveCount(2, 4, 1) > WorldEvents.waveCount(2, 1, 1));
        assertTrue(WorldEvents.waveCount(2, 1, 3) > WorldEvents.waveCount(2, 1, 1));
        assertTrue(WorldEvents.waveCount(0.1, 1, 1) >= 1);
    }

    @Test
    void payGrowsWithRating() {
        assertTrue(WorldEvents.jewel(500) > WorldEvents.jewel(5));
        assertTrue(WorldEvents.xp(90) > 0);
        assertEquals(6, WorldEvents.Kind.values().length, "the six approved events");
    }

    @Test
    void aBusyServerGetsMoreEventsAtOnce() {
        assertEquals(1, WorldEvents.most(0));
        assertEquals(1, WorldEvents.most(39));
        assertEquals(2, WorldEvents.most(40));
        assertEquals(6, WorldEvents.most(200));
    }
}
