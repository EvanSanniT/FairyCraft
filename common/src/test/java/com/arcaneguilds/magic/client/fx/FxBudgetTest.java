package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class FxBudgetTest {
    private static final SchoolFx[] SCHOOLS = {SchoolFx.FIRE, SchoolFx.ICE_MAKE, SchoolFx.LIGHTNING, SchoolFx.DEMON};

    @Test
    void detailFallsWithDistance() {
        assertEquals(1, FxBudget.detail(10));
        assertEquals(.3, FxBudget.detail(30));
        assertEquals(0, FxBudget.detail(50));
        assertTrue(FxBudget.inRange(64));
        assertFalse(FxBudget.inRange(64.5));
    }

    @Test
    void settingsScaleOnlyThisScreen() {
        var b = new FxBudget();
        assertEquals(10, b.allowed(10, 5, false, false, 0));
        assertEquals(5, b.level(FxBudget.Level.BALANCED).allowed(10, 5, false, false, 0));
        assertEquals(0, b.level(FxBudget.Level.MINIMAL).allowed(10, 5, true, false, 0));
        b.level(FxBudget.Level.FULL).vanilla(.25).reducedMotion(true);
        assertEquals(1, b.allowed(10, 5, false, false, 0));
    }

    @Test
    void ownCastsKeepDetailFarAway() {
        var b = new FxBudget();
        assertEquals(3, b.allowed(10, 30, false, false, 0));
        assertEquals(10, b.allowed(10, 30, true, false, 0));
    }

    @Test
    void perCastCapHolds() {
        var b = new FxBudget();
        assertEquals(10, b.allowed(80, 1, false, false, 50));
        assertEquals(40, b.allowed(80, 1, false, true, 50));
        assertEquals(0, b.allowed(5, 1, false, false, 60));
    }

    /** Four players casting heavy multi-bolt moves non-stop for 30 seconds. */
    @Test
    void fourCastersStayUnderEveryCap() {
        var pool = new FxParticles(new FxBudget());
        int peakLive = 0, peakPlayer = 0, peakCast = 0;
        for (int tick = 0; tick < 600; tick++) {
            for (int k = 0; k < 4; k++) {
                long cast = (tick + k * 2) / 8;
                int phase = (tick + k * 2) % 8;
                var style = new FxParticles.Style(SCHOOLS[k], .2, .8, .2, .01f, .86f, .16f, 10, 18);
                if (phase == 0) pool.burst(style, 10, k * 3, 1, 8, 0, 0, 1, 8, k, cast, false, false);
                for (int b = 0; b < 5; b++) {
                    pool.burst(style, 2, k * 3, 1, 8 + phase, 0, 0, -1, 8, k, cast, false, false);
                    if (phase == 7) pool.burst(style, 18, k * 3, 1, 16, 0, 1, 0, 8, k, cast, false, true);
                }
                peakPlayer = Math.max(peakPlayer, pool.liveFrom(k));
                peakCast = Math.max(peakCast, pool.liveFromCast(k, cast));
            }
            peakLive = Math.max(peakLive, pool.live());
            pool.tick();
        }
        assertTrue(peakLive <= FxBudget.TOTAL, "total " + peakLive);
        assertTrue(peakPlayer <= FxBudget.PER_PLAYER, "per player " + peakPlayer);
        assertTrue(peakCast <= FxBudget.PER_CAST_HEAVY, "per cast " + peakCast);
        assertTrue(peakLive > 300, "the test should actually load the pool: " + peakLive);
    }

    @Test
    void yourOwnParticlesWinOverOthersWhenFull() {
        var pool = new FxParticles(new FxBudget(), 20);
        var style = new FxParticles.Style(SchoolFx.WIND, .1, .5, 0, 0, .9f, .1f, 100, 100);
        for (int k = 0; k < 4; k++) pool.burst(style, 5, 0, 0, 0, 0, 0, 1, 5, k, k, false, false);
        assertEquals(20, pool.live());
        assertEquals(5, pool.burst(style, 5, 0, 0, 0, 0, 0, 1, 5, 99, 1, true, false));
        assertEquals(5, pool.liveFrom(99));
        // Others cannot push yours out once only yours and theirs compete.
        pool.burst(style, 20, 0, 0, 0, 0, 0, 1, 5, 7, 2, false, false);
        assertEquals(5, pool.liveFrom(99));
    }

    @Test
    void particlesFadeAndLeave() {
        var pool = new FxParticles(new FxBudget());
        var style = new FxParticles.Style(SchoolFx.EARTH, .1, .5, 0, .01f, .9f, .1f, 5, 5);
        pool.burst(style, 10, 0, 0, 0, 0, 1, 0, 3, 1, 1, false, false);
        assertEquals(10, pool.live());
        for (int i = 0; i < 5; i++) pool.tick();
        assertEquals(0, pool.live());
    }

    @Test
    void spritesEmitCameraFacingQuadsInsideTheirFrame() {
        var pool = new FxParticles(new FxBudget());
        var style = new FxParticles.Style(SchoolFx.FIRE, .0, 0, 0, 0, 1f, .2f, 20, 20);
        pool.burst(style, 4, 0, 0, 5, 0, 0, 1, 5, 1, 1, false, false);
        List<float[]> verts = new ArrayList<>();
        MeshFx.Sink sink = (x, y, z, c, u, v, l) -> verts.add(new float[] {x, y, z, u, v});
        pool.emit(0, 0, 0, new double[] {1, 0, 0}, new double[] {0, 1, 0}, 0, sink, sink);
        assertEquals(16, verts.size());
        for (float[] v : verts) {
            assertEquals(5, v[2], 1e-4, "billboard faces the camera");
            assertTrue(v[3] > 0 && v[3] < 1 && v[4] > 0 && v[4] < 1);
        }
    }

    @Test
    void everyPhaseOneSchoolHasASealAndSprites() {
        assertEquals(24, SchoolFx.values().length);
        for (SchoolFx s : SchoolFx.values()) {
            assertTrue(s.spriteCount() > 0);
        }
        assertTrue(SchoolFx.seals() * 3 <= Seals.COLUMNS * Seals.ROWS, "seal layers fit the 8x16 sheet");
        assertEquals(SchoolFx.ICE_MAKE, SchoolFx.of("arcaneguilds:ice_make"));
        assertEquals(SchoolFx.HIGH_SPEED, SchoolFx.of("arcaneguilds:high_speed"));
        assertNull(SchoolFx.of("arcaneguilds:dragon_slayer"));
    }

    @Test
    void borrowedPalettesKeepTheirOwnCircle() {
        assertEquals(24, SchoolFx.seal("arcaneguilds:fire_dragon_slayer", 0xFF7544, SchoolFx.FIRE));
        assertEquals(38, SchoolFx.seal("arcaneguilds:crash", 0xB465E8, SchoolFx.SCRIPT_MAGIC));
        assertEquals(SchoolFx.WATER.ordinal(), SchoolFx.seal("arcaneguilds:water", 0x53C8F4, SchoolFx.WATER));
        assertEquals(SchoolFx.FIRE.ordinal(), SchoolFx.seal("arcaneguilds:fire", 0xFF7A1E, SchoolFx.FIRE));
        assertEquals(39, SchoolFx.seal("arcaneguilds:fire", 0xB04BFF, SchoolFx.FIRE), "purple fire");
        assertEquals(40, SchoolFx.seal("arcaneguilds:fire", 0x4FA8FF, SchoolFx.FIRE), "blue fire");
        assertEquals(41, SchoolFx.seal("arcaneguilds:fire", 0xFFE02E, SchoolFx.FIRE), "yellow fire");
        assertEquals(41, SchoolFx.seal("arcaneguilds:fire", 0xE8D23A, SchoolFx.FIRE), "stink flame");
    }
}
