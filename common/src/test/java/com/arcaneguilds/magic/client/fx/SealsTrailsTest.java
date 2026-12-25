package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class SealsTrailsTest {
    private static List<float[]> capture(java.util.function.Consumer<MeshFx.Sink> draw) {
        List<float[]> out = new ArrayList<>();
        draw.accept((x, y, z, c, u, v, l) -> out.add(new float[] {x, y, z, Float.intBitsToFloat(c), u, v}));
        return out;
    }

    @Test
    void sealsSpinInWithOvershootThenPulse() {
        assertEquals(0, Seals.castScale(0), 1e-9);
        double peak = 0;
        for (double t = 0; t < Seals.SPIN_IN; t += .1) peak = Math.max(peak, Seals.castScale(t));
        assertTrue(peak > 1.05, "overshoot " + peak);
        for (double t = Seals.SPIN_IN; t < 40; t++) assertEquals(1, Seals.castScale(t), .05);
    }

    @Test
    void fizzleFlickersOut() {
        assertTrue(Seals.fizzleAlpha(0) > .9);
        assertTrue(Seals.fizzleAlpha(0.5) < .5, "flicker");
        assertEquals(0, Seals.fizzleAlpha(Seals.FIZZLE));
    }

    @Test
    void aSealLiesInItsPlaneAtItsRadius() {
        double[] n = {0, 1, 0}, up = {0, 0, 1};
        var quads = capture(s -> Seals.draw(SchoolFx.ICE_MAKE, 0, 0, 0, n, up, 1.3, 40, Seals.Mode.CAST, s, s));
        assertEquals(4 * 5, quads.size(), "three layers plus two glow copies");
        for (float[] v : quads) {
            assertEquals(0, v[1], 1e-5, "flat on the ground");
            double r = Math.hypot(v[0], v[2]);
            assertTrue(r > 1.2 && r < 1.3 * 1.05 * Math.sqrt(2) + 1e-3);
        }
    }

    @Test
    void emblemUvsStayInTheSchoolTile() {
        double[] n = {0, 0, -1}, up = {0, 1, 0};
        for (SchoolFx school : SchoolFx.values()) {
            var quads = capture(s -> Seals.draw(school, 0, 0, 5, n, up, .6, 30, Seals.Mode.CAST, s, s));
            int tile = school.ordinal() * 3;
            float u0 = (tile % Seals.COLUMNS) / (float) Seals.COLUMNS, v0 = (tile / Seals.COLUMNS) / (float) Seals.ROWS;
            float[] first = quads.getFirst();
            assertTrue(first[4] >= u0 && first[4] <= u0 + 1f / Seals.COLUMNS
                    && first[5] >= v0 && first[5] <= v0 + 1f / Seals.ROWS);
        }
    }

    @Test
    void trailsTaperToNothing() {
        double[] pts = new double[Trails.TRAIL_POINTS * 3];
        for (int i = 0; i < Trails.TRAIL_POINTS; i++) pts[i * 3 + 2] = 5;
        for (int i = 0; i < Trails.TRAIL_POINTS; i++) pts[i * 3] = -i * .2;
        var quads = capture(s -> Trails.ribbon(pts, Trails.TRAIL_POINTS, .2, 0x65DAFF, 1f, s));
        assertEquals((Trails.TRAIL_POINTS - 1) * 4, quads.size());
        float[] tail = quads.get(quads.size() - 2); // second vertex of the last strip = the tail end
        int alpha = Float.floatToRawIntBits(tail[3]) >>> 24;
        assertEquals(0, alpha, "tail is transparent");
    }

    @Test
    void jaggedBeamsReRollButStayBetweenTheEnds() {
        var a = capture(s -> Trails.layeredBeam(0, 0, 5, 0, 0, 15, .06, 0xFFF09B, 0xFFD43B, true, 1, 8, s));
        var b = capture(s -> Trails.layeredBeam(0, 0, 5, 0, 0, 15, .06, 0xFFF09B, 0xFFD43B, true, 2, 8, s));
        assertEquals(3 * 8 * 4, a.size(), "three layers of eight segments");
        boolean differs = false;
        for (int i = 0; i < a.size(); i++) {
            assertTrue(a.get(i)[2] >= 4.9 && a.get(i)[2] <= 15.1);
            if (Math.abs(a.get(i)[0] - b.get(i)[0]) > 1e-4) differs = true;
        }
        assertTrue(differs, "lightning flickers between steps");
    }
}
