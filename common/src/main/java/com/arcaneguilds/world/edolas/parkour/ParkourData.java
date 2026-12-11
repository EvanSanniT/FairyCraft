package com.arcaneguilds.world.edolas.parkour;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** E2.5: the Capital Parkour's saved state: stage count, leaderboards, first clears, and where its board stands. */
public class ParkourData extends SavedData {
    static final String NAME = "arcaneguilds_edolas_parkour";

    public int stages = ParkourRules.DEFAULT_STAGES;
    public final ParkourRules.Board allTime = new ParkourRules.Board();
    public final ParkourRules.Board weekly = new ParkourRules.Board();
    public String week = "";
    public final Set<UUID> cleared = new HashSet<>();
    public @Nullable GlobalPos board;

    public static ParkourData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(ParkourData::new, ParkourData::load, null), NAME);
    }

    /** Starts a new week's board if the week has turned. True if it did. */
    public boolean rollWeek(String now) {
        if (now.equals(week)) return false;
        week = now;
        weekly.clear();
        setDirty();
        return true;
    }

    static ParkourData load(CompoundTag tag, HolderLookup.Provider lookup) {
        var d = new ParkourData();
        d.stages = tag.contains("stages") ? tag.getInt("stages") : ParkourRules.DEFAULT_STAGES;
        read(tag.getList("all_time", Tag.TAG_COMPOUND), d.allTime);
        read(tag.getList("weekly", Tag.TAG_COMPOUND), d.weekly);
        d.week = tag.getString("week");
        for (Tag t : tag.getList("cleared", Tag.TAG_INT_ARRAY)) d.cleared.add(net.minecraft.nbt.NbtUtils.loadUUID(t));
        if (tag.contains("board"))
            d.board = GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("board")).result().orElse(null);
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putInt("stages", stages);
        tag.put("all_time", write(allTime));
        tag.put("weekly", write(weekly));
        tag.putString("week", week);
        var list = new ListTag();
        for (UUID id : cleared) list.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        tag.put("cleared", list);
        if (board != null) GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, board).result().ifPresent(t -> tag.put("board", t));
        return tag;
    }

    private static void read(ListTag list, ParkourRules.Board into) {
        for (int i = 0; i < list.size(); i++) {
            var e = list.getCompound(i);
            into.submit(new ParkourRules.Entry(e.getUUID("id"), e.getString("name"), e.getInt("ticks")));
        }
    }

    private static ListTag write(ParkourRules.Board board) {
        var list = new ListTag();
        for (var e : board.all()) {
            var t = new CompoundTag();
            t.putUUID("id", e.id());
            t.putString("name", e.name());
            t.putInt("ticks", e.ticks());
            list.add(t);
        }
        return list;
    }
}
