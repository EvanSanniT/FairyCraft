package com.arcaneguilds.magic;

import com.arcaneguilds.magic.client.fx.SpellMotions;
import com.arcaneguilds.magic.kit.KnownFxPresets;
import com.arcaneguilds.magic.kit.SoulLookTable;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Phase 4 Part 7: every listed Animal Soul and Demon spell draws its own look, unlike any other in its school. */
class SoulLooksTest {
    @Test
    void everyListedSpellDrawsItsOwnLook() {
        var catalog = MagicKits.bundled();
        var seen = new HashSet<Object>();
        for (var l : SoulLookTable.LOOKS.values()) {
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
        assertEquals(211, SoulLookTable.LOOKS.size());
    }

    @Test
    void noTwoSpellsShareAPreset() {
        var presets = new HashSet<String>();
        for (var move : MagicKits.bundled().moves().values()) {
            String preset = move.fx().preset();
            if (!List.of("arcaneguilds:animal_soul", "arcaneguilds:demon").contains(move.school())
                    || preset.contains(":dodge_") || move.behavior().type().endsWith(":form")) continue;
            assertTrue(presets.add(preset), move.id() + " borrows " + preset);
        }
    }
}
