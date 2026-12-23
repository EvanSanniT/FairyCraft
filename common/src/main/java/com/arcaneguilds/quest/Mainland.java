package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * The mainland of the Fiore hub map: the sea round the city becomes one country, laid out like Fiore in the show, with roads to
 * the quest landmarks. {@code tools/art/quest_world/make_mainland.py} draws it; {@link QuestWorld} raises it row by row before it
 * builds the landmarks. Only open water is filled. A column with anything built in it stays as it is.
 */
public final class Mainland {
    private Mainland() {}

    private static final Logger LOG = LogUtils.getLogger();
    private static final int SEA = 62;
    /** The drawing: its numbers are make_mainland.py's. */
    public record Shape(int half, String[] kinds, int beach, int road, int edge, int pad, byte[] heights, byte[] codes, Map<String, int[]> land, Map<String, int[]> sea) {
        /** The top block's height at a column, or 0 where the world stays as it is. */
        int height(int x, int z) {
            return inside(x, z) ? heights[x + half + (z + half) * half * 2] & 255 : 0;
        }

        /** What lies there: a place in {@link #kinds}, or beach, road or edge. With {@link #pad} added nothing may grow. */
        int code(int x, int z) {
            return inside(x, z) ? codes[x + half + (z + half) * half * 2] & 255 : 0;
        }

        private boolean inside(int x, int z) {
            return x >= -half && x < half && z >= -half && z < half;
        }

        int rows() {
            return half * 2 >> 4;
        }
    }

    private static volatile @Nullable Shape shape;

    static @Nullable Shape shape(ResourceManager manager) {
        if (shape == null) {
            try {
                shape = read(QuestSite.json(manager, "mainland"), manager);
            } catch (IOException | RuntimeException e) {
                LOG.error("The mainland can't be read, so the sea stays", e);
            }
        }
        return shape;
    }

    private static Shape read(JsonObject o, ResourceManager manager) throws IOException {
        int half = o.get("half").getAsInt(), n = half * half * 4;
        byte[] raw;
        try (var in = new GZIPInputStream(manager.open(ArcaneGuilds.id("quest_world/mainland.bin")))) {
            raw = in.readAllBytes();
        }
        if (raw.length != n * 2) throw new IOException("mainland.bin doesn't fit its description");
        var heights = java.util.Arrays.copyOf(raw, n);
        for (int i = 0; i < n; i++) if (i % (half * 2) > 0) heights[i] += heights[i - 1];               // each row holds the steps from block to block
        var kinds = o.getAsJsonArray("kinds").asList().stream().map(e -> e.getAsString()).toArray(String[]::new);
        return new Shape(half, kinds, o.get("beach").getAsInt(), o.get("road").getAsInt(), o.get("edge").getAsInt(), o.get("pad").getAsInt(), heights, java.util.Arrays.copyOfRange(raw, n, n * 2), spots(o, "land"), spots(o, "sea"));
    }

    private static Map<String, int[]> spots(JsonObject o, String key) {
        var out = new LinkedHashMap<String, int[]>();
        for (var e : o.getAsJsonObject(key).entrySet()) out.put(e.getKey(), e.getValue().getAsJsonArray().asList().stream().mapToInt(v -> v.getAsInt()).toArray());
        return out;
    }

    /** The height of the mainland's top block at a column. 0: none there, or this world has no mainland. */
    public static int height(MinecraftServer server, int x, int z) {
        var s = QuestWorld.mainland(server) ? shape(server.getResourceManager()) : null;
        return s == null ? 0 : s.height(x, z);
    }

    // ---- raising it ----

    private static final BlockState STONE = Blocks.STONE.defaultBlockState(), DIRT = Blocks.DIRT.defaultBlockState(), GRASS = Blocks.GRASS_BLOCK.defaultBlockState(), SAND = Blocks.SAND.defaultBlockState();
    private static final Block[] ROAD = {Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.ANDESITE, Blocks.STONE_BRICKS, Blocks.SMOOTH_STONE}, EDGE = {Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS};

