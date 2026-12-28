package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestSite.Site;
import com.arcaneguilds.quest.QuestWorld.States;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fits something to wild ground: it looks at the hills that are really there and works out the blocks that join them up.
 * What comes out is built, copied for undo and taken back like any landmark ({@link QuestWorld}).
 */
abstract class Groundwork {
    final ServerLevel level;

    Groundwork(ServerLevel level) {
        this.level = level;
    }

    /** Blocks round the site's own box that it may change too. */
    abstract int margin();

    /** Whether it has one spot only. If that is taken, it isn't built. */
    boolean once() {
        return false;
    }

    /** The spot with its height set, or null when the ground doesn't suit. Its chunks are loaded. */
    abstract @Nullable BlockPos settle(BlockPos at);

    abstract States shape(BlockPos at);

    // ---- the ground ----

    /** The ground at a column: its top block (under water: the bed), the water's surface or the same, and what lies on top of it all. */
    record Column(int top, int wet, int crown, BlockState surface) {}

    static Column column(ServerLevel level, int x, int z) {
        int y = QuestWorld.ground(level, x, z), wet = y;
        var p = new BlockPos.MutableBlockPos(x, y, z);
        var s = level.getBlockState(p);
        while (!s.getFluidState().isEmpty() && y > level.getMinBuildHeight()) s = level.getBlockState(p.setY(--y));
        return new Column(y, wet, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, s);
    }

    private static final BlockState STONE = Blocks.STONE.defaultBlockState(), DIRT = Blocks.DIRT.defaultBlockState(), AIR = Blocks.AIR.defaultBlockState();

    /** What new ground is covered with, to look like the ground there. */
    static BlockState turf(BlockState surface) {
        if (surface.is(BlockTags.SNOW) || surface.is(BlockTags.ICE)) return Blocks.SNOW_BLOCK.defaultBlockState();
        if (surface.is(BlockTags.DIRT)) return surface.is(Blocks.DIRT) ? Blocks.GRASS_BLOCK.defaultBlockState() : surface;
        if (surface.is(Blocks.SAND)) return Blocks.SANDSTONE.defaultBlockState();          // sand would fall
        return surface.isAir() || surface.hasBlockEntity() || !QuestWorld.natural(surface) || surface.getBlock() instanceof net.minecraft.world.level.block.FallingBlock ? STONE : surface;
    }

    static BlockState soil(BlockState turf) {
        return turf.is(BlockTags.DIRT) || turf.is(Blocks.SNOW_BLOCK) ? DIRT : turf;
    }

    /** A box of blocks being thought out. Null leaves the world alone. */
    static final class Plan {
        final int[] size, origin;
        final byte[] cells;
        final BlockPos at;
        final List<BlockState> palette = new ArrayList<>(Arrays.asList((BlockState) null));
        final Map<BlockState, Integer> ids = new HashMap<>();

        /** From (x0, y0, z0) to (x1, y1, z1), all included, in the world. */
        Plan(BlockPos at, int x0, int y0, int z0, int x1, int y1, int z1) {
            this.at = at;
            size = new int[]{x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1};
            origin = new int[]{x0 - at.getX(), y0 - at.getY(), z0 - at.getZ()};
            cells = new byte[size[0] * size[1] * size[2]];
        }

        private int index(int x, int y, int z) {
            x -= at.getX() + origin[0];
            y -= at.getY() + origin[1];
            z -= at.getZ() + origin[2];
            return x < 0 || y < 0 || z < 0 || x >= size[0] || y >= size[1] || z >= size[2] ? -1 : (y * size[2] + z) * size[0] + x;
        }

        void set(int x, int y, int z, BlockState s) {
            int i = index(x, y, z);
            if (i < 0) return;
            cells[i] = (byte) (int) ids.computeIfAbsent(s, k -> {
                if (palette.size() > 255) throw new QuestWorld.Stuck("Too many kinds of blocks for one place.");
                palette.add(k);
                return palette.size() - 1;
            });
        }

