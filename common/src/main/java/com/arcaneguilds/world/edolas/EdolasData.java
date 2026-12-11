package com.arcaneguilds.world.edolas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Edolas world data kept with the Overworld save: the arrival point (where the Gate drops you and
 * where you respawn until you've found a guild hall). Staff can move it with {@code /edolas arrival set}.
 */
public final class EdolasData extends SavedData {
    private static final String FILE = "arcaneguilds_edolas";
    private static final Factory<EdolasData> FACTORY = new Factory<>(EdolasData::new, EdolasData::load, null);
    /** How far from 0,0 to look for the Sycca Coast when no arrival point has been set. */
    static final int SEARCH_RADIUS = 1600;

    private BlockPos arrival;

    public static EdolasData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    public BlockPos storedArrival() {
        return arrival;
    }

    public void setArrival(BlockPos pos) {
        arrival = pos.immutable();
        setDirty();
    }

    /** The arrival point, found once (the Sycca Coast nearest 0,0, else 0,0) and then remembered. */
    public BlockPos arrival(ServerLevel edolas) {
        if (arrival == null) {
            BlockPos column = BlockPos.ZERO;
            var found = edolas.findClosestBiome3d(b -> b.is(Edolas.SYCCA_COAST), new BlockPos(0, 64, 0),
                    SEARCH_RADIUS, 32, 64);
            if (found != null) column = found.getFirst();
            setArrival(ground(edolas, column.getX(), column.getZ()));
        }
        return arrival;
    }

    /** The mainland surface at a column: below the floating-island band, never on an island. */
    public static BlockPos ground(ServerLevel edolas, int x, int z) {
        var chunk = edolas.getChunk(x >> 4, z >> 4);
        int top = Math.min(chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15), Edolas.ISLAND_BAND_BOTTOM - 1);
        var pos = new BlockPos.MutableBlockPos(x, top, z);
        while (pos.getY() > edolas.getMinBuildHeight() && !edolas.getBlockState(pos).blocksMotion()
                && edolas.getFluidState(pos).isEmpty()) pos.move(0, -1, 0);
        // Mainland stands at most a little above y 168; anything higher here is an island's underside.
        return pos.above().immutable();
    }

    @Override
    public CompoundTag save(CompoundTag tag, Provider registries) {
        if (arrival != null) tag.put("arrival", NbtUtils.writeBlockPos(arrival));
        return tag;
    }

    public static EdolasData load(CompoundTag tag, Provider registries) {
        var data = new EdolasData();
        NbtUtils.readBlockPos(tag, "arrival").ifPresent(p -> data.arrival = p);
        return data;
    }
}
