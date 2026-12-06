package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HeroShapesTest {
    /** Counts vertices per pass. */
    static class Count implements FxTarget {
        int solid, translucent, ink, glow;
        public MeshFx.Sink solid() { return (x, y, z, c, u, v, l) -> solid++; }
        public MeshFx.Sink translucent() { return (x, y, z, c, u, v, l) -> translucent++; }
        public MeshFx.Sink ink() { return (x, y, z, c, u, v, l) -> ink++; }
        public MeshFx.Sink glow() { return (x, y, z, c, u, v, l) -> glow++; }
        public int light() { return MeshFx.FULL_BRIGHT; }
    }

    private static final double[] R = {1, 0, 0}, U = {0, 1, 0}, F = {0, 0, -1};

    @Test
    void shieldSnapsOpenWithOvershoot() {
        assertEquals(0, HeroShapes.snap(0, 3), 1e-9);
        double peak = 0;
        for (double t = 0; t <= 3; t += .1) peak = Math.max(peak, HeroShapes.snap(t, 3));
        assertTrue(peak > 1.05);
        assertEquals(1, HeroShapes.snap(10, 3), 1e-9);
    }

    @Test
    void shieldIsATranslucentOutlinedWallThatCracks() {
        var whole = new Count();
        HeroShapes.iceWall(whole, 0, 1, 5, R, U, F, 1.6, 1.0, 6, 0, MeshFx.FULL_BRIGHT);
        assertTrue(whole.translucent > 0 && whole.ink > 0 && whole.glow > 0);
        var cracked = new Count();
        HeroShapes.iceWall(cracked, 0, 1, 5, R, U, F, 1.6, 1.0, 6, 1, MeshFx.FULL_BRIGHT);
        assertTrue(cracked.translucent > whole.translucent, "cracks add dark lines after a hit");
        var closed = new Count();
        HeroShapes.iceWall(closed, 0, 1, 5, R, U, F, 1.6, 1.0, 0, 0, MeshFx.FULL_BRIGHT);
        assertEquals(0, closed.translucent + closed.solid, "nothing before it opens");
    }

    @Test
    void wallPaneMatchesTheHitboxAndFloats() {
        double[] maxX = {0}, maxY = {0};
        FxTarget t = new Count() {
            @Override public MeshFx.Sink translucent() {
                return (x, y, z, c, u, v, l) -> {
                    maxX[0] = Math.max(maxX[0], Math.abs(x));
                    maxY[0] = Math.max(maxY[0], Math.abs(y - 1));
                };
            }
        };
        HeroShapes.iceWall(t, 0, 1, 5, R, U, F, 1.6, 1.0, 20, 0, MeshFx.FULL_BRIGHT);
        // The pane spans the hitbox width; only the side crystals jut out past it.
        assertTrue(maxX[0] <= 1.6 + .5 && maxX[0] >= 1.55, "width " + maxX[0]);
        // Top crystals reach up to about 1 above the pane; the pane itself is 1.0 above the centre.
        assertTrue(maxY[0] <= 1.0 + 1.1 && maxY[0] > 1.0, "height " + maxY[0]);
    }

    @Test
    void purpleBoltHasCelBodyInkAndAGoldCore() {
        var c = new Count();
        HeroShapes.purpleBolt(c, 0, 1, 5, new double[] {0, 0, 1}, 3, 7, MeshFx.FULL_BRIGHT);
        assertTrue(c.solid > 0 && c.ink == c.solid && c.glow > 0);
    }

    @Test
    void soulExtinctorOrbBeamAndDome() {
        var orb = new Count();
        HeroShapes.demonOrb(orb, 0, 1, 2, .3, 4, MeshFx.FULL_BRIGHT);
        assertTrue(orb.solid > 0 && orb.glow > 0);
        var beam = new Count();
        HeroShapes.demonBeam(beam, 0, 1, 2, 0, 1, 12, 1, 10, MeshFx.FULL_BRIGHT);
        assertTrue(beam.solid > 0 && beam.glow > 0);
        var dome = new Count();
        HeroShapes.dome(dome, 0, 0, 12, 2.6, 4, MeshFx.FULL_BRIGHT);
        assertTrue(dome.solid > 0 && dome.translucent > 0 && dome.ink > dome.solid);
        assertEquals(0, dome.glow, "no additive shell: it washed out to white against the sky");
        var gone = new Count();
        HeroShapes.dome(gone, 0, 0, 12, 2.6, HeroShapes.DOME_TICKS, MeshFx.FULL_BRIGHT);
        assertEquals(0, gone.solid + gone.glow + gone.translucent + gone.ink);
    }

    @Test
    void purpleRainArcsUpAndLandsOnTheTarget() {
        double[] p = new double[3], d = new double[3];
        HeroShapes.rainArc(0, 1, 0, 0, 1, 10, 2, 0, p, d);
        assertEquals(0, p[2], 1e-9);
        assertTrue(d[1] > 0, "leaves climbing");
        HeroShapes.rainArc(0, 1, 0, 0, 1, 10, 2, .5, p, d);
        assertEquals(3, p[1], 1e-9, "top of the arc is lift above the chord");
        HeroShapes.rainArc(0, 1, 0, 0, 1, 10, 2, 1, p, d);
        assertEquals(10, p[2], 1e-9);
        assertEquals(1, p[1], 1e-9);
        assertTrue(d[1] < 0, "lands diving");
        HeroShapes.rainArc(0, 1, 0, 0, 1, 10, 2, .8, .5, p, d);
        assertEquals(.8, Math.abs(p[0]), 1e-9, "splays sideways mid-flight");
        HeroShapes.rainArc(0, 1, 0, 0, 1, 10, 2, .8, 1, p, d);
        assertEquals(0, p[0], 1e-9, "and closes back onto the target");
        assertEquals(1, HeroShapes.rainProgress(1, .18), 1e-9, "a lagging bolt still lands by the end");
        assertEquals(0, HeroShapes.rainProgress(.1, .18), 1e-9);
        var c = new Count();
        HeroShapes.rainBolt(c, 0, 1, 0, 0, 1, 10, 2, .8, .4, 3, 7, MeshFx.FULL_BRIGHT);
        assertTrue(c.solid > 0 && c.ink > 0 && c.glow > 0);
    }
}
