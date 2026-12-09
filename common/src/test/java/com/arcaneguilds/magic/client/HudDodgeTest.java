package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HudDodgeTest {
    // 70 degree vertical FOV, 16:9.
    private static final double M11 = 1 / Math.tan(Math.toRadians(35)), M00 = M11 / (16.0 / 9.0);
    // Side box at x 6..140, y 60..177 of a 427x240 GUI.
    private static final double[] HUD = HudDodge.guiToNdc(6, 60, 140, 177, 427, 240);

    @Test
    void guiRectMapsToNdc() {
        double[] r = HudDodge.guiToNdc(0, 0, 427, 240, 427, 240);
        assertArrayEquals(new double[] {-1, -1, 1, 1}, r, 1e-9);
        assertTrue(HUD[0] < HUD[2] && HUD[1] < HUD[3]);
    }

    @Test
    void labelUnderTheBoxMovesJustPastIt() {
        // A label left of centre at the box's height.
        double cx = (HUD[0] + HUD[2]) / 2 / M00, top = (HUD[1] + HUD[3]) / 2 / M11;
        double halfW = 0.05, h = 0.03;
        double dx = HudDodge.shift(cx, halfW, top, h, M00, M11, HUD[0], HUD[1], HUD[2], HUD[3]);
        assertTrue(dx > 0, "Overlapping label moves right");
        double newLeft = M00 * (cx + dx - halfW);
        assertEquals(HUD[2] + HudDodge.MARGIN, newLeft, 1e-9, "Left edge lands just right of the box");
        assertEquals(0, HudDodge.shift(cx + dx, halfW, top, h, M00, M11, HUD[0], HUD[1], HUD[2], HUD[3]), 1e-9,
                "Once moved it no longer overlaps");
    }

    @Test
    void labelsElsewhereStay() {
        assertEquals(0, HudDodge.shift(0, 0.05, 0.1, 0.03, M00, M11, HUD[0], HUD[1], HUD[2], HUD[3]), "Centre");
        assertEquals(0, HudDodge.shift(-0.9, 0.05, 0.95, 0.03, M00, M11, HUD[0], HUD[1], HUD[2], HUD[3]),
                "Above the box");
        assertEquals(0, HudDodge.shift(-0.9, 0.05, 0.1, 0.03, 0, M11, HUD[0], HUD[1], HUD[2], HUD[3]),
                "Bad projection does nothing");
    }
}