        void fill(int x, int y0, int y1, int z, BlockState s) {
            for (int y = y0; y <= y1; y++) set(x, y, z, s);
        }

        void air(int x, int y0, int y1, int z) {
            fill(x, y0, y1, z, AIR);
        }

        States done() {
            var all = new BlockState[256];
            for (int i = 1; i < palette.size(); i++) all[i] = palette.get(i);
            return new States(size, origin, all, cells);
        }
    }

    // ---- the plan on disk, so a stop half way goes on with the same blocks ----

    private static Path file(MinecraftServer server, String name) {
        return QuestWorld.copyFile(server, name + ".plan");
    }

    static boolean save(MinecraftServer server, String name, States s) {
        var tag = new CompoundTag();
        tag.putIntArray("size", s.size);
        tag.putIntArray("origin", s.origin);
        tag.putByteArray("cells", s.cells);
        var palette = new ListTag();
        for (var b : s.palette) palette.add(NbtUtils.writeBlockState(b == null ? AIR : b));
        tag.put("palette", palette);
        try {
            NbtIo.writeCompressed(tag, file(server, name));
            return true;
        } catch (IOException e) {
            com.mojang.logging.LogUtils.getLogger().error("Can't save the plan of {}", name, e);
            return false;
        }
    }

    static @Nullable States reload(ServerLevel level, String name) {
        try {
            var tag = NbtIo.readCompressed(file(level.getServer(), name), NbtAccounter.unlimitedHeap());
            var list = tag.getList("palette", Tag.TAG_COMPOUND);
            var palette = new BlockState[256];
            for (int i = 1; i < list.size(); i++) palette[i] = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), list.getCompound(i));
            return new States(tag.getIntArray("size"), tag.getIntArray("origin"), palette, tag.getByteArray("cells"));
        } catch (IOException e) {
            return null;
        }
    }

    static void forget(MinecraftServer server, String name) {
        try {
            Files.deleteIfExists(file(server, name));
        } catch (IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("The plan of {} stays on disk", name, e);
        }
    }

    // ---- a town ----

    /** A town on a level place in the hills: the ground rises or falls to it all round, and it stands on rock where the hill falls away. */
    static final class Town extends Groundwork {
        static final int SKIRT = 26;
        private final Site site;

        Town(ServerLevel level, Site site) {
            super(level);
            this.site = site;
        }

        @Override
        int margin() {
            return SKIRT;
        }

        @Override
        @Nullable BlockPos settle(BlockPos at) {
            int[] b = site.box();
            var heights = new ArrayList<Integer>();
            int wet = 0;
            for (int x = at.getX() + b[0]; x <= at.getX() + b[3]; x += 6)
                for (int z = at.getZ() + b[2]; z <= at.getZ() + b[5]; z += 6) {
                    var c = column(level, x, z);
                    heights.add(c.wet);
                    if (c.wet != c.top) wet++;
                }
            heights.sort(null);
            int n = heights.size(), y = Math.max(heights.get(n / 2), level.getSeaLevel() + 1);
            if (wet > n * .4 || heights.get(n * 9 / 10) - heights.get(n / 10) > 34 || y + b[4] > level.getMaxBuildHeight() - 4) return null;
            return at.atY(y - 1);                                               // its streets are at y 1
        }

        @Override
        States shape(BlockPos at) {
            var own = States.read(level, site.name());
            if (own == null) throw new QuestWorld.Stuck("The blocks of " + site.title() + " are missing or broken, so it isn't built.");
            int[] b = own.box();
            int x0 = at.getX() + b[0] - SKIRT, z0 = at.getZ() + b[2] - SKIRT, x1 = at.getX() + b[3] + SKIRT, z1 = at.getZ() + b[5] + SKIRT, w = x1 - x0 + 1, d = z1 - z0 + 1;
            var ground = new Column[w * d];
            var town = new boolean[w * d];
            int street = at.getY() + 1, floor = at.getY() + b[1], low = floor, high = at.getY() + b[4];
            for (int i = 0; i < ground.length; i++) {
                var c = ground[i] = column(level, x0 + i % w, z0 + i / w);
                low = Math.min(low, Math.max(c.top, street - 60));
                high = Math.max(high, Math.min(c.crown, street + 60));
            }
            var plan = new Plan(at, x0, low, z0, x1, high, z1);
            int row = own.size[0], layer = row * own.size[2], k = street - at.getY() - own.origin[1];
            for (int i = 0; i < own.cells.length; i++) {
                var s = own.state(i);
                if (s != null) plan.set(x0 + SKIRT + i % row, at.getY() + own.origin[1] + i / layer, z0 + SKIRT + i / row % own.size[2], s);
            }
            for (int i = 0; i < layer; i++) town[(i / row + SKIRT) * w + i % row + SKIRT] = own.state(k * layer + i) != null;
            int[] far = distance(town, w, d);
            for (int i = 0; i < ground.length; i++) {
                int x = x0 + i % w, z = z0 + i / w;
                var c = ground[i];
                if (town[i]) {
                    if (c.top < floor) plan.fill(x, Math.max(low, c.top + 1), floor - 1, z, STONE);
                    if (c.crown > at.getY() + b[4]) plan.air(x, at.getY() + b[4] + 1, Math.min(c.crown, high), z);
                    continue;
                }
                double t = far[i] / 10.0 / SKIRT;
                if (t >= 1) continue;
                double e = t * t * (3 - 2 * t);
                boolean lake = c.wet > c.top;
                int to = (int) Math.round(street * (1 - e) + (lake ? c.top : c.wet) * e);
                var turf = lake ? STONE : turf(c.surface);
                if (to > c.top) {
                    if (lake && to < c.wet) turf = STONE;
                    plan.fill(x, Math.max(low, c.top), to - 1, z, soil(turf));
                    plan.set(x, to, z, turf);
                    plan.air(x, Math.max(to, c.wet) + 1, Math.min(Math.max(c.crown, to + 1), high), z);
                } else if (to < c.top) {
                    plan.air(x, to + 1, Math.min(c.crown, high), z);
                    plan.set(x, to, z, turf);
                } else if (far[i] < 40) plan.air(x, to + 1, Math.min(c.crown, high), z);
            }
            return plan.done();
        }

        /** Ten times the blocks from each cell to the nearest one that is set, near enough. */
        private static int[] distance(boolean[] from, int w, int d) {
            int[] out = new int[from.length];
            for (int i = 0; i < out.length; i++) out[i] = from[i] ? 0 : 1 << 20;
            for (int pass = 0; pass < 2; pass++)
                for (int n = 0; n < out.length; n++) {
                    int i = pass == 0 ? n : out.length - 1 - n, x = i % w, z = i / w, back = pass == 0 ? -1 : 1;
                    int[][] near = {{back, 0, 10}, {0, back, 10}, {back, back, 14}, {-back, back, 14}};
                    for (int[] q : near) {
                        int nx = x + q[0], nz = z + q[1];
                        if (nx >= 0 && nz >= 0 && nx < w && nz < d) out[i] = Math.min(out[i], out[nz * w + nx] + q[2]);
                    }
                }
            return out;
        }
    }

    // ---- a piece of the railway ----

    /** Some blocks of track: on a bank, a viaduct, in a cutting or a tunnel, as the ground wants it. */
    static final class Track extends Groundwork {
        static final int SIDE = 14, ARCH = 16;
        private static final int[] ROOF = {7, 7, 6, 5};
        private final double[][] line;
        private final int from, to;
        private final int[] box;

        /** {@code line}: the whole line, {x, z, bed}. This piece lies from one index up to another. */
        Track(ServerLevel level, double[][] line, int from, int to) {
            super(level);
            this.line = line;
            this.from = from;
            this.to = to;
            box = box(line, from, to);
        }

        /** x0, z0, x1, z1 of a piece with its banks. */
        static int[] box(double[][] line, int from, int to) {
            int[] b = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
            for (int i = from; i < to; i++) {
                b[0] = Math.min(b[0], (int) Math.floor(line[i][0]) - SIDE);
                b[1] = Math.min(b[1], (int) Math.floor(line[i][1]) - SIDE);
                b[2] = Math.max(b[2], (int) Math.ceil(line[i][0]) + SIDE);
                b[3] = Math.max(b[3], (int) Math.ceil(line[i][1]) + SIDE);
            }
            return b;
        }

        BlockPos middle() {
            return new BlockPos((box[0] + box[2]) / 2, 0, (box[1] + box[3]) / 2);
        }

        /** As a site without blocks of its own: just the box. */
        Site site(String name) {
            var m = middle();
            return new Site(name, "The Brightmarch Railway", new int[]{box[2] - box[0] + 1, 1, box[3] - box[1] + 1}, new int[]{box[0] - m.getX(), 0, box[1] - m.getZ()}, Map.of(), Map.of(), 0);
        }

        @Override
        int margin() {
            return 0;
        }

        @Override
        boolean once() {
            return true;
        }

        @Override
        BlockPos settle(BlockPos at) {
            return at.atY(bed(from));
        }

        private int bed(int i) {
            return (int) Math.round(line[Math.clamp(i, 0, line.length - 1)][2]);
        }

        private int middleGround(int i) {
            i = Math.clamp(i, 0, line.length - 1);
            int x = (int) Math.round(line[i][0]), z = (int) Math.round(line[i][1]);
            return level.hasChunk(x >> 4, z >> 4) ? column(level, x, z).wet : bed(i);
        }

        private static BlockState b(net.minecraft.world.level.block.Block b) {
            return b.defaultBlockState();
        }

        private static BlockState brick(int x, int y, int z) {
            int n = Math.floorMod(x * 7 + y * 13 + z * 5 + x * z, 11);
            return b(n == 0 ? Blocks.CRACKED_STONE_BRICKS : n == 1 || n == 5 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS);
        }

        @Override
        States shape(BlockPos at) {
            int n = to - from, w = box[2] - box[0] + 1, d = box[3] - box[1] + 1;
            boolean[] tunnel = new boolean[n + 6];
            for (int i = 0; i < tunnel.length; i++) tunnel[i] = middleGround(from + i - 3) - bed(from + i - 3) > 9;
            var ground = new Column[w * d];
            int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, least = Integer.MAX_VALUE;
            for (int i = from; i < to; i++) {
                least = Math.min(least, bed(i));
                high = Math.max(high, bed(i) + 26);
            }
            for (int i = 0; i < ground.length; i++) {
                var c = ground[i] = column(level, box[0] + i % w, box[1] + i / w);
                low = Math.min(low, c.top - 1);
            }
            low = Math.max(Math.min(low, least - 3), level.getMinBuildHeight() + 1);
            var plan = new Plan(at, box[0], low, box[1], box[2], Math.min(high, level.getMaxBuildHeight() - 1), box[3]);
            for (int q = 0; q < ground.length; q++) {
                int x = box[0] + q % w, z = box[1] + q / w, i = nearest(x, z);
                if (i < from || i >= to) continue;                              // the next piece's
                double off = Math.hypot(line[i][0] - x, line[i][1] - z);
                int r = (int) Math.round(off);
                if (r <= SIDE - 2) lay(plan, x, z, i, r, ground[q], tunnel);
            }
            return plan.done();
        }

        private int nearest(int x, int z) {
            int best = -1;
            double least = 1e9;
            for (int i = Math.max(0, from - 20); i < Math.min(line.length, to + 20); i++) {
                double d = net.minecraft.util.Mth.square(line[i][0] - x) + net.minecraft.util.Mth.square(line[i][1] - z);
                if (d < least - 1e-6) {
                    least = d;
                    best = i;
                }
            }
            return best;
        }

        /** One column, {@code r} blocks to the side of point {@code i} of the line. */
        private void lay(Plan plan, int x, int z, int i, int r, Column c, boolean[] tunnels) {
            int bed = bed(i), g = c.wet, t = i - from + 3;
            boolean tunnel = tunnels[t], mouth = tunnel && !(tunnels[t - 1] && tunnels[t + 1] && tunnels[t - 2] && tunnels[t + 2]);
            if (tunnel) {
                if (r <= 3) {
                    plan.fill(x, bed - 2, bed - 1, z, brick(x, bed, z));
                    plan.air(x, bed + 1, bed + ROOF[r], z);
                    plan.set(x, bed + ROOF[r] + 1, z, mouth ? b(Blocks.POLISHED_ANDESITE) : brick(x, bed + 9, z));
                    if (r == 3) for (int y = bed + 5; y <= bed + 6; y++) if (y > bed + ROOF[r]) plan.set(x, y, z, brick(x, y, z));
                    if (r == 0 && i % 12 == 0) plan.set(x, bed + 7, z, b(Blocks.LANTERN).setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
                } else if (r == 4) for (int y = bed - 1; y <= bed + 6; y++) plan.set(x, y, z, i % 8 == 0 ? b(Blocks.POLISHED_ANDESITE) : brick(x, y, z));
                if (mouth && r >= 4 && r <= 6) for (int y = bed - 1; y <= bed + 10 - (r - 4) * 2; y++) plan.set(x, y, z, y == bed + 10 - (r - 4) * 2 ? b(Blocks.STONE_BRICK_SLAB) : r == 4 ? b(Blocks.POLISHED_ANDESITE) : brick(x, y, z));
                if (mouth && r <= 3) for (int y = bed + ROOF[r] + 2; y <= bed + 10; y++) plan.set(x, y, z, brick(x, y, z));
                if (r <= 3) rails(plan, x, z, i, r, bed);
                return;
            }
            boolean bridge = bed - g > 4 || c.wet > c.top;
            if (r <= 4) plan.air(x, bed + 1, Math.max(bed + 9, Math.min(c.crown, bed + 25)), z);
            if (bridge) {
                int u = Math.floorMod(i, ARCH) - ARCH / 2, a = Math.abs(u), deep = Math.max(2, Math.min(9, bed - g - 2));
                if (r <= 3) {
                    int under = bed - 2 - (int) Math.round(Math.pow(Math.max(0, a - 2) / 5.0, 2) * deep);
                    for (int y = c.top; y < bed; y++) if (a >= 7 || y >= under) plan.set(x, y, z, brick(x, y, z));
                    if (r == 3) {
                        plan.set(x, bed, z, b(Blocks.STONE_BRICKS));
                        plan.set(x, bed + 1, z, b(a == 8 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICK_SLAB));
                        if (a == 8 && Math.floorMod(i, ARCH * 2) == 0) plan.set(x, bed + 2, z, b(Blocks.LANTERN));
                    }
                } else if (r == 4 && a >= 7) {
                    plan.fill(x, c.top, bed - 1, z, b(a == 8 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS));
                    plan.set(x, bed, z, b(Blocks.STONE_BRICK_SLAB));
                }
                if (r <= 2) rails(plan, x, z, i, r, bed);
                return;
            }
            var turf = turf(c.surface);
            if (r <= 3) {
                plan.fill(x, Math.min(bed - 2, c.top), bed - 1, z, soil(turf));
                if (r == 3) plan.set(x, bed, z, Math.floorMod(x * 3 + z * 5, 4) == 0 ? turf : b(Blocks.COBBLESTONE));
                else rails(plan, x, z, i, r, bed);
                return;
            }
            int bank = bed - (r - 3), cut = bed + (int) Math.round((r - 3) * 1.2);   // the slopes at the sides
            if (g < bank) {
                plan.fill(x, c.top, bank - 1, z, soil(turf));
                plan.set(x, bank, z, turf);
                plan.air(x, bank + 1, Math.max(bank + 1, Math.min(c.crown, bed + 25)), z);
            } else if (g > cut) {
                plan.air(x, cut + 1, Math.min(c.crown, bed + 25), z);
                plan.set(x, cut, z, turf);
            }
        }

        private static void rails(Plan plan, int x, int z, int i, int r, int bed) {
            plan.set(x, bed, z, b(r > 2 ? Blocks.COBBLESTONE : i % 3 == 0 ? Blocks.DARK_OAK_PLANKS : Math.floorMod(x * 5 + z * 3 + x * z, 4) == 0 ? Blocks.ANDESITE : Blocks.GRAVEL));
            if (bed - 1 >= plan.at.getY() + plan.origin[1]) plan.set(x, bed - 1, z, b(Blocks.STONE));       // gravel falls
            if (r == 1) plan.set(x, bed + 1, z, b(Blocks.LIGHT_GRAY_CARPET));
        }
    }

    /** The dark mouth where the track ends for a while: a stone gate with nothing but black behind it. */
    static final class Mouth extends Groundwork {
        /** Blocks a gate is long: a carriage is out of sight in it. */
        static final int DEEP = 13;
        private final int x, y, z, dx, dz;

        /** At the end of a stretch, looking back along the track: (dx, dz) points out of the dark. */
        Mouth(ServerLevel level, int x, int y, int z, int dx, int dz) {
            super(level);
            this.x = x;
            this.y = y;
            this.z = z;
            this.dx = dx;
            this.dz = dz;
        }

        Site site(String name) {
            return new Site(name, "The Brightmarch Railway", new int[]{29, 1, 29}, new int[]{-14, 0, -14}, Map.of(), Map.of(), 0);
        }

        BlockPos middle() {
            return new BlockPos(x, 0, z);
        }

        @Override
        int margin() {
            return 0;
        }

        @Override
        boolean once() {
            return true;
        }

        @Override
        BlockPos settle(BlockPos at) {
            return at.atY(y);
        }

        @Override
        States shape(BlockPos at) {
            int low = y - 4;
            for (int u = -6; u <= 6; u += 3) for (int k = 0; k < DEEP; k += 3) low = Math.min(low, column(level, x + dz * u - dx * k, z + dx * u - dz * k).top);
            low = Math.max(low, y - 60);
            var plan = new Plan(at, x - 14, low, z - 14, x + 14, y + 13, z + 14);
            for (int u = -6; u <= 6; u++)
                for (int k = 0; k < DEEP; k++) {                                    // k: blocks into the dark
                    int px = x + dz * u - dx * k, pz = z + dx * u - dz * k, a = Math.abs(u), top = 11 - Math.max(0, a - 2);
                    for (int h = Math.min(-4, column(level, px, pz).top - y); h <= top; h++) {              // on the ground, or on the bed of the sea
                        boolean hole = k < DEEP - 1 && a <= 3 && h >= 1 && h <= Track.ROOF[a];
                        var s = hole ? k < DEEP - 2 ? AIR : Blocks.BLACK_CONCRETE.defaultBlockState() : h == top ? Blocks.STONE_BRICK_SLAB.defaultBlockState()
                                : k > 1 && k < DEEP - 1 && a <= 4 && (h == 0 && a <= 3 || h >= 1 && (a == 4 && h <= 7 || h == Track.ROOF[Math.min(3, a)] + 1)) ? Blocks.BLACK_CONCRETE.defaultBlockState()
                                : k == 0 && a <= 4 && h >= 1 && (a == 4 || h == Track.ROOF[a] + 1) ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Track.brick(px, y + h, pz);
                        if (k < 2 && (h == 0 && a <= 2 || hole && h == 1 && a == 1)) continue;     // the track runs in
                        plan.set(px, y + h, pz, s);
                    }
                    if (k == 0 && a == 5) plan.set(px + dx, y + 5, pz + dz, Blocks.AIR.defaultBlockState());
                }
            for (int q : new int[]{-5, 5}) {
                plan.set(x + dz * q, y + 11 - 3 + 1, z + dx * q, Blocks.LANTERN.defaultBlockState());
            }
            return plan.done();
        }
    }
}