    /** Fills one chunk's open water. The chunk's light is worked out afresh the next time it loads. */
    public static void fill(ServerLevel level, LevelChunk chunk, Shape s) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        var raised = new WildLands.Country[16];
        boolean any = false;
        var p = new BlockPos.MutableBlockPos();
        var r = RandomSource.create(chunk.getPos().toLong() * 31 + 15);
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4), y = s.height(x, z), code = s.code(x, z), plain = code >= s.pad ? code - s.pad : code;
            var land = plain > 0 && plain < s.kinds.length ? WildLands.country(level, s.kinds[plain]) : null;
            if (y == 0 || !open(chunk, p, x, z, y)) continue;
            any = true;
            if ((i & 3) == 2 && (i >> 4 & 3) == 2) raised[(i & 15) / 4 + (i >> 6) * 4] = land;
            int low = Math.min(Math.min(s.height(x - 1, z), s.height(x + 1, z)), Math.min(s.height(x, z - 1), s.height(x, z + 1)));
            boolean steep = y > SEA + 4 && low > 0 && y - low >= 3;
            for (int at = y; ; at--) {
                var old = chunk.getBlockState(p.set(x, at, z));
                if (at < SEA && !water(old)) break;
                if (!old.isAir() && !old.canBeReplaced()) continue;                             // a neighbour's tree hangs over
                int d = y - at;
                BlockState b;
                if (y <= SEA || plain == s.beach) b = d < 3 ? SAND : STONE;
                else if (plain == s.road || plain == s.edge) {
                    var of = plain == s.road ? ROAD : EDGE;
                    b = d == 0 ? of[r.nextInt(of.length)].defaultBlockState() : d < 3 ? DIRT : STONE;
                } else if (land == null) b = steep || d > 3 ? STONE : d == 0 ? GRASS : DIRT;
                else b = steep || d <= 3 ? WildLands.ground(level, land, x, at, z, d, steep) : STONE;
                chunk.getSection(chunk.getSectionIndex(at)).setBlockState(x & 15, at & 15, z & 15, b, false);
            }
        }
        if (!any) return;
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.WORLD_SURFACE, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES));
        int from = SEA - 22 >> 2;
        chunk.fillBiomesFromNoise((x, y, z, sampler) -> {
            var here = y >= from ? raised[(x & 3) + (z & 3) * 4] : null;
            return here != null ? here.biome() : chunk.getSection(chunk.getSectionIndexFromSectionY(y >> 2)).getNoiseBiome(x & 3, y & 3, z & 3);
        }, level.getChunkSource().randomState().sampler());
        chunk.initializeLightSources();
        // new hills need a layer of light over them at once for whoever stands near
        for (int i = chunk.getSectionIndex(SEA); i < chunk.getSectionsCount(); i++)
            if (!chunk.getSection(i).hasOnlyAir()) level.getLightEngine().updateSectionStatus(net.minecraft.core.SectionPos.of(chunk.getPos(), chunk.getSectionYFromSectionIndex(i)), false);
        chunk.setLightCorrect(false);
        chunk.setUnsaved(true);
    }

    /** What the mainland's woods have besides plain nature: boulders, stumps and glowing mushrooms. */
    private static final java.util.Set<Block> GROWN = java.util.Set.of(Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.SHROOMLIGHT,
            Blocks.OAK_WOOD, Blocks.DARK_OAK_WOOD, Blocks.SPRUCE_WOOD, Blocks.BIRCH_WOOD);

    /** Whether a block is one of those, standing where the mainland was raised. */
    static boolean grown(ServerLevel level, BlockPos p, BlockState s) {
        var shape = GROWN.contains(s.getBlock()) && QuestWorld.mainland(level.getServer()) ? shape(level.getServer().getResourceManager()) : null;
        int y = shape == null ? 0 : shape.height(p.getX(), p.getZ());
        return y > 0 && p.getY() >= y - 2 && p.getY() < y + 32;
    }

    /** Whether a block is the mainland's own ground where it was raised, not something built on it since. */
    static boolean earth(ServerLevel level, BlockPos p, BlockState s) {
        var shape = QuestWorld.mainland(level.getServer()) ? shape(level.getServer().getResourceManager()) : null;
        if (shape == null || p.getY() > shape.height(p.getX(), p.getZ())) return false;
        int code = shape.code(p.getX(), p.getZ()), plain = code >= shape.pad ? code - shape.pad : code;
        if (plain == shape.road || plain == shape.edge) return List.of(plain == shape.road ? ROAD : EDGE).contains(s.getBlock());
        var land = plain > 0 && plain < shape.kinds.length ? WildLands.country(level, shape.kinds[plain]) : null;
        return land != null && (s == land.soil() || List.of(land.ground()).contains(s) || List.of(land.rock()).contains(s));
    }

    /** Whether a column is open water with nothing built in it or over it, up to where the land would reach. */
    private static boolean open(LevelChunk chunk, BlockPos.MutableBlockPos p, int x, int z, int top) {
        if (!water(chunk.getBlockState(p.set(x, SEA, z)))) return false;
        for (int y = Math.max(top, SEA) + 3; y > SEA; y--) {
            var s = chunk.getBlockState(p.set(x, y, z));
            if (!s.isAir() && !QuestWorld.natural(s)) return false;
        }
        for (int y = SEA; y > chunk.getMinBuildHeight(); y--) {
            var s = chunk.getBlockState(p.set(x, y, z));
            if (!water(s)) return QuestWorld.natural(s);
        }
        return false;
    }

    private static boolean water(BlockState s) {
        return !s.getFluidState().isEmpty() && (s.canBeReplaced() || s.is(Blocks.WATER) || s.is(Blocks.KELP) || s.is(Blocks.KELP_PLANT) || s.is(BlockTags.CORALS) || s.is(Blocks.SEA_PICKLE));
    }

    /** Sets trees, flowers, rocks and the rest on a filled chunk. The chunks round it must be filled too. */
    static void plant(ServerLevel level, LevelChunk chunk, Shape s) {
        var c = chunk.getPos();
        int code = s.code(c.getMiddleBlockX(), c.getMiddleBlockZ()), plain = code >= s.pad ? code - s.pad : code;
        if (plain >= s.kinds.length || s.height(c.getMiddleBlockX(), c.getMiddleBlockZ()) == 0) {            // a road or the shore runs through the middle
            plain = -1;
            for (int i = 0; i < 16 && plain < 0; i++) {
                int x = c.getMinBlockX() + (i & 3) * 5, z = c.getMinBlockZ() + (i >> 2) * 5, k = s.code(x, z);
                if (s.height(x, z) > SEA + 1 && k < s.kinds.length) plain = k;
            }
            if (plain < 0) return;
        }
        boolean home = plain == 0;
        var land = WildLands.country(level, home ? "clover_hills" : s.kinds[plain]);
        if (land == null) return;
        var r = RandomSource.create(c.toLong() * 0x5DEECE66DL + 15);
        int kind = plain;
        if (!home) for (var prop : land.props()) for (int i = WildLands.count(prop.tries(), r); i > 0; i--) {
            var at = spot(level, chunk, s, kind, r, WildProps.big(prop) ? 15 : 4);
            if (at != null) WildProps.place(level, prop, at, r);
        }
        for (var plant : land.plants()) for (int i = WildLands.count(home ? plant.tries() * .45 : plant.tries(), r); i > 0; i--) {
            var at = spot(level, chunk, s, kind, r, 3);
            if (at != null) plant.feature().value().place(level, level.getChunkSource().getGenerator(), r, at);
        }
    }

    /** A random spot in a chunk on this kind of land, this far from roads, landmarks and the water. */
    private static @Nullable BlockPos spot(ServerLevel level, LevelChunk chunk, Shape s, int kind, RandomSource r, int margin) {
        int x = chunk.getPos().getMinBlockX() + r.nextInt(16), z = chunk.getPos().getMinBlockZ() + r.nextInt(16), y = s.height(x, z);
        if (y <= SEA + 1 || s.code(x, z) != kind) return null;
        for (int dx = -margin; dx <= margin; dx += margin)
            for (int dz = -margin; dz <= margin; dz += margin) if (s.code(x + dx, z + dz) >= s.kinds.length || s.height(x + dx, z + dz) <= SEA) return null;
        var p = new BlockPos(x, y + 1, z);
        return level.isEmptyBlock(p) && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP) ? p : null;
    }

    /** Shows a finished chunk to whoever is near enough to see it. */
    static void show(ServerLevel level, LevelChunk chunk) {
        var seen = level.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false);
        if (seen.isEmpty()) return;
        var packet = new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null);
        for (var player : seen) player.connection.send(packet);
    }
}
