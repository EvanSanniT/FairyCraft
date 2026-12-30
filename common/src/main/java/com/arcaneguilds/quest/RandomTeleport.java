package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.land.LandData;
import com.arcaneguilds.world.bank.SkyBank;
import com.arcaneguilds.world.edolas.EdolasData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import org.jetbrains.annotations.Nullable;

/**
 * Where a random teleport (FTB Essentials' /rtp) may land: out in the wilds, well past Fiore, clear of everything built
 * or watched over, and on dry ground under the open sky. The other mod still rolls the spots. {@link #promising} turns
 * most bad ones down from saved data and the land's own pattern, without loading a chunk; {@link #ground} then looks
 * for a place to stand in the one chunk that was loaded. Server thread only.
 */
public final class RandomTeleport {
    private RandomTeleport() {}

    /** On the Fiore map nobody lands nearer to the middle of the world than this: Fiore ends 500 blocks before it. */
    public static final int NEAREST = Provinces.OUTER + 500;
    /** Blocks kept clear round quest places, zones, guild land and the like. */
    public static final int AWAY = 150;
    /** One search loads this many chunks at most, all in one tick, so it can't hold the server up for long. */
    public static final int MAX_CHUNKS = 6;
    /** Seas and rivers, ours too: the other mod only knows Minecraft's oceans. */
    public static final TagKey<Biome> WATERY = TagKey.create(Registries.BIOME, ArcaneGuilds.id("watery"));
    private static final int AWAY_CHUNKS = (AWAY + 15) / 16;
    /** The least room between the nearest and the farthest spot on the Fiore map, whatever the other mod's config says. */
    private static final int ROOM = 3000;
    /** Ground this far below where the land was made is the floor of a ravine, a sinkhole or a pit. */
    private static final int SUNK = 4;
    /** And a place this far above it is the top of a crystal, a rock or a roof: only if the chunk has nothing else. */
    private static final int RAISED = 3;

    private static int chunks;

    /** A player's search starts. */
    public static void begin() {
        chunks = 0;
    }

    /** The least distance from the middle of the world, in place of the configured {@code min}. */
    public static int nearest(ServerLevel level, int min) {
        return fiore(level) ? Math.max(min, NEAREST) : min;
    }

    /** The greatest distance, in place of the configured {@code max}: never past the corners of the world border. */
    public static int farthest(ServerLevel level, int min, int max) {
        if (!fiore(level)) return max;
        int least = nearest(level, min);
        var border = level.getWorldBorder();
        double corner = Math.hypot(Math.max(Math.abs(border.getMinX()), Math.abs(border.getMaxX())),
                Math.max(Math.abs(border.getMinZ()), Math.abs(border.getMaxZ())));
        return Math.max(least, (int) Math.min(Math.max(max, least + ROOM), corner));
    }

    /** Whether a spot is clear of quests, zones, guilds and Fiore. Only its x and z count. */
    public static boolean allows(ServerLevel level, BlockPos pos) {
        var server = level.getServer();
        int x = pos.getX(), z = pos.getZ(), cx = x >> 4, cz = z >> 4;
        var land = LandData.get(server);
        String dim = level.dimension().location().toString();
        for (var zone : land.zones()) if (zone.box().touchesChunk(dim, cx, cz, AWAY_CHUNKS)) return false;
        for (var place : QuestPlaces.of(server).all().values())
            if (place.dimension() == level.dimension() && near(place.pos(), x, z, AWAY + place.radius())) return false;
        if (level.dimension() != Level.OVERWORLD) return true;
        if (fiore(level) && Math.hypot(x, z) < NEAREST || QuestWorld.inFiore(level, pos, AWAY)) return false;
        if (near(level.getSharedSpawnPos(), x, z, AWAY)) return false;
        var edolas = EdolasData.get(server);
        if (near(edolas.gate(), x, z, AWAY)) return false;
        for (var rift : edolas.rifts()) if (near(rift, x, z, AWAY)) return false;
        for (var s : QuestWorld.Data.get(server).stands.values()) if (s.near(x, z, x, z, AWAY)) return false;
        for (int dx = -AWAY_CHUNKS; dx <= AWAY_CHUNKS; dx++)
            for (int dz = -AWAY_CHUNKS; dz <= AWAY_CHUNKS; dz++)
                if (land.owner(ChunkPos.asLong(cx + dx, cz + dz)) != null || SkyBank.touchesChunk(level, new ChunkPos(cx + dx, cz + dz))) return false;
        return !WildLands.seaOrLandmark(level, x, z, AWAY);
    }

    private static boolean near(@Nullable BlockPos what, int x, int z, int gap) {
        return what != null && Math.abs(what.getX() - x) <= gap && Math.abs(what.getZ() - z) <= gap;
    }

    /** Whether a rolled spot is worth loading its chunk for: allowed, on land, and this search may still load one. */
    public static boolean promising(ServerLevel level, BlockPos pos) {
        return chunks < MAX_CHUNKS && allows(level, pos) && dry(level, pos.getX(), pos.getZ());
    }

