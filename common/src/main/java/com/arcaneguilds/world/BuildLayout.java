package com.arcaneguilds.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A dimension's fixed builds: structure templates and where they go, read from a layout JSON written by the
 * build scripts under {@code tools/art/}. Used by the Spirit World and Tartaros. The layout has a {@code version};
 * a dimension re-places its builds when that goes up, so an update reaches a live server.
 */
public final class BuildLayout {
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    /** One template and where it goes. */
    public record Piece(String name, ResourceLocation template, BlockPos origin) {}

    /** The parsed layout: its version, pieces in placing order, and every named spot. */
    public record Layout(int version, Map<String, Piece> pieces, Map<String, BlockPos> spots) {
        public BlockPos spot(String name) {
            return spots.get(name);
        }
    }

    private final ResourceLocation path;
    private Layout cached;

    public BuildLayout(ResourceLocation path) {
        this.path = path;
    }

    /** Parses layout JSON (public for tests). */
    public static Layout parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        var pieces = new LinkedHashMap<String, Piece>();
        var spots = new HashMap<String, BlockPos>();
        for (var e : root.getAsJsonObject("builds").entrySet()) {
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
    public Layout layout(MinecraftServer server) {
        if (cached == null) {
            try (var in = server.getResourceManager().getResourceOrThrow(path).open()) {
                cached = parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (Exception e) {
                LOGGER.error("Build layout {} missing or broken: {}", path, e.toString());
                cached = new Layout(0, Map.of(), Map.of());
            }
        }
        return cached;
    }

    @Override
    public String toString() {
        return path.toString();
    }

    /** Forget the cached layout (server stop). */
    public void reset() {
        cached = null;
    }

    /** Places every piece. Returns how many templates were placed. */
    public int placeAll(ServerLevel level) {
        int n = 0;
        long start = System.nanoTime();
        for (var piece : layout(level.getServer()).pieces().values()) if (place(level, piece)) n++;
        LOGGER.info("Placed {} build piece(s) from {} in {} ms", n, path, (System.nanoTime() - start) / 1_000_000);
        return n;
    }

    /** Places every piece moved by {@code offset} (a copy of the builds elsewhere: Tartaros's Cube runs). */
    public int placeAll(ServerLevel level, BlockPos offset) {
        int n = 0;
        long start = System.nanoTime();
        for (var piece : layout(level.getServer()).pieces().values())
            if (place(level, new Piece(piece.name(), piece.template(), piece.origin().offset(offset)))) n++;
        LOGGER.info("Placed {} build piece(s) from {} at offset {} in {} ms", n, path, offset.toShortString(),
                (System.nanoTime() - start) / 1_000_000);
        return n;
    }

    /** Places one named piece moved by {@code offset} (the Sky Bank places its pieces a tick apart). */
    public boolean place(ServerLevel level, String name, BlockPos offset) {
        var piece = layout(level.getServer()).pieces().get(name);
        if (piece == null) return false;
        return place(level, new Piece(piece.name(), piece.template(), piece.origin().offset(offset)));
    }

    static boolean place(ServerLevel level, Piece piece) {
        var template = level.getStructureManager().get(piece.template());
        if (template.isEmpty()) {
            LOGGER.error("Template {} is missing", piece.template());
            return false;
        }
        return template.get().placeInWorld(level, piece.origin(), piece.origin(), new StructurePlaceSettings(),
                RandomSource.create(0), Block.UPDATE_CLIENTS);
    }
}
