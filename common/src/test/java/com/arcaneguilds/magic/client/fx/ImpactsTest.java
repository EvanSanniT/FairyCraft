package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ImpactsTest {
    private static List<float[]> capture(java.util.function.Consumer<MeshFx.Sink> draw) {
        List<float[]> out = new ArrayList<>();
        draw.accept((x, y, z, c, u, v, l) -> out.add(new float[] {x, y, z, Float.intBitsToFloat(c), u, v, l}));
        return out;
    }

    @Test
    void decalsCapAtThirtyTwoAndReplaceTheOldest() {
        var d = new Decals();
        for (int i = 0; i < 40; i++) d.add(Decals.Mark.SCORCH, i * 3, 64, 0, 1, 0x222222, i, 200);
        assertEquals(FxBudget.DECALS, d.live());
        var quads = capture(s -> d.emit(0, 60, 0, 40, i -> 0xF000F0, s));
        assertEquals(32 * 4, quads.size());
        double minX = quads.stream().mapToDouble(q -> q[0]).min().orElseThrow();
        assertTrue(minX > 8 * 3 - 2, "the eight oldest marks were replaced: " + minX);
    }

    @Test
    void aMarkOnTheSameMarkRefreshesInsteadOfStacking() {
        var d = new Decals();
        d.add(Decals.Mark.CRACK, 0, 64, 0, 1.1, 0x222222, 0, 200);
        d.add(Decals.Mark.CRACK, .2, 64, .1, 1.1, 0x222222, 150, 200);
        d.add(Decals.Mark.FROST, .2, 64, .1, 1.1, 0xFFFFFF, 150, 200);
        assertEquals(2, d.live());
        d.tick(210);
        assertEquals(2, d.live(), "refreshed at 150, so still there at 210");
        d.tick(351);
        assertEquals(0, d.live());
    }

    @Test
    void decalsLieFlatJustAboveTheGroundAndFade() {
        var d = new Decals();
        d.add(Decals.Mark.STAR, 5, 64, 5, 1, 0xFFE680, 0, 100);
        var quads = capture(s -> d.emit(0, 60, 0, 10, i -> 0xF000F0, s));
        for (float[] q : quads) {
            assertEquals(4.02, q[1], 1e-4);
            assertTrue(q[4] >= 0 && q[4] <= .25 && q[5] >= .5 && q[5] <= 1, "star tile is column 0 row 1");
        }
        assertEquals(1f, Decals.alpha(10, 100));
        assertEquals(.5f, Decals.alpha(85, 100), 1e-4);
        assertEquals(0f, Decals.alpha(100, 100));
    }

    @Test
    void debrisFlyUpLandAndLeave() {
        var d = new Debris();
        d.burst(Materials.EARTH, 7, 0, 65.2, 0, 64, 1);
        assertEquals(7, d.live());
        double top = 0;
        for (int t = 0; t < 40; t++) {
            d.tick();
            for (int i = 0; i < d.live(); i++) top = Math.max(top, d.y(i));
            if (d.live() > 0) assertTrue(d.lowest() >= -1e-9, "never below the ground");
        }
        assertTrue(top > 66, "chunks fly up: " + top);
        assertEquals(0, d.live());
    }

    @Test
    void debrisPoolNeverGrowsPastItsCap() {
        var d = new Debris();
        for (int i = 0; i < 20; i++) d.burst(Materials.ICE, 7, 0, 65, 0, 64, 1);
        assertEquals(Debris.CAP, d.live());
    }

    @Test
    void debrisDrawsOutlinedCelChunks() {
        var d = new Debris();
        d.burst(Materials.EARTH, 3, 0, 65, 5, 64, 1);
        d.tick();
        int[] counts = new int[3];
        FxTarget target = new FxTarget() {
            public MeshFx.Sink solid() { return (x, y, z, c, u, v, l) -> counts[0]++; }
            public MeshFx.Sink translucent() { return (x, y, z, c, u, v, l) -> counts[0]++; }
            public MeshFx.Sink ink() { return (x, y, z, c, u, v, l) -> counts[1]++; }
            public MeshFx.Sink glow() { return (x, y, z, c, u, v, l) -> counts[2]++; }
            public int light() { return 0xF000F0; }
        };
        d.draw(0, 64, 0, .5f, i -> 0xF000F0, target);
        assertTrue(counts[0] > 0 && counts[1] == counts[0], "every body face has an ink face");
        assertEquals(0, counts[2]);
    }

    @Test
    void ringsGrowFastThenFade() {
        assertEquals(0, Impacts.ringRadius(0, 2.4), 1e-9);
        assertTrue(Impacts.ringRadius(3, 2.4) > 1.4, "most of the size in the first ticks");
        assertEquals(2.4, Impacts.ringRadius(Impacts.RING_TICKS, 2.4), 1e-9);
        assertEquals(0, Impacts.ringAlpha(Impacts.RING_TICKS));
        var quads = capture(s -> Impacts.ring(0, -1, 0, 2, .5, 0xFFFFFF, 1, s));
        assertEquals(Impacts.RING_SEGMENTS * 4, quads.size());
        for (float[] q : quads) {
            double r = Math.hypot(q[0], q[2]);
            assertTrue(r > 1.49 && r < 2.01);
            assertEquals(-0.96, q[1], 1e-4);
        }
    }

    @Test
    void flashIsWhiteThenTheStatusTint() {
        assertEquals(0xFFFFFF, Impacts.flashRgb(Impacts.Status.FROST, 1));
        assertEquals(Impacts.Status.FROST.rgb, Impacts.flashRgb(Impacts.Status.FROST, 3));
        assertTrue(Impacts.flashAlpha(Impacts.Status.NONE, 1) > .8);
        assertEquals(0, Impacts.flashAlpha(Impacts.Status.NONE, 2));
        assertTrue(Impacts.flashAlpha(Impacts.Status.FROST, 6) > 0);
        assertTrue(Impacts.flashAlpha(Impacts.Status.BURN, 3) < Impacts.flashAlpha(Impacts.Status.BURN, 4), "burn flickers");
        assertEquals(Impacts.Status.FROST, Impacts.Status.of(SchoolFx.ICE_MAKE));
        assertEquals(Impacts.Status.BURN, Impacts.Status.of(SchoolFx.FIRE));
        assertEquals(Impacts.Status.NONE, Impacts.Status.of(SchoolFx.EARTH));
    }

    @Test
    void hitPauseLastsAtMostThreeTicks() {
        var p = new Impacts.Pause();
        assertFalse(p.frozen());
        p.hit(5);
        int frozen = 0;
        while (p.frozen()) frozen++;
        assertEquals(3, frozen);
        p.hit(2);
        p.hit(1);
        assertTrue(p.frozen());
        assertTrue(p.frozen());
        assertFalse(p.frozen());
    }

    @Test
    void shakeIsSmallShortAndOnlyClose() {
        var s = new Impacts.Shake();
        double[] o = new double[2];
        s.hit(8, 0);
        s.offset(.5, o);
        assertEquals(0, o[0]);
        s.hit(1, 10);
        double max = 0;
        for (double t = 10; t < 10 + Impacts.Shake.TICKS; t += .1) {
            s.offset(t, o);
            max = Math.max(max, Math.max(Math.abs(o[0]), Math.abs(o[1])));
        }
        assertTrue(max > 0 && max <= Impacts.Shake.MAX_DEGREES, "max " + max);
        s.offset(10 + Impacts.Shake.TICKS, o);
        assertEquals(0, o[0]);
        assertEquals(0, o[1]);
    }
}
