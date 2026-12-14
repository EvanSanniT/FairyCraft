package com.arcaneguilds.world.edolas.boss;

import com.arcaneguilds.world.edolas.arms.ArmRules.Form;
import com.arcaneguilds.world.edolas.boss.BossRules.Boss;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HunterRulesTest {
    @Test
    void theSpearsFormFollowsThePhase() {
        assertEquals(Form.FIRE, HunterRules.form(0, 0));
        assertEquals(Form.ICE, HunterRules.form(0, 1));
        assertEquals(Form.FIRE, HunterRules.form(0, 2));
        assertEquals(Form.ANTI_MAGIC, HunterRules.form(1, 5));
        assertEquals(Form.ULTIMATE, HunterRules.form(2, 0));
        assertEquals(Form.ULTIMATE, HunterRules.form(9, 0));
    }

    @Test
    void onlyTheAntiMagicPhaseSmothersXBallsAndOnlyInRange() {
        double r = HunterRules.ANTI_MAGIC_RADIUS;
        assertTrue(HunterRules.suppresses(1, (r - 1) * (r - 1)));
        assertFalse(HunterRules.suppresses(1, (r + 1) * (r + 1)));
        assertFalse(HunterRules.suppresses(0, 1));
        assertFalse(HunterRules.suppresses(2, 1));
    }

    @Test
    void itSwoopsAtTheEndOfEachCircle() {
        assertFalse(HunterRules.swooping(0));
        assertFalse(HunterRules.swooping(HunterRules.SWOOP_EVERY - HunterRules.SWOOP_TICKS - 1));
        assertTrue(HunterRules.swooping(HunterRules.SWOOP_EVERY - HunterRules.SWOOP_TICKS));
        assertTrue(HunterRules.swooping(HunterRules.SWOOP_EVERY - 1));
        assertFalse(HunterRules.swooping(HunterRules.SWOOP_EVERY));
    }

    @Test
    void breathIsAConeOfLimitedRange() {
        // Looking along +z.
        assertTrue(HunterRules.inCone(0, 0, 8, 0, 0, 1, 12, 35));
        assertTrue(HunterRules.inCone(3, -2, 8, 0, 0, 1, 12, 35));
        assertFalse(HunterRules.inCone(8, 0, 4, 0, 0, 1, 12, 35));   // too far to the side
        assertFalse(HunterRules.inCone(0, 0, -5, 0, 0, 1, 12, 35));  // behind
        assertFalse(HunterRules.inCone(0, 0, 13, 0, 0, 1, 12, 35));  // out of range
    }

    @Test
    void itDropsTheTenFormSpear() {
        assertEquals(com.arcaneguilds.world.edolas.arms.ArmRules.Kind.TEN_FORM_SPEAR, Boss.FAIRY_HUNTER.drop);
        assertEquals(BossRules.Arena.SKY_BAND, Boss.FAIRY_HUNTER.arena);
    }
}
