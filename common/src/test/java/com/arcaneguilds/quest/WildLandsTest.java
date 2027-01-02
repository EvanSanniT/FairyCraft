package com.arcaneguilds.quest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The wild biomes' data and the mainland's: complete, named, and every landmark can be walked to. */
class WildLandsTest {
    private static InputStream open(String path) {
        var in = WildLandsTest.class.getResourceAsStream(path);
        assertNotNull(in, path);
        return in;
    }

    private static JsonObject json(String path) throws Exception {
        try (var in = new InputStreamReader(open(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        }
    }

    private static JsonObject world(String name) throws Exception {
        return json("/data/arcaneguilds/quest_world/" + name + ".json");
    }

    @Test
    void overworldTablesSupplyQuestAndCraftingMaterials() throws Exception {
        var mobs = new HashSet<String>();
        var items = new HashSet<String>();
        for (String biome : world("wild").getAsJsonObject("biomes").keySet()) {
            var table = json("/data/arcaneguilds/worldgen/biome/" + biome + ".json").getAsJsonObject("spawners");
            assertTrue(table.getAsJsonArray("monster").size() >= 4, biome);
            for (var entry : table.getAsJsonArray("monster")) {
                var id = entry.getAsJsonObject().get("type").getAsString();
                assertTrue(id.startsWith("arcaneguilds:"), biome + " " + id);
                mobs.add(id.substring(id.indexOf(':') + 1));
            }
        }
        mobs.add("mana_leech");  // only in caves: WildMobs.below
        for (var hunt : com.arcaneguilds.core.launch.LaunchRules.HUNTS)
            if (hunt.mob().startsWith("arcaneguilds:"))
                assertTrue(mobs.contains(hunt.mob().substring("arcaneguilds:".length())), hunt.mob());
        for (String mob : mobs) {
            var loot = json("/data/arcaneguilds/loot_table/entities/" + mob + ".json");
            for (var pool : loot.getAsJsonArray("pools"))
                for (var value : pool.getAsJsonObject().getAsJsonArray("entries")) {
                    var entry = value.getAsJsonObject();
                    if (entry.has("name") && entry.get("weight").getAsInt() > 0)
                        items.add(entry.get("name").getAsString());
                }
        }
        for (var item : List.of("bone", "string", "spider_eye", "slime_ball", "gunpowder", "ender_pearl",
                "rotten_flesh", "phantom_membrane", "prismarine_shard", "prismarine_crystals", "glowstone_dust", "redstone"))
            assertTrue(items.contains("minecraft:" + item), item);
    }

    @Test
    void noVanillaQuestFoes() {
        for (var q : QuestCatalog.bundled().quests().values())
            for (var task : q.tasks()) switch (task.type()) {
                case HIT, KILL, DEFEAT -> {
                    assertFalse(task.target().startsWith("minecraft:"), q.id());
                    assertFalse(QuestSpots.foes(q, task).target().startsWith("minecraft:"), q.id());
                }
                default -> { }
            }
    }

    @Test
    void everyWildBiomeAndLandmarkIsComplete() throws Exception {
        var wild = world("wild");
        var lang = json("/assets/arcaneguilds/lang/en_us.json");
        var sites = QuestSite.sites(world("sites"));
        var dry = QuestSite.sites(world("wild_sites"));
        var set = new HashSet<String>();
        json("/data/arcaneguilds/worldgen/structure_set/wild_landmarks.json").getAsJsonArray("structures").forEach(e -> set.add(e.getAsJsonObject().get("structure").getAsString()));
        var used = new TreeSet<String>();
        for (var e : wild.getAsJsonObject("landmarks").entrySet()) {
            var o = e.getValue().getAsJsonObject();
            boolean sea = o.get("sea").getAsBoolean();
            String biome = o.get("biome").getAsString();
            used.add(biome);
            assertEquals(sea, wild.getAsJsonObject("biomes").getAsJsonObject(biome).get("sea").getAsBoolean(), e.getKey() + " lies in a biome of its kind");
            var site = (sea ? sites : dry).get(e.getKey());
            assertNotNull(site, e.getKey());
            assertEquals(sites.get(e.getKey()).spots(), site.spots(), e.getKey() + " has the same people and places wherever it stands");
            assertTrue(set.contains("arcaneguilds:" + e.getKey()), e.getKey() + " is in the structure set");
            assertEquals(e.getKey(), json("/data/arcaneguilds/worldgen/structure/" + e.getKey() + ".json").get("site").getAsString());
            assertTrue(Math.max(site.size()[0], site.size()[2]) < 224, e.getKey() + " fits the 8 chunks Minecraft looks for structures in");
            try (var in = open("/data/arcaneguilds/quest_sites/" + (sea ? "" : "wild/") + e.getKey() + ".nbt")) {
                assertArrayEquals(site.size(), QuestSite.blocks(in).size(), e.getKey());
            }
        }
        for (String biome : wild.getAsJsonObject("biomes").keySet()) {
            assertTrue(used.contains(biome), biome + " has a landmark");
            assertTrue(lang.has("biome.arcaneguilds." + biome), biome + " has a name");
            assertNotNull(json("/data/arcaneguilds/worldgen/biome/" + biome + ".json").get("spawners"));
        }
        for (String mob : List.of("bandit", "dark_mage", "vulcan")) {
            assertTrue(lang.has("entity.arcaneguilds." + mob));
            assertTrue(json("/data/arcaneguilds/loot_table/entities/" + mob + ".json").has("pools"));
        }
    }

    @Test
    void everyLandmarkOnTheMainlandCanBeWalkedTo() throws Exception {
        var o = world("mainland");
        int half = o.get("half").getAsInt(), wide = half * 2, sea = 62;
        byte[] raw;
        try (var in = new GZIPInputStream(open("/data/arcaneguilds/quest_world/mainland.bin"))) {
            raw = in.readAllBytes();
        }
        assertEquals(wide * wide * 2, raw.length);
        int[] y = new int[wide * wide];
        for (int i = 0; i < y.length; i++) y[i] = raw[i] + (i % wide > 0 ? y[i - 1] : 0) & 255;
        // out from the West Gate's road and the East Bridge's far end, a step up at a time
        var seen = new boolean[y.length];
        var next = new ArrayDeque<Integer>();
        for (int[] start : new int[][]{{-330, -28}, {345, -27}}) {
            int i = start[0] + half + (start[1] + half) * wide;
            assertTrue(y[i] > sea, "there is land outside the gates");
            seen[i] = true;
            next.add(i);
        }
        while (!next.isEmpty()) {
            int i = next.poll();
            for (int step : new int[]{1, -1, wide, -wide}) {
                int j = i + step;
                if (j < 0 || j >= y.length || seen[j] || y[j] <= sea || y[j] - y[i] > 1 || y[i] - y[j] > 3) continue;
                seen[j] = true;
                next.add(j);
            }
        }
        var sites = QuestSite.sites(world("sites"));
        var dry = QuestSite.sites(world("wild_sites"));
        for (var e : o.getAsJsonObject("land").entrySet()) {
            var a = e.getValue().getAsJsonArray();
            int i = a.get(0).getAsInt() + half + (a.get(1).getAsInt() + half) * wide;
            assertEquals(a.get(2).getAsInt(), y[i], e.getKey() + " stands on ground levelled for it");
            assertTrue(seen[i], e.getKey() + " can be walked to");
            assertTrue(dry.containsKey(e.getKey()) || e.getKey().equals("oshibana_line"), e.getKey());
        }
        for (var e : o.getAsJsonObject("sea").entrySet()) {
            var a = e.getValue().getAsJsonArray();
            int[] b = sites.get(e.getKey()).box();
            boolean near = false;
            for (int x = b[0]; x <= b[3]; x++) for (int z = b[2]; z <= b[5]; z++) near |= seen[a.get(0).getAsInt() + x + half + (a.get(1).getAsInt() + z + half) * wide];
            assertTrue(near, e.getKey() + " has a way out to it");
        }
    }
}
