package com.arcaneguilds.civic;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** World-owned deeds and escrow. Quotes never reuse an ID, including after a restart. */
final class CivicData extends SavedData {
    private static final Factory<CivicData> FACTORY = new Factory<>(CivicData::new, CivicData::load, null);
    private final Map<UUID, BlockPos> deeds = new HashMap<>();
    private final NavigableMap<Long, Lot> stock = new TreeMap<>();
    private final Map<UUID, Long> vendors = new HashMap<>();
    private long last;

    static CivicData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_civic");
    }

    record Lot(long id, UUID seller, String name, String item, int count, int price) {
        boolean valid() {
            return id > 0 && name.length() <= 32 && count > 0 && count <= 64
                    && price >= 100 && price <= 500_000 && !item.isBlank();
        }
    }

    BlockPos home(UUID owner) { return deeds.get(owner); }

    void register(UUID owner, BlockPos bed) {
        deeds.put(owner, bed);
        setDirty();
    }

    Lot quote(long id) { return stock.get(id); }
    Lot offer(UUID player) { return stock.get(vendors.getOrDefault(player, 0L)); }
    List<Lot> page(int index) {
        return stock.descendingMap().values().stream().skip(6L * (index - 1)).limit(6).toList();
    }

    boolean list(UUID seller, String name, String item, int count, int price) {
        Lot lot = new Lot(last + 1, seller, name, item, count, price);
        if (!lot.valid() || vendors.containsKey(seller)) return false;
        last = lot.id;
        vendors.put(seller, last);
        stock.put(last, lot);
        setDirty();
        return true;
    }

    void remove(Lot lot) {
        if (stock.remove(lot.id, lot)) {
            vendors.remove(lot.seller, lot.id);
            setDirty();
        }
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registry) {
        var homes = new ListTag();
        deeds.forEach((owner, pos) -> {
            var h = new CompoundTag();
            h.putUUID("owner", owner);
            h.putLong("bed", pos.asLong());
            homes.add(h);
        });
        var lots = new ListTag();
        for (Lot lot : stock.values()) {
            var row = new CompoundTag();
            row.putLong("id", lot.id);
            row.putUUID("seller", lot.seller);
            row.putString("name", lot.name);
            row.putString("item", lot.item);
            row.putInt("count", lot.count);
            row.putInt("price", lot.price);
            lots.add(row);
        }
        tag.putLong("last", last);
        tag.put("deeds", homes);
        tag.put("lots", lots);
        return tag;
    }

    static CivicData load(CompoundTag tag, HolderLookup.Provider registry) {
        var data = new CivicData();
        data.last = Math.max(0, tag.getLong("last"));
        for (var e : tag.getList("deeds", Tag.TAG_COMPOUND)) {
            var row = (CompoundTag)e;
            if (row.hasUUID("owner")) data.deeds.put(row.getUUID("owner"), BlockPos.of(row.getLong("bed")));
        }
        for (var e : tag.getList("lots", Tag.TAG_COMPOUND)) {
            var row = (CompoundTag)e;
            if (!row.hasUUID("seller")) continue;
            var lot = new Lot(row.getLong("id"), row.getUUID("seller"), row.getString("name"),
                    row.getString("item"), row.getInt("count"), row.getInt("price"));
            if (!lot.valid() || data.vendors.containsKey(lot.seller) || data.stock.containsKey(lot.id)) continue;
            data.last = Math.max(data.last, lot.id);
            data.stock.put(lot.id, lot);
            data.vendors.put(lot.seller, lot.id);
        }
        return data;
    }
}
