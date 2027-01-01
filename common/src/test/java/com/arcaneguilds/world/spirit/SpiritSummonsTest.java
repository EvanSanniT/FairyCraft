package com.arcaneguilds.world.spirit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** A mage whose story leads into the Spirit World needs neither Celestial magic nor a key. */
class SpiritSummonsTest {
    @Test
    void theStoryOpensTheGate() {
        assertNull(SpiritRules.entryRefusal(false, false, true, true, false));
        assertEquals(SpiritRules.CLOSED, SpiritRules.entryRefusal(false, false, true, false, false), "gates staff closed stay closed");
        assertEquals(SpiritRules.NOT_CELESTIAL, SpiritRules.entryRefusal(false, false, false, true, false));
        assertNull(GateRitualRules.refusal(null, false, -1, true, false, 0, 100), "no key, no wait");
        assertEquals(GateRitualRules.BUSY, GateRitualRules.refusal(null, false, -1, true, true, 0, 0));
        assertEquals(GateRitualRules.NO_KEY, GateRitualRules.refusal(null, false, -1, false, false, 0, 0));
        assertNull(GateRitualRules.gateRefusal(null, false, false, -1, true, false));
    }
}
