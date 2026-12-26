package com.arcaneguilds.world.edolas.city;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasData;
import com.arcaneguilds.world.edolas.faction.FactionWorld;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Step E2.1, Phase A: places the Royal City and keeps track of it (plan: docs/terraforming/edolas/ROYAL_CITY.md).
 * {@code /edolas city build} finds a wide, flat stretch of Royal Plains near the arrival point (or builds round a
 * staff member with {@code build here}) and raises the city there one 16 x 16 slice a tick: a stone plinth at street
 * level with the sky cleared above it, the walls and south gate, two avenues with a lacrima conduit down each, the
 * round central plaza, and a ring of lacrima lights on every named spot; then (Phase B) the blockout of every district
 * and the palace, a few boxes a tick ({@code boxes} in the layout, from tools/art/edolas/make_royal_city.py). When it is done it marks the city box
 * ({@link FactionWorld#setCity}), so Royal land, the watch, the captains' arenas, the raid hangar and the sky islands
 * all find it. The district buildings come in Phase B.
 *
 * <p>Server cost: the site search asks the terrain generator about 50 columns per candidate, on background threads, so
 * the server keeps ticking and loads no chunks. Building then sets up to about 20,000 blocks a tick for some 170 ticks, loading the chunks it touches. Nothing runs
 * once it is built except the once-a-minute layout version check.
 */
public final class RoyalCity {
    private RoyalCity() {}

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final int GOLD = 0xE0B040;
    /** How far from the arrival point the site search looks, in steps of {@link #SEARCH_STEP} blocks. */
    private static final int SEARCH_RINGS = 25, SEARCH_STEP = 96;

    private static RoyalCityRules.Layout layout;
    /** The layout failed to load this server run (logged once, not every tick). */
    private static boolean layoutFailed;
    /** A site search under way in the background, and who asked for it. Forgotten if the server stops. */
    private record Search(CompletableFuture<Optional<BlockPos>> site, CommandSourceStack asked) {}

    private static @Nullable Search search;
    /** Who started the build in progress, to tell them when it is done (not saved). */
    private static @Nullable UUID builder;

    public static RoyalCityRules.Layout layout(MinecraftServer server) {
        if (layout == null && !layoutFailed) {
            var path = ArcaneGuilds.id("edolas/royal_city.json");
            try (var in = server.getResourceManager().getResourceOrThrow(path).open()) {
                layout = RoyalCityRules.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (Exception e) {
                LOGGER.error("Royal City layout {} missing or broken: {}", path, e.toString());
                layoutFailed = true;
            }
        }
        return layout;
    }

    public static void reset() {
        layout = null;
        layoutFailed = false;
        builder = null;
        search = null;
    }

    // ---- where it is ----

    /** A named spot of the built (or building) city in the world, or null. */
    public static @Nullable BlockPos spot(MinecraftServer server, String name) {
        var data = RoyalCityData.get(server);
        var l = layout(server);
        if (data.origin == null || data.state == RoyalCityData.State.NONE || l == null) return null;
        int[] s = l.spot(name);
        return s == null ? null : data.origin.offset(s[0], s[1], s[2]);
    }

    /** Blocks between Extalia's underside and the top of the city (the Spire Climb's finish). */
    public static final int EXTALIA_CLEARANCE = 16;

    /** The world height of the city's highest block, or null with no city. */
    public static @Nullable Integer topY(MinecraftServer server) {
        var data = RoyalCityData.get(server);
        var l = layout(server);
        if (data.origin == null || data.state == RoyalCityData.State.NONE || l == null) return null;
        return data.origin.getY() + RoyalCityRules.top(l);
    }

    /** Whether a position is inside the city's build (terrace included, plinth to sky). */
    public static boolean inside(Level level, BlockPos pos) {
        if (level.dimension() != Edolas.LEVEL || !(level instanceof ServerLevel sl)) return false;
        var data = RoyalCityData.get(sl.getServer());
        var l = layout(sl.getServer());
        if (data.origin == null || data.state == RoyalCityData.State.NONE || l == null) return false;
        int x = pos.getX() - data.origin.getX(), y = pos.getY() - data.origin.getY(), z = pos.getZ() - data.origin.getZ();
        return x >= -l.margin() && x < l.size() + l.margin() && z >= -l.margin() && z < l.size() + l.margin()
                && y >= -l.depth() && y <= l.height();
    }

    /** Decision 3 of the plan: only staff in creative change the city's blocks. */
    public static boolean protects(Level level, BlockPos pos, @Nullable Entity who) {
        if (who instanceof ServerPlayer p && p.isCreative()) return false;
        return inside(level, pos);
    }

    // ---- building ----

    /** Starts building at {@code origin} (the north-west inner corner, at street level). */
    static void start(MinecraftServer server, BlockPos origin, @Nullable ServerPlayer by) {
        var data = RoyalCityData.get(server);
        data.origin = origin;
        data.state = RoyalCityData.State.BUILDING;
        data.version = layout(server).version();
        data.nextSlice = 0;
        data.setDirty();
        TIMING.reset();
        builder = by == null ? null : by.getUUID();
        LOGGER.info("Royal City: building at {}", origin.toShortString());
    }

    /** Every tick: one slice of a build in progress; once a minute, re-place a city whose layout is out of date. */
    public static void tick(MinecraftServer server) {
        if (search != null && search.site.isDone()) found(server);
        var data = RoyalCityData.get(server);
        if (data.state == RoyalCityData.State.NONE || data.origin == null) return;
        var l = layout(server);
        if (l == null) return;
        if (data.state == RoyalCityData.State.BUILT) {
            if (server.getTickCount() % 1200 == 17 && data.version < l.version()) start(server, data.origin, null);
            return;
        }
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        if (level == null) return;
        if (data.nextSlice < l.steps()) {
            long t0 = System.nanoTime();
            if (data.nextSlice < l.slices()) slice(level, l, data.origin, data.nextSlice);
            else for (var b : l.boxStep(data.nextSlice - l.slices())) place(level, data.origin, b);
            TIMING.add(data.nextSlice, System.nanoTime() - t0);
            data.nextSlice++;
            data.setDirty();
            return;
        }
        markSpots(level, l, data.origin);
        BlockPos o = data.origin;
        FactionWorld.get(server).setCity(o.offset(0, -l.depth(), 0), o.offset(l.size() - 1, l.height(), l.size() - 1));
        data.state = RoyalCityData.State.BUILT;
        data.setDirty();
        LOGGER.info("Royal City: built at {} ({})", o.toShortString(), TIMING.summary());
        handOver(server, l);
        if (builder != null) {
            var p = server.getPlayerList().getPlayer(builder);
            if (p != null) p.sendSystemMessage(Component.literal("The Royal City stands. Its gate is at "
                    + spot(server, "gate").toShortString() + ". The city box is set, so the captains, the raid hangar "
                    + "and the sky islands use it now.").withStyle(s -> s.withColor(GOLD)));
        }
        builder = null;
    }

    /** Phase E: how long each step of the current (or last) build took on this server, for status and the log. */
    static final RoyalCityRules.Timing TIMING = new RoyalCityRules.Timing();

    /** Phase C: the systems that live in the city take their places from it once it stands. */
    static void handOver(MinecraftServer server, RoyalCityRules.Layout l) {
        BlockPos board = spot(server, "spire_board");
        int stages = 0;
        while (l.spot("spire_cp" + (stages + 1)) != null) stages++;
        if (board != null && stages > 0)
            com.arcaneguilds.world.edolas.parkour.Parkour.adopt(server, net.minecraft.core.GlobalPos.of(Edolas.LEVEL, board), stages);
    }

    private static final BlockState STONE = Blocks.STONE.defaultBlockState(), AIR = Blocks.AIR.defaultBlockState(),
            CALCITE = Blocks.CALCITE.defaultBlockState();

    private static BlockState top(RoyalCityRules.Ground g) {
        return switch (g) {
            case TERRACE -> Blocks.STONE_BRICKS.defaultBlockState();
            case PAVING -> Blocks.SMOOTH_STONE.defaultBlockState();
            case STREET, GATE -> Blocks.POLISHED_ANDESITE.defaultBlockState();
            case CONDUIT -> Blocks.SEA_LANTERN.defaultBlockState();
            case PLAZA -> CALCITE;
            case WALL, GATE_TOWER -> Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        };
    }

    /** One 16 x 16 slice of columns: plinth below the street, the street block, walls, and air up to the sky. */
    static void slice(ServerLevel level, RoyalCityRules.Layout l, BlockPos origin, int index) {
        int per = l.slicesPerSide();
        int x0 = -l.margin() + (index % per) * RoyalCityRules.SLICE, z0 = -l.margin() + (index / per) * RoyalCityRules.SLICE;
        int end = l.size() + l.margin();
        int street = origin.getY();
        var pos = new BlockPos.MutableBlockPos();
        for (int lx = x0; lx < Math.min(x0 + RoyalCityRules.SLICE, end); lx++)
            for (int lz = z0; lz < Math.min(z0 + RoyalCityRules.SLICE, end); lz++) {
                int x = origin.getX() + lx, z = origin.getZ() + lz;
                var g = RoyalCityRules.ground(l, lx, lz);
                for (int y = street - 2; y >= street - l.depth(); y--) {          // fill the plinth under the street
                    var was = level.getBlockState(pos.set(x, y, z));
                    if (was.isAir() || was.canBeReplaced() || !was.getFluidState().isEmpty()) set(level, pos, STONE);
                }
                set(level, pos.set(x, street - 1, z), top(g));
                int wall = RoyalCityRules.wallHeight(l, g);
                for (int y = 0; y < wall; y++)
                    set(level, pos.set(x, street + y, z), y == wall - 1
                            ? (g == RoyalCityRules.Ground.GATE_TOWER ? Blocks.WAXED_CUT_COPPER : Blocks.BLUE_TERRACOTTA).defaultBlockState()
                            : CALCITE);
                for (int y = street + wall; y <= street + l.height(); y++) set(level, pos.set(x, y, z), AIR);
            }
    }

    /** The layout gives every block its final state (joined fences, turned stairs), so nothing re-shapes or pops off half-built. */
    private static final int PLACE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, PLACE);
    }

    /** The whole city at once, without marking it as the server's city: for tests, never on a live server. */
    public static void raiseNow(ServerLevel level, BlockPos origin, RoyalCityRules.Layout l) {
        for (int i = 0; i < l.slices(); i++) slice(level, l, origin, i);
        for (int i = l.slices(); i < l.steps(); i++) for (var b : l.boxStep(i - l.slices())) place(level, origin, b);
    }

    /** Phase B: one blockout box, at the city's origin. */
    static void place(ServerLevel level, BlockPos origin, RoyalCityRules.Box b) {
        BlockState state = b.mode() == RoyalCityRules.Mode.AIR ? AIR : block(b.block());
        if (state == null) return;
        var pos = new BlockPos.MutableBlockPos();
        for (int x = b.x0(); x <= b.x1(); x++)
            for (int y = b.y0(); y <= b.y1(); y++)
                for (int z = b.z0(); z <= b.z1(); z++)
                    if (b.sets(x, y, z)) set(level, pos.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z), state);
    }

    private static final java.util.Map<String, BlockState> BLOCKS = new java.util.HashMap<>();

    /**
     * A block from the layout, with optional block-state properties ({@code minecraft:spruce_stairs[facing=east]},
     * {@code minecraft:ladder[facing=west]}), or null (logged once) if it doesn't parse.
     */
    private static @Nullable BlockState block(String id) {
        if (BLOCKS.containsKey(id)) return BLOCKS.get(id);
        BlockState state = null;
        try {
            state = net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(), id, false).blockState();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            LOGGER.error("Royal City: no block {} ({})", id, e.getMessage());
        }
        BLOCKS.put(id, state);
        return state;
    }

    /** A ring of lacrima lights in the street round every street-level spot, so staff can find them before Phase B. */
    static void markSpots(ServerLevel level, RoyalCityRules.Layout l, BlockPos origin) {
        var light = Blocks.SEA_LANTERN.defaultBlockState();
        for (int[] s : l.spots().values()) {
            if (s[1] != 0) continue;
            for (int[] d : new int[][] {{2, 0}, {-2, 0}, {0, 2}, {0, -2}})
                set(level, origin.offset(s[0] + d[0], -1, s[2] + d[1]), light);
        }
    }

    // ---- choosing the site ----

    private record Site(BlockPos origin, int score) {}

    /**
     * The flattest site on the nearest ring round {@code near} that has one: the origin (north-west inner corner at
     * street level), or null if none. Slow (seconds), and safe off the server thread: it only asks the generator.
     */
    static @Nullable BlockPos findSite(ServerLevel level, BlockPos near, RoyalCityRules.Layout l) {
        var gen = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        int span = l.span();
        for (int ring = 0; ring <= SEARCH_RINGS; ring++) {
            var best = RoyalCityRules.ring(ring).parallelStream().map(d -> {
                int cx = near.getX() + d[0] * SEARCH_STEP, cz = near.getZ() + d[1] * SEARCH_STEP;
                int cornerX = cx - span / 2, cornerZ = cz - span / 2;
                boolean[] ok = new boolean[RoyalCityRules.SAMPLES * RoyalCityRules.SAMPLES];
                int[] h = new int[ok.length];
                if (!plains(gen, random, cx, cz) || !sample(level, gen, random, cornerX, cornerZ, span, ok, h, true, true)) return null;
                return new Site(new BlockPos(cornerX + l.margin(), RoyalCityRules.streetLevel(h), cornerZ + l.margin()),
                        RoyalCityRules.siteScore(ok, h));
            }).filter(s -> s != null && s.score >= 0)
                    .reduce((a, b) -> b.score > a.score ? b : a).orElse(null);         // the first of equals, so a world always gives the same site
            if (best != null) return best.origin;
        }
        return null;
    }

    /** The background search is done: start building there, or say there is nowhere. */
    private static void found(MinecraftServer server) {
        var s = search;
        search = null;
        if (RoyalCityData.get(server).state == RoyalCityData.State.BUILDING) return;       // someone used "build here" meanwhile
        BlockPos origin = null;
        try {
            origin = s.site.join().orElse(null);
        } catch (RuntimeException e) {
            LOGGER.error("Royal City: the site search failed", e);
        }
        if (origin == null) {
            s.asked.sendFailure(Component.literal("No flat stretch of Royal Plains near the arrival point. Stand where it "
                    + "should go and use /edolas city build here."));
            return;
        }
        begin(s.asked, origin);
    }

    private static boolean plains(net.minecraft.world.level.chunk.ChunkGenerator gen,
                                  net.minecraft.world.level.levelgen.RandomState random, int x, int z) {
        return gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(64), QuartPos.fromBlock(z),
                random.sampler()).is(Edolas.ROYAL_PLAINS);
    }

    /**
     * The mainland's surface in a column, from the generator: the floating islands above it don't count
     * ({@link EdolasData#ground} is the same for a loaded chunk). The bottom of the world if there is none.
     */
    private static int mainland(ServerLevel level, net.minecraft.world.level.chunk.ChunkGenerator gen,
                                net.minecraft.world.level.levelgen.RandomState random, int x, int z) {
        var column = gen.getBaseColumn(x, z, level, random);
        int y = Edolas.ISLAND_BAND_BOTTOM - 1;
        while (y >= level.getMinBuildHeight() && column.getBlock(y).isAir()) y--;
        return y + 1;
    }

    /**
     * Fills in whether each sample is Royal Plains ({@code ok}) and its height ({@code h}): the mainland's, or the
     * topmost ground's. False, and cut short, once a sample is off the plains when {@code biomes} matter.
     */
    private static boolean sample(ServerLevel level, net.minecraft.world.level.chunk.ChunkGenerator gen,
                               net.minecraft.world.level.levelgen.RandomState random, int cornerX, int cornerZ, int span,
                               boolean[] ok, int[] h, boolean biomes, boolean mainland) {
        int n = RoyalCityRules.SAMPLES;
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                int x = cornerX + RoyalCityRules.sampleOffset(i, span), z = cornerZ + RoyalCityRules.sampleOffset(j, span);
                ok[i * n + j] = !biomes || plains(gen, random, x, z);
                if (!ok[i * n + j]) return false;
                h[i * n + j] = mainland ? mainland(level, gen, random, x, z)
                        : gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, random);
            }
        return true;
    }

    // ---- commands ----

    /** {@code /edolas city ...} (staff). */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("city")
                .then(Commands.literal("where").executes(c -> where(c.getSource())))
                .then(Commands.literal("status").executes(RoyalCity::status))
                .then(Commands.literal("tp").executes(c -> tp(c.getSource().getPlayerOrException())))
                .then(Commands.literal("residents").executes(RoyalCity::residents))
                .then(Commands.literal("build")
                        .executes(c -> build(c, false, false))
                        .then(Commands.literal("confirm").executes(c -> build(c, false, true)))
                        .then(Commands.literal("here")
                                .executes(c -> build(c, true, false))
                                .then(Commands.literal("confirm").executes(c -> build(c, true, true)))));
    }

    /** {@code /royalcity}: anyone can ask where the city is. */
    public static void playerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("royalcity").executes(c -> where(c.getSource())));
    }

    static int where(CommandSourceStack src) {
        var server = src.getServer();
        var data = RoyalCityData.get(server);
        BlockPos gate = spot(server, "gate");
        if (gate == null) {
            src.sendSuccess(() -> Component.literal("The Royal City hasn't been built in Edolas yet."), false);
            return 0;
        }
        String line = "The Royal City" + (data.state == RoyalCityData.State.BUILDING ? " (still rising)" : "")
                + " stands in Edolas; its gate is at " + gate.getX() + ", " + gate.getY() + ", " + gate.getZ() + ".";
        if (src.getEntity() instanceof ServerPlayer p && Edolas.contains(p)) {
            double dx = gate.getX() + .5 - p.getX(), dz = gate.getZ() + .5 - p.getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            line += d < 16 ? " You're at it." : " That's about " + RoyalCityRules.roundDistance(d) + " blocks "
                    + RoyalCityRules.direction(dx, dz) + " of you.";
        }
        String text = line;
        src.sendSuccess(() -> Component.literal(text).withStyle(s -> s.withColor(GOLD)), false);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> c) {
        var server = c.getSource().getServer();
        var data = RoyalCityData.get(server);
        var l = layout(server);
        String text = switch (data.state) {
            case NONE -> "No Royal City yet. /edolas city build finds a site near the arrival point; /edolas city build here builds round you.";
            case BUILDING -> "The Royal City is rising at " + data.origin.toShortString() + ": step " + data.nextSlice
                    + " of " + (l == null ? "?" : l.steps()) + " (" + (l == null ? "?" : l.slices()) + " groundwork, then the buildings)."
                    + (TIMING.steps() > 0 ? " So far: " + TIMING.summary() + "." : "");
            case BUILT -> "The Royal City is built at " + data.origin.toShortString() + " (layout version " + data.version
                    + (l != null && l.version() > data.version ? ", " + l.version() + " is waiting" : "") + ")." + extalia(server)
                    + (TIMING.steps() > 0 ? " Last build on this server: " + TIMING.summary() + "." : "");
        };
        c.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    /** Status: whether Extalia (if raised) clears the city's top. */
    private static String extalia(MinecraftServer server) {
        var centre = com.arcaneguilds.world.edolas.sky.SkyData.get(server).extalia;
        Integer top = topY(server);
        var meta = com.arcaneguilds.world.edolas.sky.SkyIslands.meta(server);
        if (centre == null || top == null || meta == null) return "";
        int under = centre.getY() - meta.getAsJsonObject("extalia").get("depth").getAsInt();
        return under > top ? " Extalia's underside clears the spire by " + (under - top) + " blocks."
                : " Warning: Extalia's underside (y " + under + ") is below the city's top (y " + top + "): re-raise Extalia.";
    }

    private static int residents(CommandContext<CommandSourceStack> c) {
        ServerLevel level = c.getSource().getServer().getLevel(Edolas.LEVEL);
        if (level == null || RoyalCityData.get(c.getSource().getServer()).state != RoyalCityData.State.BUILT) {
            c.getSource().sendFailure(Component.literal("The Royal City isn't built yet."));
            return 0;
        }
        int came = 0;
        for (var post : RoyalCityRules.POSTS) came += RoyalCityResidents.man(level, post);
        int n = came;
        c.getSource().sendSuccess(() -> Component.literal(n + " resident(s) took their posts (posts whose spot isn't loaded are skipped)."), true);
        return n;
    }

    private static int tp(ServerPlayer p) {
        BlockPos at = spot(p.server, "gate_outside");
        ServerLevel level = p.server.getLevel(Edolas.LEVEL);
        if (at == null || level == null) {
            p.sendSystemMessage(Component.literal("The Royal City hasn't been built in Edolas yet."));
            return 0;
        }
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, 180f, 0);      // facing north, at the gate
        return 1;
    }

    private static int build(CommandContext<CommandSourceStack> c, boolean here, boolean confirm)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var src = c.getSource();
        var server = src.getServer();
        var data = RoyalCityData.get(server);
        var l = layout(server);
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        if (l == null || level == null) {
            src.sendFailure(Component.literal("The Royal City layout or Edolas is missing on this server."));
            return 0;
        }
        if (data.state == RoyalCityData.State.BUILDING) {
            src.sendFailure(Component.literal("The Royal City is already rising (/edolas city status)."));
            return 0;
        }
        if (search != null && !here) {
            src.sendFailure(Component.literal("Still looking for a site. Building starts by itself when one is found."));
            return 0;
        }
        if (data.state == RoyalCityData.State.BUILT && !confirm) {
            src.sendFailure(Component.literal("The Royal City is already built at " + data.origin.toShortString()
                    + ". /edolas city build confirm re-places it there" + (here ? "; build here confirm builds a new one round you "
                    + "(the old one's blocks stay)." : ".")));
            return 0;
        }
        var faction = FactionWorld.get(server);
        if (data.state == RoyalCityData.State.NONE && faction.cityMin != null && !confirm) {
            src.sendFailure(Component.literal("Staff already marked a Royal City box (" + faction.cityMin.toShortString()
                    + " to " + faction.cityMax.toShortString() + "). Add confirm to build the city and replace that box."));
            return 0;
        }
        BlockPos origin;
        if (data.state == RoyalCityData.State.BUILT && !here) {
            origin = data.origin;                                      // re-place where it stands
        } else if (here) {
            ServerPlayer p = src.getPlayerOrException();
            if (!Edolas.contains(p)) {
                src.sendFailure(Component.literal("Stand in Edolas to build the city round you."));
                return 0;
            }
            int span = l.span(), cornerX = p.getBlockX() - span / 2, cornerZ = p.getBlockZ() - span / 2;
            boolean[] ok = new boolean[RoyalCityRules.SAMPLES * RoyalCityRules.SAMPLES];
            int[] h = new int[ok.length];
            sample(level, level.getChunkSource().getGenerator(), level.getChunkSource().randomState(), cornerX, cornerZ,
                    span, ok, h, false, p.getBlockY() < Edolas.ISLAND_BAND_BOTTOM);      // on the ground, or up on the island they stand on
            origin = new BlockPos(cornerX + l.margin(), RoyalCityRules.streetLevel(h), cornerZ + l.margin());
        } else {
            BlockPos near = EdolasData.get(server).arrival(level);
            search = new Search(CompletableFuture.supplyAsync(() -> Optional.ofNullable(findSite(level, near, l)),
                    net.minecraft.Util.backgroundExecutor()), src);
            src.sendSuccess(() -> Component.literal("Looking for a flat stretch of Royal Plains. This takes a few seconds; "
                    + "building starts by itself."), false);
            return 1;
        }
        begin(src, origin);
        return 1;
    }

    /** Starts building at {@code origin} and says so. */
    private static void begin(CommandSourceStack src, BlockPos origin) {
        var server = src.getServer();
        var l = layout(server);
        start(server, origin, src.getEntity() instanceof ServerPlayer p ? p : null);
        BlockPos gate = spot(server, "gate");
        int seconds = l.steps() / 20 + 1;
        src.sendSuccess(() -> Component.literal("The Royal City starts to rise: its gate will be at " + gate.toShortString()
                + ". It takes about " + seconds + " s (a short stall while its chunks load). /edolas city tp goes there."), true);
    }
}
