package com.arcaneguilds.world;

import com.arcaneguilds.world.edolas.EdolasMagic;
import com.arcaneguilds.world.edolas.EdolasMagic.Rule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EdolasMagicTest {
    @Test
    void ruleTable() {
        // inEdolas, xBall, dragonSlayer -> canCast, slayerHits
        assertEquals(new Rule(true, false), EdolasMagic.rule(false, false, false), "Earth Land: magic works");
        assertEquals(new Rule(true, true), EdolasMagic.rule(false, false, true), "Earth Land slayer: works, slayer hits");
        assertEquals(new Rule(false, false), EdolasMagic.rule(true, false, false), "Edolas: no magic");
        assertEquals(new Rule(false, true), EdolasMagic.rule(true, false, true),
                "Edolas slayer: can't cast, but hits still count as slayer damage");
        assertEquals(new Rule(true, false), EdolasMagic.rule(true, true, false), "Edolas with an X-Ball: magic works");
        assertEquals(new Rule(true, true), EdolasMagic.rule(true, true, true), "Edolas slayer with an X-Ball");
    }

    @Test
    void xBallTimings() {
        assertEquals(20 * 60 * 10, EdolasMagic.X_BALL_TICKS, "10 minutes");
        assertEquals(20 * 60 * 30, EdolasMagic.X_BALL_COOLDOWN_TICKS, "30-minute cooldown");
        assertEquals("Your magic won't answer here.", EdolasMagic.SUPPRESSED);
    }
}
