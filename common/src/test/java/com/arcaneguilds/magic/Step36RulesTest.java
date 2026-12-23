package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.BalanceBands;
import com.arcaneguilds.magic.balance.BalanceReport;
import com.arcaneguilds.magic.balance.SpellReach;
import com.arcaneguilds.magic.kit.KitRules;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class Step36RulesTest {
    private static final Map<String, School> WAVE = Map.of(
            "crash_tome", School.CRASH, "memory_make_tome", School.MEMORY_MAKE,
            "arc_of_time_tome", School.ARC_OF_TIME, "arc_of_embodiment_tome", School.ARC_OF_EMBODIMENT);

    @Test
    void schoolsAreLostOnlyAndUseExistingTrialSources() {
        var catalog = MagicKits.bundled();
        for (var entry : WAVE.entrySet()) {
            var school = entry.getValue();
            var kit = catalog.enabled().get(school.id);
            assertNotNull(kit, school.id);
            assertTrue(school.lostMagic && kit.lostMagic() && !kit.wip());
            assertEquals(2, kit.starterMoves().size());
            assertEquals(18, PoolLadder.laddered(kit).size(), "2 original pool moves and 8 from each wave");
            assertEquals(List.of(), KitRules.validate(kit, catalog.moves()));
            var teacher = LostSources.get(entry.getKey());
            assertNotNull(teacher);
            assertSame(school, teacher.school());
            assertEquals("tome", teacher.kind());
            assertEquals(Set.of("tome"), teacher.routes().keySet());
            for (var id : kit.starterMoves()) {
                assertTrue(catalog.move(id).cooldownTicks() <= 20, id);
            }
        }
    }

    @Test
    void allSchoolMovesUseInheritedPowerBandsAndReachCaps() throws IOException {
        var catalog = MagicKits.bundled();
        var bands = BalanceBands.bundled();
        var rows = BalanceReport.rows(catalog, bands).stream()
                .filter(row -> WAVE.values().stream().anyMatch(school -> school.id.equals(row.school())))
                .filter(row -> !row.tier().startsWith("item_")).toList();  // step 4.9 item spells use the item bands
        assertEquals(24 + 64, rows.size(), "plus 8 moves per school from each pool wave");
        for (var row : rows) {
            assertTrue(row.tier().equals("lost_starter") || row.tier().equals("lost_pool"));
            assertNotNull(bands.band(row.key()), "Dedicated Lost Magic band missing for " + row.key());
            assertEquals(bands.band(row.key()), row.band());
            // Evan settled Second Origin Release himself (20 s, +50%, 90 s cooldown), so it is on the ignore list.
            if (!bands.ignore().contains(row.move()))
                assertTrue(row.band().contains(row.score()), () -> row.move() + " " + row.tooltip());
            var move = catalog.move(row.move());
            assertTrue(move.range() <= SpellReach.maxReach(move), row.move());
        }
        System.out.print(BalanceReport.csv(rows));
    }

}
