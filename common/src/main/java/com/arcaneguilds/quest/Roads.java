package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The country roads of Fiore's provinces and marches: winding ways from town to town, laid while the land is made. They
 * follow the ground, cross water on plank bridges and have lamps along them, and every hundred blocks or so something
 * waits beside them ({@link Waysides}). They are a drawing like {@link Provinces}: where one runs doesn't depend on the world.
 */
final class Roads {
    private Roads() {}

    /** Half as wide as a road, and how far apart, in blocks along it, its lamps and the places beside it are. */
    static final double HALF = 2.3;
    static final int LAMPS = 38, STOPS = 105;
    /** Roads end this far from the middle of a town. */
    private static final double TOWN = 60;

    /** From town to town, by way of the spots in between ({@code x, z}). */
    private static final List<Object[]> WAYS = List.of(
            way("shirotsume", "onibus"), way("onibus", "malba", 1750, -1700, 2500, -1250), way("malba", "clover"), way("clover", "acalypha", 2350, 1250),
            way("clover", "margaret", 3050, 2150, 2150, 2950), way("acalypha", "margaret", 1500, 2450), way("margaret", "freesia"), way("freesia", "crocus"),
            way("crocus", "acalypha", 650, 2150), way("hosenka", "shirotsume", -2050, -1000, -1150, -1650), way("shirotsume", "oak", -500, -2500),
            way("oak", "hosenka", -2150, -2650, -2900, -1500), way("hosenka", "balsam", -2800, 250), way("onibus", "oak", 1000, -2700, 200, -3350));

    /** A spot on a road: where, which way it goes there (a unit vector), and how far along. */
    record Point(double x, double z, double dx, double dz, int i) {}

    /** Somewhere beside a road for something to stand: its middle, what it is, and the side of it that faces the road (as quarter turns). */
    record Stop(int x, int z, Waysides.Kind kind, int turn) {}

    private record Net(Map<Long, List<Point>> cells, Map<Long, List<Stop>> stops) {}

    private static volatile @Nullable Net net;

    private static Object[] way(String from, String to, int... by) {
        return new Object[]{from, to, by};
    }

    private static long cell(double x, double z) {
        return ChunkPos.asLong(Mth.floor(x) >> 4, Mth.floor(z) >> 4);
    }

    private static Net net() {
        var known = net;
        if (known != null) return known;
        var cells = new HashMap<Long, List<Point>>();
        var stops = new HashMap<Long, List<Stop>>();
        int n = 0;
        for (var w : WAYS) {
            var line = line(w, n);
            for (var p : line) cells.computeIfAbsent(cell(p.x, p.z), k -> new ArrayList<>()).add(p);
            for (int i = STOPS / 2; i < line.size(); i += STOPS) {
                var p = line.get(i);
                var kind = Waysides.Kind.ORDER[n++ % Waysides.Kind.ORDER.length];
                int side = n * 7 % 3 == 0 ? 1 : -1;
                double x = p.x - p.dz * side * kind.off, z = p.z + p.dx * side * kind.off;
                if (Railway.off(x, z) <= kind.reach + 14) continue;           // no room beside the railway's banks
                // it looks back at the road
                double tx = p.dz * side, tz = -p.dx * side;
                int turn = Math.abs(tx) > Math.abs(tz) ? tx > 0 ? 1 : 3 : tz > 0 ? 2 : 0;
                stops.computeIfAbsent(cell(x, z), k -> new ArrayList<>()).add(new Stop(Mth.floor(x), Mth.floor(z), kind, turn));
            }
        }
        return net = new Net(cells, stops);
    }

    /** One road, a point for every block of it. It sways from side to side between its corners, so it never runs dead straight. */
    private static List<Point> line(Object[] way, int salt) {
        int[] a = Railway.SPOTS.get((String) way[0]), b = Railway.SPOTS.get((String) way[1]), by = (int[]) way[2];
        var corners = new ArrayList<double[]>();
        corners.add(new double[]{a[0], a[1]});
        for (int i = 0; i < by.length; i += 2) corners.add(new double[]{by[i], by[i + 1]});
        corners.add(new double[]{b[0], b[1]});
        var raw = new ArrayList<double[]>();
        for (int i = 0; i + 1 < corners.size(); i++) {
            double[] p0 = corners.get(Math.max(0, i - 1)), p1 = corners.get(i), p2 = corners.get(i + 1), p3 = corners.get(Math.min(corners.size() - 1, i + 2));
            double long_ = Math.hypot(p2[0] - p1[0], p2[1] - p1[1]);
            for (double s = 0; s < long_; s += .5) {
                double t = s / long_, sway = Math.sin(Math.PI * t) * Math.min(70, long_ * .06);
                sway *= Math.sin(s / 95 + salt) + .5 * Math.sin(s / 37 + salt * 2.3);
                double nx = -(p2[1] - p1[1]) / long_, nz = (p2[0] - p1[0]) / long_;
                raw.add(new double[]{spline(p0[0], p1[0], p2[0], p3[0], t) + nx * sway, spline(p0[1], p1[1], p2[1], p3[1], t) + nz * sway});
            }
        }
        var out = new ArrayList<Point>();
        double[] last = null;
        for (var p : raw) {
            if (Math.max(Math.abs(p[0] - a[0]), Math.abs(p[1] - a[1])) < TOWN || Math.max(Math.abs(p[0] - b[0]), Math.abs(p[1] - b[1])) < TOWN) continue;
            if (last != null) {
                double d = Math.hypot(p[0] - last[0], p[1] - last[1]);
                if (d < 1) continue;
                out.add(new Point(p[0], p[1], (p[0] - last[0]) / d, (p[1] - last[1]) / d, out.size()));
            }
            last = p;
        }
        return out;
    }

