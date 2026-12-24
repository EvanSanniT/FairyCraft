package com.arcaneguilds.magic.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The gold marker of the tracked quest, on a 640 by 360 screen. */
class QuestMarkerTest {
    private static double[] at(double right, double up, double ahead) {
        return QuestBook.onScreen(right, up, ahead, 70, 640, 360, 26);
    }

    @Test
    void straightAheadIsTheMiddle() {
        assertEquals(320, at(0, 0, 50)[0], 1e-6);
        assertEquals(180, at(0, 0, 50)[1], 1e-6);
        assertEquals(1, at(0, 0, 50)[2]);
    }

    @Test
    void outOfViewItWaitsOnTheSideToTurnTo() {
        assertEquals(614, at(50, 0, 1)[0], 1e-6);
        assertEquals(26, at(-50, 0, 1)[0], 1e-6);
        assertEquals(614, at(3, 0, -50)[0], 1e-6, "behind, a little to the right");
        assertEquals(0, at(3, 0, -50)[2]);
    }

    @Test
    void itNeverLeavesTheScreen() {
        for (double r = -100; r <= 100; r += 7) for (double u = -100; u <= 100; u += 9) for (double a = -100; a <= 100; a += 11) {
            double[] p = at(r, u, a);
            assertTrue(p[0] >= 26 && p[0] <= 614 && p[1] >= 26 && p[1] <= 334, r + " " + u + " " + a + ": " + p[0] + ", " + p[1]);
        }
    }
}
