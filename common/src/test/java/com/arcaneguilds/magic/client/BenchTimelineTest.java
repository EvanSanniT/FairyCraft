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

    @Test
    void impactBeatHitsPeakFramesForDelayedAndSustainedMoves() {
        int thunderAfter = BenchTimeline.sample(Move.THUNDER_PALACE, 3) - Move.THUNDER_PALACE.tell
                - com.arcaneguilds.magic.Casting.PALACE_DELAY;
        assertTrue(thunderAfter >= 0 && thunderAfter < 4, "thunder bolts active at impact beat");

        int wallElapsed = BenchTimeline.sample(Move.IRON_ROCK_WALL, 3) - Move.IRON_ROCK_WALL.tell;
        assertTrue(wallElapsed >= com.arcaneguilds.magic.Casting.ROCK_WALL_TICKS * .75
                && wallElapsed < com.arcaneguilds.magic.Casting.ROCK_WALL_TICKS - 8,
                "rock wall still at full height with warning cracks");

        int netElapsed = BenchTimeline.sample(Move.PURPLE_NET, 3) - Move.PURPLE_NET.tell;
        assertTrue(netElapsed < com.arcaneguilds.magic.Casting.NET_TICKS - 10, "purple net before fade-out");

        int mailElapsed = BenchTimeline.sample(Move.STORM_MAIL, 3) - Move.STORM_MAIL.tell;
        assertTrue(mailElapsed < com.arcaneguilds.magic.Casting.MAIL_TICKS - 6, "storm mail before unwind");

        int lockElapsed = BenchTimeline.sample(Move.WATER_LOCK, 3) - Move.WATER_LOCK.tell;
        assertTrue(lockElapsed < com.arcaneguilds.magic.Casting.WATER_LOCK_TICKS - 4, "water lock before burst");
    }
}
