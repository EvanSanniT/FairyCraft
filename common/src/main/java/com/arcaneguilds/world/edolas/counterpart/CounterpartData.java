package com.arcaneguilds.world.edolas.counterpart;

import com.arcaneguilds.world.edolas.counterpart.CounterpartRules.State;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** E3.6: each player's time in Edolas and, once it has woken, their counterpart's record. */
public class CounterpartData extends SavedData {
    static final String NAME = "arcaneguilds_edolas_counterparts";

    /** One player's counterpart: who it mirrors, its trait, where it hides, how the story stands. */
    public static final class Record {
        public String name = "", trait = "";
        public int spot, precision;
        public State state = State.HIDDEN;
        /** The live entity while someone is near (not saved: it never outlives a visit). */
        public @Nullable UUID entity;

        public boolean finished() {
            return state == State.HELPED || state == State.FOUGHT;
        }
    }

    public final Map<UUID, Long> ticks = new HashMap<>();
    public final Map<UUID, Record> records = new HashMap<>();

    public static CounterpartData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(CounterpartData::new, CounterpartData::load, null), NAME);
    }

    public @Nullable Record record(UUID player) {
        return records.get(player);
    }

    static CounterpartData load(CompoundTag tag, HolderLookup.Provider lookup) {
        var d = new CounterpartData();
        var t = tag.getCompound("ticks");
        for (String k : t.getAllKeys()) {
            try {
                d.ticks.put(UUID.fromString(k), t.getLong(k));
            } catch (IllegalArgumentException ignored) {
                // an edited save: skip the bad key
            }
        }
        var rs = tag.getCompound("records");
        for (String k : rs.getAllKeys()) {
            try {
                var c = rs.getCompound(k);
                var r = new Record();
                r.name = c.getString("name");
                r.trait = c.getString("trait");
                r.spot = c.getInt("spot");
                r.precision = c.getInt("precision");
                r.state = State.valueOf(c.getString("state"));
                d.records.put(UUID.fromString(k), r);
            } catch (IllegalArgumentException ignored) {
                // an edited save: skip the bad record
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        var t = new CompoundTag();
        ticks.forEach((k, v) -> t.putLong(k.toString(), v));
        tag.put("ticks", t);
        var rs = new CompoundTag();
        records.forEach((k, r) -> {
            var c = new CompoundTag();
            c.putString("name", r.name);
            c.putString("trait", r.trait);
            c.putInt("spot", r.spot);
            c.putInt("precision", r.precision);
            c.putString("state", r.state.name());
            rs.put(k.toString(), c);
        });
        tag.put("records", rs);
        return tag;
    }
}