    private static double spline(double a, double b, double c, double d, double t) {
        return .5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    /** The nearest spot of a road within {@code most} blocks (16 at the most), or null. */
    static @Nullable Point near(double x, double z, double most) {
        var cells = net().cells;
        Point best = null;
        double least = most * most;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            for (var p : cells.getOrDefault(cell(x + dx * 16, z + dz * 16), List.of())) {
                double d = Mth.square(p.x - x) + Mth.square(p.z - z);
                if (d < least) {
                    least = d;
                    best = p;
                }
            }
        return best;
    }

    static List<Stop> stops(ChunkPos c) {
        return net().stops.getOrDefault(c.toLong(), List.of());
    }

    /** Whether a road, or a place beside one, is so near that nothing may grow here. */
    static boolean keepsClear(int x, int z, int margin) {
        if (near(x + .5, z + .5, Math.min(16, HALF + margin * .6)) != null) return true;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
            for (var s : stops(new ChunkPos((x >> 4) + dx, (z >> 4) + dz))) if (Math.max(Math.abs(s.x - x), Math.abs(s.z - z)) < s.kind.reach + margin * .5) return true;
        return false;
    }

    /** What a road is made of in each country. */
    private static BlockState[] paving(String biome) {
        return states(switch (biome) {
            case "desierto" -> new Block[]{Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE};
            case "clover_canyonlands" -> new Block[]{Blocks.SMOOTH_RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.CUT_RED_SANDSTONE, Blocks.TERRACOTTA};
            case "ashen_wastes" -> new Block[]{Blocks.POLISHED_BASALT, Blocks.COBBLED_DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.POLISHED_BLACKSTONE_BRICKS};
            case "lacrima_vale", "moonlit_glade" -> new Block[]{Blocks.TUFF_BRICKS, Blocks.POLISHED_TUFF, Blocks.CALCITE, Blocks.GRAVEL};
            case "crocus_fields" -> new Block[]{Blocks.STONE_BRICKS, Blocks.POLISHED_DIORITE, Blocks.STONE_BRICKS, Blocks.ANDESITE};
            case "hakobe_snowfields" -> new Block[]{Blocks.GRAVEL, Blocks.PACKED_MUD, Blocks.DIRT_PATH, Blocks.COBBLESTONE};
            case "tenrou_jungle", "worth_woodsea" -> new Block[]{Blocks.DIRT_PATH, Blocks.PACKED_MUD, Blocks.DIRT_PATH, Blocks.MOSSY_COBBLESTONE};
            default -> new Block[]{Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.COARSE_DIRT, Blocks.GRAVEL};
        });
    }

    private static BlockState[] states(Block... all) {
        var out = new BlockState[all.length];
        for (int i = 0; i < all.length; i++) out[i] = all[i].defaultBlockState();
        return out;
    }

    /** Lays what runs through a chunk. {@code tops}: the ground's height at each of its columns; {@code here}: its countries. */
    static void lay(WorldGenLevel level, ChunkPos c, int[] tops, WildLands.Country[] here, WildLandmark.@Nullable Footprint foot, int sea, RandomSource r) {
        if (near(c.getMiddleBlockX(), c.getMiddleBlockZ(), 16) == null) return;
        var plank = Blocks.SPRUCE_PLANKS.defaultBlockState();
        for (int i = 0; i < 256; i++) {
            int x = c.getMinBlockX() + (i & 15), z = c.getMinBlockZ() + (i >> 4), y = tops[i];
            if (here[i] == null || foot != null && foot.near(x, z, 2)) continue;
            var p = near(x + .5, z + .5, HALF + 1.3);
            if (p == null) continue;
            double off = Math.hypot(p.x - x - .5, p.z - z - .5);
            var top = new BlockPos(x, y, z);
            if (!level.getFluidState(top.above()).isEmpty()) {
                if (off < HALF) level.setBlock(new BlockPos(x, sea, z), plank, Block.UPDATE_CLIENTS);
                else if (p.i % 7 == 0) {                                     // a pile, with a lamp on every fourth
                    for (int h = Math.max(y + 1, sea - 24); h <= sea + 1; h++) level.setBlock(new BlockPos(x, h, z), Blocks.SPRUCE_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (p.i % 28 == 0) level.setBlock(new BlockPos(x, sea + 2, z), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                continue;
            }
            if (off >= HALF - .5 && off < HALF && r.nextInt(3) == 0 || off >= HALF) continue;                       // a worn edge
            for (int h = 1; h < 5; h++) if (!level.isEmptyBlock(top.above(h)) && QuestWorld.natural(level.getBlockState(top.above(h)))) level.setBlock(top.above(h), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            var paving = paving(here[i].name());
            level.setBlock(top, paving[r.nextInt(paving.length)], Block.UPDATE_CLIENTS);
        }
        for (var p : net().cells.getOrDefault(c.toLong(), List.of())) if (p.i % LAMPS == 0) {
            int side = p.i / LAMPS % 2 * 2 - 1, x = Mth.floor(p.x - p.dz * side * (HALF + 1)), z = Mth.floor(p.z + p.dx * side * (HALF + 1));
            if (x >> 4 != c.x || z >> 4 != c.z) continue;
            int i = (x & 15) + (z & 15) * 16;
            var at = new BlockPos(x, tops[i], z);
            if (here[i] == null || foot != null && foot.near(x, z, 2) || !level.getFluidState(at.above()).isEmpty()) continue;
            level.setBlock(at.above(), Blocks.COBBLESTONE_WALL.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int h = 2; h < 4; h++) level.setBlock(at.above(h), Blocks.SPRUCE_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(at.above(4), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}
