package com.arcaneguilds.quest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/** The quest world data: every person and place has a spot, on the Fiore map and anywhere else, and the landmarks are sound. */
class QuestWorldTest {
    private static JsonObject json(String name) throws Exception {
        try (var in = QuestWorldTest.class.getResourceAsStream("/data/arcaneguilds/quest_world/" + name + ".json")) {
            assertNotNull(in, name);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /** Every spot the quests, the Cup and the trials use. The Trial Ground is optional and stays the staff's choice. */
    private static Set<String> wanted() {
        var catalog = QuestCatalog.bundled();
        var out = new TreeSet<String>();
        for (var c : catalog.ordered())
            for (var q : catalog.quests(c)) {
                for (String p : List.of(q.giver(), q.turnIn())) if (!p.isBlank()) out.add(QuestPlaces.NPC + p);
                for (int i = 0; i < q.tasks().size(); i++) if (!Quests.targetPlace(q, i).startsWith("land:")) out.add(Quests.targetPlace(q, i));   // provinces need no spot
            }
        catalog.npcs().keySet().forEach(n -> out.add(QuestPlaces.NPC + n));
        out.add(Arena.PLACE);
        out.remove("");
        out.remove(Trials.PLACE_ID);
        return out;
    }

    @Test
    void everyQuestPersonAndPlaceHasOneSpotOnTheHubAndAnywhereElse() throws Exception {
        for (String map : List.of("fiore_v15", "anywhere")) {
            var have = new ArrayList<String>(QuestSite.REALM_SPOTS);
            QuestSite.sites(json("sites")).values().forEach(s -> have.addAll(s.spots()));
            var layout = QuestSite.layout(json(map));
            have.addAll(layout.places().keySet());
            layout.people().keySet().forEach(p -> have.add(QuestPlaces.NPC + p));
            assertEquals(have.size(), new HashSet<>(have).size(), map + ": nothing has two spots");
            var missing = new TreeSet<>(wanted());
            missing.removeAll(have);
            assertEquals(Set.of(), missing, map + ": every spot is covered");
            for (String s : have) if (s.startsWith(QuestPlaces.NPC))
                assertTrue(QuestCatalog.bundled().npcs().containsKey(QuestPlaces.person(s.substring(QuestPlaces.NPC.length()))), s + " is a quest person");
        }
    }

    @Test
    void theLandmarksMatchTheirBlocks() throws Exception {
        for (var s : QuestSite.sites(json("sites")).values()) {
            try (var in = getClass().getResourceAsStream("/data/arcaneguilds/quest_sites/" + s.name() + ".nbt")) {
                assertNotNull(in, s.name());
                var b = QuestSite.blocks(in);
                assertArrayEquals(s.size(), b.size(), s.name());
                assertArrayEquals(s.origin(), b.origin(), s.name());
                for (int i = 0; i < b.cells().length; i++) if (b.at(i) >= b.palette().size()) fail(s.name() + " has a block outside its palette");
                int[] box = s.box();
                var spots = new ArrayList<>(s.places().values());
                spots.addAll(s.people().values());
                for (int[] p : spots) {
                    assertTrue(p[0] >= box[0] && p[0] <= box[3] && p[1] > box[1] && p[1] <= box[4] + 1 && p[2] >= box[2] && p[2] <= box[5], s.name());
                    int under = b.at(((p[1] - 1 - box[1]) * b.size()[2] + p[2] - box[2]) * b.size()[0] + p[0] - box[0]);
                    assertTrue(under > 1, s.name() + " has ground under each spot");
                }
            }
        }
    }

    @Test
    void theHubLandmarksDontOverlap() throws Exception {
        var sites = QuestSite.sites(json("sites"));
        var at = QuestSite.layout(json("fiore_v15")).sites();
        assertEquals(sites.keySet(), new HashSet<>(at.keySet()), "every landmark has a spot on the hub");
        var names = List.copyOf(sites.keySet());
        for (int i = 0; i < names.size(); i++)
            for (int j = i + 1; j < names.size(); j++) {
                int[] a = sites.get(names.get(i)).box(), b = sites.get(names.get(j)).box(), p = at.get(names.get(i)), q = at.get(names.get(j));
                int meet = 12;                                                  // the east bridge runs up the Windmill Hall's shore
                boolean x = p[0] + a[0] + meet <= q[0] + b[3] && p[0] + a[3] - meet >= q[0] + b[0], z = p[1] + a[2] + meet <= q[1] + b[5] && p[1] + a[5] - meet >= q[1] + b[2];
                assertFalse(x && z, names.get(i) + " and " + names.get(j) + " overlap");
            }
    }
}
