package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The quest world's data ({@link QuestWorld}): the landmarks built by {@code tools/art/quest_world/make_sites.py} and
 * the two layouts that say where everything stands. All of it is plain data, so it is checked without a running game.
 */
public final class QuestSite {
    private QuestSite() {}

    /** The spots in the Spirit World and Edolas. */
    static final List<String> REALM_SPOTS = List.of("spirit_gate_plaza", "spirit_king_hall", "spirit_world_training_ground",
            QuestPlaces.NPC + "spirit_world_herald", "edolas_royal_city", "edolas_forest_hideout");

    /** A landmark's entry in {@code quest_world/sites.json}. Offsets are from its middle, y 0 being the sea's surface.
     * {@code revision}: goes up when it was built anew, so the next setup replaces the one that stands. */
    record Site(String name, String title, int[] size, int[] origin, Map<String, int[]> places, Map<String, int[]> people, int revision) {
        /** Low and high corner, both included: x, y, z, x, y, z. */
        int[] box() {
            return new int[]{origin[0], origin[1], origin[2],
                    origin[0] + size[0] - 1, origin[1] + size[1] - 1, origin[2] + size[2] - 1};
        }

        /** Its places and people as {@link QuestPlaces} names them. */
        List<String> spots() {
            var out = new java.util.ArrayList<>(places.keySet());
            people.keySet().forEach(p -> out.add(QuestPlaces.NPC + p));
            return out;
        }
    }

    /** Where things stand: absolute for the Fiore map, offsets from the world spawn anywhere else. */
    record Layout(List<int[]> lodestones, Map<String, int[]> sites, Map<String, int[]> places, Map<String, int[]> people) {}

    /** The blocks: index 0 leaves the world alone. Ordered y, z, x like the file. */
    public record Blocks(int[] size, int[] origin, List<String> palette, byte[] cells) {
        int at(int i) {
            return cells[i] & 255;
        }
    }

    static Map<String, Site> sites(JsonObject json) {
        var out = new LinkedHashMap<String, Site>();
        json.entrySet().forEach(e -> {
            var o = e.getValue().getAsJsonObject();
            out.put(e.getKey(), new Site(e.getKey(), o.get("title").getAsString(), ints(o.getAsJsonArray("size")),
                    ints(o.getAsJsonArray("origin")), spots(o, "places"), spots(o, "people"),
                    o.has("revision") ? o.get("revision").getAsInt() : 0));
        });
        return out;
    }

    static Layout layout(JsonObject o) {
        var stones = new java.util.ArrayList<int[]>();
        if (o.has("lodestones")) o.getAsJsonArray("lodestones").forEach(e -> stones.add(ints(e.getAsJsonArray())));
        return new Layout(stones, spots(o, "sites"), spots(o, "places"), spots(o, "people"));
    }

    private static Map<String, int[]> spots(JsonObject o, String key) {
        var out = new TreeMap<String, int[]>();
        if (o.has(key)) o.getAsJsonObject(key).entrySet().forEach(e -> out.put(e.getKey(), ints(e.getValue().getAsJsonArray())));
        return out;
    }

    private static int[] ints(JsonArray a) {
        int[] out = new int[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsInt();
        return out;
    }

    /** What stands in for the pack's Fiore Living furniture where that mod isn't installed. */
    private static final Map<String, String> PLAIN = Map.ofEntries(Map.entry("guildmaster_chair", "dark_oak_stairs"), Map.entry("tavern_chair", "spruce_stairs"), Map.entry("wooden_bench", "dark_oak_stairs"),
            Map.entry("guild_table", "dark_oak_slab[type=top]"), Map.entry("banquet_table", "dark_oak_slab[type=top]"), Map.entry("display_table", "chiseled_quartz_block"), Map.entry("trophy_case", "chiseled_bookshelf"),
            Map.entry("bookshelf", "bookshelf"), Map.entry("weapon_rack", "smithing_table"), Map.entry("crystal_lamp", "lantern"), Map.entry("chandelier", "lantern[hanging=true]"), Map.entry("candle_holder", "candle[candles=3,lit=true]"),
            Map.entry("fireplace_mantel", "campfire[lit=true]"), Map.entry("clock_3", "gold_block"));
    private static final Map<String, String> BACK = Map.of("north", "south", "south", "north", "east", "west", "west", "east");

    /** A block's name as this server knows it: furniture of the pack's own mod, or plain blocks without it. */
    static String known(String block) {
        if (!block.startsWith("fioreliving:")) return block;
        String name = block.substring("fioreliving:".length()).replaceAll("\\[.*", "");
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("fioreliving", name))) return block;
        String plain = PLAIN.getOrDefault(name, "air");
        var facing = java.util.regex.Pattern.compile("facing=(\\w+)").matcher(block);
        return plain.endsWith("_stairs") && facing.find() ? plain + "[facing=" + BACK.get(facing.group(1)) + "]" : plain;      // stairs face their back
    }

    public static Blocks blocks(InputStream in) throws IOException {
        var tag = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
        var palette = tag.getList("palette", Tag.TAG_STRING).stream().map(Tag::getAsString).toList();
        var out = new Blocks(list(tag, "size"), list(tag, "origin"), palette, tag.getByteArray("blocks"));
        if (out.size.length != 3 || out.origin.length != 3 || out.cells.length != out.size[0] * out.size[1] * out.size[2])
            throw new IOException("not a quest site");
        return out;
    }

    private static int[] list(net.minecraft.nbt.CompoundTag tag, String key) {
        var l = tag.getList(key, Tag.TAG_INT);
        int[] out = new int[l.size()];
        for (int i = 0; i < out.length; i++) out[i] = l.getInt(i);
        return out;
    }

    static JsonObject json(ResourceManager manager, String name) throws IOException {
        try (var in = new InputStreamReader(manager.open(ArcaneGuilds.id("quest_world/" + name + ".json")), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        }
    }

    static Blocks blocks(ResourceManager manager, String site) throws IOException {
        try (var in = manager.open(ArcaneGuilds.id("quest_sites/" + site + ".nbt"))) {
            return blocks(in);
        }
    }
}
