package com.arcaneguilds.world;

import com.arcaneguilds.quest.QuestWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * Where somebody may turn up. The highest block of a column is a roof as often as it is the ground, so whoever brings
 * people, beasts or foes into the world asks here instead of the height map alone.
 */
public final class Ground {
    /** A floor with a gap this close under it is a roof, an upper storey or a bridge, not the ground. */
    static final int THIN = 4;
    /** Something narrower than this, with a drop of {@link #DROP} on both sides, is a wall or a tower. */
    static final int NARROW = 4, DROP = 3;

    private Ground() {}

    /** Whether someone with their feet at a spot would be on top of a roof, a wall, a tower, a bridge or a tree. */
    public static boolean building(ServerLevel level, BlockPos feet) {
        var floor = feet.below();
        var s = level.getBlockState(floor);
        if (!s.getFluidState().isEmpty()) return false;
        if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.getBlock() instanceof HugeMushroomBlock) return true;
        if (hollow(level, floor)) return true;
        // the edge of a roof rests on the wall, which is solid all the way down
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int x = floor.getX() + dx, z = floor.getZ() + dz;
                if (dx == 0 && dz == 0 || !level.hasChunk(x >> 4, z >> 4)) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                if (Math.abs(y - floor.getY()) <= 1 && hollow(level, new BlockPos(x, y, z))) return true;
            }
        return !QuestWorld.natural(s) && (drops(level, floor, 1, 0) || drops(level, floor, 0, 1) || drops(level, floor, 1, 1) || drops(level, floor, 1, -1));
    }

    /** Whether there is room under a floor, close by. */
    private static boolean hollow(ServerLevel level, BlockPos floor) {
        for (int down = 1; down <= THIN && floor.getY() - down >= level.getMinBuildHeight(); down++) {
            var under = floor.below(down);
            var s = level.getBlockState(under);
            if (s.getFluidState().isEmpty() && s.getCollisionShape(level, under).isEmpty()) return true;
        }
        return false;
    }

    private static boolean drops(ServerLevel level, BlockPos floor, int dx, int dz) {
        return drop(level, floor, dx, dz) && drop(level, floor, -dx, -dz);
    }

    private static boolean drop(ServerLevel level, BlockPos floor, int dx, int dz) {
        for (int i = 1; i <= NARROW; i++) {
            int x = floor.getX() + dx * i, z = floor.getZ() + dz * i;
            if (level.hasChunk(x >> 4, z >> 4) && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1 <= floor.getY() - DROP) return true;
        }
        return false;
    }

    /** The spot under the open sky in one column, or null where that is a building, water or no place to stand. */
    public static @Nullable BlockPos open(ServerLevel level, int x, int z) {
        if (!level.hasChunk(x >> 4, z >> 4)) return null;
        var p = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return p.getY() > level.getMinBuildHeight() && QuestWorld.standable(level, p) && !building(level, p) ? p : null;
    }

    /** The nearest such spot within {@code radius} blocks, at most {@code rise} higher or lower; null when there is none. */
    public static @Nullable BlockPos nearest(ServerLevel level, BlockPos at, int radius, int rise) {
        for (var c : BlockPos.spiralAround(at, radius, Direction.EAST, Direction.SOUTH)) {
            var p = open(level, c.getX(), c.getZ());
            if (p != null && Math.abs(p.getY() - at.getY()) <= rise) return p;
        }
        return null;
    }

    /**
     * Where to stand for somebody wanted at a spot: right there if the spot will do, be it indoors or out, else on the
     * same floor beside it, else on the open ground near it, and never on a roof over it. The spot itself when all
     * of that fails.
     */
    public static BlockPos settle(ServerLevel level, BlockPos at) {
        for (int dy : new int[]{0, 1, -1}) if (QuestWorld.standable(level, at.above(dy))) return at.above(dy);
        for (var c : BlockPos.spiralAround(at, 3, Direction.EAST, Direction.SOUTH))
            for (int dy : new int[]{0, 1, -1}) {
                var p = c.immutable().above(dy);
                if (QuestWorld.standable(level, p)) return p;
            }
        var near = nearest(level, at, 8, 24);
        if (near != null) return near;
        var top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);      // out at sea, say
        return Math.abs(top.getY() - at.getY()) <= 6 && !building(level, top) ? top : at;
    }

    /** Spots at most {@code reach} blocks from one, all of them to be reached from it on foot: so never behind a wall, and never on the roof. */
    public static List<BlockPos> round(ServerLevel level, BlockPos at, int reach) {
        var from = settle(level, at);
        if (!QuestWorld.standable(level, from)) return List.of(from);
        var out = new ArrayList<BlockPos>();
        var seen = new HashSet<BlockPos>(List.of(from));
        var todo = new ArrayDeque<BlockPos>(seen);
        while (!todo.isEmpty()) {
            var p = todo.poll();
            out.add(p);
            for (var d : Direction.Plane.HORIZONTAL)
                for (int dy : new int[]{0, 1, -1}) {
                    var n = p.relative(d).above(dy);
                    if (Math.abs(n.getX() - from.getX()) > reach || Math.abs(n.getZ() - from.getZ()) > reach || !QuestWorld.standable(level, n)) continue;
                    if (seen.add(n)) todo.add(n);
                    break;
                }
        }
        return out;
    }

    /** One of {@link #round} at random. */
    public static BlockPos beside(ServerLevel level, BlockPos at, int reach, RandomSource r) {
        var all = round(level, at, reach);
        return all.get(r.nextInt(all.size()));
    }
}