    /** Whether the land's pattern has solid ground here with no sea, river or lake on it. */
    private static boolean dry(ServerLevel level, int x, int z) {
        if (level.dimensionType().hasCeiling()) return true;
        int top = made(level, x, z, Heightmap.Types.WORLD_SURFACE_WG);
        return top > level.getMinBuildHeight() && top == made(level, x, z, Heightmap.Types.OCEAN_FLOOR_WG)
                && !level.getBiome(new BlockPos(x, top, z)).is(WATERY);
    }

    /** The first free height over the land as it was made, before caves, plants and players. */
    private static int made(ServerLevel level, int x, int z, Heightmap.Types type) {
        var source = level.getChunkSource();
        return source.getGenerator().getBaseHeight(x, z, type, level, source.randomState());
    }

    /**
     * The block to land on in the chunk of {@code near}, as close to it as can be, or null if nowhere in that chunk will
     * do. Loads that chunk and no other. Not for worlds with a roof.
     */
    public static @Nullable BlockPos ground(ServerLevel level, BlockPos near) {
        chunks++;
        BlockPos raised = null;
        for (var p : BlockPos.spiralAround(near, 15, Direction.EAST, Direction.SOUTH)) {
            // the outermost columns are left out: their neighbours lie in other chunks
            int x = p.getX() & 15, z = p.getZ() & 15;
            if (x == 0 || x == 15 || z == 0 || z == 15 || p.getX() >> 4 != near.getX() >> 4 || p.getZ() >> 4 != near.getZ() >> 4) continue;
            var ground = surface(level, p.getX(), p.getZ());
            if (ground == null || !level.getWorldBorder().isWithinBounds(ground) || !allows(level, ground)) continue;
            if (ground.getY() + 1 <= made(level, p.getX(), p.getZ(), Heightmap.Types.OCEAN_FLOOR_WG) + RAISED) return ground;
            if (raised == null) raised = ground;
        }
        return raised;
    }

    /** The other mod's question, answered: the block to land on, at y 0 if there is none. Under a roof its own answer stands. */
    public static BlockPos landing(ServerLevel level, Heightmap.Types type, BlockPos pos) {
        if (level.dimensionType().hasCeiling()) {
            chunks++;
            return level.getHeightmapPos(type, pos);
        }
        var ground = ground(level, pos);
        return ground == null ? pos.atY(0) : ground;
    }

    /**
     * The block to stand on in one column, or null. From the sky down everything has to be open until solid, natural
     * ground: so never a cave, an overhang, a tree top, water, ice or anything that hurts.
     */
    public static @Nullable BlockPos surface(ServerLevel level, int x, int z) {
        var pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
        while (pos.getY() >= level.getMinBuildHeight() && open(level, pos)) pos.move(Direction.DOWN);
        if (pos.getY() < level.getMinBuildHeight()) return null;
        var ground = pos.immutable();
        var state = level.getBlockState(ground);
        if (!firm(level, ground, state)) return null;
        if (state.getBlock() instanceof FallingBlock && FallingBlock.isFree(level.getBlockState(ground.below()))) return null;
        for (int down = 1; down <= 2; down++) if (!level.getFluidState(ground.below(down)).isEmpty()) return null;
        for (var beside : BlockPos.betweenClosed(ground.offset(-1, 0, -1), ground.offset(1, 2, 1))) {
            var s = level.getBlockState(beside);
            if (!s.getFluidState().isEmpty() || hurts(s)) return null;
        }
        return ground.getY() + 1 < made(level, x, z, Heightmap.Types.OCEAN_FLOOR_WG) - SUNK ? null : ground;
    }

    /** Whether a player's body fits through this block: air, grass, flowers, a thin layer of snow. */
    private static boolean open(ServerLevel level, BlockPos pos) {
        var s = level.getBlockState(pos);
        return s.isAir() || s.getFluidState().isEmpty() && s.getCollisionShape(level, pos).isEmpty() && !hurts(s) && !s.is(BlockTags.PORTALS);
    }

    private static boolean firm(ServerLevel level, BlockPos pos, BlockState s) {
        return s.isCollisionShapeFullBlock(level, pos) && s.getFluidState().isEmpty() && !hurts(s) && !s.is(BlockTags.ICE)
                && !s.is(BlockTags.LEAVES) && !(s.getBlock() instanceof LeavesBlock) && !s.is(BlockTags.LOGS)
                && !s.is(BlockTags.WART_BLOCKS) && !(s.getBlock() instanceof HugeMushroomBlock);
    }

    /** Lava, fire, magma, cactus, powder snow, berry bushes and the like. */
    public static boolean hurts(BlockState s) {
        return EntityType.PLAYER.isBlockDangerous(s);
    }

    private static boolean fiore(ServerLevel level) {
        return level.dimension() == Level.OVERWORLD && QuestWorld.hub();
    }
}
