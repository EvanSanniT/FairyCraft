package com.arcaneguilds.world.edolas.finale;

import com.arcaneguilds.world.edolas.finale.FinaleRules.Action;
import com.arcaneguilds.world.edolas.finale.FinaleRules.Kind;
import com.arcaneguilds.world.edolas.finale.FinaleRules.Ruin;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FinaleRulesTest {
    @Test
    void theReservesWarnThenMakeItReadyOnce() {
        assertEquals(Action.NONE, FinaleRules.trigger(50, false, false));
        assertEquals(Action.WARN, FinaleRules.trigger(5, false, false));
        assertEquals(Action.NONE, FinaleRules.trigger(4, true, false));
        assertEquals(Action.READY, FinaleRules.trigger(0, true, false));
        assertEquals(Action.READY, FinaleRules.trigger(0, false, false), "a sudden drop goes straight to ready");
        assertEquals(Action.NONE, FinaleRules.trigger(0, true, true));
    }

    @Test
    void ruinTakesGlassAndCracksBrick() {
        assertEquals(Ruin.REMOVE, FinaleRules.ruin(Kind.GLASS, 0.99));
        assertEquals(Ruin.CRACK, FinaleRules.ruin(Kind.BRICK, 0.1));
        assertEquals(Ruin.KEEP, FinaleRules.ruin(Kind.BRICK, 0.9));
        assertEquals(Ruin.KEEP, FinaleRules.ruin(Kind.OTHER, 0.5));
    }

    @Test
    void rollsAreStableAndSpread() {
        assertEquals(FinaleRules.roll(1, 2, 3, 7), FinaleRules.roll(1, 2, 3, 7));
        int low = 0;
        for (int i = 0; i < 1000; i++) {
            double r = FinaleRules.roll(i, 64, -i, 1);
            assertTrue(r >= 0 && r < 1);
            if (r < 0.5) low++;
        }
        assertTrue(low > 400 && low < 600, "about half fall below 0.5 (" + low + ")");
    }

    @Test
    void cratersAreDeepestInTheMiddle() {
        assertEquals(0, FinaleRules.craterDepth(1.0, 40));
        assertEquals(10, FinaleRules.craterDepth(0, 40));
        assertTrue(FinaleRules.craterDepth(0.5, 40) < 10 && FinaleRules.craterDepth(0.5, 40) > 0);
        assertEquals(4, FinaleRules.craterDepth(0, 8), "small isles still leave a mark");
    }

    @Test
    void theVillageHasItsHutsAndSettlers() {
        assertEquals(FinaleRules.HUTS, FinaleRules.huts().size());
        for (int[] h : FinaleRules.huts()) assertEquals(FinaleRules.HUT_RING, Math.hypot(h[0], h[1]), 1.0);
        assertEquals(FinaleRules.MIN_SETTLERS, FinaleRules.settlers(0));
        assertEquals(FinaleRules.MAX_SETTLERS, FinaleRules.settlers(400));
    }
}
