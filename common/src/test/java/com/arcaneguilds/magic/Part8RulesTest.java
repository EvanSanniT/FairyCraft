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
            var jobs = new HashSet<String>();
            for (String id : school.poolMoves()) {
                var move = catalog.move(id);
                if (!Part8Presets.IDS.contains(id)) continue;
                assertFalse(school.id().contains("slayer"));
                assertEquals(id, move.fx().preset());
                String job = move.behavior().text("technique", "");
                if (!job.isEmpty() && !id.startsWith("arcaneguilds:pool_p8_")) {
                    assertTrue(jobs.add(move.behavior().type() + "/" + move.shape() + "/" + job), id);
                }
            }
            for (var id : ladder) {
                if (!Part8Presets.IDS.contains(id)) continue;
                var move = catalog.move(id);
                assertEquals(id, move.fx().preset());
                assertTrue(KnownFxPresets.isKnown(id));
                assertTrue(titles.add(move.title()));
                if (!id.startsWith("arcaneguilds:pool_p8_")) continue;
                assertTrue(move.cooldownTicks() >= FairFights.roleCooldownFloor(move), id);
                assertTrue(move.cooldownTicks() >= FairFights.holdTicks(move) * 3, id);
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
        assertEquals(553, Part8Presets.IDS.size());
    }
}
