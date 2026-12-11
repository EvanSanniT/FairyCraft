package com.arcaneguilds.world.edolas.hall;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasData;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * E2.2: Edolas's outlaw guild hall moves. Every few hours (3 by default) it "sinks" at its site and "sprouts" at
 * the next of five sites in the Hollow Woods. This is staff-world logic, not magic (PLAN.md): the live hall,
 * contents included, is copied to the next site; the ground there is saved first; the old site gets its saved
 * ground back. Players inside move with it, and a hall respawn follows it.
 */
public final class GuildHall {
    private GuildHall() {}

    public static final String RESPAWN = "arcaneguilds.hall_respawn";
    public static final ResourceLocation LAYOUT_FILE = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "edolas/guild_hall.json");

    private static HallLayout layout = HallLayout.DEFAULT;

    public static HallLayout layout() {
        return layout;
    }

    /** Reads guild_hall.json (server start and /edolas hall reload). */
    public static void loadLayout(MinecraftServer server) {
        layout = server.getResourceManager().getResource(LAYOUT_FILE).map(r -> {
            try (var in = r.open()) {
                return HallLayout.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            } catch (java.io.IOException e) {
                return HallLayout.DEFAULT;
            }
        }).orElse(HallLayout.DEFAULT);
    }

    public static long now() {
        return System.currentTimeMillis();
    }

    // ---- geometry ----

    static @Nullable StructureTemplate template(MinecraftServer server) {
        return server.getStructureManager().get(layout.template()).orElse(null);
    }

    public static Vec3i size(MinecraftServer server) {
        var t = template(server);
        return t == null ? new Vec3i(33, 24, 33) : t.getSize();
    }

    /** The template's corner for a site (the site is the hall's centre, at walking level). */
    public static BlockPos origin(MinecraftServer server, BlockPos site) {
        var s = size(server);
        return new BlockPos(site.getX() - s.getX() / 2, site.getY() - layout.groundLevel(), site.getZ() - s.getZ() / 2);
    }

    /** The space above ground the hall occupies at a site. */
    public static AABB box(MinecraftServer server, BlockPos site) {
        var o = origin(server, site);
        var s = size(server);
        return new AABB(o.getX(), o.getY() + layout.groundLevel(), o.getZ(), o.getX() + s.getX(), o.getY() + s.getY(), o.getZ() + s.getZ());
    }

    public static @Nullable ServerLevel level(MinecraftServer server) {
        return server.getLevel(GuildHallData.get(server).dimension);
    }

    /** The current site, if the hall is standing somewhere. */
    public static @Nullable BlockPos currentSite(MinecraftServer server) {
        var d = GuildHallData.get(server);
        return d.placed && d.current < d.sites.size() ? d.sites.get(d.current) : null;
    }

    public static @Nullable BlockPos spawnPoint(MinecraftServer server) {
        var site = currentSite(server);
        return site == null ? null : origin(server, site).offset(layout.spawn());
    }

    public static @Nullable BlockPos hearth(MinecraftServer server) {
        var site = currentSite(server);
        return site == null ? null : origin(server, site).offset(layout.hearth());
    }

    // ---- placing and moving ----

    static ResourceLocation groundId(int site) {
        return ResourceLocation.fromNamespaceAndPath("arcaneguilds", "edolas/hall_ground_" + site);
    }

    /**
     * Settles a site's height on the ground: the median of nine columns across the footprint. Trees don't count
     * (leaves and logs are skipped), and in Edolas the floating islands don't either: the hall stands on the mainland.
     */
    public static BlockPos settle(ServerLevel level, BlockPos site, Vec3i size) {
        List<Integer> heights = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                heights.add(ground(level, site.getX() + dx * size.getX() / 3, site.getZ() + dz * size.getZ() / 3));
        heights.sort(null);
        return new BlockPos(site.getX(), heights.get(4), site.getZ());
    }

    /** The walking level of a column: on top of the first real ground, under any trees (and islands, in Edolas). */
    static int ground(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (level.dimension() == Edolas.LEVEL) top = Math.min(top, Edolas.ISLAND_BAND_BOTTOM - 1);
        var pos = new BlockPos.MutableBlockPos(x, top, z);
        while (pos.getY() > level.getMinBuildHeight()) {
            var state = level.getBlockState(pos);
            boolean tree = state.is(net.minecraft.tags.BlockTags.LEAVES) || state.is(net.minecraft.tags.BlockTags.LOGS);
            if ((state.blocksMotion() && !tree) || !level.getFluidState(pos).isEmpty()) break;
            pos.move(0, -1, 0);
        }
        return pos.getY() + 1;
    }

    /** Keeps the next site's chunks loaded (and generated) for the warning minute, so the move doesn't stall. */
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> PRELOAD =
            net.minecraft.server.level.TicketType.create("arcaneguilds_hall", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong), 20 * 90);

    static void preload(ServerLevel level, BlockPos site) {
        var chunk = new net.minecraft.world.level.ChunkPos(site);
        level.getChunkSource().addRegionTicket(PRELOAD, chunk, 2, chunk);
    }

    private static void saveGround(MinecraftServer server, ServerLevel level, int site, BlockPos origin) {
        var manager = server.getStructureManager();
        var ground = manager.getOrCreate(groundId(site));
        ground.fillFromWorld(level, origin, size(server), false, null);
        manager.save(groundId(site));
    }

    private static boolean restoreGround(MinecraftServer server, ServerLevel level, int site, BlockPos origin) {
        var ground = server.getStructureManager().get(groundId(site));
        if (ground.isEmpty()) return false;
        place(level, ground.get(), origin);
        return true;
    }

    private static void place(ServerLevel level, StructureTemplate t, BlockPos origin) {
        t.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, Block.UPDATE_CLIENTS);
    }

    /** Puts the authored hall at the current site (saving the ground first). Returns false if it can't. */
    public static boolean placeFresh(MinecraftServer server) {
        var d = GuildHallData.get(server);
        var level = level(server);
        var hall = template(server);
        if (level == null || hall == null || d.sites.isEmpty()) return false;
        if (d.placed) {
            place(level, hall, origin(server, d.sites.get(d.current)));  // reset in place; the saved ground stays
            return true;
        }
        BlockPos site = settle(level, d.sites.get(d.current), hall.getSize());
        d.setSite(d.current, site);
        BlockPos origin = origin(server, site);
        saveGround(server, level, d.current, origin);
        place(level, hall, origin);
        d.placed = true;
        d.setDirty();
        return true;
    }

    /** Moves the hall to the next site now. Returns the new site, or null if it can't move. */
    public static @Nullable BlockPos move(MinecraftServer server) {
        var d = GuildHallData.get(server);
        var level = level(server);
        if (level == null || d.sites.size() < 2) return null;
        if (!d.placed) return placeFresh(server) ? d.sites.get(d.current) : null;
        int from = d.current, to = HallSchedule.nextSite(from, d.sites.size());
        BlockPos fromOrigin = origin(server, d.sites.get(from));
        Vec3i size = size(server);

        // 1. The live hall, contents and all.
        var live = new StructureTemplate();
        live.fillFromWorld(level, fromOrigin, size, false, null);
        // 2. Who's inside, and where.
        var box = box(server, d.sites.get(from));
        List<ServerPlayer> riders = new ArrayList<>();
        for (ServerPlayer p : level.players()) if (box.contains(p.position())) riders.add(p);
        // E3.1: the guild barkeep (and any other hall NPC) comes too.
        List<net.minecraft.world.entity.Entity> staff = level.getEntities((net.minecraft.world.entity.Entity) null, box,
                e -> e.getTags().contains(com.arcaneguilds.world.edolas.faction.Factions.HALL_NPC));
        // 3. The next site: settle it, keep its ground, put the hall there.
        BlockPos toSite = settle(level, d.sites.get(to), size);
        d.setSite(to, toSite);
        BlockPos toOrigin = origin(server, toSite);
        saveGround(server, level, to, toOrigin);
        place(level, live, toOrigin);
        // 4. Bring the people along.
        Vec3 shift = Vec3.atLowerCornerOf(toOrigin.subtract(fromOrigin));
        for (ServerPlayer p : riders) {
            var at = p.position().add(shift);
            p.teleportTo(level, at.x, at.y, at.z, p.getYRot(), p.getXRot());
            p.sendSystemMessage(Component.literal("The hall shudders, sinks, and rises somewhere else. You came with it."));
        }
        for (var e : staff) {
            var at = e.position().add(shift);
            e.teleportTo(level, at.x, at.y, at.z, java.util.Set.of(), e.getYRot(), e.getXRot());
        }
        com.arcaneguilds.world.edolas.faction.Factions.hallMoved(server, level, toOrigin, staff);
        // 5. The old site gets its ground back.
        restoreGround(server, level, from, fromOrigin);
        d.current = to;
        d.warned = false;
        d.setDirty();
        effects(level, toSite, true);
        effects(level, d.sites.get(from), true);
        return toSite;
    }

    /** Takes the hall away altogether (staff): its site gets its ground back. */
    public static boolean remove(MinecraftServer server) {
        var d = GuildHallData.get(server);
        var level = level(server);
        if (level == null || !d.placed) return false;
        restoreGround(server, level, d.current, origin(server, d.sites.get(d.current)));
        d.placed = false;
        d.active = false;
        d.setDirty();
        return true;
    }

    private static void effects(ServerLevel level, BlockPos site, boolean big) {
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, site.getX() + .5, site.getY() + 2, site.getZ() + .5,
                big ? 40 : 8, 8, 2, 8, 0.01);
        level.playSound(null, site, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, big ? 2.5f : 1f, 0.4f);
    }

    // ---- the schedule ----

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        var d = GuildHallData.get(server);
        if (!d.active || d.sites.size() < 2) return;
        long now = now();
        var level = level(server);
        if (level == null) return;
        if (HallSchedule.warning(now, d.nextMove)) {
            var site = currentSite(server);
            if (!d.warned) {
                d.warned = true;
                preload(level, d.sites.get(HallSchedule.nextSite(d.current, d.sites.size())));
                for (ServerPlayer p : level.players())
                    if (site != null && p.blockPosition().closerThan(site, 64))
                        p.sendSystemMessage(Component.literal("The guild hall rumbles. It's about to move. Stay inside to go with it."));
            }
            if (site != null && server.getTickCount() % 100 == 0) effects(level, site, false);
        }
        if (HallSchedule.due(now, d.nextMove)) {
            var to = move(server);
            d.nextMove = HallSchedule.nextAfter(now, d.intervalMinutes);
            d.setDirty();
            if (to != null)
                for (ServerPlayer p : level.players())
                    p.displayClientMessage(Component.literal("The guild hall has moved. Follow your Guild Sigil."), true);
        }
    }

    /** Hall-side checks every tick: walking through the return ring sends you home. */
    public static void playerTick(MinecraftServer server) {
        if (server.getTickCount() % 5 != 0) return;
        var site = currentSite(server);
        var level = level(server);
        if (site == null || level == null) return;
        var o = origin(server, site);
        var ring = new AABB(Vec3.atLowerCornerOf(o.offset(layout.ringMin())), Vec3.atLowerCornerOf(o.offset(layout.ringMax())));
        for (ServerPlayer p : List.copyOf(level.players()))
            if (p.isAlive() && !p.isSpectator() && ring.intersects(p.getBoundingBox()))
                EdolasSpawn.sendHome(p);
    }

    // ---- players ----

    /** Inside the standing hall, blocks can't be broken or placed except in creative (like Bellwake). */
    public static boolean protects(Level level, BlockPos pos) {
        var server = level.getServer();
        if (server == null) return false;
        var d = GuildHallData.get(server);
        var site = currentSite(server);
        if (site == null || level.dimension() != d.dimension) return false;
        var o = origin(server, site);
        var s = size(server);
        return pos.getX() >= o.getX() && pos.getX() < o.getX() + s.getX() && pos.getZ() >= o.getZ() && pos.getZ() < o.getZ() + s.getZ()
                && pos.getY() >= o.getY() + layout.groundLevel() - 1 && pos.getY() < o.getY() + s.getY();
    }

    /** Right-clicking the hearth sets (or clears) your Edolas respawn at the hall, which then follows it. */
    public static boolean useHearth(ServerPlayer p, BlockPos pos) {
        var h = hearth(p.server);
        if (h == null || !pos.equals(h) || p.level().dimension() != GuildHallData.get(p.server).dimension) return false;
        var extra = PlayerStore.INSTANCE.extra(p);
        boolean on = !extra.getBoolean(RESPAWN);
        extra.putBoolean(RESPAWN, on);
        p.displayClientMessage(Component.literal(on
                ? "You'll wake at the guild hall when you fall in Edolas, wherever it has moved."
                : "You'll wake at the arrival point again."), true);
        return true;
    }

    /** Where a player who fell in Edolas wakes, if they chose the hall and it's standing. */
    public static @Nullable BlockPos respawn(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getBoolean(RESPAWN) ? spawnPoint(p.server) : null;
    }

    /** The Guild Sigil's action-bar line for a player. */
    public static String sigil(ServerPlayer p) {
        var d = GuildHallData.get(p.server);
        var site = currentSite(p.server);
        if (site == null) return "The sigil is cold. The guild hall hasn't risen yet.";
        if (p.level().dimension() != d.dimension) return "The sigil is quiet outside Edolas.";
        String line = HallSchedule.sigil(site.getX() + .5 - p.getX(), site.getZ() + .5 - p.getZ(), p.getYRot());
        if (d.active && HallSchedule.warning(now(), d.nextMove)) line += " · it's about to move";
        return line;
    }

    // ---- finding the five sites ----

    /** Five Hollow Woods sites around the arrival point, spaced apart. Staff can move any of them. */
    static List<BlockPos> findSites(ServerLevel edolas) {
        var arrival = EdolasData.get(edolas.getServer()).arrival(edolas);
        List<BlockPos> found = new ArrayList<>();
        for (int i = 0; i < HallSchedule.SITES * 3 && found.size() < HallSchedule.SITES; i++) {
            double angle = Math.toRadians(i * 72 + (i / HallSchedule.SITES) * 24);
            int r = 700 + (i / HallSchedule.SITES) * 300;
            var probe = arrival.offset((int) (Math.cos(angle) * r), 0, (int) (Math.sin(angle) * r)).atY(72);
            var hit = edolas.findClosestBiome3d(b -> b.is(Edolas.HOLLOW_WOODS), probe, 640, 32, 64);
            if (hit == null) continue;
            var pos = flattest(edolas, hit.getFirst(), size(edolas.getServer()));
            if (pos != null && found.stream().allMatch(f -> f.distSqr(pos) > 250 * 250)) found.add(pos);
        }
        return found;
    }

    /** Height spread above which a spot is too rough for the hall (it would sit in a cliff). */
    public static final int MAX_SPREAD = 6;

    /**
     * The ground height of a column straight from the terrain noise, without generating the chunk (so searching
     * many spots is cheap). Below the island band in Edolas; {@code Integer.MIN_VALUE} for water.
     */
    static int noiseGround(ServerLevel level, int x, int z) {
        var source = level.getChunkSource();
        var column = source.getGenerator().getBaseColumn(x, z, level, source.randomState());
        int top = level.getMaxBuildHeight() - 1;
        if (level.dimension() == Edolas.LEVEL) top = Math.min(top, Edolas.ISLAND_BAND_BOTTOM - 1);
        for (int y = top; y > level.getMinBuildHeight(); y--) {
            var state = column.getBlock(y);
            if (state.isAir()) continue;
            return state.getFluidState().isEmpty() ? y + 1 : Integer.MIN_VALUE;
        }
        return Integer.MIN_VALUE;
    }

    /** Of nine spots around {@code near}, the flattest dry one still in the Hollow Woods; null if all are too rough. */
    static @Nullable BlockPos flattest(ServerLevel level, BlockPos near, Vec3i size) {
        BlockPos best = null;
        int bestSpread = Integer.MAX_VALUE;
        for (int ox = -1; ox <= 1; ox++)
            for (int oz = -1; oz <= 1; oz++) {
                var spot = near.offset(ox * 40, 0, oz * 40);
                int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) {
                        int y = noiseGround(level, spot.getX() + dx * size.getX() / 2, spot.getZ() + dz * size.getZ() / 2);
                        if (y == Integer.MIN_VALUE) y = lo == Integer.MAX_VALUE ? -10_000 : lo - 100;  // water: reject the spot
                        lo = Math.min(lo, y);
                        hi = Math.max(hi, y);
                    }
                var at = spot.atY(lo);
                if (hi - lo < bestSpread && level.getBiome(at).is(Edolas.HOLLOW_WOODS)) {
                    bestSpread = hi - lo;
                    best = at;
                }
            }
        return bestSpread <= MAX_SPREAD ? best : null;
    }

    // ---- commands (/edolas hall ...) ----

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("hall")
                .executes(c -> info(c.getSource()))
                .then(Commands.literal("start").executes(c -> start(c.getSource())))
                .then(Commands.literal("stop").executes(c -> {
                    var d = GuildHallData.get(c.getSource().getServer());
                    d.active = false;
                    d.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("The guild hall stays where it is until /edolas hall start."), true);
                    return 1;
                }))
                .then(Commands.literal("move").executes(c -> {
                    var server = c.getSource().getServer();
                    var to = move(server);
                    var d = GuildHallData.get(server);
                    if (d.active) d.nextMove = HallSchedule.nextAfter(now(), d.intervalMinutes);
                    d.setDirty();
                    if (to == null) c.getSource().sendFailure(Component.literal("The hall needs at least two sites (and its template) to move."));
                    else c.getSource().sendSuccess(() -> Component.literal("The guild hall moved to " + to.toShortString() + "."), true);
                    return to == null ? 0 : 1;
                }))
                .then(Commands.literal("reset").executes(c -> {
                    boolean ok = placeFresh(c.getSource().getServer());
                    if (ok) c.getSource().sendSuccess(() -> Component.literal("The guild hall was rebuilt from its template."), true);
                    else c.getSource().sendFailure(Component.literal("No hall to rebuild. Run /edolas hall start first."));
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("remove").executes(c -> {
                    boolean ok = remove(c.getSource().getServer());
                    if (ok) c.getSource().sendSuccess(() -> Component.literal("The guild hall is gone; its site has its ground back. The cycle is stopped."), true);
                    else c.getSource().sendFailure(Component.literal("The guild hall isn't standing anywhere."));
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("reload").executes(c -> {
                    loadLayout(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Hall layout: " + layout), true);
                    return 1;
                }))
                .then(Commands.literal("interval").then(Commands.argument("minutes", IntegerArgumentType.integer(1, 10080)).executes(c -> {
                    var d = GuildHallData.get(c.getSource().getServer());
                    d.intervalMinutes = IntegerArgumentType.getInteger(c, "minutes");
                    if (d.active) d.nextMove = HallSchedule.nextAfter(now(), d.intervalMinutes);
                    d.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("The guild hall now moves every " + d.intervalMinutes + " minutes."), true);
                    return 1;
                })))
                .then(Commands.literal("site").then(Commands.argument("n", IntegerArgumentType.integer(1, HallSchedule.SITES))
                        .then(Commands.literal("here").executes(c -> {
                            var server = c.getSource().getServer();
                            var d = GuildHallData.get(server);
                            int n = IntegerArgumentType.getInteger(c, "n") - 1;
                            var p = c.getSource().getPlayerOrException();
                            if (p.level().dimension() != d.dimension) {
                                c.getSource().sendFailure(Component.literal("Stand in Edolas to set a hall site."));
                                return 0;
                            }
                            if (d.placed && n == d.current) {
                                c.getSource().sendFailure(Component.literal("The hall is standing on that site. Move it first."));
                                return 0;
                            }
                            if (n > d.sites.size()) {
                                c.getSource().sendFailure(Component.literal("Set the sites in order: site " + (d.sites.size() + 1) + " is next."));
                                return 0;
                            }
                            d.setSite(n, p.blockPosition());
                            c.getSource().sendSuccess(() -> Component.literal("Hall site " + (n + 1) + " set here."), true);
                            return 1;
                        }))))
                .then(Commands.literal("sigil").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    p.getInventory().add(new net.minecraft.world.item.ItemStack(HallRegistry.GUILD_SIGIL.get()));
                    return 1;
                }));
    }

    private static int start(CommandSourceStack src) {
        var server = src.getServer();
        var d = GuildHallData.get(server);
        if (template(server) == null) {
            src.sendFailure(Component.literal("The guild hall template " + layout.template() + " is missing."));
            return 0;
        }
        if (d.sites.size() < HallSchedule.SITES && d.dimension == Edolas.LEVEL) {
            var edolas = server.getLevel(Edolas.LEVEL);
            if (edolas == null) {
                src.sendFailure(Component.literal("Edolas is unavailable on this server."));
                return 0;
            }
            src.sendSuccess(() -> Component.literal("Looking for Hollow Woods sites..."), false);
            long t0 = System.nanoTime();
            var found = findSites(edolas);
            long ms = (System.nanoTime() - t0) / 1_000_000;
            src.sendSuccess(() -> Component.literal("Found " + found.size() + " site(s) in " + ms + " ms."), false);
            for (int i = d.sites.size(); i < found.size(); i++) d.setSite(i, found.get(i));
        }
        if (d.sites.size() < 2) {
            src.sendFailure(Component.literal("Found only " + d.sites.size() + " site(s). Set them with /edolas hall site <n> here."));
            return 0;
        }
        if (!d.placed && !placeFresh(server)) {
            src.sendFailure(Component.literal("Couldn't place the hall."));
            return 0;
        }
        d.active = true;
        d.nextMove = HallSchedule.nextAfter(now(), d.intervalMinutes);
        d.setDirty();
        var site = d.sites.get(d.current);
        src.sendSuccess(() -> Component.literal("The guild hall stands at " + site.toShortString() + " (site " + (d.current + 1)
                + " of " + d.sites.size() + "). It moves every " + d.intervalMinutes + " minutes."), true);
        return 1;
    }

    private static int info(CommandSourceStack src) {
        var d = GuildHallData.get(src.getServer());
        var sb = new StringBuilder("Guild hall: ").append(d.active ? "moving" : "still").append(d.placed ? ", standing at site " + (d.current + 1) : ", not placed");
        if (d.active) sb.append(", next move in ").append(HallSchedule.countdown(d.nextMove - now()));
        sb.append(", every ").append(d.intervalMinutes).append(" min.");
        for (int i = 0; i < d.sites.size(); i++) sb.append("\n ").append(i + 1).append(": ").append(d.sites.get(i).toShortString());
        src.sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }

    public static void reset() {
        layout = HallLayout.DEFAULT;
    }
}
