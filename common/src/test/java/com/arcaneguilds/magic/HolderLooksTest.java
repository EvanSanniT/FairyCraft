package com.arcaneguilds.magic;

import com.arcaneguilds.magic.client.fx.SpellMotions;
import com.arcaneguilds.magic.kit.KnownFxPresets;
import com.arcaneguilds.magic.kit.HolderLookTable;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Phase 4 Part 7: every listed Celestial Spirit, Card and Guns spell draws its own look, unlike any other in its school. */
class HolderLooksTest {
    @Test
    void everyListedSpellDrawsItsOwnLook() {
        var catalog = MagicKits.bundled();
        var seen = new HashSet<Object>();
        for (var l : HolderLookTable.LOOKS.values()) {
            var move = catalog.move(l.id());
            assertNotNull(move, l.id());
            assertEquals(l.school(), move.school(), l.id());
            assertEquals(l.id(), move.fx().preset(), l.id());
            assertTrue(KnownFxPresets.isKnown(l.id()), l.id());
            assertTrue(SpellMotions.GROUND.contains(l.kind()) ^ SpellMotions.FORWARD.contains(l.kind()),
                    l.id() + " uses unknown motion " + l.kind());
            assertTrue(seen.add(List.of(l.school(), l.kind(), l.count(), l.scale(), l.angle(), l.variant(), l.style())),
                    l.id() + " repeats another look");
        }
        assertEquals(232, HolderLookTable.LOOKS.size());
    }
}
