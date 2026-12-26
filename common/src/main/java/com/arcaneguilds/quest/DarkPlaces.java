package com.arcaneguilds.quest;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Lights nobody can see for places too dark to find one's way in (Evan, Dec 25 2026: "go through the world and add invisible
 * lights to dark places so we can see"). It goes over places somebody built, 32 by 32 blocks at a time: the city, landmarks that
 * stood before their drawings had lights of their own, and whatever staff point it at. What the sky lights by day stays as it
 * is, and so do natural caves. The looking happens off the server's thread, on copies of the blocks.
 */
final class DarkPlaces implements QuestWorld.Task {
    /** Raise it when the city should be gone over again at the next setup. */
    static final int VERSION = 1;
    /** Our own lights shine at this level, so they can be told from other people's and taken away again. */
    static final int LAMP = 14;
    static final int LEAST = 8;
    private static final int CORE = 32;
    /** Set on a cell: air, something to stand on, built by somebody. The low four bits are the light it gives, the next four what it swallows. */
    private static final int AIR = 1 << 8, FLOOR = 1 << 9, BUILT = 1 << 10;

    private final ServerLevel level;
    private final int[] box;
    private final boolean clear;
    private final String what;
    private final ArrayDeque<int[]> tiles = new ArrayDeque<>();
    private final int all;
    private QuestWorld.@Nullable Chunks chunks;
    private @Nullable CompletableFuture<List<BlockPos>> looking;
    private int lamps;
    private final java.util.function.IntConsumer done;

    /** @param box x, y and z from, x, y and z to */
    DarkPlaces(ServerLevel level, int[] box, String what, boolean clear, java.util.function.IntConsumer done) {
        this.level = level;
        this.box = box;
        this.what = what;
        this.clear = clear;
        this.done = done;
        for (int x = box[0] & -CORE; x <= box[3]; x += CORE)
            for (int z = box[2] & -CORE; z <= box[5]; z += CORE) tiles.add(new int[]{x, z});
        all = tiles.size();
    }

    @Override
    public String now() {
        return "lighting dark places in " + what + ", " + (all - tiles.size()) * 100 / Math.max(1, all) + "%";
    }

    @Override
    public boolean step(long deadline) {
        while (System.nanoTime() < deadline) {
            var tile = tiles.peek();
            if (tile == null) {
                done.accept(lamps);
                return true;
            }
            if (chunks == null) chunks = new QuestWorld.Chunks(level, tile[0] - 16, tile[1] - 16, tile[0] + CORE + 15, tile[1] + CORE + 15);
            if (!chunks.ready()) return false;
            if (looking == null) {
                var copy = Copy.of(level, tile[0] - 16, tile[1] - 16, Math.max(box[1] - 16, level.getMinBuildHeight()));
                looking = CompletableFuture.supplyAsync(() -> copy == null ? List.of() : clear ? copy.ours(box, tile) : copy.lamps(box, tile), Util.backgroundExecutor());
            }
            if (!looking.isDone()) return false;
            var light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LAMP);
            for (var p : looking.join()) {
                var s = level.getBlockState(p);
                if (clear ? s != light : !s.isAir()) continue;                      // somebody was quicker
                level.setBlock(p, clear ? Blocks.AIR.defaultBlockState() : light, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                lamps++;
            }
            close();
            tiles.poll();
        }
        return false;
    }

    @Override
    public void close() {
        looking = null;
        if (chunks != null) chunks.release();
        chunks = null;
    }

    @Override
    public void finishLoading() {
        if (chunks != null) chunks.finish();
    }

    /** The blocks of 64 by 64 columns, as they were. */
    private record Copy(int x0, int y0, int z0, int height, List<PalettedContainer<BlockState>> sections) {
        static final int SIDE = CORE + 32;

