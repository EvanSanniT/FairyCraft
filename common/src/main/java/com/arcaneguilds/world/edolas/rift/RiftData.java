package com.arcaneguilds.world.edolas.rift;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/** E4.3: the rift's region (the Fairy Tail guild building), when it opens, and whether it's a rehearsal. */
public class RiftData extends SavedData {
    static final String NAME = "arcaneguilds_anima_rift";

    public @Nullable ResourceKey<Level> dimension;
    public @Nullable BlockPos from, to;
    /** Overworld game time of T-0, or -1 when nothing is scheduled. */
    public long opensAt = -1;
    /** A rehearsal moves everyone but gives no rewards and marks nobody as having gone through. */
    public boolean rehearsal;
    public int runs;

    public static RiftData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(RiftData::new, RiftData::load, null), NAME);
    }

    public boolean hasRegion() {
        return dimension != null && from != null && to != null;
    }

    public BlockPos centre() {
        return new BlockPos((from.getX() + to.getX()) / 2, Math.max(from.getY(), to.getY()), (from.getZ() + to.getZ()) / 2);
    }

    static RiftData load(CompoundTag tag, HolderLookup.Provider lookup) {
        var d = new RiftData();
        if (tag.contains("dimension"))
            d.dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dimension")));
        d.from = NbtUtils.readBlockPos(tag, "from").orElse(null);
        d.to = NbtUtils.readBlockPos(tag, "to").orElse(null);
        d.opensAt = tag.contains("opens_at") ? tag.getLong("opens_at") : -1;
        d.rehearsal = tag.getBoolean("rehearsal");
        d.runs = tag.getInt("runs");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        if (dimension != null) tag.putString("dimension", dimension.location().toString());
        if (from != null) tag.put("from", NbtUtils.writeBlockPos(from));
        if (to != null) tag.put("to", NbtUtils.writeBlockPos(to));
        tag.putLong("opens_at", opensAt);
        tag.putBoolean("rehearsal", rehearsal);
        tag.putInt("runs", runs);
        return tag;
    }
}
