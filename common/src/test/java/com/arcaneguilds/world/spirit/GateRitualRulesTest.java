package com.arcaneguilds.world.spirit;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

/** S1.7: who may open the gate, the circle, and who comes along. */
class GateRitualRulesTest {
    @Test
    void goldKeysOpenTheGate() {
        assertEquals(12, GateRitualRules.GOLD_KEYS.size());
        assertEquals("arcaneguilds:key_leo", GateRitualRules.GOLD_KEYS.get(4));
        assertEquals(-1, GateRitualRules.goldKey(List.of("arcaneguilds:key_lyra", "arcaneguilds:key_canis_minor")),
                "silver keys don't open it");
        assertEquals(4, GateRitualRules.goldKey(List.of("arcaneguilds:key_lyra", "arcaneguilds:key_leo")));
        assertEquals("the Lion", GateRitualRules.gateName(4));
        assertTrue(GateRitualRules.progressLine(4, 50).startsWith("Opening the gate of the Lion ■■■■■□"));
    }

    @Test
    void refusals() {
        assertEquals(SpiritRules.CLOSED, GateRitualRules.refusal(SpiritRules.CLOSED, false, 4, false, 0, 0), "entry rules first");
        assertNull(GateRitualRules.refusal(null, true, -1, false, 0, 0), "staff need no key");
        assertEquals(GateRitualRules.NO_KEY, GateRitualRules.refusal(null, false, -1, false, 0, 0));
        assertEquals(GateRitualRules.BUSY, GateRitualRules.refusal(null, false, 4, true, 0, 0));
        assertTrue(GateRitualRules.refusal(null, false, 4, false, 100, 140).contains("2 s"), "a cooldown");
        assertNull(GateRitualRules.refusal(null, false, 4, false, 140, 140));
    }

    @Test
    void theCircleAndItsGuests() {
        assertTrue(GateRitualRules.holds(1, 0));
        assertFalse(GateRitualRules.holds(1.2, .5));
        assertTrue(GateRitualRules.inCircle(3, 0, 1));
        assertFalse(GateRitualRules.inCircle(3, 3, 1), "not a floor above");
        assertFalse(GateRitualRules.inCircle(4, 0, 0));
        var near = List.of(new GateRitualRules.Near(0, 3), new GateRitualRules.Near(1, 1), new GateRitualRules.Near(2, 2),
                new GateRitualRules.Near(3, .5), new GateRitualRules.Near(4, 2.5), new GateRitualRules.Near(5, 3.2));
        assertEquals(List.of(3, 1, 2, 4), GateRitualRules.guests(near), "the nearest four");
        assertEquals(List.of(), GateRitualRules.guests(List.of()));
    }

    @Test
    void theGateBlock() {
        assertEquals(GateRitualRules.SEALED, GateRitualRules.gateRefusal(SpiritRules.NOT_CELESTIAL, false, false, -1, false),
                "the gate is sealed to everyone but Celestial mages");
        assertEquals(SpiritRules.CLOSED, GateRitualRules.gateRefusal(SpiritRules.CLOSED, false, true, 4, false));
        assertEquals(GateRitualRules.NO_KEY, GateRitualRules.gateRefusal(null, false, true, -1, false));
        assertNull(GateRitualRules.gateRefusal(null, false, true, 4, false), "no cooldown at a gate block");
        assertNull(GateRitualRules.gateRefusal(null, true, false, -1, false), "staff");
        assertTrue(GateRitualRules.GATE_CHANNEL_TICKS < GateRitualRules.CHANNEL_TICKS);
        assertTrue(GateRitualRules.holds(3, 0, true) && !GateRitualRules.holds(3, 0, false), "free to move in the circle at a gate");
        assertTrue(GateRitualRules.progressLine(4, 30, 60).contains("■■■■■□"));
    }
}
