package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

/**
 * Step 2.19 (Evan, Dec 10 06:38 UTC): every movement form draws its own look. The server names the look it sends
 * to everyone near; the client draws each one (TravelFx, or the bird wings for glide).
 */
class Step219RulesTest {
    private static final Set<String> DRAWN = Set.of("run", "ice", "devil_ice", "ride", "surf", "giant", "glide", "blink", "bolt", "thrust",
            "earth_slide", "flight_armor", "recoil", "card", "star", "vault", "low_gravity", "meteor", "ecriture_wings",
            "dolls", "link", "script_dash", "leap", "demon_burst");

    @Test
    void everyMovementFormHasALookTheClientDraws() {
        var looks = new HashSet<String>();
        for (var e : TravelModes.MODES.entrySet()) {
            String look = TravelModes.look(e.getKey(), e.getValue());
            assertTrue(DRAWN.contains(look), e.getKey() + " sends look " + look);
            looks.add(look);
        }
        // Every magic with a movement form draws a different look: no two forms share one.
        assertEquals(TravelModes.MODES.size(), looks.size());
    }

    @Test
    void iceMakeFloorDrawsIceNotHighSpeedLines() {
        var ice = TravelModes.modeFor("arcaneguilds:ice_make");
        var run = TravelModes.modeFor("arcaneguilds:high_speed");
        assertEquals(ice.kind(), run.kind());
        assertEquals("ice", TravelModes.look("arcaneguilds:ice_make", ice));
        assertEquals("run", TravelModes.look("arcaneguilds:high_speed", run));
        var devil = TravelModes.modeFor("arcaneguilds:ice_devil_slayer");
        assertEquals(ice.kind(), devil.kind());
        assertEquals(ice.cost(), devil.cost());
        assertEquals(ice.drainPerSec(), devil.drainPerSec());
        assertEquals(ice.cooldownTicks(), devil.cooldownTicks());
        assertEquals(ice.startDistance(), devil.startDistance());
        assertEquals(ice.fullDistance(), devil.fullDistance());
        assertEquals("devil_ice", TravelModes.look("arcaneguilds:ice_devil_slayer", devil));
    }
}
