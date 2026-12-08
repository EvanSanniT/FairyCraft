package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class Step14ShapesTest {
    @Test
    void everyStep14ShapeProducesExpectedPasses() {
        var fr = MoveShapesTest.frame();
        int L = MeshFx.FULL_BRIGHT;
        double[] start = {0, 1.4, 0}, target = {0, 1.0, 8};

        var c = new HeroShapesTest.Count();
        Step14Shapes.celestialGate(c, fr, .7, 4, 0xF4D03F, L);
        Step14Shapes.leoStrike(c, start, target, .5, 4, L);
        assertTrue(c.solid > 0 && c.ink > 0 && c.glow > 0, "leo gate");

        c = new HeroShapesTest.Count();
        Step14Shapes.aquariusWave(c, fr, 4.5, 8, 22, L);
        assertTrue(c.translucent > 0 && c.solid > 0 && c.ink > 0 && c.glow > 0, "aquarius wave");

        c = new HeroShapesTest.Count();
        Step14Shapes.scriptFire(c, fr, true, 0, .8, 4, L);
        Step14Shapes.scriptFire(c, fr, false, 6, .6, 6, L);
        assertTrue(c.solid > 0 && c.ink > 0 && c.glow > 0, "solid script fire");

        c = new HeroShapesTest.Count();
        Step14Shapes.scriptGuard(c, fr, 2.2, 2.8, 12, 100, L);
        assertTrue(c.translucent > 0 && c.ink > 0 && c.glow > 0, "solid script guard");

        c = new HeroShapesTest.Count();
        Step14Shapes.ecriturePain(c, fr, false, 10, 40, L);
        Step14Shapes.ecritureReflection(c, fr, 1.6, 10, 40, L);
        assertTrue(c.translucent > 0 && c.ink > 0 && c.glow > 0, "script magic");

        c = new HeroShapesTest.Count();
        Step14Shapes.catBody(c, fr, 5, L);
        Step14Shapes.catArm(c, new double[] {0, 1, 0}, new double[] {0, 1, .3}, new double[] {0, 1, 0}, 5, L);
        Step14Shapes.catSlash(c, start, target, 4, L);
        Step14Shapes.penguinSlam(c, fr, 3, 6, 8, 18, L);
        assertTrue(c.solid > 0 && c.translucent > 0 && c.ink > 0 && c.glow > 0, "animal soul");

        c = new HeroShapesTest.Count();
        Step14Shapes.lineFormation(c, fr, false, 5, .5, 5, L);
        Step14Shapes.xFormation(c, fr, 1.6, 10, 80, L);
        assertTrue(c.solid > 0 && c.translucent > 0 && c.ink > 0 && c.glow > 0, "seith magic");

        c = new HeroShapesTest.Count();
        Step14Shapes.groundWave(c, fr, false, .5, 6, 14, L);
        Step14Shapes.sacredSong(c, fr, 4, false, 1, 8, L);
        assertTrue(c.translucent > 0 && c.ink > 0 && c.glow > 0, "edolas staves");

        c = new HeroShapesTest.Count();
        Step14Shapes.iceEagles(c, start, target, false, .5, 5, L);
        Step14Shapes.snowDragon(c, fr, 8, 6, L);
        assertTrue(c.translucent > 0 && c.ink > 0 && c.glow > 0, "dynamic ice make");

        c = new HeroShapesTest.Count();
        Step14Shapes.sliceKata(c, start, target, false, 4, L);
        Step14Shapes.gravityChange(c, fr, 4.5, 10, 40, L);
        assertTrue(c.translucent > 0 && c.ink > 0 && c.glow > 0, "gravity sword");

        c = new HeroShapesTest.Count();
        Step14Shapes.altairis(c, fr, false, 6, 5, L);
        Step14Shapes.grandChariot(c, fr, 4.5, 12, 10, L);
        assertTrue(c.solid > 0 && c.ink > 0 && c.glow > 0, "heavenly body");
    }
}
