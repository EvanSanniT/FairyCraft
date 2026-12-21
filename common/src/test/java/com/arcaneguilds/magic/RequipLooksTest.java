package com.arcaneguilds.magic;

import com.arcaneguilds.magic.client.fx.RequipShapes;
import com.arcaneguilds.magic.kit.KnownFxPresets;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RequipLooksTest {
    @Test
    void everyRequipSpellHasItsOwnUniquePreset() {
        var catalog = MagicKits.bundled();
        Set<String> seenPresets = new HashSet<>();
        int count = 0;
        for (var m : catalog.moves().values()) {
            if (!"arcaneguilds:sword_magic".equals(m.school())) continue;
            count++;
            assertEquals(m.id(), m.fx().preset(),
                    m.id() + " must use its own preset id (no borrowed look)");
            assertTrue(KnownFxPresets.isKnown(m.fx().preset()),
                    m.id() + " preset must be registered in KnownFxPresets");
            assertTrue(RequipShapes.SPECS.containsKey(m.id()),
                    m.id() + " must have a unique entry in RequipShapes.SPECS");
            assertTrue(seenPresets.add(m.fx().preset()),
                    m.id() + " duplicates preset " + m.fx().preset());
        }
        assertEquals(76, count, "Expected all 76 sword_magic moves");
        assertEquals(count, RequipShapes.SPECS.size(), "RequipShapes must match sword_magic move count");
    }
}
