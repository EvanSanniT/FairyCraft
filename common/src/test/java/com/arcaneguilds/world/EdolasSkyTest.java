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
        assertEquals(64 * Body.values().length, img.getWidth());
        assertEquals(64, img.getHeight());
    }
}
