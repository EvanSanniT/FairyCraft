package com.arcaneguilds.quest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WildLootTest {
    @Test
    void onePrizeRollAndBoundedMaterials() throws Exception {
        for (String id : List.of("bandit", "goblin", "dire_wolf", "harpy", "horned_toad", "mandragora",
                "weretiger", "lizardman", "powder_imp", "bone_piper", "frost_moth", "mana_leech")) check(id, 0);
        for (String id : List.of("dark_mage", "vulcan", "sand_beast", "rollidillo", "giant_scorpion",
                "reef_crab", "iron_boar", "crystal_beetle", "sea_serpent", "wyvern",
                "hollow_mail", "lantern_lurker", "prism_spinner", "rune_sentry", "cinder_wraith", "dust_djinn", "bramble_stag", "veil_strider")) check(id, 1);
        for (String id : List.of("doscadon", "golem", "ogre")) check(id, 2);
    }

    private void check(String id, int minimum) throws Exception {
        JsonObject table;
        try (var in = new InputStreamReader(getClass().getResourceAsStream(
                "/data/arcaneguilds/loot_table/entities/" + id + ".json"), StandardCharsets.UTF_8)) {
            table = JsonParser.parseReader(in).getAsJsonObject();
        }
        var pools = table.getAsJsonArray("pools");
        assertEquals(minimum + 1, pools.size(), id);
        assertFalse(table.has("functions"), id);
        for (int i = 0; i < pools.size(); i++) {
            var pool = pools.get(i).getAsJsonObject();
            assertEquals(1, pool.get("rolls").getAsInt(), id);
            assertFalse(pool.has("functions") || pool.has("bonus_rolls"), id);
            assertEquals(i > 0 && i == minimum, pool.has("conditions"), id);
            int total = 0, empty = 0;
            for (var value : pool.getAsJsonArray("entries")) {
                var e = value.getAsJsonObject();
                assertFalse(e.has("functions"), id);
                int weight = e.get("weight").getAsInt();
                assertTrue(weight > 0, id);
                total += weight;
                if (e.get("type").getAsString().equals("minecraft:empty")) {
                    empty += weight;
                    continue;
                }
                assertEquals("minecraft:item", e.get("type").getAsString(), id);
                int limit = switch (e.get("name").getAsString()) {
                    case "arcaneguilds:treasure_map", "minecraft:diamond" -> 10;
                    case "minecraft:emerald" -> 100;
                    case "arcaneguilds:lacrima_shard" -> 150;
                    default -> 0;
                };
                if (limit != 0 || e.has("conditions")) {
                    assertEquals(0, i, id);
                    assertEquals("minecraft:killed_by_player",
                            e.getAsJsonArray("conditions").get(0).getAsJsonObject().get("condition").getAsString(), id);
                    if (limit != 0) assertTrue(weight <= limit, id);
                }
            }
            assertTrue(total > empty, id);
            if (i == 0) assertEquals(1000, total, id);
            assertEquals(minimum == 0, empty > 0, id);
        }
    }
}
