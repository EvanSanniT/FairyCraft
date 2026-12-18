package com.arcaneguilds.world.edolas.finale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/** E4.4: where the finale stands: warned, ready, run; the date staff picked; and the Exceed Village's spot. */
public class FinaleData extends SavedData {
    static final String NAME = "arcaneguilds_edolas_finale";

    public boolean warned, ready, done;
    /** Overworld game time staff scheduled it for, or -1. */
    public long date = -1;
    /** Where the Exceed Village goes, in the Overworld (staff pick it, outside the hub's authored area). */
    public @Nullable BlockPos village;
    public int settled;

    public static FinaleData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(FinaleData::new, FinaleData::load, null), NAME);
    }

    static FinaleData load(CompoundTag tag, HolderLookup.Provider lookup) {
        var d = new FinaleData();
        d.warned = tag.getBoolean("warned");
        d.ready = tag.getBoolean("ready");
        d.done = tag.getBoolean("done");
        d.date = tag.contains("date") ? tag.getLong("date") : -1;
        d.village = NbtUtils.readBlockPos(tag, "village").orElse(null);
        d.settled = tag.getInt("settled");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putBoolean("warned", warned);
        tag.putBoolean("ready", ready);
        tag.putBoolean("done", done);
        tag.putLong("date", date);
        if (village != null) tag.put("village", NbtUtils.writeBlockPos(village));
        tag.putInt("settled", settled);
        return tag;
    }
}
