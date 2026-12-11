package com.arcaneguilds.world.edolas.hall;

import com.arcaneguilds.world.edolas.Edolas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/** E2.2: the moving guild hall's saved state. Nothing happens until staff run /edolas hall start. */
public final class GuildHallData extends SavedData {
    private static final String FILE = "arcaneguilds_edolas_guild_hall";
    private static final Factory<GuildHallData> FACTORY = new Factory<>(GuildHallData::new, GuildHallData::load, null);

    ResourceKey<Level> dimension = Edolas.LEVEL;
    final List<BlockPos> sites = new ArrayList<>();
    int current;
    boolean active, placed, warned;
    long nextMove;
    int intervalMinutes = HallSchedule.DEFAULT_INTERVAL_MINUTES;

    public static GuildHallData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    public List<BlockPos> sites() {
        return List.copyOf(sites);
    }

    public int current() {
        return current;
    }

    public boolean active() {
        return active;
    }

    public boolean placed() {
        return placed;
    }

    public long nextMove() {
        return nextMove;
    }

    public int intervalMinutes() {
        return intervalMinutes;
    }

    public ResourceKey<Level> dimension() {
        return dimension;
    }

    /** For tests and staff tooling: where the hall lives and its sites. Resets the cycle. */
    public void configure(ResourceKey<Level> dimension, List<BlockPos> sites) {
        this.dimension = dimension;
        this.sites.clear();
        this.sites.addAll(sites);
        current = 0;
        placed = active = warned = false;
        nextMove = 0;
        setDirty();
    }

    /** Turns the moving cycle on or off and sets when the next move is due (epoch ms). */
    public void schedule(boolean active, long nextMove) {
        this.active = active;
        this.nextMove = nextMove;
        warned = false;
        setDirty();
    }

    void setSite(int index, BlockPos pos) {
        while (sites.size() <= index) sites.add(pos);
        sites.set(index, pos);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, Provider registries) {
        tag.putString("dimension", dimension.location().toString());
        var list = new CompoundTag();
        for (int i = 0; i < sites.size(); i++) list.put(String.valueOf(i), NbtUtils.writeBlockPos(sites.get(i)));
        tag.put("sites", list);
        tag.putInt("current", current);
        tag.putBoolean("active", active);
        tag.putBoolean("placed", placed);
        tag.putLong("next_move", nextMove);
        tag.putInt("interval_minutes", intervalMinutes);
        return tag;
    }

    public static GuildHallData load(CompoundTag tag, Provider registries) {
        var d = new GuildHallData();
        if (tag.contains("dimension"))
            d.dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dimension")));
        var list = tag.getCompound("sites");
        for (int i = 0; list.contains(String.valueOf(i)); i++)
            NbtUtils.readBlockPos(list, String.valueOf(i)).ifPresent(d.sites::add);
        d.current = tag.getInt("current");
        d.active = tag.getBoolean("active");
        d.placed = tag.getBoolean("placed");
        d.nextMove = tag.getLong("next_move");
        if (tag.contains("interval_minutes")) d.intervalMinutes = Math.max(1, tag.getInt("interval_minutes"));
        return d;
    }
}
