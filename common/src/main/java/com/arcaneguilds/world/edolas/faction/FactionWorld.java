package com.arcaneguilds.world.edolas.faction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * E3.1: where the factions hold ground in Edolas, set by staff until the Royal City (E2.1) and Extalia (E3.5)
 * are built. Royal land is the Royal Plains biome plus the city box; Extalia is a centre and a radius.
 */
public final class FactionWorld extends SavedData {
    private static final String NAME = "arcaneguilds_edolas_factions";

    public @Nullable BlockPos cityMin, cityMax;
    public @Nullable BlockPos extalia;
    public int extaliaRadius = 96;
    /** E3.5: once the sky island is built, Extalia only counts at or above this y (the city lies beneath it). */
    public int extaliaFloor = Integer.MIN_VALUE;
    /** The guild hall's barkeep: who it is and where it stands relative to the hall's origin. */
    public @Nullable java.util.UUID barkeep;
    public @Nullable net.minecraft.world.phys.Vec3 barkeepOffset;
    public float barkeepYaw;

    public static FactionWorld get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(FactionWorld::new, FactionWorld::load, null), NAME);
    }

    public boolean inCity(BlockPos pos) {
        return cityMin != null && cityMax != null
                && pos.getX() >= cityMin.getX() && pos.getX() <= cityMax.getX()
                && pos.getY() >= cityMin.getY() && pos.getY() <= cityMax.getY()
                && pos.getZ() >= cityMin.getZ() && pos.getZ() <= cityMax.getZ();
    }

    public boolean nearExtalia(BlockPos pos) {
        if (extalia == null || pos.getY() < extaliaFloor) return false;
        long dx = pos.getX() - extalia.getX(), dz = pos.getZ() - extalia.getZ();
        return dx * dx + dz * dz <= (long) extaliaRadius * extaliaRadius;
    }

    public void setCity(BlockPos a, BlockPos b) {
        cityMin = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        cityMax = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        setDirty();
    }

    static FactionWorld load(CompoundTag tag, HolderLookup.Provider lookup) {
        var w = new FactionWorld();
        w.cityMin = NbtUtils.readBlockPos(tag, "city_min").orElse(null);
        w.cityMax = NbtUtils.readBlockPos(tag, "city_max").orElse(null);
        w.extalia = NbtUtils.readBlockPos(tag, "extalia").orElse(null);
        if (tag.contains("extalia_radius")) w.extaliaRadius = tag.getInt("extalia_radius");
        if (tag.contains("extalia_floor")) w.extaliaFloor = tag.getInt("extalia_floor");
        if (tag.hasUUID("barkeep")) {
            w.barkeep = tag.getUUID("barkeep");
            w.barkeepOffset = new net.minecraft.world.phys.Vec3(tag.getDouble("barkeep_x"), tag.getDouble("barkeep_y"), tag.getDouble("barkeep_z"));
            w.barkeepYaw = tag.getFloat("barkeep_yaw");
        }
        return w;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        if (cityMin != null && cityMax != null) {
            tag.put("city_min", NbtUtils.writeBlockPos(cityMin));
            tag.put("city_max", NbtUtils.writeBlockPos(cityMax));
        }
        if (extalia != null) tag.put("extalia", NbtUtils.writeBlockPos(extalia));
        tag.putInt("extalia_radius", extaliaRadius);
        if (extaliaFloor != Integer.MIN_VALUE) tag.putInt("extalia_floor", extaliaFloor);
        if (barkeep != null && barkeepOffset != null) {
            tag.putUUID("barkeep", barkeep);
            tag.putDouble("barkeep_x", barkeepOffset.x);
            tag.putDouble("barkeep_y", barkeepOffset.y);
            tag.putDouble("barkeep_z", barkeepOffset.z);
            tag.putFloat("barkeep_yaw", barkeepYaw);
        }
        return tag;
    }
}
