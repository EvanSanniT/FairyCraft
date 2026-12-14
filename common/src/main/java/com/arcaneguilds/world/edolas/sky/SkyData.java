package com.arcaneguilds.world.edolas.sky;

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

/** E3.5: where the sky builds stand (once built) and how far each player is in the exiles' questline. */
public class SkyData extends SavedData {
    static final String NAME = "arcaneguilds_edolas_sky";

    /** Extalia's centre on its top surface; null until built. */
    public @Nullable BlockPos extalia, crystal, archive, farm, throne;
    public boolean built;
    public final Map<UUID, Integer> quest = new HashMap<>();
    /** The Royal transport in the air (null between flights), its next waypoint, and when the next one lifts off. */
    public @Nullable UUID ship;
    public int leg;
    public long nextFlight = -1;

    public static SkyData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(SkyData::new, SkyData::load, null), NAME);
    }

    public int stage(UUID player) {
        return quest.getOrDefault(player, ExileRules.NEW);
    }

    public void setStage(UUID player, int stage) {
        if (stage == ExileRules.NEW) quest.remove(player);
        else quest.put(player, stage);
        setDirty();
    }

    private static @Nullable BlockPos pos(CompoundTag tag, String key) {
        return NbtUtils.readBlockPos(tag, key).orElse(null);
    }

    private static void pos(CompoundTag tag, String key, @Nullable BlockPos p) {
        if (p != null) tag.put(key, NbtUtils.writeBlockPos(p));
    }

    static SkyData load(CompoundTag tag, HolderLookup.Provider lookup) {
        var d = new SkyData();
        d.built = tag.getBoolean("built");
        d.extalia = pos(tag, "extalia");
        d.crystal = pos(tag, "crystal");
        d.archive = pos(tag, "archive");
        d.farm = pos(tag, "farm");
        d.throne = pos(tag, "throne");
        if (tag.hasUUID("ship")) d.ship = tag.getUUID("ship");
        d.leg = tag.getInt("leg");
        d.nextFlight = tag.contains("next_flight") ? tag.getLong("next_flight") : -1;
        var q = tag.getCompound("quest");
        for (String k : q.getAllKeys()) {
            try {
                d.quest.put(UUID.fromString(k), q.getInt(k));
            } catch (IllegalArgumentException ignored) {
                // a bad key in an edited save: skip it
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putBoolean("built", built);
        pos(tag, "extalia", extalia);
        pos(tag, "crystal", crystal);
        pos(tag, "archive", archive);
        pos(tag, "farm", farm);
        pos(tag, "throne", throne);
        if (ship != null) tag.putUUID("ship", ship);
        tag.putInt("leg", leg);
        tag.putLong("next_flight", nextFlight);
        var q = new CompoundTag();
        quest.forEach((k, v) -> q.putInt(k.toString(), v));
        tag.put("quest", q);
        return tag;
    }
}
