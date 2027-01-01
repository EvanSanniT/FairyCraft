package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class KitShapesTest {
    @Test
    void allStep13ShapesProduceExpectedGeometryPasses() {
        var fr = MoveShapesTest.frame();
        int L = MeshFx.FULL_BRIGHT;

        var c = new HeroShapesTest.Count();
        KitShapes.lanceTell(c, fr, .5, 2, L);
        assertTrue(c.solid > 0 && c.ink > 0 && c.glow > 0, "lance tell");

        c = new HeroShapesTest.Count();
        KitShapes.lances(c, fr, 10, .5, L);
        assertTrue(c.translucent > 0 && c.ink > 0 && c.glow > 0, "lances");

        c = new HeroShapesTest.Count();
        KitShapes.waterWhip(c, new double[] {0, 1.5, 0}, new double[] {0, 1.0, 3}, 2, L);
        KitShapes.waterSphere(c, 0, 1.0, 3, 1.0, 24, 60, L);
        assertTrue(c.translucent > 0 && c.ink > 0 && c.glow > 0, "water lock");

        c = new HeroShapesTest.Count();
        KitShapes.purpleNet(c, fr, 4, 16, 40, L);
        assertTrue(c.solid > 0 && c.ink > 0 && c.glow > 0, "purple net");

        // Purple Net perimeter emits a violet outer ring alongside purple interior flames.
        boolean[] seenOuterRing = {false}, seenGlow = {false};
        var probeRing = new HeroShapesTest.Count() {
            @Override
            public MeshFx.Sink glow() {
                return (x, y, z, color, u, v, l) -> {
                    if ((color & 0xFFFFFF) == 0xDC91FF && x * x + z * z > 15.0) seenOuterRing[0] = true;
                    if ((color & 0xFFFFFF) == 0xEBC4FF) seenGlow[0] = true;
                };
            }
        };
        KitShapes.purpleNet(probeRing, fr, 4, 16, 40, L);
        assertTrue(seenOuterRing[0], "purple net draws violet outer ring on radius");
        assertTrue(seenGlow[0], "lavender flame glow");

        c = new HeroShapesTest.Count();
        KitShapes.stormMail(c, fr, 20, 100, L);
        assertTrue(c.translucent > 0 && c.ink > 0 && c.glow > 0, "storm mail");

        c = new HeroShapesTest.Count();
        KitShapes.rockWall(c, fr, 2.5, 3, 104, 120, 7, L);
        assertTrue(c.solid > 0 && c.ink > 0 && c.glow > 0, "rock wall");

        c = new HeroShapesTest.Count();
        KitShapes.wallFootprint(c, fr, 2.5, .8, 0xFFC861);
        assertTrue(c.glow > 0, "wall footprint");

        c = new HeroShapesTest.Count();
        KitShapes.lizardBody(c, fr, 5, L);
        KitShapes.lizardArm(c, new double[] {0, 1.2, 0}, new double[] {0, .8, .2}, new double[] {0, 0, 1}, 5, L);
        assertTrue(c.solid > 0 && c.ink > 0, "lizardman");
    }

    @Test
    void thunderPalaceFiresBoltsOnStrikeBeat() {
        var fr = MoveShapesTest.frame();
        var early = new HeroShapesTest.Count();
        KitShapes.thunderPalace(early, fr, 4, 1, 15, 3, MeshFx.FULL_BRIGHT);
        assertTrue(early.solid > 0 && early.ink > 0 && early.glow > 0, "orbs visible at release");

        var strike = new HeroShapesTest.Count();
        KitShapes.thunderPalace(strike, fr, 4, 16, 15, 3, MeshFx.FULL_BRIGHT);
        assertTrue(strike.solid > early.solid && strike.glow > early.glow, "bolts add solid + glow geometry on strike");
    }

    @Test
    void moonFlashDrawsCrossAtReleaseAndImpactAndReadsSideways() {
        double[] start = {0, 1, 0}, target = {0, 1, 4};
        var release = new HeroShapesTest.Count();
        KitShapes.moonFlash(release, start, target, 1, MeshFx.FULL_BRIGHT);
        assertTrue(release.translucent > 0 && release.glow > 0, "release draws winged streak + early cross");

        // At impact, the cross spans Z as well as X so side cameras do not see a zero-width line.
        double[] minMaxZ = {Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        var probe = new HeroShapesTest.Count() {
            @Override
            public MeshFx.Sink glow() {
                return (x, y, z, c, u, v, l) -> {
                    minMaxZ[0] = Math.min(minMaxZ[0], z);
                    minMaxZ[1] = Math.max(minMaxZ[1], z);
                };
            }
        };
        KitShapes.moonFlash(probe, start, target, 6, MeshFx.FULL_BRIGHT);
        assertTrue(minMaxZ[1] - minMaxZ[0] > .4, "cross has depth along Z so side views see an X");
    }

    @Test
    void cardBlastIgnitesCardsEarlyThenFlysClean() {
        var fr = MoveShapesTest.frame();
        var release = new HeroShapesTest.Count();
        KitShapes.cardBlast(release, fr, 1.0, 1, 1, MeshFx.FULL_BRIGHT);
        var impact = new HeroShapesTest.Count();
        KitShapes.cardBlast(impact, fr, 8.0, 8, 1, MeshFx.FULL_BRIGHT);
        assertTrue(release.solid > 0 && release.glow > 0 && impact.solid > 0 && impact.glow > 0);
    }
}
