package com.arcaneguilds.world.edolas.hall;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/**
 * E2.2: where things are inside the guild hall template, from {@code data/arcaneguilds/edolas/guild_hall.json},
 * so a builder can swap in a hand-built hall without a code change. Positions count from the template's corner.
 */
public record HallLayout(ResourceLocation template, int groundLevel, BlockPos spawn, BlockPos hearth,
                         BlockPos ringMin, BlockPos ringMax) {
    public static final HallLayout DEFAULT = new HallLayout(
            ResourceLocation.fromNamespaceAndPath("arcaneguilds", "edolas/guild_hall"), 4,
            new BlockPos(16, 4, 20), new BlockPos(16, 4, 23), new BlockPos(25, 4, 15), new BlockPos(26, 8, 18));

    public static HallLayout parse(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            JsonObject ring = o.getAsJsonObject("ring");
            return new HallLayout(
                    o.has("template") ? ResourceLocation.parse(o.get("template").getAsString()) : DEFAULT.template,
                    o.has("ground_level") ? o.get("ground_level").getAsInt() : DEFAULT.groundLevel,
                    pos(o, "spawn", DEFAULT.spawn), pos(o, "hearth", DEFAULT.hearth),
                    ring == null ? DEFAULT.ringMin : pos(ring, "min", DEFAULT.ringMin),
                    ring == null ? DEFAULT.ringMax : pos(ring, "max", DEFAULT.ringMax));
        } catch (RuntimeException e) {
            return DEFAULT;
        }
    }

    private static BlockPos pos(JsonObject o, String key, BlockPos fallback) {
        if (!o.has(key) || !o.get(key).isJsonArray()) return fallback;
        JsonArray a = o.getAsJsonArray(key);
        return a.size() == 3 ? new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()) : fallback;
    }
}
