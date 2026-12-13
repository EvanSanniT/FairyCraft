package com.arcaneguilds.world.edolas.mobs;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobRulesTest {
    @Test
    void moreHusksAsTheReservesFall() {
        assertEquals(1, MobRules.huskCap(100));
        assertEquals(2, MobRules.huskCap(75));
        assertEquals(3, MobRules.huskCap(40));
        assertEquals(5, MobRules.huskCap(0));
        assertEquals(5, MobRules.huskCap(-20), "clamped");
        assertEquals(0.25, MobRules.huskChance(100), 1e-9);
        assertEquals(0.75, MobRules.huskChance(0), 1e-9);
        assertTrue(MobRules.huskChance(30) > MobRules.huskChance(60));
    }

    @Test
    void minedOutTakesTwelveOres() {
        assertFalse(MobRules.minedOut(11));
        assertTrue(MobRules.minedOut(12));
    }
}
