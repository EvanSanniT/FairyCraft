package com.arcaneguilds.world.edolas.wanted;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * E3.2: what the Royal Army took from each player, oldest first, waiting to be bought back. Also counts every
 * confiscation ever made (each one is logged too), so staff can spot duping.
 */
public final class ConfiscationData extends SavedData {
    private static final String NAME = "arcaneguilds_edolas_confiscations";
    /** Older stacks are dropped from a player's list beyond this many. */
    public static final int KEEP = 27;

    public final Map<UUID, List<ItemStack>> held = new HashMap<>();
    public long total;

    public static ConfiscationData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(ConfiscationData::new, ConfiscationData::load, null), NAME);
    }

    public List<ItemStack> of(UUID player) {
        return held.computeIfAbsent(player, k -> new ArrayList<>());
    }

    public void add(UUID player, ItemStack stack) {
        var list = of(player);
        list.add(stack.copy());
        while (list.size() > KEEP) list.remove(0);
        total++;
        setDirty();
    }

    static ConfiscationData load(CompoundTag tag, HolderLookup.Provider lookup) {
        var d = new ConfiscationData();
        d.total = tag.getLong("total");
        var players = tag.getCompound("players");
        for (String key : players.getAllKeys()) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            var list = new ArrayList<ItemStack>();
            for (Tag t : players.getList(key, Tag.TAG_COMPOUND)) ItemStack.parse(lookup, t).ifPresent(list::add);
            if (!list.isEmpty()) d.held.put(id, list);
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putLong("total", total);
        var players = new CompoundTag();
        for (var e : held.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            var list = new ListTag();
            for (ItemStack s : e.getValue()) if (!s.isEmpty()) list.add(s.save(lookup));
            players.put(e.getKey().toString(), list);
        }
        tag.put("players", players);
        return tag;
    }
}
