package com.arcaneguilds.moderation;

import com.arcaneguilds.moderation.ModerationRules.Action;
import com.arcaneguilds.moderation.ModerationRules.Change;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The block log (Evan, Dec 24 2026: protect the world for 200 public players). Every block a player breaks or places,
 * and every block their TNT or the like blows up, is written to {@code <world>/arcaneguilds_blocklog/<day>.log}, one
 * line a change, kept {@link ModerationRules#KEEP_DAYS} days. Staff look things up with {@code /staff inspect} (hit a
 * block to see who changed it) and {@code /staff lookup}, and undo a griefer's work with {@code /staff rollback}.
 * Reading the files happens off the server thread; putting blocks back happens a few thousand a tick.
 */
public final class BlockLog {
    private BlockLog() {}

    private static final Logger LOG = LogUtils.getLogger();
    /** Changes waiting to be written; written every five seconds and when the server stops. */
    private static final List<String> PENDING = new ArrayList<>();
    private static final Set<UUID> INSPECTING = new HashSet<>();
    /** Rollback steps waiting to be put back, a batch each tick. */
    private static final ArrayDeque<Runnable> UNDO = new ArrayDeque<>();
    private static final int UNDO_PER_TICK = 2000;
    private static int ticks;

    static Path folder(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("arcaneguilds_blocklog");
    }

    // ---- recording ----

