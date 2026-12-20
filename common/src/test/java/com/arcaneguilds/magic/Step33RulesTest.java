package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.BalanceBands;
import com.arcaneguilds.magic.balance.BalanceReport;
import com.arcaneguilds.magic.balance.PowerScore;
import com.arcaneguilds.magic.kit.KitRules;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class Step33RulesTest {
    private static final List<School> WAVE = List.of(School.FIRE_DRAGON_SLAYER, School.IRON_DRAGON_SLAYER,
            School.SKY_DRAGON_SLAYER, School.LIGHTNING_DRAGON_SLAYER);

    @Test
    void publishedSlayersUseTheirInheritedAttackAndDefenseBands() throws IOException {
        var catalog = MagicKits.bundled();
        var bands = BalanceBands.bundled();
        var schools = WAVE.stream().map(school -> school.id).collect(Collectors.toSet());
        var rows = BalanceReport.rows(catalog, bands).stream().filter(row -> schools.contains(row.school()))
                .filter(row -> !row.tier().startsWith("item_")).toList();  // step 4.9 item spells use the item bands
        assertEquals(24 + 8 + 64, rows.size(), "6 moves per Slayer + 4 Lightning Flame and 4 Iron Shadow mode spells (step 4.2) + 8 moves per school from each pool wave");
        for (School school : WAVE) {
            var def = catalog.enabled().get(school.id);
            assertNotNull(def, school.id);
            assertTrue(def.lostMagic() && !def.wip());
            assertEquals(List.of(), KitRules.validate(def, catalog.moves()));
        }
        for (var row : rows) {
            assertTrue(row.tier().equals("lost_starter") || row.tier().equals("lost_pool"));
            assertNotNull(bands.band(row.key()), "Dedicated Lost Magic band missing for " + row.key());
            assertEquals(bands.band(row.key()), row.band());
            assertTrue(row.band().contains(row.score()), () -> row.move() + " " + row.tooltip());
        }
        System.out.print(BalanceReport.csv(rows));
    }

    @Test
    void allThreeWaveOneRoarsOptIntoClashesAndOnlyLightningStuns() {
        var moves = MagicKits.bundled().moves();
        var schools = WAVE.stream().map(s -> s.id).collect(Collectors.toSet());
        var roars = moves.values().stream()
                .filter(m -> schools.contains(m.school()) && m.behavior().flag("clash_roar", false)).toList();
        assertEquals(Set.of("fire", "iron", "lightning"), roars.stream().map(MoveDef::element).collect(Collectors.toSet()));
        for (var roar : roars) {
            assertEquals(KnownBehaviors.CONE, roar.behavior().type());
            assertEquals("arcaneguilds:dragon_roar", roar.fx().preset());
            assertEquals(roar.element().equals("lightning") ? 10 : 0, roar.behavior().integer("stun_ticks", 0));
            assertEquals(PowerScore.Kind.ATTACK, PowerScore.kind(roar));
        }
    }
}
