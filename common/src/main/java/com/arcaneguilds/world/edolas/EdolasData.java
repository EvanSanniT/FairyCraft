package com.arcaneguilds.world.edolas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Edolas world data kept with the Overworld save: the arrival point (where the Gate drops you and
 * where you respawn until you've found a guild hall). Staff can move it with {@code /edolas spawnpoint set}.
 */
public final class EdolasData extends SavedData {
    private static final String FILE = "arcaneguilds_edolas";
    private static final Factory<EdolasData> FACTORY = new Factory<>(EdolasData::new, EdolasData::load, null);
    /** How far from 0,0 to look for the Sycca Coast when no arrival point has been set. */
    static final int SEARCH_RADIUS = 1600;

    /** Mage level needed to use the Anima Gate (any prestige also counts). Staff can change it. */
    public static final int DEFAULT_GATE_LEVEL = 20;

    private BlockPos arrival;
    /** Which way arrivals face, or NaN to keep the way they were looking. */
    private float arrivalYaw = Float.NaN;
    private BlockPos gate;
    private int gateLevel = DEFAULT_GATE_LEVEL;
    /** E4.5: whether players may use /warp edolas (staff can close it for events). Open by default. */
    private boolean warpOpen = true;
    /** E1.6: the three stray rifts in the Overworld, placed by staff (index = fragment number). */
    private final java.util.List<BlockPos> rifts = new java.util.ArrayList<>();

    public static EdolasData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    public BlockPos storedArrival() {
        return arrival;
    }

    public void setArrival(BlockPos pos) {
        setArrival(pos, Float.NaN);
    }

    public void setArrival(BlockPos pos, float yaw) {
        arrival = pos.immutable();
        arrivalYaw = yaw;
        setDirty();
    }

    /** Centre of the Anima Gate ring in the Overworld, or null until staff place it. */
    public BlockPos gate() {
        return gate;
    }

    public void setGate(BlockPos pos) {
        gate = pos == null ? null : pos.immutable();
        setDirty();
    }

    public java.util.List<BlockPos> rifts() {
        return java.util.Collections.unmodifiableList(rifts);
    }

    /** Places rift {@code index} (0..2) at a position, growing the list if needed. */
    public void setRift(int index, BlockPos pos) {
        while (rifts.size() <= index) rifts.add(null);
        rifts.set(index, pos.immutable());
        setDirty();
    }

    private void setRiftQuietly(int index, BlockPos pos) {
        while (rifts.size() <= index) rifts.add(null);
        rifts.set(index, pos);
    }

    public void clearRifts() {
        rifts.clear();
        setDirty();
    }

    public boolean warpOpen() {
        return warpOpen;
    }

    public void setWarpOpen(boolean open) {
        warpOpen = open;
        setDirty();
    }

    public int gateLevel() {
        return gateLevel;
    }

    public void setGateLevel(int level) {
        gateLevel = level;
        setDirty();
    }

    /** The arrival point, found once (the Sycca Coast nearest 0,0, else 0,0) and then remembered. */
    public BlockPos arrival(ServerLevel edolas) {
        if (arrival == null) {
            BlockPos column = BlockPos.ZERO;
            var found = edolas.findClosestBiome3d(b -> b.is(Edolas.SYCCA_COAST), new BlockPos(0, 64, 0),
                    SEARCH_RADIUS, 32, 64);
            if (found != null) column = found.getFirst();
            BlockPos there = ground(edolas, column.getX(), column.getZ());
            setArrival(solid(edolas, there) ? there : solidNear(edolas, there));
        }
        return arrival;
    }

    /** Where a player arriving now is set down: the arrival point, or firm ground beside it if that is gone or flooded. */
    public BlockPos landing(ServerLevel edolas) {
        BlockPos at = arrival(edolas);
        return firm(edolas, at) ? at : solidNear(edolas, at);
    }

    /** The way an arriving player faces. */
    public float facing(float now) {
        return Float.isNaN(arrivalYaw) ? now : arrivalYaw;
    }

    /** Something to stand on and room to stand: enough for a spot staff chose, on a bridge or a roof as much as on grass. */
    public static boolean firm(ServerLevel level, BlockPos feet) {
        BlockPos under = feet.below();
        // a slab, a path or a carpet lifts the feet inside their own block
        boolean floor = !level.getBlockState(under).getCollisionShape(level, under).isEmpty()
                || !level.getBlockState(feet).getCollisionShape(level, feet).isEmpty();
        return floor && level.getFluidState(feet).isEmpty() && level.getFluidState(feet.above()).isEmpty()
                && level.noCollision(net.minecraft.world.entity.EntityType.PLAYER.getDimensions().makeBoundingBox(feet.getX() + .5,
                        feet.getY() + Math.max(0, level.getBlockState(feet).getCollisionShape(level, feet).max(net.minecraft.core.Direction.Axis.Y)), feet.getZ() + .5));
    }

    /** Open, dry, level ground three blocks wide: where a new spawnpoint may be put without anyone looking first. */
    public static boolean solid(ServerLevel level, BlockPos feet) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos under = feet.offset(dx, -1, dz);
                var floor = level.getBlockState(under);
                if (!floor.isFaceSturdy(level, under, net.minecraft.core.Direction.UP) || !floor.getFluidState().isEmpty()
                        || floor.is(net.minecraft.tags.BlockTags.LEAVES) || floor.is(net.minecraft.tags.BlockTags.LOGS)) return false;
                for (int y = 1; y <= 2; y++) {
                    BlockPos room = under.above(y);
                    if (!level.getBlockState(room).getCollisionShape(level, room).isEmpty() || !level.getFluidState(room).isEmpty()) return false;
                }
            }
        return true;
    }

    /** The nearest {@link #solid} ground within a dozen blocks, or the spot itself when there is none. */
    static BlockPos solidNear(ServerLevel level, BlockPos at) {
        for (int r = 0; r <= 12; r += 2)
            for (int dx = -r; dx <= r; dx += 2)
                for (int dz = -r; dz <= r; dz += 2) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    BlockPos there = ground(level, at.getX() + dx, at.getZ() + dz);
                    if (solid(level, there)) return there;
                }
        return at;
    }

    /**
     * Solid ground about {@code away} blocks outside a box (the Royal City), or null. Looks round it from the side
     * {@code from} is on, so that a spot near the old one wins.
     */
    public static BlockPos outside(ServerLevel level, BlockPos min, BlockPos max, int away, BlockPos from) {
        double cx = (min.getX() + max.getX()) / 2.0, cz = (min.getZ() + max.getZ()) / 2.0;
        double first = Math.atan2(from.getZ() - cz, from.getX() - cx);
        for (int i = 0; i < 24; i++) {
            double a = first + (i % 2 == 0 ? i / 2 : -(i + 1) / 2) * Math.PI / 12;      // this side, then a step either way, and so on
            int[] at = ring(min, max, away, a);
            BlockPos there = ground(level, at[0], at[1]);
            if (!solid(level, there)) there = solidNear(level, there);
            if (solid(level, there)) return there;
        }
        return null;
    }

    /** The column {@code away} blocks outside a box's edge, in direction {@code angle} from its middle. */
    static int[] ring(BlockPos min, BlockPos max, int away, double angle) {
        double hx = Math.abs(max.getX() - min.getX()) / 2.0, hz = Math.abs(max.getZ() - min.getZ()) / 2.0;
        double cos = Math.cos(angle), sin = Math.sin(angle);
        double edge = Math.min(Math.abs(cos) < 1e-6 ? 1e9 : hx / Math.abs(cos), Math.abs(sin) < 1e-6 ? 1e9 : hz / Math.abs(sin));
        return new int[] {(int) Math.round((min.getX() + max.getX()) / 2.0 + cos * (edge + away)),
                (int) Math.round((min.getZ() + max.getZ()) / 2.0 + sin * (edge + away))};
    }

    /** The mainland surface at a column: below the floating-island band, never on an island. */
    public static BlockPos ground(ServerLevel edolas, int x, int z) {
        var chunk = edolas.getChunk(x >> 4, z >> 4);
        int top = Math.min(chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15), Edolas.ISLAND_BAND_BOTTOM - 1);
        var pos = new BlockPos.MutableBlockPos(x, top, z);
        while (pos.getY() > edolas.getMinBuildHeight() && !edolas.getBlockState(pos).blocksMotion()
                && edolas.getFluidState(pos).isEmpty()) pos.move(0, -1, 0);
        // Mainland stands at most a little above y 168; anything higher here is an island's underside.
        return pos.above().immutable();
    }

    @Override
    public CompoundTag save(CompoundTag tag, Provider registries) {
        if (arrival != null) tag.put("arrival", NbtUtils.writeBlockPos(arrival));
        if (!Float.isNaN(arrivalYaw)) tag.putFloat("arrival_yaw", arrivalYaw);
        if (gate != null) tag.put("gate", NbtUtils.writeBlockPos(gate));
        tag.putInt("gate_level", gateLevel);
        tag.putBoolean("warp_open", warpOpen);
        var riftTag = new CompoundTag();
        for (int i = 0; i < rifts.size(); i++)
            if (rifts.get(i) != null) riftTag.put(Integer.toString(i), NbtUtils.writeBlockPos(rifts.get(i)));
        tag.put("rifts", riftTag);
        return tag;
    }

    public static EdolasData load(CompoundTag tag, Provider registries) {
        var data = new EdolasData();
        NbtUtils.readBlockPos(tag, "arrival").ifPresent(p -> data.arrival = p);
        if (tag.contains("arrival_yaw")) data.arrivalYaw = tag.getFloat("arrival_yaw");
        NbtUtils.readBlockPos(tag, "gate").ifPresent(p -> data.gate = p);
        if (tag.contains("gate_level")) data.gateLevel = tag.getInt("gate_level");
        if (tag.contains("warp_open")) data.warpOpen = tag.getBoolean("warp_open");
        var riftTag = tag.getCompound("rifts");
        for (String key : riftTag.getAllKeys()) {
            int i = Integer.parseInt(key);
            NbtUtils.readBlockPos(riftTag, key).ifPresent(p -> data.setRiftQuietly(i, p));
        }
        return data;
    }
}
