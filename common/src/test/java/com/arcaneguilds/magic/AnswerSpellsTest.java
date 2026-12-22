package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.Fighter;
import com.arcaneguilds.magic.balance.SparringSim;
import com.arcaneguilds.magic.kit.KnownFxPresets;
import com.arcaneguilds.magic.progress.MageRank;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Power balance step B4: a school whose element a Slayer eats still has spells that hurt it. */
class AnswerSpellsTest {
    private static final Map<String, List<String>> EATEN_BY = Map.of(
            "wind", List.of("sky_dragon_slayer", "sky_god_slayer"),
            "fire", List.of("fire_dragon_slayer", "fire_god_slayer"),
            "lightning", List.of("lightning_dragon_slayer", "lightning_god_slayer"),
            "ice_make", List.of("ice_devil_slayer"),
            "script_magic", List.of("shadow_dragon_slayer"),
            "seith_magic", List.of("shadow_dragon_slayer"));

    @Test
    void eachHasThreeThatNoMatchingSlayerEatsAtRanksCToA() {
        var catalog = MagicKits.bundled();
        EATEN_BY.forEach((name, slayers) -> {
            var school = catalog.schools().get("arcaneguilds:" + name);
            var answers = school.poolMoves().stream().map(catalog::move)
                    .filter(m -> m.behavior().flag("ladder_extra", false)).toList();
            assertEquals(3, answers.size(), name);
            assertEquals(List.of(MageRank.C, MageRank.B, MageRank.A),
                    answers.stream().map(m -> PoolLadder.stepFor(school, m.id()).rank()).toList(), name);
            for (var m : answers) {
                assertTrue(m.damage() > 0, m.id());
                assertTrue(KnownFxPresets.isKnown(m.fx().preset()), m.id());
                assertTrue(ItemFinds.groups().containsKey(m.behavior().text("scroll_chest", "")), m.id());
                for (String slayer : slayers)
                    assertFalse(catalog.schools().get("arcaneguilds:" + slayer).lost().elements().contains(m.element()),
                            slayer + " eats " + m.id());
            }
        });
    }

    @Test
    void theyGiveARealChanceAgainstTheSlayer() {
        var catalog = MagicKits.bundled();
        var at = Fighter.Setup.at(50);
        EATEN_BY.forEach((name, slayers) -> {
            for (String slayer : slayers) {
                double wins = SparringSim.winRate(catalog, catalog.schools().get("arcaneguilds:" + name), at,
                        catalog.schools().get("arcaneguilds:" + slayer), at, 600);
                assertTrue(wins > 0.2, name + " wins only " + wins + " against " + slayer);
            }
        });
    }
}
