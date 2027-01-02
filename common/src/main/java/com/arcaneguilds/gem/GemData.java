package com.arcaneguilds.gem;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Gems and what was bought with them, saved with the world. */
public final class GemData extends SavedData {
    private static final String FILE = "arcaneguilds_gems";
    private static final Factory<GemData> FACTORY = new Factory<>(GemData::new, GemData::load, null);

    /** One line of a player's history; {@code at} is in epoch milliseconds. */
    public record Entry(long at, long change, String why) {}

    record Home(String dim, double x, double y, double z, float yaw) {}

    /** A delivery from the web store. */
    record Order(UUID who, long gems, boolean refunded) {}

    /** A festival that was paid for and isn't over yet. */
    record Festival(UUID who, long gems, long before) {}

    static final class Person {
        /** Below zero after a refund of gems that were already spent. */
        long gems;
        /** Whether they ever had any, so the balance on screen only shows to those who use it. */
        boolean ever;
        final List<Entry> log = new ArrayList<>();
        int homesBought;
        final Map<String, Home> homes = new LinkedHashMap<>();
        /** Whether the homes they had in FTB Essentials were copied here, so deleted ones don't come back. */
        boolean homesBrought;
        boolean lacrima, lacrimaOff;
    }

    private final Map<UUID, Person> people = new HashMap<>();
    /** Every order ever delivered: the store may send a command twice, but it pays once. */
    final Map<String, Order> orders = new HashMap<>();
    long festivalAt;
    /** Whether the Wayfarer's Lacrima is sold. Off by itself: Minecraft's usage guidelines forbid selling an advantage. */
    boolean sellsLacrima;
    Festival festival;

    public static GemData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    /** To read. */
    Person of(UUID id) {
        return people.getOrDefault(id, new Person());
    }

    /** To change. */
    Person edit(UUID id) {
        setDirty();
        return people.computeIfAbsent(id, k -> new Person());
    }

    void change(UUID id, long by, String why) {
        var p = edit(id);
        p.gems += by;
        p.ever = true;
        p.log.addFirst(new Entry(System.currentTimeMillis(), by, why));
        while (p.log.size() > GemRules.HISTORY) p.log.removeLast();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var list = new ListTag();
        people.forEach((id, p) -> {
            var e = new CompoundTag();
            e.putUUID("id", id);
            e.putLong("gems", p.gems);
            e.putBoolean("ever", p.ever);
            e.putInt("homes_bought", p.homesBought);
            e.putBoolean("homes_brought", p.homesBrought);
            e.putBoolean("lacrima", p.lacrima);
            e.putBoolean("lacrima_off", p.lacrimaOff);
            var log = new ListTag();
            for (var l : p.log) {
                var o = new CompoundTag();
                o.putLong("at", l.at);
                o.putLong("change", l.change);
                o.putString("why", l.why);
                log.add(o);
            }
            e.put("log", log);
            var homes = new ListTag();
            p.homes.forEach((name, h) -> {
                var o = new CompoundTag();
                o.putString("name", name);
                o.putString("dim", h.dim);
                o.putDouble("x", h.x);
                o.putDouble("y", h.y);
                o.putDouble("z", h.z);
                o.putFloat("yaw", h.yaw);
                homes.add(o);
            });
            e.put("homes", homes);
            list.add(e);
        });
        tag.put("people", list);
        var done = new ListTag();
        orders.forEach((order, o) -> {
            var e = new CompoundTag();
            e.putString("order", order);
            e.putUUID("id", o.who);
            e.putLong("gems", o.gems);
            e.putBoolean("refunded", o.refunded);
            done.add(e);
        });
        tag.put("orders", done);
        tag.putLong("festival_at", festivalAt);
        tag.putBoolean("sells_lacrima", sellsLacrima);
        if (festival != null) {
            var f = new CompoundTag();
            f.putUUID("id", festival.who);
            f.putLong("gems", festival.gems);
            f.putLong("before", festival.before);
            tag.put("festival", f);
        }
        return tag;
    }

    public static GemData load(CompoundTag tag, HolderLookup.Provider registries) {
        var d = new GemData();
        d.sellsLacrima = tag.getBoolean("sells_lacrima");
        for (Tag t : tag.getList("people", Tag.TAG_COMPOUND)) {
            var e = (CompoundTag) t;
            if (!e.hasUUID("id")) continue;
            var p = new Person();
            p.gems = e.getLong("gems");
            p.ever = e.getBoolean("ever");
            p.homesBought = e.getInt("homes_bought");
            p.homesBrought = e.getBoolean("homes_brought");
            p.lacrima = e.getBoolean("lacrima");
            p.lacrimaOff = e.getBoolean("lacrima_off");
            for (Tag l : e.getList("log", Tag.TAG_COMPOUND)) {
                var o = (CompoundTag) l;
                p.log.add(new Entry(o.getLong("at"), o.getLong("change"), o.getString("why")));
            }
            for (Tag l : e.getList("homes", Tag.TAG_COMPOUND)) {
                var o = (CompoundTag) l;
                p.homes.put(o.getString("name"), new Home(o.getString("dim"), o.getDouble("x"), o.getDouble("y"), o.getDouble("z"), o.getFloat("yaw")));
            }
            d.people.put(e.getUUID("id"), p);
        }
        for (Tag t : tag.getList("orders", Tag.TAG_COMPOUND)) {
            var e = (CompoundTag) t;
            if (e.hasUUID("id")) d.orders.put(e.getString("order"), new Order(e.getUUID("id"), e.getLong("gems"), e.getBoolean("refunded")));
        }
        d.festivalAt = tag.getLong("festival_at");
        var f = tag.getCompound("festival");
        if (f.hasUUID("id")) d.festival = new Festival(f.getUUID("id"), f.getLong("gems"), f.getLong("before"));
        return d;
    }
}
