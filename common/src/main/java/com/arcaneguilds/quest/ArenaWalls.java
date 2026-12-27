package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * What closes the arena for a duel event's round: an invisible roof with a wall down to the parapet, and iron bars across
 * the doorway behind each fighter. Only air, light and other empty blocks are replaced, and what stood there is saved
 * first, so the map is whole again after the round or after a crash.
 */
final class ArenaWalls extends SavedData {
    private static final String FILE = "arcaneguilds_arena_walls";
    private static final Factory<ArenaWalls> FACTORY = new Factory<>(ArenaWalls::new, ArenaWalls::load, null);
    /** How high the roof is over the floor, and where the wall under it starts when the arena has stands of its own. */
    static final int ROOF = 20, PARAPET = 5;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Blocks behind a fighter to look for a doorway, and the most it may measure. */
    private static final int REACH = 9, DOORWAY = 30;

    /** What stands now, or empty: the dimension, the air that was filled, and every other block with its place. */
    private CompoundTag up = new CompoundTag();

    private static ArenaWalls of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    private static ArenaWalls load(CompoundTag tag, HolderLookup.Provider lookup) {
        var w = new ArenaWalls();
        w.up = tag.getCompound("up");
        return w;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.put("up", up);
        return tag;
    }

    /** @param stands the arena has gates and stands: leave the wall open under the parapet
     *  @param bars where the iron bars go */
    static void raise(ServerLevel level, BlockPos mid, int radius, boolean stands, List<BlockPos> bars) {
        var server = level.getServer();
        lower(server);
        var air = new ArrayList<Long>();
        var others = new ListTag();
        var barriers = new ArrayList<BlockPos>();
        int out = radius + 2;
        for (int x = -out; x <= out; x++)
            for (int z = -out; z <= out; z++) {
                int far = x * x + z * z;
                if (far >= out * out) continue;
                for (int y = far < radius * radius ? ROOF : stands ? PARAPET : 0; y <= ROOF; y++) barriers.add(mid.offset(x, y, z));
            }
        barriers.removeIf(at -> !note(level, at, air, others));
        var iron = bars.stream().filter(at -> note(level, at, air, others)).toList();
        var t = new CompoundTag();
        t.putString("dim", level.dimension().location().toString());
        t.putLongArray("air", air);
        t.put("blocks", others);
        var w = of(server);
        w.up = t;
        w.setDirty();
        server.overworld().getDataStorage().save();          // on disk before the first block is placed
        for (BlockPos at : barriers) level.setBlock(at, Blocks.BARRIER.defaultBlockState(), FLAGS);
        for (BlockPos at : iron)
            level.setBlock(at, Block.updateFromNeighbourShapes(Blocks.IRON_BARS.defaultBlockState(), level, at), Block.UPDATE_ALL);
    }

    private static boolean note(ServerLevel level, BlockPos at, List<Long> air, ListTag others) {
        BlockState s = level.getBlockState(at);
        if (s.isAir()) {
            air.add(at.asLong());
            return true;
        }
        if (!open(level, at) || s.hasBlockEntity() || !s.getFluidState().isEmpty() && !s.is(Blocks.LIGHT)) return false;
        var t = new CompoundTag();
        t.putLong("at", at.asLong());
        t.put("state", NbtUtils.writeBlockState(s));
        others.add(t);
        return true;
    }

    /** Puts everything back as it was; nothing if no walls stand. */
    static void lower(MinecraftServer server) {
        var w = of(server);
        if (w.up.isEmpty()) return;
        var t = w.up;
        var level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))));
        if (level != null) {
            for (long at : t.getLongArray("air")) restore(level, BlockPos.of(at), Blocks.AIR.defaultBlockState());
            var blocks = level.holderLookup(Registries.BLOCK);
            for (Tag b : t.getList("blocks", Tag.TAG_COMPOUND)) {
                var one = (CompoundTag) b;
                restore(level, BlockPos.of(one.getLong("at")), NbtUtils.readBlockState(blocks, one.getCompound("state")));
            }
        }
        w.up = new CompoundTag();
        w.setDirty();
    }

    private static void restore(ServerLevel level, BlockPos at, BlockState was) {
        var now = level.getBlockState(at);
        if (now.is(Blocks.BARRIER) || now.is(Blocks.IRON_BARS)) level.setBlock(at, was, FLAGS);
    }

    static boolean standing(MinecraftServer server) {
        return !of(server).up.isEmpty();
    }

    static boolean open(ServerLevel level, BlockPos at) {
        return level.getBlockState(at).getCollisionShape(level, at).isEmpty();
    }

    /** Somewhere a player can stand. */
    static boolean clear(ServerLevel level, BlockPos at) {
        return open(level, at) && open(level, at.above()) && !open(level, at.below());
    }

    /** The narrowest closed-in opening behind {@code room}, looking {@code back}; empty when there is none. */
    static List<BlockPos> doorway(ServerLevel level, BlockPos room, Direction back) {
        List<BlockPos> best = List.of();
        for (int i = 2; i <= REACH; i++) {
            BlockPos at = room.relative(back, i);
            if (!open(level, at)) break;
            var hole = opening(level, at, back.getClockWise());
            if (!hole.isEmpty() && (best.isEmpty() || hole.size() < best.size())) best = hole;
        }
        return best;
    }

    /** A plain gate of bars, for a room without a doorway to close. */
    static List<BlockPos> gate(BlockPos room, Direction back) {
        var out = new ArrayList<BlockPos>();
        for (int side = -1; side <= 1; side++)
            for (int y = 0; y < 3; y++) out.add(room.relative(back, 3).relative(back.getClockWise(), side).above(y));
        return out;
    }

    private static List<BlockPos> opening(ServerLevel level, BlockPos from, Direction side) {
        var seen = new HashSet<BlockPos>();
        var next = new ArrayDeque<BlockPos>();
        seen.add(from);
        next.add(from);
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            for (Direction d : List.of(side, side.getOpposite(), Direction.UP, Direction.DOWN)) {
                BlockPos to = at.relative(d);
                if (open(level, to) && seen.add(to)) next.add(to);
            }
            if (seen.size() > DOORWAY) return List.of();
        }
        return List.copyOf(seen);
    }
}
