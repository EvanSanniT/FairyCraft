package com.arcaneguilds.world.bank;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.world.BuildLayout;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Sky Bank: a domed bank on a floating island in the Overworld sky, far from spawn, reached with
 * {@code /warp bank}. The build comes from {@code tools/art/bank/make_bank.py}; {@code data/arcaneguilds/bank/layout.json}
 * says where its pieces go around the anchor (the island's centre, at lawn height) and names its spots.
 *
 * <p>Its tellers are Jewel Economy bankers: villagers tagged {@code jewelbank}, which that mod opens the bank for when
 * right-clicked. FairyCraft does not depend on Jewel Economy; without it the tellers just say so.
 *
 * <p>Staff raise it once with {@code /skybank build}. Building loads the chunks a few a tick, then places one piece a
 * tick, so a live server only hitches briefly. While it stands: only creative players change its blocks, hostile mobs
 * don't spawn on it, the lodestone on the arrival plaza sends players back to spawn, and anyone who falls off is caught.
 */
public final class SkyBank {
    private static final Logger LOG = LoggerFactory.getLogger("ArcaneGuilds");
    public static final BuildLayout BUILDS = new BuildLayout(ArcaneGuilds.id("bank/layout.json"));
    /** Every teller carries both tags: ours to find them again, Jewel Economy's to open the bank. */
    public static final String BANKER_TAG = "arcaneguilds_banker", JEWEL_BANK_TAG = "jewelbank";
    static final String JEWEL_ECONOMY = "jeweleconomy";
    /** Chunks loaded per tick while building. */
    static final int CHUNKS_PER_TICK = 3;

    private SkyBank() {}

    // ---- where it is ----

    public static @Nullable BlockPos anchor(MinecraftServer server) {
        var d = Data.get(server);
        return d.built ? d.anchor : null;
    }

    public static boolean built(MinecraftServer server) {
        return anchor(server) != null;
    }

    /** A named spot from the layout, in the world, or null if the bank isn't built or the spot doesn't exist. */
    public static @Nullable BlockPos spot(MinecraftServer server, String name) {
        BlockPos a = anchor(server);
        BlockPos s = BUILDS.layout(server).spot(name);
        return a == null || s == null ? null : a.offset(s);
    }

    static int[] box(MinecraftServer server, String name, int[] fallback) {
        BlockPos s = BUILDS.layout(server).spot(name);
        return s == null ? fallback : new int[]{s.getX(), s.getY(), s.getZ()};
    }

    private static int[] areaMin(MinecraftServer server) {
        return box(server, "box_min", new int[]{-80, -90, -84});
    }

    private static int[] areaMax(MinecraftServer server) {
        return box(server, "box_max", new int[]{80, 70, 84});
    }

    /** Whether a block position is inside the bank's area (the island, its isles and the air around them). */
    public static boolean inside(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl) || sl.dimension() != Level.OVERWORLD) return false;
        var server = sl.getServer();
        BlockPos a = anchor(server);
        if (a == null) return false;
        return SkyBankRules.inBox(pos.getX() - a.getX(), pos.getY() - a.getY(), pos.getZ() - a.getZ(),
                areaMin(server), areaMax(server));
    }

    /** Whether the chunk intersects the built bank's protected footprint at any height. */
    public static boolean touchesChunk(ServerLevel level, ChunkPos chunk) {
        if (level.dimension() != Level.OVERWORLD) return false;
        var server = level.getServer();
        BlockPos a = anchor(server);
        if (a == null) return false;
        int[] min = areaMin(server);
        int[] max = areaMax(server);
        return chunk.getMinBlockX() <= a.getX() + max[0] && chunk.getMaxBlockX() >= a.getX() + min[0]
                && chunk.getMinBlockZ() <= a.getZ() + max[2] && chunk.getMaxBlockZ() >= a.getZ() + min[2];
    }

    /** Whether the player is at the Sky Bank. */
    public static boolean at(ServerPlayer p) {
        return inside(p.level(), p.blockPosition());
    }

    /** Build protection: only creative players change the bank's blocks. */
    public static boolean protects(Level level, BlockPos pos, Player who) {
        return !who.isCreative() && inside(level, pos);
    }

    /** No hostile mob spawns anywhere on the bank's island. */
    public static boolean blocksSpawn(Entity entity, LevelAccessor level, double x, double y, double z) {
        if (!(entity instanceof Enemy) || !(level instanceof Level l)) return false;
        return inside(l, BlockPos.containing(x, y, z)) || job != null && job.level == l && job.covers(x, y, z);
    }

    // ---- getting there and back ----

    /** Sends a player to the arrival point on the plaza, facing the bank. Returns false if it isn't built. */
    public static boolean arrive(ServerPlayer p) {
        BlockPos at = spot(p.server, "arrival");
        if (at == null) return false;
        p.teleportTo(p.server.overworld(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
        p.resetFallDistance();
        return true;
    }

    private static final Map<UUID, Integer> onPad = new HashMap<>();

    /** Every 5 ticks: the return pad and the safety wards. */
    static void players(MinecraftServer server) {
        BlockPos a = anchor(server);
        if (a == null) {
            onPad.clear();
            return;
        }
        BlockPos pad = spot(server, "return_pad");
        for (ServerPlayer p : List.copyOf(server.overworld().players())) {
            if (p.isSpectator() || !at(p)) {
                onPad.remove(p.getUUID());
                continue;
            }
            if (SkyBankRules.catches(p.getY() - a.getY(), p.fallDistance, p.isFallFlying() || p.getAbilities().flying)) {
                onPad.remove(p.getUUID());
                arrive(p);
                p.displayClientMessage(Component.literal(SkyBankRules.CAUGHT), true);
                continue;
            }
            boolean standing = pad != null && p.getBlockX() == pad.getX() && p.getBlockZ() == pad.getZ()
                    && Math.abs(p.getY() - pad.getY()) < 0.6 && p.onGround();
            if (!standing) {
                if (onPad.remove(p.getUUID()) != null) p.displayClientMessage(Component.literal(""), true);
                continue;
            }
            int t = onPad.merge(p.getUUID(), 5, Integer::sum);
            String bar = SkyBankRules.padCountdown(t);
            if (bar != null) {
                p.displayClientMessage(Component.literal(bar), true);
            } else {
                onPad.remove(p.getUUID());
                com.arcaneguilds.world.edolas.EdolasSpawn.sendHome(p);
            }
        }
    }

    public static void quit(ServerPlayer p) {
        onPad.remove(p.getUUID());
    }

    // ---- the tellers ----

    /** Right-clicking a teller without Jewel Economy installed: say why nothing opens. True if it was a teller. */
    public static boolean interact(ServerPlayer p, Entity e) {
        if (!e.getTags().contains(BANKER_TAG)) return false;
        if (dev.architectury.platform.Platform.isModLoaded(JEWEL_ECONOMY)) return false;   // Jewel Economy opens the bank
        p.displayClientMessage(Component.literal(SkyBankRules.NO_ECONOMY), true);
        return true;
    }

    /** The tellers standing in the bank now. */
    public static List<Villager> tellers(ServerLevel level) {
        BlockPos a = anchor(level.getServer());
        if (a == null) return List.of();
        return level.getEntitiesOfClass(Villager.class, new AABB(a).inflate(40), v -> v.getTags().contains(BANKER_TAG));
    }

    /** Removes any tellers and stands a fresh one at each {@code banker_<n>} spot. Returns how many stand there. */
    public static int placeTellers(ServerLevel level) {
        for (Villager v : tellers(level)) v.discard();
        int n = 0;
        for (int i = 0; ; i++) {
            BlockPos at = spot(level.getServer(), "banker_" + i);
            if (at == null) break;
            Villager v = EntityType.VILLAGER.create(level);
            if (v == null) break;
            v.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);   // facing south, over the counter
            v.setYHeadRot(0);
            v.setYBodyRot(0);
            v.setCustomName(Component.literal(SkyBankRules.TELLER));
            v.setCustomNameVisible(true);
            v.setInvulnerable(true);
            v.setNoAi(true);
            v.setSilent(true);
            v.setPersistenceRequired();
            v.addTag(BANKER_TAG);
            v.addTag(JEWEL_BANK_TAG);
            if (level.addFreshEntity(v)) n++;
        }
        return n;
    }

    // ---- building ----

    /** A build in progress: load the chunks, then one piece a tick, then the tellers. */
    static final class Job {
        final ServerLevel level;
        final BlockPos anchor;
        final @Nullable ServerPlayer by;
        final List<ChunkPos> chunks = new ArrayList<>();
        final List<String> pieces;
        int loaded, placed;

        Job(ServerLevel level, BlockPos anchor, @Nullable ServerPlayer by) {
            this.level = level;
            this.anchor = anchor;
            this.by = by;
            var server = level.getServer();
            int[] lo = box(server, "box_min", new int[]{-80, -90, -84}), hi = box(server, "box_max", new int[]{80, 70, 84});
            for (int cx = (anchor.getX() + lo[0]) >> 4; cx <= (anchor.getX() + hi[0]) >> 4; cx++)
                for (int cz = (anchor.getZ() + lo[2]) >> 4; cz <= (anchor.getZ() + hi[2]) >> 4; cz++)
                    chunks.add(new ChunkPos(cx, cz));
            pieces = List.copyOf(BUILDS.layout(server).pieces().keySet());
        }

        /** Whether a spot is in the bank's area, before it stands. */
        boolean covers(double x, double y, double z) {
            var server = level.getServer();
            return SkyBankRules.inBox((int) Math.floor(x) - anchor.getX(), (int) Math.floor(y) - anchor.getY(),
                    (int) Math.floor(z) - anchor.getZ(), areaMin(server), areaMax(server));
        }

        /** One tick's work. True when finished. */
        boolean step() {
            if (loaded < chunks.size()) {
                for (int i = 0; i < CHUNKS_PER_TICK && loaded < chunks.size(); i++, loaded++) {
                    ChunkPos c = chunks.get(loaded);
                    level.setChunkForced(c.x, c.z, true);
                    level.getChunk(c.x, c.z);
                }
                if (loaded % 30 < CHUNKS_PER_TICK) tell("Loading the sky: " + loaded + "/" + chunks.size() + " chunks.");
                return false;
            }
            if (placed < pieces.size()) {
                String name = pieces.get(placed++);
                if (!BUILDS.place(level, name, anchor)) LOG.error("Sky Bank piece {} was not placed", name);
                return false;
            }
            finish(level, anchor);
            for (ChunkPos c : chunks) level.setChunkForced(c.x, c.z, false);
            tell("The Sky Bank stands at " + anchor.toShortString() + ". /warp bank is open.");
            return true;
        }

        void tell(String text) {
            if (by != null && !by.hasDisconnected()) by.sendSystemMessage(Component.literal(text));
        }
    }

    private static @Nullable Job job;

    public static boolean building() {
        return job != null;
    }

    /** Saves the bank as built at {@code anchor} and stands its tellers. */
    static void finish(ServerLevel level, BlockPos anchor) {
        var d = Data.get(level.getServer());
        d.built = true;
        d.anchor = anchor;
        d.version = BUILDS.layout(level.getServer()).version();
        d.setDirty();
        int n = placeTellers(level);
        LOG.info("Sky Bank built at {} (layout v{}), {} teller(s)", anchor.toShortString(), d.version, n);
    }

    /** Starts building over a few seconds. Returns why it can't, or null once started. */
    public static @Nullable String startBuild(ServerLevel level, BlockPos anchor, @Nullable ServerPlayer by) {
        if (job != null) return "The Sky Bank is already being built.";
        if (BUILDS.layout(level.getServer()).pieces().isEmpty()) return "The Sky Bank's layout is missing from the data packs.";
        job = new Job(level, anchor, by);
        return null;
    }

    /** Builds it all at once (GameTests, and a server with nobody waiting). Returns the pieces placed. */
    public static int buildNow(ServerLevel level, BlockPos anchor) {
        int n = BUILDS.placeAll(level, anchor);
        finish(level, anchor);
        return n;
    }

    /** The default anchor: off the world spawn by the default offset, at the default lawn height. */
    public static BlockPos defaultAnchor(ServerLevel level) {
        BlockPos spawn = level.getSharedSpawnPos();
        return new BlockPos(spawn.getX() + SkyBankRules.DEFAULT_DX,
                SkyBankRules.walkY(SkyBankRules.DEFAULT_WALK_Y, level.getMinBuildHeight(), level.getMaxBuildHeight()),
                spawn.getZ() + SkyBankRules.DEFAULT_DZ);
    }

    public static void tick(MinecraftServer server) {
        if (job != null && job.step()) job = null;
        if (server.getTickCount() % 5 == 0) players(server);
        // a newer layout (a FairyCraft update) is re-placed where the bank already stands, once the server is up
        if (server.getTickCount() == 200 && job == null) {
            var d = Data.get(server);
            if (d.built && d.version < BUILDS.layout(server).version()) {
                LOG.info("Sky Bank layout v{} is newer than v{}: re-placing it", BUILDS.layout(server).version(), d.version);
                startBuild(server.overworld(), d.anchor, null);
            }
        }
    }

    public static void reset() {
        job = null;
        onPad.clear();
        BUILDS.reset();
    }

    // ---- staff commands ----

    public static void commands(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(root());
    }

    static LiteralArgumentBuilder<CommandSourceStack> root() {
        return Commands.literal("skybank").requires(s -> s.hasPermission(2))
                .executes(c -> status(c.getSource()))
                .then(Commands.literal("build")
                        .executes(c -> {
                            var level = c.getSource().getServer().overworld();
                            BlockPos a = anchor(c.getSource().getServer());
                            return build(c.getSource(), a != null ? a : defaultAnchor(level));
                        })
                        .then(Commands.literal("here").executes(c -> {
                            var p = c.getSource().getPlayerOrException();
                            var level = c.getSource().getServer().overworld();
                            return build(c.getSource(), new BlockPos(p.getBlockX(),
                                    SkyBankRules.walkY(SkyBankRules.DEFAULT_WALK_Y, level.getMinBuildHeight(), level.getMaxBuildHeight()),
                                    p.getBlockZ()));
                        }))
                        .then(Commands.literal("at")
                                .then(Commands.argument("x", IntegerArgumentType.integer())
                                        .then(Commands.argument("y", IntegerArgumentType.integer())
                                                .then(Commands.argument("z", IntegerArgumentType.integer()).executes(c -> {
                                                    var level = c.getSource().getServer().overworld();
                                                    int y = SkyBankRules.walkY(IntegerArgumentType.getInteger(c, "y"),
                                                            level.getMinBuildHeight(), level.getMaxBuildHeight());
                                                    return build(c.getSource(), new BlockPos(IntegerArgumentType.getInteger(c, "x"),
                                                            y, IntegerArgumentType.getInteger(c, "z")));
                                                }))))))
                .then(Commands.literal("tellers").executes(c -> {
                    if (!built(c.getSource().getServer())) {
                        c.getSource().sendFailure(Component.literal("Build the Sky Bank first."));
                        return 0;
                    }
                    int n = placeTellers(c.getSource().getServer().overworld());
                    c.getSource().sendSuccess(() -> Component.literal(n + " teller(s) back at the counter."), true);
                    return n;
                }))
                .then(Commands.literal("tp").executes(c -> {
                    if (!arrive(c.getSource().getPlayerOrException())) {
                        c.getSource().sendFailure(Component.literal("Build the Sky Bank first."));
                        return 0;
                    }
                    return 1;
                }));
    }

    private static int build(CommandSourceStack source, BlockPos anchor) {
        String no = startBuild(source.getServer().overworld(), anchor, source.getPlayer());
        if (no != null) {
            source.sendFailure(Component.literal(no));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Building the Sky Bank at " + anchor.toShortString()
                + ". This takes a few seconds; the server may pause briefly."), true);
        return 1;
    }

    private static int status(CommandSourceStack source) {
        var server = source.getServer();
        var d = Data.get(server);
        int want = BUILDS.layout(server).version();
        if (!d.built) {
            source.sendSuccess(() -> Component.literal("The Sky Bank isn't built. /skybank build raises it at "
                    + defaultAnchor(server.overworld()).toShortString() + ", or /skybank build here over you."), false);
        } else {
            int tellers = tellers(server.overworld()).size();
            source.sendSuccess(() -> Component.literal("The Sky Bank stands at " + d.anchor.toShortString()
                    + " (layout v" + d.version + (d.version < want ? ", v" + want + " waiting" : "") + "), "
                    + tellers + " teller(s). Jewel Economy is "
                    + (dev.architectury.platform.Platform.isModLoaded(JEWEL_ECONOMY) ? "installed." : "NOT installed.")), false);
        }
        if (job != null)
            source.sendSuccess(() -> Component.literal("Building: " + job.loaded + "/" + job.chunks.size() + " chunks, "
                    + job.placed + "/" + job.pieces.size() + " pieces."), false);
        return 1;
    }

    // ---- saved state ----

    /** Where the Sky Bank stands and which layout version was placed, saved with the Overworld. */
    public static final class Data extends SavedData {
        boolean built;
        BlockPos anchor = BlockPos.ZERO;
        int version;

        static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_sky_bank");
        }

        static Data load(CompoundTag tag, HolderLookup.Provider lookup) {
            var d = new Data();
            d.built = tag.getBoolean("built");
            d.anchor = BlockPos.of(tag.getLong("anchor"));
            d.version = tag.getInt("version");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putBoolean("built", built);
            tag.putLong("anchor", anchor.asLong());
            tag.putInt("version", version);
            return tag;
        }
    }
}
