package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.KnownFxPresets;
import com.arcaneguilds.magic.kit.PoolLooks412;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.quest.QuestCatalog;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class Step412RulesTest {
    @Test
    void everySchoolAddsEightMovesWithOwnLooksAndFixedSources() {
        var catalog = MagicKits.bundled();
        var quests = QuestCatalog.bundled();
        var chestGroups = ItemFinds.groups().keySet();
        var ids = new HashSet<String>();
        var titles = new HashSet<String>();
        assertEquals(1859 + 18, catalog.moves().size());

        for (var school : catalog.schools().values()) {
            boolean items = school.itemsOnly();   // Holder items: no ladder, the item opens its spells
            var pool = items ? school.poolMoves() : PoolLadder.laddered(school);
            var wave = pool.stream().map(catalog::move).filter(move -> move.behavior().flag("step412", false)).toList();
            assertEquals(8, wave.size(), school.id());
            int original = switch (school.id()) {
                case "arcaneguilds:fire" -> 11;
                case "arcaneguilds:demon" -> 9;
                default -> 10;
            };
            int additions = switch (school.id()) {
                case "arcaneguilds:ice_make", "arcaneguilds:sword_magic", "arcaneguilds:card_magic",
                     "arcaneguilds:guns_magic", "arcaneguilds:celestial_spirit" -> 12;
                default -> 0;
            };
            int answers = switch (school.id()) {   // power balance step B4
                case "arcaneguilds:wind", "arcaneguilds:fire", "arcaneguilds:lightning", "arcaneguilds:ice_make",
                     "arcaneguilds:script_magic", "arcaneguilds:seith_magic" -> 3;
                default -> 0;
            };
            assertEquals(original + 8 + additions + answers, pool.size(), school.id());
            var foci = School.find(school.id()).foci();
            int prestigeMoves = 0;
            int sMoves = 0;
            var routes = new HashSet<String>();
            for (var move : wave) {
                String id = move.id();
                assertTrue(ids.add(id), id);
                assertTrue(titles.add(move.title()), move.title());
                assertEquals(id, move.fx().preset());
                assertTrue(KnownFxPresets.isKnown(PoolLooks412.BASE.get(id)), id + " borrows a known look");
                assertEquals(items, move.behavior().flag("item", false));
                assertEquals(items, move.behavior().flag("form_only", false));
                assertTrue(foci.containsAll(move.focusPaths()), id + " can use its school's registered focus");

                var step = PoolLadder.stepFor(school, id);
                if (items) assertEquals(null, step, id);
                else if (step.prestige() > 0) prestigeMoves++;
                else if (step.rank() == MageRank.S) sMoves++;
                else assertTrue(Set.of(MageRank.B, MageRank.A).contains(step.rank()), id);

                var quest = move.behavior().text("scroll_quest", "");
                var chest = move.behavior().text("scroll_chest", "");
                assertNotEquals(quest.isEmpty(), chest.isEmpty(), id + " has one source");
                if (quest.isEmpty()) {
                    assertTrue(chestGroups.contains(chest), id);
                    routes.add("world");
                } else {
                    var objective = quests.quest(quest);
                    assertNotNull(objective, quest);
                    var kind = quests.chapter(objective.chapter()).kind();
                    routes.add(kind == QuestCatalog.Kind.STORY ? "story" : "other");
                }
            }
            assertEquals(items ? 0 : 1, prestigeMoves, school.id());
            assertEquals(items ? 0 : 2, sMoves, school.id());
            assertEquals(Set.of("story", "other", "world"), routes, school.id());
        }
        assertEquals(304, ids.size());
        assertEquals(ids, PoolLooks412.BASE.keySet());
        var heavenlyBody = catalog.schools().get(School.HEAVENLY_BODY.id);
        assertEquals(new PoolLadder.Step(MageRank.S, 5),
                PoolLadder.stepFor(heavenlyBody, "arcaneguilds:pool_b_heavenly_body_sema"));
    }
}
