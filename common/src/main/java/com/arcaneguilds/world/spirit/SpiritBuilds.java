package com.arcaneguilds.world.spirit;

import com.arcaneguilds.core.ArcaneGuilds;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * S1.2: the Spirit World's builds (the Gate Plaza and the Hall of the King). They are structure templates made
 * by {@code tools/art/spirit/make_spirit.py}; {@code data/arcaneguilds/spirit/layout.json} says where each goes
 * and names its spots (arrival, gate, door, altar, throne).
 *
 * <p>Builds are placed once, the first time anyone enters, and again when the layout's {@code version} goes up
 * (so an update to the builds reaches an existing server). Staff can re-place them with {@code /spiritworld rebuild}.
 */
public final class SpiritBuilds {
    private SpiritBuilds() {}

    public static final ResourceLocation LAYOUT = ArcaneGuilds.id("spirit/layout.json");

    /** One template and where it goes. */
    public record Piece(String name, ResourceLocation template, BlockPos origin) {}

    /** The parsed layout: its version, pieces in placing order, and every named spot. */
    public record Layout(int version, Map<String, Piece> pieces, Map<String, BlockPos> spots) {
        public BlockPos spot(String name) {
            return spots.get(name);
        }
    }

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static Layout cached;

    /** Parses layout JSON (public for tests). */
    public static Layout parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        var pieces = new LinkedHashMap<String, Piece>();
        var spots = new HashMap<String, BlockPos>();
        var builds = root.getAsJsonObject("builds");
        for (var e : builds.entrySet()) {
            var o = e.getValue().getAsJsonObject();
            pieces.put(e.getKey(), new Piece(e.getKey(), ResourceLocation.parse(o.get("template").getAsString()),
                    pos(o.getAsJsonArray("origin"))));
            if (o.has("spots"))
                for (var s : o.getAsJsonObject("spots").entrySet()) spots.put(s.getKey(), pos(s.getValue().getAsJsonArray()));
        }
        return new Layout(root.get("version").getAsInt(), pieces, spots);
    }

    private static BlockPos pos(com.google.gson.JsonArray a) {
        return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
    }

    /** The layout from the server's data packs (read once per server start). */
    public static Layout layout(MinecraftServer server) {
        if (cached == null) {
            try (var in = server.getResourceManager().getResourceOrThrow(LAYOUT).open()) {
                cached = parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (Exception e) {
                LOGGER.error("Spirit World layout missing or broken: {}", e.toString());
                cached = new Layout(0, Map.of(), Map.of());
            }
        }
        return cached;
    }

    /** Forget the cached layout (server stop), so a data pack reload or update is picked up. */
    public static void reset() {
        cached = null;
    }

    /** Places every piece. Returns how many templates were placed. */
    public static int placeAll(ServerLevel level) {
        int n = 0;
        for (var piece : layout(level.getServer()).pieces().values()) if (place(level, piece)) n++;
        return n;
    }

    static boolean place(ServerLevel level, Piece piece) {
        var template = level.getStructureManager().get(piece.template());
        if (template.isEmpty()) {
            LOGGER.error("Spirit World template {} is missing", piece.template());
            return false;
        }
        return template.get().placeInWorld(level, piece.origin(), piece.origin(), new StructurePlaceSettings(),
                RandomSource.create(0), Block.UPDATE_CLIENTS);
    }
}
