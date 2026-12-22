package com.arcaneguilds.magic;

import com.arcaneguilds.magic.client.fx.BeastShapes;
import com.arcaneguilds.magic.kit.KnownFxPresets;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BeastLooksTest {
    @Test
    void everyBeastSpellHasItsOwnUniquePreset() {
        var catalog = MagicKits.bundled();
        Set<String> seenPresets = new HashSet<>();
        int count = 0;
        for (var m : catalog.moves().values()) {
            if (!"arcaneguilds:beast".equals(m.school())) continue;
            count++;
            assertEquals(m.id(), m.fx().preset(),
                    m.id() + " must use its own preset id (no borrowed look)");
            assertTrue(KnownFxPresets.isKnown(m.fx().preset()),
                    m.id() + " preset must be registered in KnownFxPresets");
            assertTrue(BeastShapes.SPECS.containsKey(m.id()),
                    m.id() + " must have a unique entry in BeastShapes.SPECS");
            assertTrue(seenPresets.add(m.fx().preset()),
                    m.id() + " duplicates preset " + m.fx().preset());
        }
        assertEquals(147, count, "Expected all 147 beast moves");
        assertEquals(count, BeastShapes.SPECS.size(), "BeastShapes must match beast move count");
    }
}
