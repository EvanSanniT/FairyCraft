package com.arcaneguilds.pet;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PetRulesTest {
    @Test
    void aPetHidesAtOnceAndComesBackThreeSecondsAfterTheFighting() {
        var h = new PetRules.Hiding();
        assertFalse(h.hidden(false, 0));
        assertTrue(h.hidden(true, 10));
        assertTrue(h.hidden(true, 500));
        assertTrue(h.hidden(false, 501));
        assertTrue(h.hidden(false, 559));
        assertFalse(h.hidden(false, 560));
        assertEquals(60, PetRules.BACK_TICKS);
    }

    /** Along a border: in and out every second must not make it flicker. */
    @Test
    void walkingAlongABorderKeepsItHidden() {
        var h = new PetRules.Hiding();
        h.hidden(true, 0);
        for (int t = 1; t < 400; t++) assertTrue(h.hidden(t / 20 % 2 == 0, t), "tick " + t);
    }

    @Test
    void namesAreSafeToShow() {
        assertEquals("Biscuit", PetRules.cleanName("  Biscuit "));
        assertEquals("Mr. O'Fluff-2", PetRules.cleanName("Mr.  O'Fluff-2"));
        assertEquals("4cRed", PetRules.cleanName("§4§cRed"));
        assertEquals("Émile", PetRules.cleanName("Émile\n"));
        assertEquals("", PetRules.cleanName("12 34"));
        assertEquals("", PetRules.cleanName("★|"));
        assertEquals(PetRules.MAX_NAME, PetRules.cleanName("a".repeat(99)).length());
    }

    @Test
    void everyPetIsFoundByItsId() {
        assertEquals(16, PetKind.values().length);
        for (var k : PetKind.values()) assertSame(k, PetKind.of(k.id()));
        assertNull(PetKind.of(""));
        assertNull(PetKind.of("dragon"));
    }
}
