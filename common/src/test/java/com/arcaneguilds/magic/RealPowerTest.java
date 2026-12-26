package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.RealPower;
import com.arcaneguilds.magic.progress.Stats;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Power balance step B5: real power compares mages fairly, and a fair duel removes the level gap. */
class RealPowerTest {
    private static RealPower power(String school, int level, int prestige, int armour) {
        String id = "arcaneguilds:" + school;
        return RealPower.of(Stats.allocateFor(level, id, MagicKits.bundledStats()), prestige, MagicKits.bundled().schools().get(id).role(),
                id, armour, MagicKits.bundledPower(), MagicKits.bundledStats());
    }

    @Test
    void levelsPrestigeAndArmourRaiseRealPower() {
        int start = power("wind", 1, 0, 0).score();
        assertTrue(start > 90 && start < 160, "a new mage: " + start);
        assertTrue(power("wind", 50, 0, 0).score() > start);
        assertTrue(power("wind", 50, 1, 0).score() > power("wind", 50, 0, 0).score());
        assertTrue(power("wind", 50, 0, 60).score() > power("wind", 50, 0, 0).score());
    }

    @Test
    void aFreshPrestigeIsWeakerThanTheMaxedMageBelowIt() {
        var fresh = power("wind", 1, 1, 0);
        var maxed = power("wind", 100, 0, 0);
        assertTrue(maxed.farAbove(fresh), maxed.score() + " against " + fresh.score());
        assertFalse(fresh.farAbove(maxed));
        assertEquals("far stronger than you", fresh.compare(maxed));
        assertEquals("far weaker than you", maxed.compare(fresh));
        assertEquals("about as strong as you", maxed.compare(maxed));
    }

    @Test
    void aFairHitTakesTheSameShareOfHealthFromBothSides() {
        var high = power("wind", 100, 2, 80);
        var low = power("wind", 10, 0, 0);
        var even = power("wind", 10, 0, 0);
        for (boolean melee : new boolean[]{false, true}) {
            double onLow = (melee ? high.melee() : high.magic()) * low.taken()
                    * RealPower.evenHit(high, even, low, even, melee) / low.health();
            double onHigh = (melee ? low.melee() : low.magic()) * high.taken()
                    * RealPower.evenHit(low, even, high, even, melee) / high.health();
            assertEquals(onLow, onHigh, 1e-9);
        }
    }
}
