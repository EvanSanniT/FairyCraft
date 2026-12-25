package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Evan, Dec 25 2026: Slayer attacks are big and stay big, but still end where the hit ends. */
class SwellTest {
    @AfterEach void stop() { Swell.end(); }

    private static double[] at(double... p) { return p; }

    @Test void nothingChangesOutsideASlayersAttack() {
        double[] p = at(1, 2, 9);
        assertEquals(1, Swell.place(p));
        assertArrayEquals(new double[]{1, 2, 9}, p);
        assertEquals(1f, Swell.fade());
        assertEquals(0x80FFFFFF, Swell.light(0x80FFFFFF));
    }

    @Test void flamesSpreadToTheSidesAndReachNoFurther() {
        Swell.begin(0, 0, 4, 0, 0, 1, false, Swell.LINE, .6, false);
        double[] p = at(1, 1, 10);
        double size = Swell.place(p);
        assertTrue(size > 1.6, "size " + size);
        assertTrue(p[0] > 1.6 && p[1] > 1.6);
        assertEquals(10, p[2], 1e-9);
    }

    @Test void nothingIsPushedIntoTheFloor() {
        Swell.begin(0, 0, 4, 0, 0, 1, false, Swell.LINE, .6, false);
        double[] p = at(0, -1.2, 10);
        Swell.place(p);
        assertEquals(-1.2, p[1], 1e-9);
    }

    @Test void anAreaKeepsNearItsTrueEdgeButStandsTaller() {
        Swell.begin(0, 0, 8, 0, 0, 1, true, Swell.AREA, .6, false);
        double[] p = at(4, 1, 8);
        Swell.place(p);
        assertTrue(p[0] < 4.6 && p[1] > 1.4);
    }

    @Test void itKeepsGrowingAndOnlyFadesAtTheEnd() {
        double before = 0;
        for (double u = 0; u <= 1; u += .1) {
            Swell.begin(0, 0, 4, 0, 0, 1, false, Swell.LINE, u, false);
            double size = Swell.place(at(0, 0, 10));
            assertTrue(size >= before - 1e-9, "shrank at " + u);
            before = size;
            if (u < .75) assertEquals(1f, Swell.fade());
        }
    }

    @Test void aMagesOwnFlamesDoNotHideTheirView() {
        Swell.begin(0, 0, 0, 0, 0, 1, false, Swell.CONE, .8, false);
        assertEquals(1, Swell.place(at(.1, 0, 1)), 1e-9);
        Swell.begin(0, 0, 0, 0, 0, 1, false, Swell.CONE, .8, true);
        assertTrue(Swell.place(at(.1, 0, 1.5)) < 1 && Swell.place(at(0, 0, 9)) < 1.5);
    }
}