    public static void record(Player p, Level level, BlockPos pos, Action action, BlockState before, BlockState after, BlockEntity be) {
        if (!(p instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return;
        if (com.arcaneguilds.staff.StaffSetups.testing(sp)) return;
        String data = "";
        if (be != null) {
            try {
                data = be.saveWithFullMetadata(sl.registryAccess()).toString();
            } catch (RuntimeException e) {
                data = "";
            }
        }
        var c = new Change(System.currentTimeMillis(), sp.getUUID(), sp.getGameProfile().getName(), sl.dimension().location().toString(),
                pos.getX(), pos.getY(), pos.getZ(), action, BlockStateParser.serialize(before), BlockStateParser.serialize(after), data);
        synchronized (PENDING) {
            PENDING.add(c.line());
        }
    }

    /** BlockEvent.BREAK, after protection let it through. True to stop the break (a staff member inspecting). */
    public static boolean broke(Level level, BlockPos pos, BlockState state, ServerPlayer p) {
        if (p != null && INSPECTING.contains(p.getUUID())) {
            inspect(p, level, pos);
            return true;
        }
        record(p, level, pos, Action.BREAK, state, Blocks.AIR.defaultBlockState(), level.getBlockEntity(pos));
        return false;
    }

    /** BlockEvent.PLACE, after protection let it through. */
    public static void placed(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.Entity e) {
        if (e instanceof Player p) record(p, level, pos, Action.PLACE, Blocks.AIR.defaultBlockState(), state, null);
    }

    /** ExplosionEvent.DETONATE, after protection took its blocks out: TNT and the like a player set off. */
    public static void exploded(Level level, Explosion explosion) {
        if (!(explosion.getIndirectSourceEntity() instanceof Player p)) return;
        for (BlockPos pos : explosion.getToBlow()) {
            BlockState s = level.getBlockState(pos);
            if (s.isAir() || !s.getFluidState().isEmpty() && s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) continue;
            record(p, level, pos, Action.EXPLODE, s, Blocks.AIR.defaultBlockState(), level.getBlockEntity(pos));
        }
    }

    /** InteractionEvent.LEFT_CLICK_BLOCK: an inspecting staff member hits a block. True to stop the hit. */
    public static boolean hit(Player p, BlockPos pos) {
        if (!(p instanceof ServerPlayer sp) || !INSPECTING.contains(sp.getUUID())) return false;
        inspect(sp, sp.level(), pos);
        return true;
    }

    // ---- writing ----

    public static void tick(MinecraftServer server) {
        if (++ticks % 100 == 0) flush(server);
        for (int i = 0; i < UNDO_PER_TICK && !UNDO.isEmpty(); i++) UNDO.poll().run();
    }

    public static void flush(MinecraftServer server) {
        List<String> lines;
        synchronized (PENDING) {
            if (PENDING.isEmpty()) return;
            lines = new ArrayList<>(PENDING);
            PENDING.clear();
        }
        Path file = folder(server).resolve(ModerationRules.fileName(System.currentTimeMillis()));
        try {
            Files.createDirectories(file.getParent());
            try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                for (String l : lines) {
                    w.write(l);
                    w.newLine();
                }
            }
        } catch (IOException e) {
            LOG.error("FairyCraft block log: couldn't write {}", file, e);
        }
    }

    /** At startup: deletes log files past {@link ModerationRules#KEEP_DAYS}. */
    public static void started(MinecraftServer server) {
        Path dir = folder(server);
        if (!Files.isDirectory(dir)) return;
        long now = System.currentTimeMillis();
        try (var files = Files.list(dir)) {
            for (Path f : (Iterable<Path>) files::iterator) {
                if (ModerationRules.expired(f.getFileName().toString(), now)) Files.deleteIfExists(f);
            }
        } catch (IOException e) {
            LOG.warn("FairyCraft block log: couldn't tidy {}", dir, e);
        }
    }

    public static void stopping(MinecraftServer server) {
        flush(server);
        UNDO.clear();
    }

    public static void reset() {
        synchronized (PENDING) {
            PENDING.clear();
        }
        INSPECTING.clear();
        UNDO.clear();
        ticks = 0;
    }

    public static void quit(ServerPlayer p) {
        INSPECTING.remove(p.getUUID());
    }

    // ---- reading ----

    /** Every change since {@code since}, oldest first. Reads files; call off the server thread. */
    static List<Change> read(Path dir, long since) {
        var out = new ArrayList<Change>();
        for (String name : ModerationRules.filesSince(since, System.currentTimeMillis())) {
            Path f = dir.resolve(name);
            if (!Files.isRegularFile(f)) continue;
            try (var lines = Files.lines(f, StandardCharsets.UTF_8)) {
                lines.forEach(l -> {
                    Change c = Change.parse(l);
                    if (c != null && c.time() >= since) out.add(c);
                });
            } catch (IOException | java.io.UncheckedIOException e) {
                LOG.warn("FairyCraft block log: couldn't read {}", f, e);
            }
        }
        return out;
    }

    /** Writes what is waiting, then reads in the background and hands the result back on the server thread. */
    static void readThen(MinecraftServer server, long since, java.util.function.Consumer<List<Change>> then) {
        flush(server);
        Path dir = folder(server);
        CompletableFuture.supplyAsync(() -> read(dir, since)).thenAccept(list -> server.execute(() -> then.accept(list)));
    }

    // ---- staff commands ----

    public static LiteralArgumentBuilder<CommandSourceStack> staffCommands(LiteralArgumentBuilder<CommandSourceStack> staff) {
        return staff.then(Commands.literal("inspect").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    boolean on = INSPECTING.add(p.getUUID()) || !INSPECTING.remove(p.getUUID());
                    c.getSource().sendSuccess(() -> Component.literal(on
                            ? "Inspector on: hit a block to see who changed it. /staff inspect again to stop."
                            : "Inspector off.").withStyle(ChatFormatting.GOLD), false);
                    return 1;
                }))
                .then(Commands.literal("lookup").then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .executes(c -> lookup(c, 24))
                        .then(Commands.argument("hours", IntegerArgumentType.integer(1, ModerationRules.KEEP_DAYS * 24))
                                .executes(c -> lookup(c, IntegerArgumentType.getInteger(c, "hours"))))))
                .then(Commands.literal("rollback").then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .then(Commands.argument("hours", IntegerArgumentType.integer(1, ModerationRules.KEEP_DAYS * 24))
                                .executes(c -> rollback(c, -1))
                                .then(Commands.argument("radius", IntegerArgumentType.integer(1, 512))
                                        .executes(c -> rollback(c, IntegerArgumentType.getInteger(c, "radius")))))))
                .then(Commands.literal("extinguish")
                        .executes(c -> extinguish(c.getSource(), 16))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 48))
                                .executes(c -> extinguish(c.getSource(), IntegerArgumentType.getInteger(c, "radius")))));
    }

    private static Collection<GameProfile> profiles(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return GameProfileArgument.getGameProfiles(c, "player");
    }

    private static void inspect(ServerPlayer p, Level level, BlockPos pos) {
        String dim = level.dimension().location().toString();
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        readThen(p.server, System.currentTimeMillis() - ModerationRules.KEEP_DAYS * ModerationRules.DAY, all -> {
            var here = all.stream().filter(ch -> ch.at(dim, x, y, z)).toList();
            p.sendSystemMessage(Component.literal("Block " + x + " " + y + " " + z + ": " + (here.isEmpty() ? "no player changes logged." : here.size() + " changes, newest first:"))
                    .withStyle(ChatFormatting.GOLD));
            long now = System.currentTimeMillis();
            for (int i = here.size() - 1, shown = 0; i >= 0 && shown < 8; i--, shown++) {
                Change ch = here.get(i);
                String block = ch.action() == Action.PLACE ? ch.newState() : ch.oldState();
                p.sendSystemMessage(Component.literal(" " + ModerationRules.describe(now - ch.time()) + " ago: " + ch.name() + " "
                        + ch.action().verb() + " " + shortName(block)));
            }
        });
    }

    private static int lookup(CommandContext<CommandSourceStack> c, int hours) throws CommandSyntaxException {
        var src = c.getSource();
        Set<UUID> ids = new HashSet<>();
        for (GameProfile g : profiles(c)) ids.add(g.getId());
        readThen(src.getServer(), System.currentTimeMillis() - hours * ModerationRules.HOUR, all -> {
            var mine = all.stream().filter(ch -> ids.contains(ch.who())).toList();
            int broke = 0, placed = 0, blew = 0;
            for (Change ch : mine) {
                switch (ch.action()) {
                    case BREAK -> broke++;
                    case PLACE -> placed++;
                    case EXPLODE -> blew++;
                }
            }
            int b = broke, pl = placed, bl = blew;
            src.sendSuccess(() -> Component.literal("Last " + hours + " hours: broke " + b + ", placed " + pl + ", blew up " + bl + ".")
                    .withStyle(ChatFormatting.GOLD), false);
            long now = System.currentTimeMillis();
            for (int i = mine.size() - 1, shown = 0; i >= 0 && shown < 10; i--, shown++) {
                Change ch = mine.get(i);
                String block = ch.action() == Action.PLACE ? ch.newState() : ch.oldState();
                src.sendSuccess(() -> Component.literal(" " + ModerationRules.describe(now - ch.time()) + " ago: " + ch.action().verb() + " "
                        + shortName(block) + " at " + ch.x() + " " + ch.y() + " " + ch.z()
                        + (ch.dim().equals("minecraft:overworld") ? "" : " (" + ch.dim() + ")")), false);
            }
        });
        return 1;
    }

    private static int rollback(CommandContext<CommandSourceStack> c, int radius) throws CommandSyntaxException {
        var src = c.getSource();
        int hours = IntegerArgumentType.getInteger(c, "hours");
        var who = profiles(c);
        if (who.size() != 1) {
            src.sendFailure(Component.literal("Roll back one player at a time."));
            return 0;
        }
        UUID id = who.iterator().next().getId();
        String name = who.iterator().next().getName();
        BlockPos centre = BlockPos.containing(src.getPosition());
        String dim = src.getLevel().dimension().location().toString();
        long since = System.currentTimeMillis() - hours * ModerationRules.HOUR;
        src.sendSuccess(() -> Component.literal("Reading the block log..."), false);
        readThen(src.getServer(), since, all -> {
            var todo = ModerationRules.toUndo(all, id, since, dim, centre.getX(), centre.getY(), centre.getZ(), radius);
            int[] done = {0, 0};
            for (Change ch : todo) UNDO.add(() -> {
                if (undo(src.getServer(), ch)) done[0]++;
                else done[1]++;
            });
            UNDO.add(() -> src.sendSuccess(() -> Component.literal("Rolled back " + done[0] + " of " + name + "'s changes"
                    + (radius < 0 ? "" : " within " + radius + " blocks") + " from the last " + hours + " hours."
                    + (done[1] > 0 ? " " + done[1] + " were left alone because someone changed those blocks since." : ""))
                    .withStyle(ChatFormatting.GREEN), true));
        });
        return 1;
    }

    /** Puts one block back as it was, unless it has changed since. True if it was put back. */
    public static boolean undo(MinecraftServer server, Change ch) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(ch.dim())));
        if (level == null) return false;
        BlockPos pos = new BlockPos(ch.x(), ch.y(), ch.z());
        if (!level.isLoaded(pos)) level.getChunk(pos);           // loads it; rollbacks are rare
        BlockState now = level.getBlockState(pos);
        BlockState before, after;
        try {
            var blocks = level.holderLookup(Registries.BLOCK);
            before = BlockStateParser.parseForBlock(blocks, ch.oldState(), false).blockState();
            after = BlockStateParser.parseForBlock(blocks, ch.newState(), false).blockState();
        } catch (CommandSyntaxException e) {
            return false;
        }
        boolean untouched = ch.action() == Action.PLACE ? now == after : cleared(now);
        if (!untouched) return false;
        level.setBlock(pos, before, Block.UPDATE_CLIENTS);
        if (!ch.oldData().isEmpty()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) {
                try {
                    CompoundTag tag = TagParser.parseTag(ch.oldData());
                    be.loadWithComponents(tag, level.registryAccess());
                    be.setChanged();
                } catch (CommandSyntaxException e) {
                    LOG.warn("FairyCraft block log: couldn't read the saved contents at {}", pos);
                }
            }
        }
        return true;
    }

    /** Air, fire or running liquid: what is left where a block was broken. */
    private static boolean cleared(BlockState s) {
        return s.isAir() || s.getBlock() instanceof BaseFireBlock || s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock;
    }

    /** Puts out fire and takes away lava near the staff member: the mess a griefer leaves that the log can't name. */
    private static int extinguish(CommandSourceStack src, int radius) {
        ServerLevel level = src.getLevel();
        BlockPos c = BlockPos.containing(src.getPosition());
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-radius, -radius, -radius), c.offset(radius, radius, radius))) {
            BlockState s = level.getBlockState(pos);
            if (s.getBlock() instanceof BaseFireBlock || s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock && s.getFluidState().is(FluidTags.LAVA)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                n++;
            }
        }
        int done = n;
        src.sendSuccess(() -> Component.literal("Removed " + done + " blocks of fire and lava within " + radius + " blocks."), true);
        return n;
    }

    private static String shortName(String state) {
        int bracket = state.indexOf('[');
        String id = bracket < 0 ? state : state.substring(0, bracket);
        return id.startsWith("minecraft:") ? id.substring(10) : id;
    }
}
