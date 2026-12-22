package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.kit.SoundCrowd;

import org.junit.jupiter.api.Test;

class SoundCrowdTest {
    @Test
    void aDuelPlaysAtFullVolume() {
        var crowd = new SoundCrowd();
        // Two players, a sound each every half second.
        for (int tick = 0; tick < 200; tick += 10)
            for (int i = 0; i < 2; i++) assertEquals(1f, crowd.add(tick, 12));
    }

    @Test
    void aCrowdGetsQuieterButNeverSilent() {
        var crowd = new SoundCrowd();
        float before = 1, now = 1;
        for (int i = 0; i < 60; i++) {
            now = crowd.add(100, 12);
            assertTrue(now <= before);
            before = now;
        }
        assertEquals(SoundCrowd.FLOOR, now);
    }

    @Test
    void yourOwnSoundsStayFull() {
        var crowd = new SoundCrowd();
        for (int i = 0; i < 60; i++) crowd.add(100, 12);
        assertEquals(1f, crowd.add(100, 1));
    }

    @Test
    void volumeComesBackWhenItCalmsDown() {
        var crowd = new SoundCrowd();
        for (int i = 0; i < 40; i++) crowd.add(100, 12);
        assertTrue(crowd.gain(105, 12) < 1);
        assertEquals(1f, crowd.gain(160, 12));
    }

    @Test
    void joiningAnotherWorldStartsFresh() {
        var crowd = new SoundCrowd();
        for (int i = 0; i < 40; i++) crowd.add(5000, 12);
        assertEquals(1f, crowd.add(3, 12));
    }

    @Test
    void aClockSyncDoesNotResetTheCrowd() {
        var crowd = new SoundCrowd();
        for (int i = 0; i < 40; i++) crowd.add(5000, 12);
        assertTrue(crowd.add(4998, 12) < 1);
    }

    @Test
    void theSameSoundStopsStackingWithinATick() {
        var crowd = new SoundCrowd();
        for (int i = 0; i < SoundCrowd.SAME_PER_TICK; i++) assertTrue(crowd.allow(7, "boom"));
        assertFalse(crowd.allow(7, "boom"));
        assertTrue(crowd.allow(7, "splash"));
        assertTrue(crowd.allow(8, "boom"));
    }
}
