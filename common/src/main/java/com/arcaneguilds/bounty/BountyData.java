package com.arcaneguilds.bounty;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The bounty board, saved with the world: who put how much on whom. */
public final class BountyData extends SavedData {
    private static final String FILE = "arcaneguilds_bounties";
    private static final Factory<BountyData> FACTORY = new Factory<>(BountyData::new, BountyData::load, null);

    /** target -> (placer -> Jewel), in the order they were placed. */
    private final Map<UUID, LinkedHashMap<UUID, Long>> bounties = new HashMap<>();
    /** Last known names, for the board when someone is offline. */
    private final Map<UUID, String> names = new HashMap<>();

    public static BountyData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    public void add(UUID target, String targetName, UUID placer, String placerName, long amount) {
        bounties.computeIfAbsent(target, k -> new LinkedHashMap<>()).merge(placer, amount, Long::sum);
        names.put(target, targetName);
        names.put(placer, placerName);
        setDirty();
    }

    public long total(UUID target) {
        var b = bounties.get(target);
        if (b == null) return 0;
        long sum = 0;
        for (long v : b.values()) sum += v;
        return sum;
    }

    /** Who put money on a target, and how much. Empty if none. */
    public Map<UUID, Long> on(UUID target) {
        var b = bounties.get(target);
        return b == null ? Map.of() : Map.copyOf(b);
    }

    /** Takes every bounty off a target, returning what was on them (placer -> Jewel). */
    public Map<UUID, Long> remove(UUID target) {
        var b = bounties.remove(target);
        if (b != null) setDirty();
        return b == null ? Map.of() : b;
    }

    /** Takes what these people put on a target off again, and leaves the rest. */
    public void remove(UUID target, java.util.Collection<UUID> placers) {
        var b = bounties.get(target);
        if (b == null || !b.keySet().removeAll(placers)) return;
        if (b.isEmpty()) bounties.remove(target);
        setDirty();
    }

    public String name(UUID id) {
        return names.getOrDefault(id, id.toString().substring(0, 8));
    }

    /** The most wanted, biggest bounty first. */
    public List<UUID> wanted() {
        List<UUID> out = new ArrayList<>(bounties.keySet());
        out.sort(Comparator.comparingLong(this::total).reversed().thenComparing(this::name));
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        bounties.forEach((target, by) -> by.forEach((placer, amount) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("target", target);
            e.putUUID("placer", placer);
            e.putLong("amount", amount);
            list.add(e);
        }));
        tag.put("bounties", list);
        CompoundTag n = new CompoundTag();
        names.forEach((id, name) -> n.putString(id.toString(), name));
        tag.put("names", n);
        return tag;
    }

    static BountyData load(CompoundTag tag, HolderLookup.Provider registries) {
        BountyData d = new BountyData();
        for (Tag t : tag.getList("bounties", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            d.bounties.computeIfAbsent(e.getUUID("target"), k -> new LinkedHashMap<>())
                    .merge(e.getUUID("placer"), e.getLong("amount"), Long::sum);
        }
        CompoundTag n = tag.getCompound("names");
        for (String k : n.getAllKeys()) d.names.put(UUID.fromString(k), n.getString(k));
        return d;
    }
}
