package com.arcaneguilds.pet;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Who has which pets, saved with the world so pets can be given to players who are offline. */
public final class PetData extends SavedData {
    private static final String FILE = "arcaneguilds_pets";
    private static final Factory<PetData> FACTORY = new Factory<>(PetData::new, PetData::load, null);

    static final class Person {
        /** Ids, not {@link PetKind}s, so a pet this version doesn't know is kept. */
        final Set<String> owned = new LinkedHashSet<>();
        final Map<String, String> names = new HashMap<>();
        /** The pet that is out, or "". */
        String out = "";
        boolean noNames;
    }

    private final Map<UUID, Person> people = new HashMap<>();

    public static PetData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    /** This player's pets, to read. */
    Person of(UUID id) {
        return people.getOrDefault(id, new Person());
    }

    /** This player's pets, to change. */
    Person edit(UUID id) {
        setDirty();
        return people.computeIfAbsent(id, k -> new Person());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var list = new ListTag();
        people.forEach((id, p) -> {
            var e = new CompoundTag();
            e.putUUID("id", id);
            var owned = new ListTag();
            for (String pet : p.owned) owned.add(StringTag.valueOf(pet));
            e.put("owned", owned);
            var names = new CompoundTag();
            p.names.forEach(names::putString);
            e.put("names", names);
            e.putString("out", p.out);
            e.putBoolean("no_names", p.noNames);
            list.add(e);
        });
        tag.put("people", list);
        return tag;
    }

    public static PetData load(CompoundTag tag, HolderLookup.Provider registries) {
        var d = new PetData();
        for (Tag t : tag.getList("people", Tag.TAG_COMPOUND)) {
            var e = (CompoundTag) t;
            if (!e.hasUUID("id")) continue;
            var p = new Person();
            for (Tag pet : e.getList("owned", Tag.TAG_STRING)) p.owned.add(pet.getAsString());
            var names = e.getCompound("names");
            for (String pet : names.getAllKeys()) p.names.put(pet, names.getString(pet));
            p.out = e.getString("out");
            p.noNames = e.getBoolean("no_names");
            d.people.put(e.getUUID("id"), p);
        }
        return d;
    }
}
