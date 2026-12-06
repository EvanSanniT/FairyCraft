package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MoveShapesTest {
    static class Count extends HeroShapesTest.Count {}

    static MoveShapes.Frame frame() {
        return new MoveShapes.Frame().set(0, 1.6, 0, new double[] {-1, 0, 0}, new double[] {0, 1, 0},
                new double[] {0, 0, 1});
    }

    @Test
    void crescentIsAClosedSolidPerSegment() {
        FxMesh m = Primitives.crescent(.6, 1, .3, .1, 10);
        assertEquals(10 * 6, MeshFx.faces(m));
    }

    @Test
    void everyMoveDrawsCelBodiesWithInk() {
        var fr = frame();
        int L = MeshFx.FULL_BRIGHT;
        var c = new Count();
        MoveShapes.waterSlicer(c, fr, 4, 3, L);
        assertTrue(c.translucent > 0 && c.ink > 0 && c.glow > 0, "water slicer");
        c = new Count();
        MoveShapes.stormShred(c, fr, 4, 3, 1, L);
        assertTrue(c.translucent > 0 && c.ink > 0, "storm shred");
        c = new Count();
        MoveShapes.tornadoShot(c, fr, 3, 3, L);
        assertTrue(c.translucent > 0 && c.solid > 0 && c.glow > 0, "tornado shot");
        c = new Count();
        MoveShapes.homingShot(c, fr, 3, L);
        assertTrue(c.solid > 0 && c.ink > 0 && c.glow > 0, "homing shot");
        c = new Count();
        MoveShapes.reticle(c, fr, 6, 2, .45, L);
        assertTrue(c.solid > 0 && c.ink > 0, "reticle");
        c = new Count();
        MoveShapes.bolt(c, new double[] {0, 1, 0}, new double[] {0, 1, 8}, .07, 5, 0xFFE680, 0xBCA0FF, L);
        assertTrue(c.solid > 0 && c.ink > 0 && c.glow > 0, "bolt");
        c = new Count();
        MoveShapes.fateCards(c, fr, .5, 3, L);
        assertTrue(c.solid > 0 && c.ink > 0 && c.glow > 0, "cards");
        c = new Count();
        MoveShapes.rockSpikes(c, frame().set(0, 0, 5, fr.r, fr.u, fr.f), 6, 16, L);
        assertTrue(c.solid > 0 && c.ink > 0, "spikes");
        c = new Count();
        MoveShapes.groundCracks(c, fr, .5, 3, 0xFFC861);
        assertTrue(c.glow > 0, "cracks");
        c = new Count();
        MoveShapes.swordWheel(c, fr, .6, 5, L);
        assertTrue(c.solid > 0 && c.ink > 0, "sword wheel");
        c = new Count();
        MoveShapes.swordFan(c, fr, 2, L);
        assertTrue(c.solid > 0 && c.ink > 0, "sword fan");
        c = new Count();
        MoveShapes.ironGauntlet(c, new double[] {0, 1.2, 0}, new double[] {0, .8, .1}, new double[] {0, 0, 1}, 3, L);
        assertTrue(c.solid > 0 && c.ink > 0 && c.glow > 0, "gauntlet");
        c = new Count();
        MoveShapes.satanSoul(c, fr, 3, L);
        assertTrue(c.solid > 0 && c.translucent > 0 && c.ink > 0, "satan soul");
        c = new Count();
        MoveShapes.demonClaw(c, fr, 3, L);
        assertTrue(c.solid > 0 && c.glow > 0, "claw");
    }

    @Test
    void spikesRiseThenSinkAway() {
        var early = new Count();
        MoveShapes.rockSpikes(early, frame(), 0, 16, MeshFx.FULL_BRIGHT);
        assertEquals(0, early.solid, "nothing at the first instant");
        var gone = new Count();
        MoveShapes.rockSpikes(gone, frame(), 16, 16, MeshFx.FULL_BRIGHT);
        assertEquals(0, gone.solid, "sunk by the end of the hold");
    }

    @Test
    void boltReRollsItsZigZagEachStep() {
        double[] firstA = new double[1], firstB = new double[1];
        var a = new Count() {
            @Override public MeshFx.Sink solid() { return (x, y, z, c, u, v, l) -> firstA[0] += x * 31 + y; }
        };
        var b = new Count() {
            @Override public MeshFx.Sink solid() { return (x, y, z, c, u, v, l) -> firstB[0] += x * 31 + y; }
        };
        MoveShapes.bolt(a, new double[] {0, 1, 0}, new double[] {0, 1, 8}, .07, 1, 0xFFE680, 0xBCA0FF, 0);
        MoveShapes.bolt(b, new double[] {0, 1, 0}, new double[] {0, 1, 8}, .07, 2, 0xFFE680, 0xBCA0FF, 0);
        assertNotEquals(firstA[0], firstB[0], 1e-6);
    }

    @Test
    void limbPointPutsTheRestingRightFistAtTheRightHip() {
        float[] l = new float[MoveShapes.LIMB_FLOATS];
        l[MoveShapes.RIGHT_ARM] = -5;
        l[MoveShapes.RIGHT_ARM + 1] = 2;
        double[] p = MoveShapes.limbPoint(l, MoveShapes.RIGHT_ARM, -1, 9.5, 0, new double[3]);
        assertEquals(.35, p[0], .01, "on the right");
        assertEquals(.73, p[1], .01, "hip height");
        assertEquals(0, p[2], 1e-9);
        // Arm raised straight forward (xRot = -90 degrees): the fist moves forward to shoulder height.
        l[MoveShapes.RIGHT_ARM + 3] = (float) -Math.PI / 2;
        MoveShapes.limbPoint(l, MoveShapes.RIGHT_ARM, -1, 9.5, 0, p);
        assertTrue(p[2] > .5, "forward " + p[2]);
        assertEquals(.9375 * (1.501 - 2 / 16.0), p[1], .02, "shoulder height");
    }
}
