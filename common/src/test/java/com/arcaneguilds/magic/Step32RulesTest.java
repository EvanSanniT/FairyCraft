package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Step 3.2: every Lost Magic has a source, the trial data is sane, and the loot points at real items. */
class Step32RulesTest {
    private static final List<String> STEP_TYPES = List.of("train", "kill_tag", "kill_strong", "bring_item", "survive_element",
            "receive_lacrima", "duel", "mirror_duel", "read_tome");

    @Test void everyLostMagicHasASourceAndEveryRouteCanEndInAnOffer() {
        var sources = LostSources.all();
        assertEquals(15, sources.size());
        var covered = new HashSet<School>();
        for (var s : sources.values()) {
            var school = s.school();
            assertNotNull(school, s.id());
            assertTrue(school.lostMagic, s.id());
            covered.add(school);
            var rules = MagicKits.bundled().schools().get(school.id).lost();
            assertFalse(s.routes().isEmpty(), s.id());
            for (var r : s.routes().values()) {
                assertTrue(rules.acceptsGeneration(r.generation()), s.id() + " " + r.id());
                assertFalse(r.steps().isEmpty());
                for (var step : r.steps()) {
                    assertTrue(STEP_TYPES.contains(step.type()), step.type());
                    assertTrue(step.count() > 0);
                }
            }
            if (s.teacher()) {
                assertNotNull(s.memento(), s.id());
                assertNotNull(Step32RulesTest.class.getClassLoader().getResource("assets/arcaneguilds/models/item/"
                        + s.memento().substring("arcaneguilds:".length()) + ".json"), s.memento());
            }
        }
        assertEquals(15, covered.size(), "every Lost Magic must be findable");
    }

    @Test void dragonsTeachThreeGenerationsAndTheDuelComesLast() {
        int dragons = 0;
        for (var s : LostSources.all().values()) {
            if (!s.kind().equals("dragon")) continue;
            dragons++;
            assertEquals(1, s.routes().get("first_gen").generation());
            var train = s.routes().get("first_gen").steps().get(0);
            var lessons = s.routes().get("first_gen").steps().stream().filter(x -> x.type().equals("train")).toList();
            assertEquals("train", train.type());
            assertEquals(20, lessons.stream().mapToInt(LostSources.Step::count).sum());
            assertEquals(15, lessons.stream().mapToInt(LostSources.Step::affinityCount).sum(), "teachers train a matching mage faster");
            var third = s.routes().get("third_gen");
            assertEquals(3, third.generation());
            var steps = third.steps();
            assertEquals("duel", steps.get(steps.size() - 1).type());
            assertEquals("receive_lacrima", steps.get(steps.size() - 2).type());
            assertNotNull(s.spawn());
            // The 2nd generation lacrima for this element exists as an item.
            String el = s.key().replace("_dragon", "");
            assertNotNull(Step32RulesTest.class.getClassLoader().getResource(
                    "assets/arcaneguilds/models/item/dragon_lacrima_" + el + ".json"), el);
        }
        assertEquals(7, dragons);
    }

    /** Evan, Dec 26 2026: the quests for Slayer and Lost Magic get harder step by step. */
    @Test void everyTrialClimbs() {
        for (var s : LostSources.all().values()) for (var route : s.routes().values()) {
            double duel = 0;
            int strong = 0;
            for (var step : route.steps()) {
                if (step.type().endsWith("duel")) {
                    assertTrue(step.power() > duel, s.id() + " " + route.id() + ": each duel is harder than the last");
                    duel = step.power();
                }
                if (step.type().equals("kill_strong")) {
                    assertTrue(step.count() > strong, s.id() + " " + route.id() + ": each hunt is bigger than the last");
                    strong = step.count();
                }
            }
            if (s.kind().equals("tome")) assertEquals("kill_strong", route.steps().getLast().type(), s.id());
            else assertTrue(duel >= 1 && route.steps().getLast().type().endsWith("duel"), s.id() + " ends in an even fight");
        }
    }

    @Test void aTrialBegunBeforeKeepsItsPlace() {
        var dragon = LostSources.get("fire_dragon");
        var first = dragon.routes().get("first_gen");
        assertArrayEquals(new int[] {0, 3}, LostSources.place(first, 0, 3));
        assertArrayEquals(new int[] {4, 2}, LostSources.place(first, 0, 12));
        assertArrayEquals(new int[] {6, 4}, LostSources.place(first, 0, 19));
        assertArrayEquals(new int[] {8, 0}, LostSources.place(first, 1, 0));
        for (var s : LostSources.all().values()) {
            if (!s.kind().equals("dragon")) continue;
            var third = s.routes().get("third_gen");
            int old = third.steps().size() - 3;                       // the old trial: the same without the first two duels and the bosses
            assertArrayEquals(new int[] {1, 7}, LostSources.place(third, 1, 7));
            assertEquals("receive_lacrima", third.steps().get(LostSources.place(third, old - 2, 0)[0]).type(), s.id());
            assertEquals(third.steps().size() - 1, LostSources.place(third, old - 1, 0)[0], s.id());
            assertEquals(third.steps().size(), LostSources.place(third, old, 0)[0], s.id());
        }
    }

    @Test void devilSlayerIsLockedBehindTartarosAndTomesHaveItems() {
        for (var s : LostSources.all().values()) {
            if (s.kind().equals("mirror")) {
                assertEquals("tartaros_reached", s.locked());
                assertEquals("mirror_duel", s.routes().values().iterator().next().steps().getLast().type());
                assertTrue(s.routes().values().iterator().next().steps().getLast().power() > 1, "one rank above you");
            } else {
                assertNull(s.locked(), s.id());
            }
            if (s.kind().equals("tome")) {
                assertNull(s.spawn());
                assertEquals("read_tome", s.routes().values().iterator().next().steps().get(0).type());
                assertNotNull(Step32RulesTest.class.getClassLoader().getResource("assets/arcaneguilds/models/item/lost_tome_"
                        + s.key().replace("_tome", "") + ".json"), s.id());
            }
        }
    }

    @Test void lootIsRareAndFindsTheVanillaTables() {
        assertEquals(0.001f, LostHooks.LACRIMA_CHANCE);
        assertEquals(0.002f, LostHooks.TOME_CHANCE);
        assertTrue(LostHooks.matches("minecraft:chests/ancient_city", LostHooks.LACRIMA_TABLES));
        assertTrue(LostHooks.matches("ResourceKey[minecraft:loot_table / minecraft:chests/stronghold_library]", LostHooks.TOME_TABLES));
        assertFalse(LostHooks.matches("minecraft:chests/simple_dungeon", LostHooks.TOME_TABLES));
    }
}
