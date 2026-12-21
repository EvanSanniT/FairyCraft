package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.kit.KnownFxPresets;
import com.arcaneguilds.magic.kit.Part8Presets;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Part8RulesTest {
    @Test void additionsAreLearnableAndRespectFloors() {
        var catalog = MagicKits.bundled();
        var titles = new HashSet<String>();
        int added = 0;
        for (var school : catalog.schools().values()) {
            assertTrue(new HashSet<>(school.poolMoves()).size() >= 30, school.id());
            var ladder = PoolLadder.laddered(school);
            int count = 0;
            for (var id : ladder) {
                if (!Part8Presets.IDS.contains(id)) continue;
                var move = catalog.move(id);
                assertEquals(id, move.fx().preset());
                assertTrue(KnownFxPresets.isKnown(id));
                assertTrue(titles.add(move.title()));
                assertTrue(move.cooldownTicks() >= FairFights.roleCooldownFloor(move), id);
                assertTrue(move.cooldownTicks() >= FairFights.holdTicks(move) * 3, id);
                if (!id.startsWith("arcaneguilds:pool_p8_")) continue;
                assertNotNull(PoolLadder.stepFor(school, id));
                assertTrue(ItemFinds.groups().containsKey(move.behavior().text("scroll_chest", "")), id);
                count++;
            }
            if (count > 0) {
                assertEquals(12, count);
                assertEquals(30, ladder.size());
            }
            added += count;
        }
        assertEquals(60, added);
        assertEquals(86, titles.size());
    }
}
