package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.BalanceBands;
import com.arcaneguilds.magic.balance.BalanceReport;
import com.arcaneguilds.magic.balance.SpellReach;
import com.arcaneguilds.magic.kit.KitRules;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class Step34RulesTest {
    private static final Map<String, School> WAVE = Map.of(
            "white_dragon", School.WHITE_DRAGON_SLAYER,
            "shadow_dragon", School.SHADOW_DRAGON_SLAYER,
            "poison_dragon", School.POISON_DRAGON_SLAYER);

    @Test
    void schoolsAreLostOnlyAndUseExistingDragonSources() {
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
            assertEquals("dragon", teacher.kind());
            assertEquals(Set.of("first_gen", "third_gen"), teacher.routes().keySet());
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
        assertEquals(18 + 4 + 48, rows.size(), "plus 4 White Shadow mode spells (step 4.2) and 8 moves per school from each pool wave");
        for (var row : rows) {
            assertTrue(row.tier().equals("lost_starter") || row.tier().equals("lost_pool"));
            assertNotNull(bands.band(row.key()), "Dedicated Lost Magic band missing for " + row.key());
            assertEquals(bands.band(row.key()), row.band());
            assertTrue(row.band().contains(row.score()), () -> row.move() + " " + row.tooltip());
            var move = catalog.move(row.move());
            assertTrue(move.range() <= SpellReach.maxReach(move), row.move());
        }
        System.out.print(BalanceReport.csv(rows));
    }

    @Test
    void theRoarsAndShadowBlinkUseTheirDesignedBehavior() {
        var catalog = MagicKits.bundled();
        assertEquals(KnownBehaviors.LANE, catalog.move("arcaneguilds:white_dragons_roar").behavior().type());
        for (var id : List.of("shadow_dragons_roar", "poison_dragons_roar")) {
            var roar = catalog.move("arcaneguilds:" + id);
            assertEquals(KnownBehaviors.CONE, roar.behavior().type());
            assertTrue(roar.behavior().flag("clash_roar", false));
            assertEquals("arcaneguilds:dragon_roar", roar.fx().preset());
        }
        var blink = catalog.move("arcaneguilds:shadow_step");
        assertEquals(KnownBehaviors.BLINK, blink.behavior().type());
        assertFalse(blink.behavior().flag("swap_ally", true));
        assertEquals(0, blink.damage());
    }
}
