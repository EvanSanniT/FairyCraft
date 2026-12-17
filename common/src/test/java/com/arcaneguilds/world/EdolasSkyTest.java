package com.arcaneguilds.world;

import com.arcaneguilds.world.edolas.client.EdolasSky;
import com.arcaneguilds.world.edolas.client.EdolasSky.Body;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class EdolasSkyTest {
    // Vanilla time of day: 0 noon, .25 sunset, .5 midnight, .75 sunrise.
    private static final float NOON = 0, DUSK = .25f, MIDNIGHT = .5f, DAWN = .75f;

    private static long up(float time, boolean planets) {
        return java.util.Arrays.stream(Body.values())
                .filter(b -> planets || b != Body.RINGED_PLANET)
                .filter(b -> EdolasSky.altitude(b, time) > .2f).count();
    }

    @Test
    void twoMoonsAreAlwaysUp() {
        for (int i = 0; i < 48; i++) {
            float t = i / 48f;
            assertTrue(up(t, false) >= 1, "at least one moon must be up at time " + t);
        }
        for (float t : new float[] {NOON, DUSK, MIDNIGHT, DAWN})
            assertTrue(up(t, false) >= 2, "two moons must be up at " + t);
    }

    @Test
    void greatMoonRisesForDuskAndNight() {
        assertTrue(EdolasSky.altitude(Body.GREAT_MOON, DUSK) > .3f);
        assertTrue(EdolasSky.altitude(Body.GREAT_MOON, MIDNIGHT) > .3f);
        assertTrue(EdolasSky.altitude(Body.GREAT_MOON, NOON) < 0, "the great moon sets by noon");
    }

    @Test
    void planetIsADaylightBody() {
        assertTrue(EdolasSky.altitude(Body.RINGED_PLANET, NOON) > .3f);
        assertTrue(EdolasSky.altitude(Body.RINGED_PLANET, MIDNIGHT) < 0);
    }

    @Test
    void reducedMotionAndFastGraphicsDropThePlanets() {
        assertTrue(EdolasSky.planetLayer(false, false));
        assertFalse(EdolasSky.planetLayer(true, false));
        assertFalse(EdolasSky.planetLayer(false, true));
    }

    @Test
    void textureSheetHasOneTilePerBody() throws Exception {
        Path p = Path.of("src/main/resources/assets/arcaneguilds/textures/environment/edolas_sky.png");
        if (!Files.exists(p)) p = Path.of("common").resolve(p);
        var img = javax.imageio.ImageIO.read(p.toFile());
        assertEquals(128 * Body.values().length, img.getWidth());
        assertEquals(128, img.getHeight());
    }

    @Test
    void daySkyIsGreenAndNightIsDark() {
        float[] noon = EdolasSky.fogColour(NOON, 0, 1, 0);
        assertTrue(noon[1] > noon[0] && noon[1] > noon[2], "the day horizon is green: " + java.util.Arrays.toString(noon));
        float[] zenith = EdolasSky.key(EdolasSky.ZENITH, 1f);
        assertTrue(zenith[1] > zenith[0] && zenith[1] > zenith[2], "and so is the sky overhead");
        float[] night = EdolasSky.fogColour(MIDNIGHT, 0, 1, 0);
        assertTrue(night[0] + night[1] + night[2] < .5f, "night is dark");
        assertTrue(night[1] > night[0], "with a green afterglow");
    }

    @Test
    void sunsetHorizonGlowsWarmTowardTheSun() {
        float[] toSun = EdolasSky.fogColour(DUSK, 0, -1, 0);   // the sun sets in the west (-x)
        float[] away = EdolasSky.fogColour(DUSK, 0, 1, 0);
        assertTrue(toSun[0] > toSun[2], "orange toward the sunset");
        assertTrue(toSun[0] + toSun[1] > away[0] + away[1], "brighter toward the sun");
    }

    @Test
    void rainGreysTheSky() {
        float[] dry = EdolasSky.fogColour(NOON, 0, 1, 0), wet = EdolasSky.fogColour(NOON, 1, 1, 0);
        float spreadDry = Math.max(dry[0], Math.max(dry[1], dry[2])) - Math.min(dry[0], Math.min(dry[1], dry[2]));
        float spreadWet = Math.max(wet[0], Math.max(wet[1], wet[2])) - Math.min(wet[0], Math.min(wet[1], wet[2]));
        assertTrue(spreadWet < spreadDry, "less colour in the rain");
    }

    @Test
    void sunRisesInTheEastAndSetsInTheWest() {
        assertEquals(1, EdolasSky.sun(NOON)[1], 1e-5);
        assertTrue(EdolasSky.sun(DAWN)[0] > .99f);
        assertTrue(EdolasSky.sun(DUSK)[0] < -.99f);
    }

    @Test
    void otherSkyTexturesHaveTheirLayout() throws Exception {
        assertSize("edolas_sky_glow.png", 640, 128);
        assertSize("edolas_sky_clouds.png", (int) EdolasSky.CLOUD_W, (int) EdolasSky.CLOUD_H);
        assertSize("edolas_sky_stars.png", 512 * 6, 512);
    }

    private static void assertSize(String name, int w, int h) throws Exception {
        Path p = Path.of("src/main/resources/assets/arcaneguilds/textures/environment").resolve(name);
        if (!Files.exists(p)) p = Path.of("common").resolve(p);
        var img = javax.imageio.ImageIO.read(p.toFile());
        assertEquals(w, img.getWidth(), name);
        assertEquals(h, img.getHeight(), name);
    }

    @Test
    void lensFlareFollowsTheLineThroughTheCentreAndFadesOffAxis() {
        var at = com.arcaneguilds.world.edolas.client.LensFlare.ghostAt(100, 50, 200, 150, 2);
        assertEquals(300, at[0], 1e-4);
        assertEquals(250, at[1], 1e-4);
        assertEquals(1, com.arcaneguilds.world.edolas.client.LensFlare.falloff(0), 1e-6);
        assertTrue(com.arcaneguilds.world.edolas.client.LensFlare.falloff(.5f) > com.arcaneguilds.world.edolas.client.LensFlare.falloff(1f));
        assertEquals(0, com.arcaneguilds.world.edolas.client.LensFlare.falloff(2f), 1e-6, "none once the sun is well off screen");
    }
}
