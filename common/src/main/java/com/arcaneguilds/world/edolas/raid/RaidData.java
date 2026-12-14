package com.arcaneguilds.world.edolas.raid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** E4.2: the hangar staff set, each player's last claimed week, and how often the raid has been cleared. */
public class RaidData extends SavedData {
    static final String NAME = "arcaneguilds_edolas_raid";

    public @Nullable BlockPos hangar;
    public final Map<UUID, Long> claimed = new HashMap<>();
    public int clears;

    public static RaidData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(RaidData::new, RaidData::load, null), NAME);
    }

    public long claimedWeek(UUID player) {
        return claimed.getOrDefault(player, -1L);
    }

    static RaidData load(CompoundTag tag, HolderLookup.Provider lookup) {
        var d = new RaidData();
        d.hangar = NbtUtils.readBlockPos(tag, "hangar").orElse(null);
        var c = tag.getCompound("claimed");
        for (String k : c.getAllKeys()) {
            try {
                d.claimed.put(UUID.fromString(k), c.getLong(k));
            } catch (IllegalArgumentException ignored) {
                // a hand-edited key; skip it
            }
        }
        d.clears = tag.getInt("clears");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        if (hangar != null) tag.put("hangar", NbtUtils.writeBlockPos(hangar));
        var c = new CompoundTag();
        claimed.forEach((k, v) -> c.putLong(k.toString(), v));
        tag.put("claimed", c);
        tag.putInt("clears", clears);
        return tag;
    }
}
