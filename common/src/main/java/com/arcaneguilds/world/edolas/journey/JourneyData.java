package com.arcaneguilds.world.edolas.journey;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/** E3.8: journey landmarks staff placed by hand (Louen, the black market, a Legion roost...), by name. */
public class JourneyData extends SavedData {
    static final String NAME = "arcaneguilds_edolas_journey";

    public final Map<String, BlockPos> landmarks = new HashMap<>();

    public static JourneyData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(JourneyData::new, JourneyData::load, null), NAME);
    }

    static JourneyData load(CompoundTag tag, HolderLookup.Provider lookup) {
        var d = new JourneyData();
        var l = tag.getCompound("landmarks");
        for (String k : l.getAllKeys()) NbtUtils.readBlockPos(l, k).ifPresent(p -> d.landmarks.put(k, p));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        var l = new CompoundTag();
        landmarks.forEach((k, p) -> l.put(k, NbtUtils.writeBlockPos(p)));
        tag.put("landmarks", l);
        return tag;
    }
}
