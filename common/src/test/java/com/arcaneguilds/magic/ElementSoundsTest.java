package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.ElementSounds;
import com.arcaneguilds.magic.kit.Elements;
import com.arcaneguilds.magic.kit.MoveShape;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

/** Phase 4 Part 10: every element has its own sound, so no spell is silent. */
class ElementSoundsTest {
    @Test
    void everyElementHasItsOwnPalette() {
        var releases = new HashSet<String>();
        for (String e : Elements.VALID_ELEMENTS) {
            if (e.equals("none")) continue;
            assertTrue(ElementSounds.PALETTES.containsKey(e), "No sound palette for " + e);
            assertTrue(releases.add(ElementSounds.palette(e).release()), e + " shares its cast sound");
        }
    }

    @Test
    void everySpellMakesASoundWhenItGoesOff() {
        var silent = new ArrayList<String>();
        for (var m : MagicKits.bundled().moves().values())
            if (ElementSounds.spec(m.element(), m.shape(), ElementSounds.Beat.RELEASE).isBlank()) silent.add(m.id());
        assertTrue(silent.isEmpty(), () -> "Silent spells: " + silent);
    }

    @Test
    void guardsSoundLikeGuardsAndRainsComeInTwoWaves() {
        String shield = ElementSounds.spec("ice", MoveShape.SHIELD, ElementSounds.Beat.RELEASE);
        assertEquals(ElementSounds.palette("ice").guard(), shield);
        assertEquals("", ElementSounds.spec("ice", MoveShape.SHIELD, ElementSounds.Beat.IMPACT));
        String rain = ElementSounds.spec("fire", MoveShape.RAIN, ElementSounds.Beat.RELEASE);
        assertTrue(rain.contains("~3"), rain);
        assertTrue(rain.matches("[a-z0-9_.@*~+]+"), rain);
    }

    @Test
    void layerSpecsOnlyUseKnownTokens() {
        for (String id : ElementSounds.eventIds()) assertTrue(id.matches("[a-z0-9_.]+"), id);
    }
}
