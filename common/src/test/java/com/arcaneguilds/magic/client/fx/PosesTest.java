package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PosesTest {
    private final float[] out = new float[6];

    @Test
    void windupEasesInAndHolds() {
        for (Poses.Pose p : Poses.Pose.values()) {
            assertEquals(0, Poses.angles(p, 9, 10, Double.NaN, out), "nothing before the tell");
            assertEquals(0, Poses.angles(p, 10, 10, Double.NaN, out), 1e-9);
            double mid = Poses.angles(p, 11.5, 10, Double.NaN, out);
            assertTrue(mid > 0 && mid < 1);
            assertEquals(1, Poses.angles(p, 13, 10, Double.NaN, out), 1e-9);
            assertEquals(1, Poses.angles(p, 40, 10, Double.NaN, out), 1e-9, "held for the whole tell");
        }
    }

    @Test
    void releaseSnapsHoldsAndEasesOut() {
        var p = Poses.Pose.PALM_THRUST;
        assertEquals(1, Poses.angles(p, 20, 0, 20, out));
        float start = out[0];
        assertEquals(1, Poses.angles(p, 22, 0, 20, out));
        assertTrue(out[0] < start, "the arm drives forward (more negative x)");
        assertEquals(-1.62f, out[0], 1e-5);
        double easing = Poses.angles(p, 20 + Poses.HOLD + 2, 0, 20, out);
        assertTrue(easing > 0 && easing < 1);
        assertEquals(0, Poses.angles(p, 20 + Poses.HOLD + Poses.EASE_OUT, 0, 20, out));
    }

    @Test
    void everyPoseReadsDifferentlyFromTheOthers() {
        var poses = Poses.Pose.values();
        assertEquals(5, poses.length);
        for (int i = 0; i < poses.length; i++)
            for (int j = i + 1; j < poses.length; j++) {
                float[] a = new float[6], b = new float[6];
                Poses.angles(poses[i], 10, 0, Double.NaN, a);
                Poses.angles(poses[j], 10, 0, Double.NaN, b);
                double d = 0;
                for (int k = 0; k < 6; k++) d += Math.abs(a[k] - b[k]);
                assertTrue(d > .9, poses[i] + " vs " + poses[j] + " differ by only " + d);
            }
    }

    @Test
    void blendKeepsTheModelsOwnPoseAtZeroWeight() {
        assertEquals(.3f, Poses.blend(.3f, -2f, 0));
        assertEquals(-2f, Poses.blend(.3f, -2f, 1));
    }

    @Test
    void smokeStyleUsesOneGreySprite() {
        var style = new FxParticles.Style(SchoolFx.EARTH, .03, .5, .8, -.002f, .9f, .22f, 14, 20,
                FxParticles.Sprite.PUFF, 0x8C8A90);
        var pool = new FxParticles(new FxBudget());
        pool.burst(style, 6, 0, 0, 3, 0, 1, 0, 3, 1, 1, false, false);
        java.util.List<Integer> colors = new java.util.ArrayList<>();
        pool.emit(0, 0, 0, new double[] {1, 0, 0}, new double[] {0, 1, 0}, 0,
                (x, y, z, c, u, v, l) -> colors.add(c & 0xFFFFFF), (x, y, z, c, u, v, l) -> colors.add(-1));
        assertFalse(colors.isEmpty());
        assertTrue(colors.stream().allMatch(c -> c == 0x8C8A90), "grey, not the school colour");
    }
}
