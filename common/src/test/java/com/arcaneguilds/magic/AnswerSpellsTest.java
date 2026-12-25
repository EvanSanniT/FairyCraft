package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.balance.Fighter;
import com.arcaneguilds.magic.balance.SparringSim;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.KnownFxPresets;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;
import com.arcaneguilds.magic.progress.MageRank;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
            if (school.itemsOnly()) {   // the answers sit on the items: every one of them has some, open by item level 3
                for (var item : school.arsenal())
                    assertTrue(com.arcaneguilds.magic.ItemKits.spells(catalog, item).subList(0, 4).stream().anyMatch(m -> m.damage() > 0
                            && slayers.stream().noneMatch(s -> catalog.schools().get("arcaneguilds:" + s).lost().elements()
                                    .contains(m.element()))), item.id());
                return;
            }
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

    /** Evan, Dec 22 2026: a Slayer always has the higher win rate against mages of the element it eats, as in the show. */
    @Test
    void everySlayerBeatsMagesOfTheElementItEats() {
        var catalog = MagicKits.bundled();
        int pairs = 0;
        for (var slayer : catalog.schools().values()) {
            if (slayer.lost() == null || !slayer.lost().slayer()) continue;
            for (var prey : catalog.schools().values()) {
                if (prey.lostMagic() || !slayer.lost().elements().contains(mainElement(catalog, prey))) continue;
                pairs++;
                for (int prestige : new int[]{0, 1, 2, 3}) for (int level : new int[]{1, 50, 100}) {
                    var at = Fighter.Setup.at(level).withPrestige(prestige);
                    double wins = SparringSim.winRate(catalog, prey, at, slayer, at, 600);
                    assertTrue(wins < 0.48, prey.id() + " wins " + wins + " against " + slayer.id() + " at Level " + level
                            + ", Prestige " + prestige);
                }
            }
        }
        assertTrue(pairs >= 11, "only " + pairs + " pairs");   // Card Magic left: its plain cards cut, only its fire cards burn
    }

    @Test
    void theEdgeWorksBothWaysAndOnlyForThatPair() {
        String god = "arcaneguilds:sky_god_slayer", wind = "arcaneguilds:wind";
        assertTrue(FairFights.slayerEdge(god, wind) > 1);
        assertEquals(1, FairFights.slayerEdge(god, wind) * FairFights.slayerEdge(wind, god), 1e-9);
        assertEquals(1, FairFights.slayerEdge(god, "arcaneguilds:water"));
        assertEquals(1, FairFights.slayerEdge(null, wind));
        String white = "arcaneguilds:white_dragon_slayer", stars = "arcaneguilds:celestial_spirit";
        assertTrue(FairFights.slayerEdge(white, stars, true, 1) > FairFights.slayerEdge(white, stars, true, 50));
        assertEquals(1, FairFights.slayerEdge(white, stars, true, 100), 1e-9, "this pair's edge fades by Level 100");
        assertEquals(FairFights.slayerEdge(god, wind, true, 1), FairFights.slayerEdge(god, wind, true, 100), "others keep theirs");
    }

    private static String mainElement(KitCatalog catalog, SchoolDef school) {
        return Stream.concat(school.starterMoves().stream(), school.poolMoves().stream()).map(catalog::move)
                .filter(m -> m != null && m.damage() > 0)
                .collect(Collectors.groupingBy(MoveDef::element, Collectors.counting()))
                .entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }
}
