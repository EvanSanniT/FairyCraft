package com.arcaneguilds.quest;

import com.arcaneguilds.magic.MagicKits;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Loads and validates story battle arena definitions from {@code data/arcaneguilds/quest_arenas/<place id>.json}.
 * Never edits quest files: any story {@code defeat} step whose {@code at} place has an arena file automatically runs
 * in a private copy in {@code arcaneguilds:story}.
 */
public record StoryArenas(Map<String, ArenaDef> arenas, List<String> errors) {
    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();

    public record ArenaDef(
            String id,
            String title,
            ResourceLocation structure,
            BlockPos playerSpawn,
            BlockPos bossSpawn,
            List<BlockPos> minionSpawns,
            long timeOfDay,
            int version
    ) {
        public BlockPos minionSpawn(int index) {
            if (minionSpawns.isEmpty()) return bossSpawn;
            return minionSpawns.get(Math.floorMod(index, minionSpawns.size()));
        }
    }

    private static volatile StoryArenas active;
    private static volatile StoryArenas bundled;

    public ArenaDef get(String placeId) {
        return placeId == null || placeId.isBlank() ? null : arenas.get(placeId);
    }

    public boolean has(String placeId) {
        return get(placeId) != null;
    }

    public static StoryArenas active() {
        var a = active;
        return a != null ? a : bundled();
    }

    public static StoryArenas bundled() {
        var b = bundled;
        if (b == null) {
            var errors = new ArrayList<String>();
            var json = new TreeMap<String, JsonObject>();
            MagicKits.readClasspath("data/arcaneguilds/quest_arenas", errors, json::put);
            b = bundled = build(json, errors);
        }
        return b;
    }

    public static void reload(ResourceManager manager) {
        var errors = new ArrayList<String>();
        var json = new TreeMap<String, JsonObject>();
        MagicKits.read(manager, "quest_arenas", errors, json::put);
        active = build(json, errors);
        LOGGER.info("FairyCraft story arenas: {} loaded", active.arenas().size());
        active.errors().forEach(e -> LOGGER.warn("FairyCraft story arenas: {}", e));
    }

    static StoryArenas build(Map<String, JsonObject> json, List<String> errors) {
        var map = new LinkedHashMap<String, ArenaDef>();
        json.forEach((rawId, obj) -> {
            String id = QuestCatalog.bare(rawId);
            try {
                String title = str(obj, "title", id);
                ResourceLocation struct = ResourceLocation.parse(str(obj, "structure", null));
                BlockPos player = pos(obj, "player_spawn");
                BlockPos boss = pos(obj, "boss_spawn");
                var minions = new ArrayList<BlockPos>();
                if (obj.has("minion_spawns")) {
                    for (JsonElement e : obj.getAsJsonArray("minion_spawns")) {
                        minions.add(arrPos(e.getAsJsonArray()));
                    }
                }
                long tod = obj.has("time_of_day") ? obj.get("time_of_day").getAsLong() : 6000L;
                int version = obj.has("version") ? obj.get("version").getAsInt() : 1;
                map.put(id, new ArenaDef(id, title, struct, player, boss, List.copyOf(minions), tod, version));
            } catch (Exception ex) {
                errors.add("arena " + id + ": " + ex.getMessage());
            }
        });
        return new StoryArenas(Collections.unmodifiableMap(map), List.copyOf(errors));
    }

    /** Validates every arena against its live structure template (exists, size limit, spawns inside bounds). */
    public List<String> validateStructures(ServerLevel level) {
        var out = new ArrayList<String>(errors);
        var manager = level.getStructureManager();
        for (ArenaDef def : arenas.values()) {
            var opt = manager.get(def.structure());
            if (opt.isEmpty()) {
                out.add(def.id() + ": missing structure " + def.structure());
                continue;
            }
            StructureTemplate tpl = opt.get();
            var sz = tpl.getSize();
            if (!StoryBattleRules.validSize(sz.getX(), sz.getY(), sz.getZ())) {
                out.add(def.id() + ": structure size " + sz.getX() + "x" + sz.getY() + "x" + sz.getZ()
                        + " exceeds " + StoryBattleRules.MAX_WIDTH + "x" + StoryBattleRules.MAX_HEIGHT + "x" + StoryBattleRules.MAX_LENGTH);
            }
            checkSpawn(out, def.id(), "player_spawn", def.playerSpawn(), sz.getX(), sz.getY(), sz.getZ());
            checkSpawn(out, def.id(), "boss_spawn", def.bossSpawn(), sz.getX(), sz.getY(), sz.getZ());
            for (int i = 0; i < def.minionSpawns().size(); i++) {
                checkSpawn(out, def.id(), "minion_spawns[" + i + "]", def.minionSpawns().get(i),
                        sz.getX(), sz.getY(), sz.getZ());
            }
        }
        return out;
    }

    private static void checkSpawn(List<String> out, String id, String field, BlockPos p, int sx, int sy, int sz) {
        if (!StoryBattleRules.insideBounds(p.getX(), p.getY(), p.getZ(), sx, sy, sz)) {
            out.add(id + ": " + field + " " + p.toShortString() + " outside structure " + sx + "x" + sy + "x" + sz);
        }
    }

    private static String str(JsonObject o, String key, String fallback) {
        if (!o.has(key) || o.get(key).isJsonNull()) {
            if (fallback == null) throw new IllegalArgumentException("missing \"" + key + "\"");
            return fallback;
        }
        return o.get(key).getAsString();
    }

    private static BlockPos pos(JsonObject o, String key) {
        if (!o.has(key)) throw new IllegalArgumentException("missing \"" + key + "\"");
        return arrPos(o.getAsJsonArray(key));
    }

    private static BlockPos arrPos(JsonArray a) {
        if (a.size() != 3) throw new IllegalArgumentException("spawn must have 3 coordinates");
        return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
    }
}
