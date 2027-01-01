package com.arcaneguilds.world.spirit;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** S1.2b: the Spirit World's star chart is well formed and stable. */
class SkyChartTest {
    @Test
    void twelveFiguresWithValidLines() {
        var figs = SkyChart.figures();
        assertEquals(12, figs.size());
        for (var f : figs) {
            assertTrue(f.stars().length >= 4, f.sign());
            for (int[] l : f.lines()) {
                assertTrue(l[0] >= 0 && l[0] < f.stars().length && l[1] >= 0 && l[1] < f.stars().length, f.sign());
                assertNotEquals(l[0], l[1], f.sign());
            }
            for (float[] d : f.stars()) {
                assertEquals(1, Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]), 1e-4, f.sign());
                assertTrue(d[1] > Math.sin(Math.toRadians(20)), f.sign() + " sits well above the horizon");
            }
        }
    }

    /** Every sign is big enough to make out, and none reaches into the next one, its seal or the halo. */
    @Test
    void theSignsAreBigAndKeepToThemselves() {
        var figs = SkyChart.figures();
        for (int k = 0; k < 12; k++) {
            double low = 90, high = 0, left = 99, right = -99;
            for (float[] d : figs.get(k).stars()) {
                double el = Math.toDegrees(Math.asin(d[1])), az = Math.toDegrees(Math.atan2(d[2], d[0]));
                double off = ((az - SkyChart.azimuth(k)) % 360 + 540) % 360 - 180;
                low = Math.min(low, el);
                high = Math.max(high, el);
                left = Math.min(left, off);
                right = Math.max(right, off);
            }
            assertTrue(high - low > 9 || (right - left) * Math.cos(Math.toRadians(SkyChart.RING_ELEVATION)) > 14, figs.get(k).sign() + " can be seen");
            assertTrue(left > -14.5 && right < 14.5, figs.get(k).sign() + " stays in its twelfth of the sky");
            assertTrue(high < SkyChart.SEAL_ELEVATION - SkyChart.SEAL_SIZE, figs.get(k).sign() + " stays under its seal");
        }
        assertTrue(SkyChart.SEAL_ELEVATION + SkyChart.SEAL_SIZE < SkyChart.HALO_ELEVATION, "the seals stay under the halo");
        assertTrue(Math.cos(Math.toRadians(SkyChart.SEAL_ELEVATION)) * 30 > 2 * SkyChart.SEAL_SIZE, "and beside each other");
    }

    @Test
    void starsAreDeterministicUnitAndMostlyAboveTheHorizon() {
        var a = SkyChart.stars(500, 3);
        var b = SkyChart.stars(500, 3);
        assertEquals(a, b, "the same sky every time");
        for (var s : a) {
            assertEquals(1, Math.sqrt(s.x() * s.x() + s.y() * s.y() + s.z() * s.z()), 1e-4);
            assertTrue(s.y() >= -.25f);
            assertTrue(s.size() > 0 && s.size() < 2);
        }
    }

    @Test
    void twinkleAndTurn() {
        for (int t = 0; t < 2000; t += 7) {
            float k = SkyChart.twinkle(1.3f, t, 1);
            assertTrue(k >= .55f && k <= 1.0f, "twinkle " + k);
        }
        assertEquals(0, SkyChart.turn(0), 1e-4);
        assertEquals(180, SkyChart.turn(12000), 1e-3);
        assertEquals(0, SkyChart.turn(24000), 1e-3, "one turn per Spirit Day");
    }
}