        static @Nullable Copy of(ServerLevel level, int x0, int z0, int low) {
            int from = level.getSectionIndex(low), to = -1;
            for (int cx = 0; cx < SIDE / 16; cx++)
                for (int cz = 0; cz < SIDE / 16; cz++) to = Math.max(to, level.getChunk((x0 >> 4) + cx, (z0 >> 4) + cz).getHighestFilledSectionIndex());
            if (to < from) return null;
            var out = new ArrayList<PalettedContainer<BlockState>>();
            for (int sy = from; sy <= to; sy++)
                for (int cz = 0; cz < SIDE / 16; cz++)
                    for (int cx = 0; cx < SIDE / 16; cx++) out.add(level.getChunk((x0 >> 4) + cx, (z0 >> 4) + cz).getSection(sy).getStates().copy());
            return new Copy(x0, SectionPos.sectionToBlockCoord(level.getSectionYFromSectionIndex(from)), z0, (to - from + 1) * 16, out);
        }

        BlockState state(int x, int y, int z) {
            return sections.get(((y >> 4) * (SIDE / 16) + (z >> 4)) * (SIDE / 16) + (x >> 4)).get(x & 15, y & 15, z & 15);
        }

        private boolean inside(int[] box, int[] tile, int x, int y, int z) {
            return x >= Math.max(tile[0], box[0]) && x <= Math.min(tile[0] + CORE - 1, box[3]) && z >= Math.max(tile[1], box[2]) && z <= Math.min(tile[1] + CORE - 1, box[5])
                    && y >= box[1] && y <= box[4];
        }

        List<BlockPos> ours(int[] box, int[] tile) {
            var out = new ArrayList<BlockPos>();
            for (int y = 0; y < height; y++)
                for (int z = 0; z < SIDE; z++)
                    for (int x = 0; x < SIDE; x++) {
                        if (!inside(box, tile, x0 + x, y0 + y, z0 + z)) continue;
                        var s = state(x, y, z);
                        if (s.is(Blocks.LIGHT) && s.getValue(LightBlock.LEVEL) == LAMP) out.add(new BlockPos(x0 + x, y0 + y, z0 + z));
                    }
            return out;
        }

        List<BlockPos> lamps(int[] box, int[] tile) {
            var kinds = new IdentityHashMap<BlockState, Integer>();
            var cells = new short[SIDE * SIDE * height];
            int i = 0;
            for (int y = 0; y < height; y++)
                for (int z = 0; z < SIDE; z++)
                    for (int x = 0; x < SIDE; x++) cells[i++] = (short) (int) kinds.computeIfAbsent(state(x, y, z), Copy::kind);
            var want = new boolean[cells.length];
            i = 0;
            for (int y = 0; y < height; y++)
                for (int z = 0; z < SIDE; z++)
                    for (int x = 0; x < SIDE; x++) want[i++] = inside(box, tile, x0 + x, y0 + y, z0 + z);
            var out = new ArrayList<BlockPos>();
            for (int c : place(cells, want, SIDE, height)) out.add(new BlockPos(x0 + c % SIDE, y0 + c / (SIDE * SIDE), z0 + c / SIDE % SIDE));
            return out;
        }

        private static int kind(BlockState s) {
            int k = s.getLightEmission() | Math.min(15, s.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) << 4;
            if (s.isAir()) return k | AIR;
            if (s.getFluidState().isEmpty() && !s.is(Blocks.LIGHT) && !s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) k |= FLOOR;
            return s.is(Blocks.LIGHT) || QuestWorld.natural(s) ? k : k | BUILT;
        }
    }

