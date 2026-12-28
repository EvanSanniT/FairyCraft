package com.arcaneguilds.relic;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Who found which copy of which relic, for good: a number is never given out twice. */
public final class RelicData extends SavedData {
    private static final Factory<RelicData> FACTORY = new Factory<>(RelicData::new, RelicData::load, null);

    /** {@code day} counts UTC days. The number is the place in the list. */
    public record Find(UUID who, String name, long day) {}

    private final Map<Relic, List<Find>> finds = new EnumMap<>(Relic.class);

    public static RelicData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_relics");
    }

    public List<Find> of(Relic r) {
        return List.copyOf(finds.getOrDefault(r, List.of()));
    }

    /** The number of the copy {@code who} found now, or 0 when they found one before or there are none left. */
    int find(Relic r, UUID who, String name, long day) {
        var list = finds.computeIfAbsent(r, k -> new ArrayList<>());
        if (list.size() >= Relic.COPIES || list.stream().anyMatch(f -> f.who.equals(who))) return 0;
        list.add(new Find(who, name, day));
        setDirty();
        return list.size();
    }

    boolean open(Relic r, UUID who) {
        var list = finds.getOrDefault(r, List.of());
        return list.size() < Relic.COPIES && list.stream().noneMatch(f -> f.who.equals(who));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        finds.forEach((r, all) -> {
            var list = new ListTag();
            for (var f : all) {
                var t = new CompoundTag();
                t.putUUID("who", f.who);
                t.putString("name", f.name);
                t.putLong("day", f.day);
                list.add(t);
            }
            tag.put(r.id(), list);
        });
        return tag;
    }

    public static RelicData load(CompoundTag tag, HolderLookup.Provider registries) {
        var d = new RelicData();
        for (var r : Relic.values()) {
            var list = new ArrayList<Find>();
            for (Tag t : tag.getList(r.id(), Tag.TAG_COMPOUND))
                if (t instanceof CompoundTag f && f.hasUUID("who")) list.add(new Find(f.getUUID("who"), f.getString("name"), f.getLong("day")));
            if (!list.isEmpty()) d.finds.put(r, list);
        }
        return d;
    }
}
