package com.arcaneguilds.world.edolas.city;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * Step E2.1: where the Royal City stands and how far its build has got, saved with the Overworld. The origin is the
 * north-west inner corner of the walls at street level. A build in progress resumes after a restart.
 */
public final class RoyalCityData extends SavedData {
    private static final String NAME = "arcaneguilds_edolas_royal_city";

    public enum State { NONE, BUILDING, BUILT }

    public @Nullable BlockPos origin;
    public State state = State.NONE;
    /** The layout version the city was (or is being) built at. */
    public int version;
    /** The next groundwork slice to place while building. */
    public int nextSlice;

    public static RoyalCityData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(RoyalCityData::new, RoyalCityData::load, null), NAME);
    }

    static RoyalCityData load(CompoundTag tag, HolderLookup.Provider lookup) {
        var d = new RoyalCityData();
        d.origin = NbtUtils.readBlockPos(tag, "origin").orElse(null);
        try {
            d.state = State.valueOf(tag.getString("state"));
        } catch (IllegalArgumentException e) {
            d.state = State.NONE;
        }
        if (d.origin == null) d.state = State.NONE;
        d.version = tag.getInt("version");
        d.nextSlice = tag.getInt("next_slice");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        if (origin != null) tag.put("origin", NbtUtils.writeBlockPos(origin));
        tag.putString("state", state.name());
        tag.putInt("version", version);
        tag.putInt("next_slice", nextSlice);
        return tag;
    }
}
