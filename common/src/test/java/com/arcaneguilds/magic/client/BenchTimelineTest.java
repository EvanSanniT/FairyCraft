package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.MoveDef;

import org.junit.jupiter.api.Test;

class BenchTimelineTest {
    @Test void onlyPurpleNetGetsVioletHighlights() {
        var moves = MagicKits.bundled().moves();
        var net = moves.get("arcaneguilds:purple_net");
        assertEquals(0xEBC4FF, FxPresets.netMaterial(net).glow());
        assertEquals(0xDC91FF, FxPresets.netRing(net));
        for (String id : java.util.List.of("item_fire_prismflare", "pool_b_crimson_firestorm")) {
            var move = moves.get("arcaneguilds:" + id);
            assertFalse(FxPresets.violetNet(move));
            assertEquals(0xFFDD92, FxPresets.netMaterial(move).glow());
            assertEquals(0xFF5522, FxPresets.netRing(move));
        }
    }

    @Test
    void capturesTellReleaseAndExpiryForEveryMove() {
        for (MoveDef move : MagicKits.bundled().moves().values()) {
            int previous = -1;
            for (int beat = 0; beat < 5; beat++) {
                int age = BenchTimeline.sample(move, beat);
                assertTrue(age > previous, move.title());
                assertEquals(beat < 2, age < move.windupTicks(), move.title());
                previous = age;
            }
            assertEquals(move.windupTicks() + BenchTimeline.duration(move), previous);
        }
    }

    @Test
    void impactBeatHitsPeakFramesForDelayedAndSustainedMoves() {
        var thunder = MagicKits.def("arcaneguilds:thunder_palace");
        int thunderAfter = BenchTimeline.sample(thunder, 3) - thunder.windupTicks()
                - com.arcaneguilds.magic.Casting.PALACE_DELAY;
        assertTrue(thunderAfter >= 0 && thunderAfter < 4, "thunder bolts active at impact beat");

        var wall = MagicKits.def("arcaneguilds:iron_rock_wall");
        int wallElapsed = BenchTimeline.sample(wall, 3) - wall.windupTicks();
        assertTrue(wallElapsed >= com.arcaneguilds.magic.Casting.ROCK_WALL_TICKS * .75
                && wallElapsed < com.arcaneguilds.magic.Casting.ROCK_WALL_TICKS - 8,
                "rock wall still at full height with warning cracks");

        var net = MagicKits.def("arcaneguilds:purple_net");
        int netElapsed = BenchTimeline.sample(net, 3) - net.windupTicks();
        assertTrue(netElapsed < com.arcaneguilds.magic.Casting.NET_TICKS - 10, "purple net before fade-out");

        var mail = MagicKits.def("arcaneguilds:storm_mail");
        int mailElapsed = BenchTimeline.sample(mail, 3) - mail.windupTicks();
        assertTrue(mailElapsed < com.arcaneguilds.magic.Casting.MAIL_TICKS - 6, "storm mail before unwind");

        var lock = MagicKits.def("arcaneguilds:water_lock");
        int lockElapsed = BenchTimeline.sample(lock, 3) - lock.windupTicks();
        assertTrue(lockElapsed < com.arcaneguilds.magic.Casting.WATER_LOCK_TICKS - 4, "water lock before burst");
    }
}
