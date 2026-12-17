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

    /** Mage level needed to use the Anima Gate (any prestige also counts). Staff can change it. */
    public static final int DEFAULT_GATE_LEVEL = 20;

    private BlockPos arrival;
    private BlockPos gate;
    private int gateLevel = DEFAULT_GATE_LEVEL;
    /** E4.5: whether players may use /warp edolas (staff can close it for events). Open by default. */
    private boolean warpOpen = true;
    /** E1.6: the three stray rifts in the Overworld, placed by staff (index = fragment number). */
    private final java.util.List<BlockPos> rifts = new java.util.ArrayList<>();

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

    /** Centre of the Anima Gate ring in the Overworld, or null until staff place it. */
    public BlockPos gate() {
        return gate;
    }

    public void setGate(BlockPos pos) {
        gate = pos == null ? null : pos.immutable();
        setDirty();
    }

    public java.util.List<BlockPos> rifts() {
        return java.util.Collections.unmodifiableList(rifts);
    }

    /** Places rift {@code index} (0..2) at a position, growing the list if needed. */
    public void setRift(int index, BlockPos pos) {
        while (rifts.size() <= index) rifts.add(null);
        rifts.set(index, pos.immutable());
        setDirty();
    }

    private void setRiftQuietly(int index, BlockPos pos) {
        while (rifts.size() <= index) rifts.add(null);
        rifts.set(index, pos);
    }

    public void clearRifts() {
        rifts.clear();
        setDirty();
    }

    public boolean warpOpen() {
        return warpOpen;
    }

    public void setWarpOpen(boolean open) {
        warpOpen = open;
        setDirty();
    }

    public int gateLevel() {
        return gateLevel;
    }

    public void setGateLevel(int level) {
        gateLevel = level;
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
        if (gate != null) tag.put("gate", NbtUtils.writeBlockPos(gate));
        tag.putInt("gate_level", gateLevel);
        tag.putBoolean("warp_open", warpOpen);
        var riftTag = new CompoundTag();
        for (int i = 0; i < rifts.size(); i++)
            if (rifts.get(i) != null) riftTag.put(Integer.toString(i), NbtUtils.writeBlockPos(rifts.get(i)));
        tag.put("rifts", riftTag);
        return tag;
    }

    public static EdolasData load(CompoundTag tag, Provider registries) {
        var data = new EdolasData();
        NbtUtils.readBlockPos(tag, "arrival").ifPresent(p -> data.arrival = p);
        NbtUtils.readBlockPos(tag, "gate").ifPresent(p -> data.gate = p);
        if (tag.contains("gate_level")) data.gateLevel = tag.getInt("gate_level");
        if (tag.contains("warp_open")) data.warpOpen = tag.getBoolean("warp_open");
        var riftTag = tag.getCompound("rifts");
        for (String key : riftTag.getAllKeys()) {
            int i = Integer.parseInt(key);
            NbtUtils.readBlockPos(riftTag, key).ifPresent(p -> data.setRiftQuietly(i, p));
        }
        return data;
    }
}
