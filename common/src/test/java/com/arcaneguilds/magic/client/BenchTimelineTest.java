package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.magic.Move;

import org.junit.jupiter.api.Test;

class BenchTimelineTest {
    @Test
    void capturesTellReleaseAndExpiryForEveryMove() {
        for (Move move : Move.values()) {
            int previous = -1;
            for (int beat = 0; beat < 5; beat++) {
                int age = BenchTimeline.sample(move, beat);
                assertTrue(age > previous, move.title);
                assertEquals(beat < 2, age < move.tell, move.title);
                previous = age;
            }
            assertEquals(move.tell + BenchTimeline.duration(move), previous);
        }
    }
}
