package com.arcaneguilds.magic;

import com.arcaneguilds.magic.client.fx.SlayerMotions;
import com.arcaneguilds.magic.kit.KnownFxPresets;
import com.arcaneguilds.magic.kit.SlayerLookTable;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Phase 4 Part 7: no Slayer spell draws another spell's look, and no two in a school draw the same one. */
class SlayerLooksTest {
    /** Shared on purpose: the canon Roars and the dodge steps every school has. */
    private static boolean shared(String preset) {
        return preset.equals("arcaneguilds:dragon_roar") || preset.startsWith("arcaneguilds:dodge_");
    }

    @Test
    void everyListedSpellDrawsItsOwnLook() {
        var catalog = MagicKits.bundled();
        for (var look : SlayerLookTable.LOOKS.values()) {
            var move = catalog.move(look.id());
            assertNotNull(move, look.id());
            assertEquals(look.school(), move.school(), look.id());
            assertEquals(look.id(), move.fx().preset(), look.id());
            assertTrue(KnownFxPresets.isKnown(look.id()), look.id());
            assertTrue(SlayerMotions.GROUND.contains(look.kind()) ^ SlayerMotions.FORWARD.contains(look.kind()),
                    look.id() + " uses unknown motion " + look.kind());
        }
        assertEquals(319, SlayerLookTable.LOOKS.size());
    }

    @Test
    void noTwoSpellsOfASchoolLookTheSame() {
        var seen = new HashSet<Object>();
        for (var l : SlayerLookTable.LOOKS.values())
            assertTrue(seen.add(List.of(l.school(), l.kind(), l.count(), l.scale(), l.angle(), l.variant(), l.style())),
                    l.id() + " repeats another look");
        var presets = new HashSet<String>();
        for (var move : MagicKits.bundled().moves().values()) {
            if (!move.school().endsWith("_slayer") || shared(move.fx().preset())) continue;
            assertTrue(presets.add(move.fx().preset()), move.id() + " borrows " + move.fx().preset());
        }
    }
}