    /**
     * Where lights go: cells of a block {@code side} by {@code side} by {@code height}, y first, then z, then x. Every cell that
     * is wanted, has room to stand, is near something built and gets less than {@link #LEAST} light has one near it afterwards.
     */
    static Collection<Integer> place(short[] cells, boolean[] want, int side, int height) {
        int layer = side * side;
        var light = new byte[cells.length];
        var queue = new Spread(cells, light, side);
        for (int c = 0; c < layer; c++) {                                           // the sky, straight down
            for (int at = cells.length - layer + c; at >= 0 && (cells[at] >> 4 & 15) == 0; at -= layer) queue.set(at, 15);
        }
        for (int at = 0; at < cells.length; at++) if ((cells[at] & 15) > light[at]) queue.set(at, cells[at] & 15);
        queue.run();
        // near something built: in the same or the next block of 4 by 4 by 4
        int s4 = side / 4, h4 = (height + 3) / 4;
        var near = new boolean[s4 * s4 * h4];
        for (int at = 0; at < cells.length; at++) {
            if ((cells[at] & BUILT) == 0) continue;
            int x = at % side / 4, z = at / side % side / 4, y = at / layer / 4;
            for (int a = Math.max(0, y - 1); a <= Math.min(h4 - 1, y + 1); a++)
                for (int b = Math.max(0, z - 1); b <= Math.min(s4 - 1, z + 1); b++)
                    for (int c = Math.max(0, x - 1); c <= Math.min(s4 - 1, x + 1); c++) near[(a * s4 + b) * s4 + c] = true;
        }
        var out = new java.util.LinkedHashSet<Integer>();
        for (int at : order(side, height)) {                                        // seven by seven at a time, so lights don't stand in rows
            if (!want[at] || light[at] >= LEAST || (cells[at] & AIR) == 0 || (cells[at + layer] & AIR) == 0 || (cells[at - layer] & FLOOR) == 0 || out.contains(at)) continue;
            int x = at % side, z = at / side % side;
            if (!near[(at / layer / 4 * s4 + z / 4) * s4 + x / 4]) continue;
            for (int d = 2; d >= -1 && light[at] < LEAST; d--) {                    // rather in the open than in the corner
                int c = d < 0 ? at : at + layer + (z + d < side ? d * side : 0) + (x + d < side ? d : 0);
                if (!want[c] || (cells[c] & AIR) == 0 || !out.add(c)) continue;
                queue.set(c, LAMP);
                queue.run();
            }
        }
        return out;
    }

    private static int[] order(int side, int height) {
        int layer = side * side, n = 0;
        var out = new int[layer * (height - 2)];
        for (int y = 1; y < height - 1; y++)
            for (int tz = 0; tz < side; tz += 7)
                for (int tx = 0; tx < side; tx += 7)
                    for (int z = tz; z < Math.min(side, tz + 7); z++)
                        for (int x = tx; x < Math.min(side, tx + 7); x++) out[n++] = y * layer + z * side + x;
        return out;
    }

    /** Light that spreads the way the game's does, the brightest first. */
    private static final class Spread {
        final short[] cells;
        final byte[] light;
        final int side;
        final it.unimi.dsi.fastutil.ints.IntArrayList[] todo = new it.unimi.dsi.fastutil.ints.IntArrayList[16];

        Spread(short[] cells, byte[] light, int side) {
            this.cells = cells;
            this.light = light;
            this.side = side;
            for (int i = 0; i < 16; i++) todo[i] = new it.unimi.dsi.fastutil.ints.IntArrayList();
        }

        void set(int at, int l) {
            if (light[at] >= l) return;
            light[at] = (byte) l;
            todo[l].add(at);
        }

        void run() {
            for (int l = 15; l > 1; l--) {
                var now = todo[l];
                for (int i = 0; i < now.size(); i++) {
                    int at = now.getInt(i);
                    if (light[at] != l) continue;
                    int x = at % side, z = at / side % side, layer = side * side;
                    if (x > 0) go(at - 1, l);
                    if (x < side - 1) go(at + 1, l);
                    if (z > 0) go(at - side, l);
                    if (z < side - 1) go(at + side, l);
                    if (at >= layer) go(at - layer, l);
                    if (at + layer < light.length) go(at + layer, l);
                }
                now.clear();
            }
            todo[1].clear();
        }

        private void go(int at, int l) {
            int left = l - Math.max(1, cells[at] >> 4 & 15);
            if (left > light[at]) set(at, left);
        }
    }
}
