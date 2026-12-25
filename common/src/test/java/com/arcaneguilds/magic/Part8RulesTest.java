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
            long spells = school.itemsOnly()
                    ? school.arsenal().stream().mapToLong(e -> ItemKits.spells(catalog, e).size()).sum()
                    : school.poolMoves().stream().distinct().count();
            assertTrue(spells >= 30, school.id());
            // A magic whose spells sit on its items has no ladder: weapon levels and scrolls open them (HolderItemsTest).
            boolean items = school.itemsOnly();
            var ladder = items ? school.poolMoves() : PoolLadder.laddered(school);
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
                if (!items) assertNotNull(PoolLadder.stepFor(school, id));
                assertTrue(ItemFinds.groups().containsKey(move.behavior().text("scroll_chest", "")), id);
                count++;
            }
            if (count > 0) {
                assertEquals(12, count);
                assertEquals(30, ladder.stream().filter(id -> !catalog.move(id).behavior().flag("ladder_extra", false)).count());
            }
            added += count;
        }
        assertEquals(60, added);
        assertEquals(553, Part8Presets.IDS.size());
    }

    /** The client builds Part 8 looks before the catalog loads, so the generated look data must match the moves. */
    @org.junit.jupiter.api.Test
    void part8LookDataMatchesTheMoves() {
        var moves = MagicKits.bundled().moves();
        var wrong = new java.util.ArrayList<String>();
        for (var e : com.arcaneguilds.magic.kit.Part8Presets.LOOKS.entrySet()) {
            var m = moves.get(e.getKey());
            var look = e.getValue();
            if (m == null) { wrong.add(e.getKey() + " has no move"); continue; }
            if (!m.school().equals("arcaneguilds:" + look.school())
                    || !m.shape().name().equalsIgnoreCase(look.shape())
                    || !m.behavior().text("technique", "").equals(look.technique()))
                wrong.add(e.getKey());
        }
        org.junit.jupiter.api.Assertions.assertTrue(wrong.isEmpty(),
                () -> "Rerun tools/data/pools_p8.py, Part8Presets is stale for: " + wrong);
    }
}
