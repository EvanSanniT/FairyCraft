package com.arcaneguilds.world;

import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

/**
 * Raises a {@link BuildLayout}'s pieces a little each tick, so a big build (the Cube is 230,000 blocks) never stops the
 * server. Placing the Cube in one go froze everyone for over a second.
 *
 * <p>A template is read and cut into 8-block cubes on a worker thread, once for all copies of it. The build's
 * chunks are loaded one a tick, then each tick places cubes until {@link #budget} is spent, then the chunks are let go
 * one a tick. Builds wait in one queue and run one at a time. Somebody who needs a build that
 * isn't up yet can have the rest of it placed at once with {@link #finishNow}.
 */
public final class SlowBuild {
    /**
     * Whether the realms raise their builds by themselves after a start. The GameTests turn it off: they count ticks,
     * and the chunks loaded for the builds hold up the chunks a test is waiting for.
     */
    public static final boolean BEFOREHAND = !"false".equals(System.getProperty("fairycraft.prepareRealms"));

    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();

    /** Blocks along a cube's side: small enough that placing one takes about a millisecond. */
    private static final int CUBE = 8;
    /** The most a build may take from one tick, and the least it always gets, in nanoseconds. */
    static final long MOST = 8_000_000, LEAST = 1_000_000;
    /** A tick this long is as busy as the server should be: a build only uses what is left below it. */
    static final long BUSY = 40_000_000;
    /** A fixed share instead, in nanoseconds, for bot runs where nobody plays and only the wait matters. 0 is off. */
    private static final long FIXED = Long.getLong("fairycraft.buildBudget", 0);

    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("arcaneguilds_build", Comparator.comparingLong(ChunkPos::toLong));
    private static final Deque<SlowBuild> QUEUE = new ArrayDeque<>();
    /** Templates cut into cubes, kept only while builds are waiting. */
    private static final Map<ResourceLocation, CompletableFuture<List<Cube>>> CUT = new java.util.HashMap<>();

    /** Up to {@link #CUBE} blocks of a template each way: a small template of its own, and the box it fills. */
    private record Cube(StructureTemplate template, BoundingBox box, BlockPos[] blocks) {}

    /** Place a cube's blocks, or (once the whole piece is placed) join them to their neighbours. */
    private record Step(Cube cube, BlockPos origin, boolean join) {}

    private final ServerLevel level;
    private final BuildLayout layout;
    private final BlockPos offset;
    private final Runnable done;
    private List<Step> steps;
    private final Set<ChunkPos> chunks = new LinkedHashSet<>();
    /** Chunks not yet held, and chunks not yet let go. */
    private final Deque<ChunkPos> toHold = new ArrayDeque<>(), toRelease = new ArrayDeque<>();
    private boolean standing;
    private int next;
    private long spent;

    private SlowBuild(ServerLevel level, BuildLayout layout, BlockPos offset, Runnable done) {
        this.level = level;
        this.layout = layout;
        this.offset = offset;
        this.done = done;
    }

    private boolean is(ServerLevel level, BuildLayout layout, BlockPos offset) {
        return !standing && this.level == level && this.layout == layout && this.offset.equals(offset);
    }

    /** Queues a copy of {@code layout} moved by {@code offset}. {@code done} runs once it stands. Asking twice is harmless. */
    public static void queue(ServerLevel level, BuildLayout layout, BlockPos offset, Runnable done) {
        if (!queued(level, layout, offset)) QUEUE.add(new SlowBuild(level, layout, offset, done));
    }

    public static boolean queued(ServerLevel level, BuildLayout layout, BlockPos offset) {
        for (SlowBuild b : QUEUE) if (b.is(level, layout, offset)) return true;
        return false;
    }

    /** Places the rest of a queued build now. False if it isn't queued. */
    public static boolean finishNow(ServerLevel level, BuildLayout layout, BlockPos offset) {
        for (SlowBuild b : QUEUE) {
            if (!b.is(level, layout, offset)) continue;
            b.start();
            for (ChunkPos c : b.chunks) level.getChunk(c.x, c.z);
            while (b.next < b.steps.size()) b.placeNext();
            b.stand();
            return true;
        }
        return false;
    }

    /** One tick's share of the build at the head of the queue. */
    public static void tick(MinecraftServer server) {
        SlowBuild b = QUEUE.peek();
        if (b == null) return;
        if (b.steps == null) {
            boolean read = true;
            for (var piece : b.layout.layout(server).pieces().values()) read &= cut(server, piece.template()).isDone();
            if (read) b.start();
            return;
        }
        var source = b.level.getChunkSource();
        if (b.standing) {
            ChunkPos c = b.toRelease.poll();
            if (c != null) source.removeRegionTicket(TICKET, c, 1, c);
            else {
                QUEUE.remove(b);
                if (QUEUE.isEmpty()) CUT.clear();
            }
            return;
        }
        ChunkPos hold = b.toHold.poll();
        if (hold != null) {
            source.addRegionTicket(TICKET, hold, 1, hold);
            b.toRelease.add(hold);
            return;
        }
        for (ChunkPos c : b.chunks) if (source.getChunkNow(c.x, c.z) == null) return;
        long start = System.nanoTime(), budget = budget(server.getAverageTickTimeNanos());
        do {
            if (b.next >= b.steps.size()) {
                b.stand();
                return;
            }
            b.placeNext();
        } while (System.nanoTime() - start < budget);
        b.spent += System.nanoTime() - start;
    }

