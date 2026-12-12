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

class Step35RulesTest {
    private static final Map<String, School> WAVE = Map.of(
            "ice_devil_mirror", School.ICE_DEVIL_SLAYER,
            "sky_god_shrine", School.SKY_GOD_SLAYER,
            "lightning_god_shrine", School.LIGHTNING_GOD_SLAYER,
            "fire_god_shrine", School.FIRE_GOD_SLAYER);

    @Test
    void schoolsAreLostOnlyAndUseExistingTrialSources() {
        var catalog = MagicKits.bundled();
        for (var entry : WAVE.entrySet()) {
            var school = entry.getValue();
            var kit = catalog.enabled().get(school.id);
            assertNotNull(kit, school.id);
            assertTrue(school.lostMagic && kit.lostMagic() && !kit.wip());
            assertEquals(2, kit.starterMoves().size());
            assertEquals(2, kit.poolMoves().size());
            assertEquals(List.of(), KitRules.validate(kit, catalog.moves()));
            var teacher = LostSources.get(entry.getKey());
            assertNotNull(teacher);
            assertSame(school, teacher.school());
            if (school == School.ICE_DEVIL_SLAYER) {
                assertEquals("mirror", teacher.kind());
                assertEquals("tartaros_reached", teacher.locked());
                assertEquals(Set.of("mirror"), teacher.routes().keySet());
            } else {
                assertEquals("shrine", teacher.kind());
            }
            for (var id : kit.starterMoves()) {
                assertTrue(catalog.move(id).cooldownTicks() <= 20, id);
            }
        }
    }

    @Test
    void allSixteenMovesUseInheritedPowerBandsAndReachCaps() throws IOException {
        var catalog = MagicKits.bundled();
        var bands = BalanceBands.bundled();
        var rows = BalanceReport.rows(catalog, bands).stream()
                .filter(row -> WAVE.values().stream().anyMatch(school -> school.id.equals(row.school()))).toList();
        assertEquals(16, rows.size());
        for (var row : rows) {
            assertTrue(row.tier().equals("lost_starter") || row.tier().equals("lost_pool"));
            assertEquals(bands.band(row.tier().substring(5), row.kind()), row.band());
            assertNotNull(row.band());
            assertTrue(row.band().contains(row.score()), () -> row.move() + " " + row.tooltip());
            var move = catalog.move(row.move());
            assertTrue(move.range() <= SpellReach.maxReach(move), row.move());
        }
        System.out.print(BalanceReport.csv(rows));
    }

    @Test
    void slayerBreathsUseTheClashCone() {
        var catalog = MagicKits.bundled();
        for (var id : List.of("ice_devils_rage", "sky_gods_bellow", "lightning_gods_bellow", "fire_gods_bellow")) {
            var breath = catalog.move("arcaneguilds:" + id);
            assertEquals(KnownBehaviors.CONE, breath.behavior().type());
            assertTrue(breath.behavior().flag("clash_roar", false));
            assertEquals("arcaneguilds:dragon_roar", breath.fx().preset());
        }
    }
}
