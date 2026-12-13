package com.arcaneguilds.world.edolas.mobs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/** E3.4: how much Lacrima Ore has been mined out of each Edolas chunk. Mined-out land is where Drained Husks rise. */
public final class MinedLand extends SavedData {
    private static final String NAME = "arcaneguilds_edolas_mined";
    final Map<Long, Integer> mined = new HashMap<>();

    public static MinedLand get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(MinedLand::new, MinedLand::load, null), NAME);
    }

    public void oreMined(BlockPos pos) {
        mined.merge(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4), 1, Integer::sum);
        setDirty();
    }

    /** Ore mined in the 3×3 chunks around {@code pos}. */
    public int around(BlockPos pos) {
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4, n = 0;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) n += mined.getOrDefault(ChunkPos.asLong(cx + dx, cz + dz), 0);
        return n;
    }

    public void clear() {
        mined.clear();
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        long[] keys = new long[mined.size()];
        int[] counts = new int[mined.size()];
        int i = 0;
        for (var e : mined.entrySet()) {
            keys[i] = e.getKey();
            counts[i++] = e.getValue();
        }
        tag.putLongArray("chunks", keys);
        tag.putIntArray("counts", counts);
        return tag;
    }

    static MinedLand load(CompoundTag tag, HolderLookup.Provider registries) {
        var d = new MinedLand();
        long[] keys = tag.getLongArray("chunks");
        int[] counts = tag.getIntArray("counts");
        for (int i = 0; i < Math.min(keys.length, counts.length); i++) d.mined.put(keys[i], counts[i]);
        return d;
    }
}