    /** How long a build may work in a tick, when ticks have lately taken {@code average} nanoseconds. */
    public static long budget(long average) {
        return FIXED > 0 ? FIXED : Math.max(LEAST, Math.min(MOST, BUSY - average));
    }

    /** Forget everything waiting (server stop). An unfinished build starts over next time. */
    public static void reset() {
        QUEUE.clear();
        CUT.clear();
    }

    private void start() {
        if (steps != null) return;
        steps = new ArrayList<>();
        for (var piece : layout.layout(level.getServer()).pieces().values()) {
            BlockPos origin = piece.origin().offset(offset);
            var cubes = cut(level.getServer(), piece.template()).join();
            for (Cube cube : cubes) {
                steps.add(new Step(cube, origin, false));
                BoundingBox box = cube.box.moved(origin.getX(), origin.getY(), origin.getZ());
                for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++)
                    for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) chunks.add(new ChunkPos(x, z));
            }
            for (Cube cube : cubes) steps.add(new Step(cube, origin, true));
        }
        toHold.addAll(chunks);
    }

    /**
     * Blocks go down exactly as the template has them, without looking around (KNOWN_SHAPE), or a lantern would drop
     * because the beam above it is in a cube not placed yet, and a wall would soak up the water beside it. Walls and fences then connect once the piece is complete.
     */
    private void placeNext() {
        Step step = steps.get(next++);
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        if (!step.join) {
            step.cube.template.placeInWorld(level, step.origin, step.origin, new StructurePlaceSettings().setKnownShape(true)
                    .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING),
                    RandomSource.create(0), flags);
            return;
        }
        for (BlockPos block : step.cube.blocks) {
            BlockPos at = block.offset(step.origin);
            var is = level.getBlockState(at);
            var joined = Block.updateFromNeighbourShapes(is, level, at);
            if (is != joined) level.setBlock(at, joined, flags);
        }
    }

    /** Everything is placed. The chunks are let go one a tick, since each is saved as it unloads. */
    private void stand() {
        standing = true;
        LOGGER.info("Raised {} at offset {} in {} steps ({} ms of background work)", layout, offset.toShortString(),
                steps.size(), spent / 1_000_000);
        done.run();
    }

    private static CompletableFuture<List<Cube>> cut(MinecraftServer server, ResourceLocation id) {
        return CUT.computeIfAbsent(id, key -> CompletableFuture.supplyAsync(() -> {
            try (var in = server.getResourceManager().open(key.withPath(p -> "structure/" + p + ".nbt"))) {
                var tag = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
                return cubes(server, DataFixTypes.STRUCTURE.updateToCurrentVersion(server.getFixerUpper(), tag,
                        NbtUtils.getDataVersion(tag, 500)));
            } catch (Exception e) {
                LOGGER.error("Template {} is missing or broken", key, e);
                return List.of();
            }
        }, Util.backgroundExecutor()));
    }

    /** Cuts a template into cubes, bottom to top. Entities go with the last one, once everything stands. */
    private static List<Cube> cubes(MinecraftServer server, CompoundTag whole) {
        var blocks = new TreeMap<BlockPos, ListTag>();
        for (Tag t : whole.getList("blocks", Tag.TAG_COMPOUND)) {
            var pos = ((CompoundTag) t).getList("pos", Tag.TAG_INT);
            blocks.computeIfAbsent(new BlockPos(pos.getInt(0) / CUBE, pos.getInt(1) / CUBE, pos.getInt(2) / CUBE),
                    k -> new ListTag()).add(t);
        }
        var lookup = server.registryAccess().lookupOrThrow(Registries.BLOCK);
        List<Cube> out = new ArrayList<>();
        for (var e : blocks.entrySet()) {
            var part = new CompoundTag();
            for (String key : whole.getAllKeys())
                if (!key.equals("blocks") && !key.equals("entities")) part.put(key, whole.get(key));
            part.put("blocks", e.getValue());
            part.put("entities", out.size() == blocks.size() - 1 ? whole.getList("entities", Tag.TAG_COMPOUND) : new ListTag());
            var template = new StructureTemplate();
            template.load(lookup, part);
            BlockPos min = e.getKey().multiply(CUBE);
            var at = e.getValue().stream().map(t -> ((CompoundTag) t).getList("pos", Tag.TAG_INT))
                    .map(t -> new BlockPos(t.getInt(0), t.getInt(1), t.getInt(2))).toArray(BlockPos[]::new);
            out.add(new Cube(template, BoundingBox.fromCorners(min, min.offset(CUBE - 1, CUBE - 1, CUBE - 1)), at));
        }
        return out;
    }
}
