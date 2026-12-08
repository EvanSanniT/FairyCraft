package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SpellGeometryTest {
    private static final double SIZE = IceWallPart.SIZE, STEP = IceWallPart.STEP;

    @Test
    void wallColumnsCoverThePaneEdgeToEdge() {
        for (double radius : new double[] {IceGuard.NARROW, IceGuard.WIDE}) {
            double[] x = SpellGeometry.columnOffsets(radius, SIZE, STEP);
            assertEquals(-radius, x[0] - SIZE / 2, 1e-9, "left edge of the solid wall meets the drawn ice");
            assertEquals(radius, x[x.length - 1] + SIZE / 2, 1e-9, "right edge meets the drawn ice");
            for (int i = 1; i < x.length; i++) assertTrue(x[i] - x[i - 1] <= STEP + 1e-9, "no gap between columns");
        }
    }

    @Test
    void diagonalWallsHaveNoGapAMobFitsThrough() {
        // At 45 degrees, neighbouring columns must still overlap on both axes.
        double along = STEP * Math.sqrt(.5);
        assertTrue(along < SIZE, "columns overlap on a diagonal wall");
    }

    @Test
    void crossingFindsWhereALaneMeetsAWall() {
        assertEquals(.5, SpellGeometry.crossing(-1, 1), 1e-9);
        assertEquals(.25, SpellGeometry.crossing(1, -3), 1e-9);
        assertEquals(-1, SpellGeometry.crossing(1, 2));
        assertEquals(-1, SpellGeometry.crossing(-2, -1));
        assertEquals(0, SpellGeometry.crossing(0, 3));
    }

    @Test
    void sweepFrontMatchesTheDrawnBlades() {
        assertEquals(0, SpellGeometry.sweepFront(0, SpellGeometry.SWEEP_TICKS));
        assertEquals(.5, SpellGeometry.sweepFront(5, SpellGeometry.SWEEP_TICKS), 1e-9);
        assertEquals(1, SpellGeometry.sweepFront(40, SpellGeometry.SWEEP_TICKS));
    }

    @Test
    void closestSegmentsDetectsMidAirMeetingAndNearMisses() {
        // Head-on opposing segments along Z: A (0 -> 4) and B (4 -> 0) meet cleanly mid-way.
        var headOn = SpellGeometry.closestSegments(0, 1, 0, 0, 1, 4, 0, 1, 4, 0, 1, 0);
        assertEquals(0, headOn.distSq(), 1e-9);

        // Crossing orthogonal shots meet at (0, 1, 2), t = 0.5 for both.
        var cross = SpellGeometry.closestSegments(0, 1, 0, 0, 1, 4, -2, 1, 2, 2, 1, 2);
        assertEquals(0, cross.distSq(), 1e-9);
        assertEquals(.5, cross.tA(), 1e-9);
        assertEquals(.5, cross.tB(), 1e-9);

        // Skewed separation by 0.6 blocks vertically stays within combined radius 0.9, outside 0.5.
        var skew = SpellGeometry.closestSegments(0, 1, 0, 0, 1, 4, -2, 1.6, 2, 2, 1.6, 2);
        assertEquals(.36, skew.distSq(), 1e-9);
    }
}
