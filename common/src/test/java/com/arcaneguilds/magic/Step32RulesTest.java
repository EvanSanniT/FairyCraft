package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Step 3.2: every Lost Magic has a source, the trial data is sane, and the loot points at real items. */
class Step32RulesTest {
    private static final List<String> STEP_TYPES = List.of("train", "kill_tag", "bring_item", "survive_element",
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
            assertEquals(20, train.count());
            assertEquals(15, train.affinityCount(), "teachers train a matching mage faster");
            var third = s.routes().get("third_gen");
            assertEquals(3, third.generation());
            var steps = third.steps();
            assertEquals("duel", steps.get(steps.size() - 1).type());
            assertEquals("receive_lacrima", steps.get(steps.size() - 2).type());
            assertTrue(steps.get(steps.size() - 1).power() <= 0.5, "the dragon wants to lose");
            assertNotNull(s.spawn());
            // The 2nd generation lacrima for this element exists as an item.
            String el = s.key().replace("_dragon", "");
            assertNotNull(Step32RulesTest.class.getClassLoader().getResource(
                    "assets/arcaneguilds/models/item/dragon_lacrima_" + el + ".json"), el);
        }
        assertEquals(7, dragons);
    }

    @Test void devilSlayerIsLockedBehindTartarosAndTomesHaveItems() {
        for (var s : LostSources.all().values()) {
            if (s.kind().equals("mirror")) {
                assertEquals("tartaros_reached", s.locked());
                assertEquals("mirror_duel", s.routes().values().iterator().next().steps().get(0).type());
                assertTrue(s.routes().values().iterator().next().steps().get(0).power() > 1, "one rank above you");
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
        assertEquals(0.002f, LostHooks.LACRIMA_CHANCE);
        assertEquals(0.005f, LostHooks.TOME_CHANCE);
        assertTrue(LostHooks.matches("minecraft:chests/ancient_city", LostHooks.LACRIMA_TABLES));
        assertTrue(LostHooks.matches("ResourceKey[minecraft:loot_table / minecraft:chests/stronghold_library]", LostHooks.TOME_TABLES));
        assertFalse(LostHooks.matches("minecraft:chests/simple_dungeon", LostHooks.TOME_TABLES));
    }
}
