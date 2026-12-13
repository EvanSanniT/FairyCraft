package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Step 2.20 (Evan, Dec 12): Heavenly Body floats a little above the ground and steps up one block like a horse;
 * forms that ride something (Card Glide, Doll Ride, Earth Slide's slab) hover above the ground too.
 */
class Step220RulesTest {
    @Test
    void heavenlyBodyCardAndDollsHover() {
        for (String school : new String[] {"arcaneguilds:heavenly_body", "arcaneguilds:card_magic",
                "arcaneguilds:seith_magic"}) {
            var m = TravelModes.modeFor(school);
            assertTrue(TravelModes.hover(TravelModes.look(school, m)) > 0, school + " should hover");
        }
    }

    @Test
    void hoversStayLowEnoughThatServersNeverKickForFlying() {
        // Vanilla kicks a player more than about 0.6 blocks off the ground for 4 s without flight allowed.
        for (var e : TravelModes.MODES.entrySet()) {
            double h = TravelModes.hover(TravelModes.look(e.getKey(), e.getValue()));
            assertTrue(h >= 0 && h <= TravelModes.HOVER_MAX, e.getKey() + " hovers " + h);
        }
        assertTrue(TravelModes.HOVER_MAX < 0.6);
    }

    @Test
    void hoveringFormsStepUpOneBlockLikeAHorse() {
        assertEquals(1.0, TravelModes.HOVER_STEP);
    }

    @Test
    void earthSlideStaysHeavyAndGrounded() {
        assertEquals(0, TravelModes.hover("earth_slide"));
        assertTrue(TravelModes.EARTH_STEADY > 0);
    }

    @Test
    void walkingFormsDoNotHover() {
        assertEquals(0, TravelModes.hover("run"));
        assertEquals(0, TravelModes.hover("giant"));
        assertEquals(0, TravelModes.hover(null));
    }

    @Test
    void highSpeedRunsOnWaterLikeWaterRide() {
        // Evan (Dec 13): "highspeed should run on water". Only High Speed: Run and Water Ride skate on water.
        int skaters = 0;
        for (var e : TravelModes.MODES.entrySet()) {
            boolean skates = TravelModes.skatesOnWater(TravelModes.look(e.getKey(), e.getValue()));
            boolean expected = e.getKey().equals("arcaneguilds:high_speed") || e.getKey().equals("arcaneguilds:water");
            assertEquals(expected, skates, e.getKey());
            if (skates) skaters++;
        }
        assertEquals(2, skaters);
    }
}
