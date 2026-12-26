package com.arcaneguilds.moderation;

import net.minecraft.nbt.ListTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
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
import java.util.function.Predicate;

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
    /** Staff whose last block is still being looked up. */
    private static final Set<UUID> ASKING = new HashSet<>();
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
        write(sp, sl, pos, action, before, after, data);
        LOGGED.add(new Spot(sl, pos.immutable()));
    }

    private static void write(ServerPlayer sp, ServerLevel sl, BlockPos pos, Action action, BlockState before, BlockState after, String data) {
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
        // the other half of a door or bed, and torches and signs that fall off with it
        for (var d : net.minecraft.core.Direction.values()) watch(p, pos.relative(d));
        watch(p, pos.above(2));
        return false;
    }

    // ---- what a click did ----

    private record Spot(ServerLevel level, BlockPos pos) {}

    private record Seen(ServerPlayer by, BlockState state, String data) {}

    /** Blocks near a click as they were before it; compared with what is there when the tick ends. */
    private static final Map<Spot, Seen> WATCHED = new LinkedHashMap<>();
    /** Blocks already written down this tick. */
    private static final Set<Spot> LOGGED = new HashSet<>();

    private static void watch(ServerPlayer p, BlockPos pos) {
        if (p == null || com.arcaneguilds.staff.StaffSetups.testing(p) || !p.serverLevel().isLoaded(pos)) return;
        var spot = new Spot(p.serverLevel(), pos.immutable());
        if (WATCHED.containsKey(spot)) return;
        var be = p.serverLevel().getBlockEntity(pos);
        WATCHED.put(spot, new Seen(p, p.serverLevel().getBlockState(pos), be == null ? "" : contents(p.serverLevel(), be)));
    }

    private static String contents(ServerLevel level, BlockEntity be) {
        try {
            return be.saveWithFullMetadata(level.registryAccess()).toString();
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** InteractionEvent.RIGHT_CLICK_BLOCK: a block set down, fire lit, a door hung, a log stripped. */
    public static void clicked(Player p, BlockPos pos, net.minecraft.core.Direction face) {
        if (!(p instanceof ServerPlayer sp)) return;
        LAST_CLICK.put(sp.getUUID(), new Spot(sp.serverLevel(), pos.immutable()));
        if (sp.getMainHandItem().isEmpty() && sp.getOffhandItem().isEmpty()) return;
        var next = pos.relative(face);
        for (var at : List.of(pos, next, pos.above(), next.above(), next.relative(sp.getDirection()), pos.relative(sp.getDirection()))) watch(sp, at);
    }

    /** InteractionEvent.RIGHT_CLICK_ITEM: buckets work through the air, on whatever is in sight. */
    public static void used(Player p, net.minecraft.world.InteractionHand hand) {
        if (!(p instanceof ServerPlayer sp) || !(sp.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.DispensibleContainerItem
                || sp.getItemInHand(hand).is(net.minecraft.world.item.Items.BUCKET))) return;
        for (boolean fluids : new boolean[]{true, false})
            if (sp.pick(sp.blockInteractionRange(), 1, fluids) instanceof net.minecraft.world.phys.BlockHitResult hit) {
                watch(sp, hit.getBlockPos());
                watch(sp, hit.getBlockPos().relative(hit.getDirection()));
            }
    }

    /** At the end of the tick: writes down what the clicks changed and no other event told about. */
    private static void compare() {
        WATCHED.forEach((spot, was) -> {
            if (LOGGED.contains(spot) || !spot.level.isLoaded(spot.pos)) return;
            var now = spot.level.getBlockState(spot.pos);
            boolean fluidOnly = now.getFluidState().isEmpty() == was.state.getFluidState().isEmpty();
            if (now.getBlock() == was.state.getBlock() && fluidOnly) return;      // a door opened, a lever pulled
            write(was.by, spot.level, spot.pos, now.isAir() ? Action.BREAK : Action.PLACE, was.state, now, was.data);
        });
        WATCHED.clear();
        LOGGED.clear();
    }

    // ---- chests ----

    private record Open(Spot spot, List<ItemStack> held) {}

    private static final Map<UUID, Spot> LAST_CLICK = new HashMap<>();
    private static final Map<UUID, Open> OPEN = new HashMap<>();

    /** PlayerEvent.OPEN_MENU: what is in the chest, before anything is taken. */
    public static void opened(Player p, AbstractContainerMenu menu) {
        if (!(p instanceof ServerPlayer sp) || com.arcaneguilds.staff.StaffSetups.testing(sp)) return;
        var spot = LAST_CLICK.get(sp.getUUID());
        if (spot == null || spot.level != sp.level() || !(spot.level.getBlockEntity(spot.pos) instanceof Container)
                || !spot.pos.closerToCenterThan(sp.position(), 10)) return;
        OPEN.put(sp.getUUID(), new Open(spot, held(menu)));
    }

    /** PlayerEvent.CLOSE_MENU: whatever is there now that wasn't, or was and isn't. */
    public static void closed(Player p, AbstractContainerMenu menu) {
        if (!(p instanceof ServerPlayer sp)) return;
        var open = OPEN.remove(sp.getUUID());
        if (open == null) return;
        var now = held(menu);
        log(sp, open.spot, Action.TAKE, less(open.held, now));
        log(sp, open.spot, Action.ADD, less(now, open.held));
    }

    private static void log(ServerPlayer p, Spot spot, Action what, List<ItemStack> items) {
        if (items.isEmpty()) return;
        var tag = new CompoundTag();
        tag.put("Items", save(items, spot.level));
        var state = spot.level.getBlockState(spot.pos);
        write(p, spot.level, spot.pos, what, state, state, tag.toString());
    }

    private static ListTag save(List<ItemStack> items, ServerLevel level) {
        var list = new ListTag();
        for (var s : items)
            for (int left = s.getCount(); left > 0; left -= 99)               // a saved stack holds 99 at most
                list.add(s.copyWithCount(Math.min(99, left)).save(level.registryAccess()));
        return list;
    }

    /** Everything in a menu that isn't the player's own inventory, one stack for each kind. */
    private static List<ItemStack> held(AbstractContainerMenu menu) {
        var out = new ArrayList<ItemStack>();
        for (var slot : menu.slots) {
            if (slot.container instanceof Inventory || slot.getItem().isEmpty()) continue;
            add(out, slot.getItem());
        }
        return out;
    }

    private static void add(List<ItemStack> to, ItemStack s) {
        for (var o : to)
            if (ItemStack.isSameItemSameComponents(o, s)) {
                o.grow(s.getCount());
                return;
            }
        to.add(s.copy());
    }

    /** What {@code a} has and {@code b} hasn't. */
    private static List<ItemStack> less(List<ItemStack> a, List<ItemStack> b) {
        var out = new ArrayList<ItemStack>();
        for (var s : a) {
            int n = s.getCount();
            for (var o : b) if (ItemStack.isSameItemSameComponents(o, s)) n -= o.getCount();
            if (n > 0) out.add(s.copyWithCount(n));
        }
        return out;
    }

    private static List<ItemStack> items(String data, ServerLevel level) {
        var out = new ArrayList<ItemStack>();
        if (data.isEmpty()) return out;
        try {
            for (var t : TagParser.parseTag(data).getList("Items", net.minecraft.nbt.Tag.TAG_COMPOUND))
                ItemStack.parse(level.registryAccess(), t).ifPresent(s -> add(out, s));
        } catch (CommandSyntaxException e) {
            LOG.warn("FairyCraft block log: couldn't read a list of items");
        }
        return out;
    }

    /**
     * Before a rollback puts items back, takes the same items away from whoever took them (what they carry, their ender
     * chest) and off the ground. Returns how many it couldn't find: those exist twice now.
     */
    private static int takeBack(ServerLevel level, UUID who, BlockPos at, List<ItemStack> items) {
        var places = new ArrayList<ItemStack>();
        for (var e : level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(12))) places.add(e.getItem());
        var p = level.getServer().getPlayerList().getPlayer(who);
        if (p != null) for (Container c : List.of(p.getInventory(), p.getEnderChestInventory()))
            for (int i = 0; i < c.getContainerSize(); i++) places.add(c.getItem(i));
        int missing = 0;
        for (var s : items) {
            int left = s.getCount();
            for (var o : places) {
                if (left == 0) break;
                if (o.isEmpty() || !ItemStack.isSameItemSameComponents(o, s)) continue;
                int n = Math.min(left, o.getCount());
                o.shrink(n);
                left -= n;
            }
            missing += left;
        }
        for (var e : level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(12))) if (e.getItem().isEmpty()) e.discard();
        return missing;
    }

    /** BlockEvent.PLACE, after protection let it through. */
    public static void placed(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.Entity e) {
        if (!(e instanceof Player p)) return;
        // what it replaced (water, grass, snow), if the click that placed it was seen
        var was = level instanceof ServerLevel sl ? WATCHED.get(new Spot(sl, pos.immutable())) : null;
        record(p, level, pos, Action.PLACE, was == null ? Blocks.AIR.defaultBlockState() : was.state, state, null);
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
        compare();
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
        ASKING.clear();
        UNDO.clear();
        WATCHED.clear();
        LOGGED.clear();
        LAST_CLICK.clear();
        OPEN.clear();
        ticks = 0;
    }

    public static void quit(ServerPlayer p) {
        closed(p, p.containerMenu);
        LAST_CLICK.remove(p.getUUID());
        INSPECTING.remove(p.getUUID());
    }

    // ---- reading ----

    /** Every change since {@code since}, oldest first. Reads files; call off the server thread. */
    static List<Change> read(Path dir, long since) {
        return read(dir, since, l -> true, c -> true);
    }

    /**
     * The changes since {@code since} that {@code keep} wants, oldest first. {@code likely} looks at the raw line first,
     * so two weeks of a busy server are read line by line and only what was asked for is ever held in memory.
     */
    static List<Change> read(Path dir, long since, Predicate<String> likely, Predicate<Change> keep) {
        var out = new ArrayList<Change>();
        for (String name : ModerationRules.filesSince(since, System.currentTimeMillis())) {
            Path f = dir.resolve(name);
            if (!Files.isRegularFile(f)) continue;
            try (var lines = Files.lines(f, StandardCharsets.UTF_8)) {
                lines.forEach(l -> {
                    if (!likely.test(l)) return;
                    Change c = Change.parse(l);
                    if (c != null && c.time() >= since && keep.test(c)) out.add(c);
                });
            } catch (IOException | java.io.UncheckedIOException e) {
                LOG.warn("FairyCraft block log: couldn't read {}", f, e);
            }
        }
        return out;
    }

    /** Writes what is waiting, then reads in the background and hands the result back on the server thread. */
    static void readThen(MinecraftServer server, long since, Predicate<String> likely, Predicate<Change> keep,
                         java.util.function.Consumer<List<Change>> then) {
        flush(server);
        Path dir = folder(server);
        CompletableFuture.supplyAsync(() -> read(dir, since, likely, keep), READER).whenComplete((list, e) -> {
            if (e != null) LOG.error("FairyCraft block log: a lookup failed", e);
            server.execute(() -> then.accept(list == null ? List.of() : list));
        });
    }

    /** One lookup at a time, off the server thread: a staff member hitting blocks quickly only makes a queue. */
    private static final java.util.concurrent.Executor READER = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        var t = new Thread(r, "FairyCraft block log");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    private static Predicate<String> by(Set<UUID> who) {
        var ids = who.stream().map(UUID::toString).toList();
        return l -> ids.stream().anyMatch(l::contains);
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
                .then(Commands.literal("lookup").then(Moderation.playerArg()
                        .executes(c -> lookup(c, 24))
                        .then(Commands.argument("hours", IntegerArgumentType.integer(1, ModerationRules.KEEP_DAYS * 24))
                                .executes(c -> lookup(c, IntegerArgumentType.getInteger(c, "hours"))))))
                .then(Commands.literal("rollback").then(Moderation.playerArg()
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
        return Moderation.players(c);
    }

    private static void inspect(ServerPlayer p, Level level, BlockPos pos) {
        String dim = level.dimension().location().toString();
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (!ASKING.add(p.getUUID())) {
            p.displayClientMessage(Component.literal("Still reading the last block. One moment."), true);
            return;
        }
        String spot = "\t" + x + "\t" + y + "\t" + z + "\t";
        readThen(p.server, System.currentTimeMillis() - ModerationRules.KEEP_DAYS * ModerationRules.DAY, l -> l.contains(spot), ch -> ch.at(dim, x, y, z), here -> {
            ASKING.remove(p.getUUID());
            p.sendSystemMessage(Component.literal("Block " + x + " " + y + " " + z + ": " + (here.isEmpty() ? "no player changes logged." : here.size() + " changes, newest first:"))
                    .withStyle(ChatFormatting.GOLD));
            long now = System.currentTimeMillis();
            for (int i = here.size() - 1, shown = 0; i >= 0 && shown < 8; i--, shown++) {
                Change ch = here.get(i);
                String block = ch.action() == Action.PLACE ? ch.newState() : ch.oldState();
                p.sendSystemMessage(Component.literal(" " + ModerationRules.describe(now - ch.time()) + " ago: " + ch.name() + " "
                        + ch.action().verb() + " " + shortName(block) + what(ch, p.serverLevel())));
            }
        });
    }

    private static int lookup(CommandContext<CommandSourceStack> c, int hours) throws CommandSyntaxException {
        var src = c.getSource();
        Set<UUID> ids = new HashSet<>();
        for (GameProfile g : profiles(c)) ids.add(g.getId());
        readThen(src.getServer(), System.currentTimeMillis() - hours * ModerationRules.HOUR, by(ids), ch -> ids.contains(ch.who()), mine -> {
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
        readThen(src.getServer(), since, by(Set.of(id)), ch -> ch.who().equals(id), all -> {
            var todo = ModerationRules.toUndo(all, id, since, dim, centre.getX(), centre.getY(), centre.getZ(), radius);
            int[] done = {0, 0, 0};
            for (Change ch : todo) UNDO.add(() -> {
                if (ch.action() == Action.ADD) return;                       // what they put in stays in
                int twice = undone(src.getServer(), ch);
                if (twice < 0) done[1]++;
                else {
                    done[0]++;
                    done[2] += twice;
                }
            });
            UNDO.add(() -> src.sendSuccess(() -> Component.literal("Rolled back " + done[0] + " of " + name + "'s changes"
                    + (radius < 0 ? "" : " within " + radius + " blocks") + " from the last " + hours + " hours."
                    + (done[1] > 0 ? " " + done[1] + " were left alone because someone changed those blocks since." : "")
                    + (done[2] > 0 ? " " + done[2] + " items went back into chests but couldn't be taken away from " + name + ", so they may exist twice." : ""))
                    .withStyle(ChatFormatting.GREEN), true));
        });
        return 1;
    }

    /** Puts one block back as it was, unless it has changed since. True if it was put back. */
    public static boolean undo(MinecraftServer server, Change ch) {
        return undone(server, ch) >= 0;
    }

    /** As {@link #undo}: -1 if it was left alone, else how many of the items put back couldn't be taken from the player. */
    private static int undone(MinecraftServer server, Change ch) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(ch.dim())));
        if (level == null) return -1;
        BlockPos pos = new BlockPos(ch.x(), ch.y(), ch.z());
        if (!level.isLoaded(pos)) level.getChunk(pos);           // loads it; rollbacks are rare
        BlockState now = level.getBlockState(pos);
        if (ch.action() == Action.TAKE) return putBack(level, ch, pos);
        BlockState before, after;
        try {
            var blocks = level.holderLookup(Registries.BLOCK);
            before = BlockStateParser.parseForBlock(blocks, ch.oldState(), false).blockState();
            after = BlockStateParser.parseForBlock(blocks, ch.newState(), false).blockState();
        } catch (CommandSyntaxException e) {
            return -1;
        }
        boolean untouched = ch.action() == Action.PLACE ? now.getBlock() == after.getBlock() : cleared(now);
        if (!untouched) return -1;
        int twice = 0;
        if (!ch.oldData().isEmpty()) twice = takeBack(level, ch.who(), pos, items(ch.oldData(), level));
        // A chest that is taken away mustn't spill what this rollback has just put into it.
        if (level.getBlockEntity(pos) instanceof Container c && ch.action() == Action.PLACE) c.clearContent();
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
        return twice;
    }

    /** Puts items somebody took back into the chest they came from. */
    private static int putBack(ServerLevel level, Change ch, BlockPos pos) {
        var c = net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(level, pos);
        if (c == null) return -1;
        var items = items(ch.oldData(), level);
        int twice = takeBack(level, ch.who(), pos, items);
        for (var s : items)
            while (!s.isEmpty()) {
                var some = s.split(s.getMaxStackSize());
                var rest = net.minecraft.world.level.block.entity.HopperBlockEntity.addItem(null, c, some, null);
                if (!rest.isEmpty()) Block.popResource(level, pos.above(), rest);
            }
        return twice;
    }

    /** ": 12 diamond, 1 bow" for a line about a chest. */
    private static String what(Change ch, ServerLevel level) {
        if (ch.action() != Action.TAKE && ch.action() != Action.ADD) return "";
        var list = items(ch.oldData(), level);
        return ": " + list.stream().limit(6).map(s -> s.getCount() + " " + s.getHoverName().getString()).collect(java.util.stream.Collectors.joining(", "))
                + (list.size() > 6 ? " and more" : "");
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
