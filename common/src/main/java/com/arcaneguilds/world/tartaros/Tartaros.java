package com.arcaneguilds.world.tartaros;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.arcaneguilds.world.SlowBuild;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Tartaros (docs/tartaros/PLAN.md, step T1.1): the Cube, a black fortress hanging in a dark void. The first time
 * anyone arrives its builds are placed from {@link TartarosBuilds}. Combat is real here; the void below is the way out:
 * jump, or die, and you are home.
 *
 * <p>Who may enter: staff, and any mage of Prestige {@link TartarosRules#MIN_PRESTIGE} or more.
 * {@code /tartaros enter} is the only command a player needs (Brad, Dec 26 2026).
 */
public final class Tartaros {
    private Tartaros() {}

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ArcaneGuilds.id("tartaros"));
    /** The arrival point: the broken ledge before the Cube's bridge. */
    public static final BlockPos ARRIVAL = new BlockPos(0, 101, 0);
    static final String RETURN = "arcaneguilds.tartaros_return", VISITED = "arcaneguilds.tartaros_visited";
    private static final int EMBER = 0xD2452B;

    public static boolean contains(Entity e) {
        return e.level().dimension() == LEVEL;
    }

    public static boolean inside(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Step T1.8: which copy of the Cube an entity is in (0, the shared Cube, unless they're on a party's run). */
    public static int instanceOf(Entity e) {
        return CubeRunRules.instanceAt(e.getX());
    }

    /** A copy's arrival point. */
    public static BlockPos arrival(int instance) {
        return ARRIVAL.offset(CubeRunRules.offsetX(instance), 0, 0);
    }

    /** Build protection: only creative players change the Cube's blocks. */
    public static boolean protects(Level level, Entity who) {
        return inside(level) && !(who instanceof ServerPlayer p && p.isCreative());
    }

    /** The floor each player was last seen on (not saved: a fresh title after a restart is fine). */
    private static final java.util.Map<java.util.UUID, Integer> FLOOR = new java.util.HashMap<>();

    /** Once the server has settled after starting, the copies of the Cube are raised before anyone asks for one. */
    private static final int PREPARE_AT = 205;

    /** Sends players who jump or fall into the void home, and names each floor of the Cube as players reach it. */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 5) return;
        ServerLevel level = server.getLevel(LEVEL);
        if (level == null) return;
        if (SlowBuild.BEFOREHAND && server.getTickCount() == PREPARE_AT) prepare(level);
        for (ServerPlayer p : java.util.List.copyOf(level.players())) {
            if (!p.isSpectator() && !p.isCreative() && p.isAlive() && p.getY() < TartarosRules.VOID_Y) {
                fell(p);
                FLOOR.remove(p.getUUID());
                continue;
            }
            int floor = floorOf(server, p);
            Integer was = FLOOR.put(p.getUUID(), floor);
            if (floor >= 0 && (was == null || was != floor)) announceFloor(p, floor);
        }
        BarrierClouds.pulse(level);
        CubeRuns.tick(server, level);
        CubeClimb.tick(server, level);
        CubeGather.tick(server);
        GateSpoils.tick(server);
    }

    /** Step T1.4: nothing breaks the Cube's blocks, not even a blast. Entities still feel it. */
    public static boolean shieldsBlocks(Level level) {
        return inside(level);
    }

    /** Which floor of the Cube a player is on, or -1 outside it. */
    public static int floorOf(MinecraftServer server, ServerPlayer p) {
        if (!contains(p)) return -1;
        var layout = TartarosBuilds.BUILDS.layout(server);
        BlockPos min = layout.spot("cube_min"), max = layout.spot("cube_max");
        if (min == null || max == null) return -1;
        int dx = CubeRunRules.offsetX(instanceOf(p));
        min = min.offset(dx, 0, 0);
        max = max.offset(dx, 0, 0);
        if (p.getX() < min.getX() || p.getX() > max.getX() + 1 || p.getZ() < min.getZ() || p.getZ() > max.getZ() + 1
                || p.getY() < min.getY() || p.getY() > max.getY()) return -1;
        int[] ys = new int[TartarosRules.FLOOR_NAMES.size()];
        for (int i = 0; i < ys.length; i++) {
            BlockPos f = layout.spot("floor_" + i);
            if (f == null) return -1;
            ys[i] = f.getY();
        }
        return TartarosRules.floorAt(p.getY(), ys);
    }

    static void announceFloor(ServerPlayer p, int floor) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 40, 15));
        p.connection.send(new ClientboundSetTitleTextPacket(
                Component.literal(TartarosRules.FLOOR_NAMES.get(floor)).withStyle(s -> s.withColor(EMBER))));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(TartarosRules.floorLine(floor))));
    }

    /** Forget a player who left the server. */
    public static void forget(ServerPlayer p) {
        FLOOR.remove(p.getUUID());
        BarrierClouds.forget(p);
        GateBosses.forget(p);
        CubeRuns.forget(p);
    }

    /** Forget per-player floor tracking (server stop). */
    public static void reset() {
        FLOOR.clear();
        BarrierClouds.reset();
        GateBosses.reset();
        CubeRuns.reset();
        CubeGather.reset();
    }

    /** A player jumped or fell into the void: that is the way home. Their party's run stays open to them. */
    static void fell(ServerPlayer p) {
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        p.resetFallDistance();
        boolean run = CubeRuns.walkedOut(p);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1f, .6f);
        leave(p);
        p.resetFallDistance();
        if (run) placeKept(p);
    }

    /** /spawn is about to take this player out of the Cube: like the void, their party's run stays open to them. */
    public static void leavingBySpawn(ServerPlayer p) {
        if (!contains(p)) return;
        PlayerStore.INSTANCE.extra(p).remove(RETURN);    // they chose spawn over the place they came in from
        if (CubeRuns.walkedOut(p)) placeKept(p);
    }

    private static void placeKept(ServerPlayer p) {
        p.sendSystemMessage(Component.translatable("message.arcaneguilds.tartaros.fell").withStyle(s -> s.withColor(EMBER))
                .append(" ").append(com.arcaneguilds.core.launch.Welcome.button(
                        Component.translatable("message.arcaneguilds.tartaros.back_in"), "/tartaros enter")));
    }

    // ---- travel ----

    public static String refusal(ServerPlayer p) {
        var magic = PlayerStore.INSTANCE.magic(p);
        return TartarosRules.entryRefusal(p.hasPermissions(2), magic.hasChosen(), magic.prestige(),
                Data.get(p.server).open,
                contains(p));
    }

    /** Takes a player in, remembering where they came from. Checks nothing: callers check {@link #refusal}. */
    public static boolean enter(ServerPlayer p) {
        return enter(p, 0);
    }

    /** Takes a player into a copy of the Cube (0 is the shared one). Checks nothing. */
    public static boolean enter(ServerPlayer p, int instance) {
        return enter(p, instance, true);
    }

    /** {@code remember}: whether leaving should bring them back to where they stand now. */
    static boolean enter(ServerPlayer p, int instance, boolean remember) {
        ServerLevel level = p.server.getLevel(LEVEL);
        if (level == null) {
            p.displayClientMessage(Component.literal("The Dark Cube is unavailable on this server."), true);
            return false;
        }
        ensureBuilds(level, instance);
        BlockPos at = arrival(instance);
        var extra = PlayerStore.INSTANCE.extra(p);
        var back = new CompoundTag();
        back.putString("dimension", p.level().dimension().location().toString());
        back.putDouble("x", p.getX());
        back.putDouble("y", p.getY());
        back.putDouble("z", p.getZ());
        if (remember || !extra.contains(RETURN)) extra.put(RETURN, back);
        boolean first = !extra.getBoolean(VISITED);
        extra.putBoolean(VISITED, true);

        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false, false));
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, 180f, 0);
        level.playSound(null, at, SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 2f, .5f);
        title(p, "THE DARK CUBE", first ? "The Cube is watching." : "");
        if (first)
            p.sendSystemMessage(Component.literal(
                    "You stand before the Cube. Here, battles are real and so is death. To go home, use /spawn or jump into the void."));
        return true;
    }

    /** Sends a player back where they came from (the Overworld spawn if that place is gone). */
    public static boolean leave(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        ServerLevel to = p.server.overworld();
        double x, y, z;
        var back = extra.getCompound(RETURN);
        var id = ResourceLocation.tryParse(back.getString("dimension"));
        ServerLevel saved = id == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (saved != null && saved.dimension() != LEVEL) {
            to = saved;
            x = back.getDouble("x");
            y = back.getDouble("y");
            z = back.getDouble("z");
        } else {
            var spawn = to.getSharedSpawnPos();
            x = spawn.getX() + .5;
            y = spawn.getY();
            z = spawn.getZ() + .5;
        }
        extra.remove(RETURN);
        p.teleportTo(to, x, y, z, p.getYRot(), p.getXRot());
        title(p, "ESCAPED", "The Cube lets you go. This time.");
        return true;
    }

    private static void title(ServerPlayer p, String title, String sub) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(20, 50, 20));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title).withStyle(s -> s.withColor(EMBER))));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
    }

    // ---- builds ----

    /** The version of the builds the server's data packs hold. */
    private static int wanted(MinecraftServer server) {
        return TartarosBuilds.BUILDS.layout(server).version();
    }

    private static BlockPos offset(int instance) {
        return new BlockPos(CubeRunRules.offsetX(instance), 0, 0);
    }

    /** Whether a copy of the Cube stands and is up to date, so going in costs nothing. */
    public static boolean built(MinecraftServer server, int instance) {
        var data = Data.get(server);
        return (instance == 0 ? data.buildsVersion : data.runBuilds[instance]) >= wanted(server);
    }

    private static void setBuilt(MinecraftServer server, int instance, int version) {
        var data = Data.get(server);
        if (instance == 0) data.buildsVersion = version;
        else data.runBuilds[instance] = version;
        data.setDirty();
    }

    /** Raises every copy of the Cube that is missing or out of date and empty, a little each tick. Returns how many. */
    public static int prepare(ServerLevel level) {
        MinecraftServer server = level.getServer();
        if (TartarosBuilds.BUILDS.layout(server).pieces().isEmpty()) return 0;
        boolean[] busy = CubeRuns.busy(level);
        busy[0] = level.players().stream().anyMatch(p -> instanceOf(p) == 0);
        int n = 0;
        for (int k = 0; k <= CubeRunRules.MAX_RUNS; k++) {
            if (built(server, k) || busy[k]) continue;
            int copy = k;
            SlowBuild.queue(level, TartarosBuilds.BUILDS, offset(k), () -> setBuilt(server, copy, wanted(server)));
            n++;
        }
        return n;
    }

    /** Places the Cube if it isn't there or the layout's version is newer. Returns templates placed. */
    public static int ensureBuilds(ServerLevel level) {
        return ensureBuilds(level, 0);
    }

    /**
     * Places a copy of the Cube (0 is the shared one) if it isn't there or is out of date. Returns templates placed.
     * {@link #prepare} normally has it standing already; if not, this stops the server while the rest goes up.
     */
    public static int ensureBuilds(ServerLevel level, int instance) {
        MinecraftServer server = level.getServer();
        BlockPos floor = arrival(instance).below();
        if (built(server, instance) && !level.getBlockState(floor).isAir()) return 0;
        if (SlowBuild.finishNow(level, TartarosBuilds.BUILDS, offset(instance))) return TartarosBuilds.BUILDS.layout(server).pieces().size();
        int n = TartarosBuilds.BUILDS.placeAll(level, offset(instance));
        if (n == 0) // templates missing: at least a ledge to stand on
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++)
                    level.setBlockAndUpdate(floor.offset(dx, 0, dz), Blocks.BLACKSTONE.defaultBlockState());
        setBuilt(server, instance, wanted(server));
        return n;
    }

    /** A named spot from the layout (arrival, gate, hall, seal), or the arrival point. */
    public static BlockPos spot(MinecraftServer server, String name) {
        var at = TartarosBuilds.BUILDS.layout(server).spot(name);
        return at == null ? ARRIVAL : at;
    }

    // ---- commands ----

    public static void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("tartaros")
                .executes(Tartaros::status)
                .then(Commands.literal("mirror").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    p.sendSystemMessage(com.arcaneguilds.magic.TeacherSpawns.mirrorHint(p));
                    return 1;
                }))
                .then(Commands.literal("enter").executes(c -> tryEnter(c.getSource().getPlayerOrException()))
                        .then(Commands.argument("leader", EntityArgument.player()).executes(c ->
                                CubeRuns.join(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "leader")) ? 1 : 0)))
                .then(Commands.literal("send").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                            var t = EntityArgument.getPlayer(c, "player");
                            if (contains(t)) return 0;
                            return enter(t) ? 1 : 0;
                        })))
                .then(Commands.literal("open").requires(s -> s.hasPermission(2)).executes(c -> setOpen(c, true)))
                .then(Commands.literal("close").requires(s -> s.hasPermission(2)).executes(c -> setOpen(c, false)))
                .then(Commands.literal("rebuild").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerLevel level = c.getSource().getServer().getLevel(LEVEL);
                    if (level == null) return 0;
                    var data = Data.get(level.getServer());
                    data.buildsVersion = 0;
                    java.util.Arrays.fill(data.runBuilds, 0);
                    data.setDirty();
                    int n = prepare(level);
                    c.getSource().sendSuccess(() -> Component.literal("Raising " + n + " copies of the Cube again in the background. "
                            + "A copy with players in it is redone when it is next opened."), true);
                    return 1;
                }))
                .then(CubeRuns.runCommand())
                .then(CubeRuns.runsCommand())
                .then(GateBosses.sealsCommand())
                .then(GateBosses.bossCommand())
                .then(Commands.literal("clouds").requires(s -> s.hasPermission(2))
                        .executes(Tartaros::clouds)
                        .then(Commands.literal("restore").executes(c -> {
                            BarrierClouds.restore();
                            c.getSource().sendSuccess(() -> Component.literal("Every Barrier Particle cloud has gathered again."), true);
                            return 1;
                        }))));
    }

    private static int clouds(CommandContext<CommandSourceStack> c) {
        var server = c.getSource().getServer();
        ServerLevel level = server.getLevel(LEVEL);
        if (level == null) return 0;
        long now = level.getGameTime();
        var all = BarrierClouds.all(server, now);
        StringBuilder sb = new StringBuilder("Barrier Particle clouds: " + all.size());
        for (var cloud : all) {
            int floor = TartarosRules.floorAt(cloud.y() - 1.5, floorHeights(server));
            sb.append("\n  #").append(cloud.index()).append(" ")
                    .append(floor >= 0 ? TartarosRules.FLOOR_NAMES.get(floor) : "?")
                    .append(String.format(" (%d, %d, %d) ", (int) cloud.x(), (int) cloud.y(), (int) cloud.z()))
                    .append(BarrierClouds.cleared(cloud.index(), now) ? "cleared" : "drifting");
        }
        c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
        return all.size();
    }

    static int[] floorHeights(MinecraftServer server) {
        int[] ys = new int[TartarosRules.FLOOR_NAMES.size()];
        for (int i = 0; i < ys.length; i++) {
            BlockPos f = TartarosBuilds.BUILDS.layout(server).spot("floor_" + i);
            ys[i] = f == null ? Integer.MAX_VALUE : f.getY();
        }
        return ys;
    }

    /**
     * {@code /tartaros enter} (Brad, Dec 21: going in should wake the bosses): starts a run, so the party climbs its own
     * copy and the first boss rises 10 s after it steps into the Gate Hall ({@link CubeClimb}). Someone already on a run
     * goes back to it; a /party gathers and goes in together ({@link CubeGather}). Only when every copy is taken does it fall back to the shared Cube and its walk-in keepers.
     */
    static int tryEnter(ServerPlayer p) {
        String no = p.isAlive() ? refusal(p) : "Respawn first.";
        if (no != null) {
            p.sendSystemMessage(Component.literal(no));
            return 0;
        }
        if (CubeRuns.runOf(p.getUUID()) != null) return CubeRuns.rejoin(p) ? 1 : 0;
        if (CubeGather.matesRun(p) != null) return CubeGather.begin(p);
        ServerLevel level = p.server.getLevel(LEVEL);
        if (level != null && !CubeRuns.hasRoom(level)) {
            p.sendSystemMessage(Component.literal(CubeRunRules.SHARED_FALLBACK).withStyle(s -> s.withColor(EMBER)));
            return enter(p) ? 1 : 0;
        }
        return CubeGather.begin(p);
    }

    /** A mage has just reached the prestige the Cube opens to. */
    public static void opened(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("The Dark Cube is open to you now. Gather four to six mages with /party, then ")
                .withStyle(s -> s.withColor(EMBER))
                .append(com.arcaneguilds.core.launch.Welcome.button(Component.literal("Enter the Cube"), "/tartaros enter")));
    }

    /** The council's last survivor shows the way in, to any mage who asks and is strong enough. */
    public static void showWay(ServerPlayer p) {
        if (com.arcaneguilds.quest.Quests.flag(p, "tartaros_reached"))
            p.sendSystemMessage(com.arcaneguilds.core.launch.Welcome.button(
                    Component.literal("Ice Devil Slayer trial"), "/tartaros mirror"));
        if (PlayerStore.INSTANCE.magic(p).prestige() >= TartarosRules.MIN_PRESTIGE && !contains(p))
            p.sendSystemMessage(Component.literal("\"The Cube hangs over us still. I can show you and your party the way.\" ")
                    .withStyle(s -> s.withColor(EMBER))
                    .append(com.arcaneguilds.core.launch.Welcome.button(Component.literal("Enter the Cube"), "/tartaros enter")));
        else if (!contains(p))
            p.sendSystemMessage(Component.literal("\"Come back at Prestige IV, with friends, and I'll show you the way to the Cube.\"")
                    .withStyle(s -> s.withColor(EMBER)));
    }

    private static int status(CommandContext<CommandSourceStack> c) {
        var data = Data.get(c.getSource().getServer());
        c.getSource().sendSuccess(() -> Component.literal("The Dark Cube is " + (data.open ? "open" : "sealed")
                + ". Mages of Prestige IV and up can go in with /tartaros enter, four to six together: your party climbs its own copy of the Cube, "
                + "a boss on every floor. Use /spawn or jump into the void to go home."),
                false);
        if (c.getSource().getEntity() instanceof ServerPlayer p) {
            CubeRuns.Run r = CubeRuns.runOf(p.getUUID());
            if (r != null) p.sendSystemMessage(Component.literal(CubeClimb.status(r)).withStyle(s -> s.withColor(EMBER)));
            p.sendSystemMessage(Component.translatable("message.arcaneguilds.tartaros.seals", GateBossRules.sealsLine(GateBosses.seals(p))));
        }
        return 1;
    }

    private static int setOpen(CommandContext<CommandSourceStack> c, boolean open) {
        var data = Data.get(c.getSource().getServer());
        data.open = open;
        data.setDirty();
        c.getSource().sendSuccess(() -> Component.literal("The Dark Cube is now " + (open ? "open." : "sealed.")), true);
        return 1;
    }

    // ---- saved state ----

    /** Server-wide Tartaros state, saved with the Overworld. */
    public static final class Data extends SavedData {
        boolean open = true;
        int buildsVersion;
        /** The layout version each party copy was last placed at (index 1 to MAX_RUNS; 0 unused). */
        final int[] runBuilds = new int[CubeRunRules.MAX_RUNS + 1];
        /** Shares of drops kept for members who were down or away (GateSpoils): a list under each player's id. */
        CompoundTag owed = new CompoundTag();
        /** Every demon's and soldier's health, in percent of the rules' (staff: /tartaros boss health). */
        int bossHealth = 100;

        static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_tartaros");
        }

        public boolean open() {
            return open;
        }

        static Data load(CompoundTag tag, HolderLookup.Provider lookup) {
            var d = new Data();
            d.open = !tag.contains("open") || tag.getBoolean("open");
            d.buildsVersion = tag.getInt("builds_version");
            int[] runs = tag.getIntArray("run_builds");
            System.arraycopy(runs, 0, d.runBuilds, 0, Math.min(runs.length, d.runBuilds.length));
            d.owed = tag.getCompound("owed");
            if (tag.contains("boss_health")) d.bossHealth = Math.clamp(tag.getInt("boss_health"), 10, 1000);
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putBoolean("open", open);
            tag.putInt("builds_version", buildsVersion);
            tag.putIntArray("run_builds", runBuilds);
            tag.put("owed", owed);
            tag.putInt("boss_health", bossHealth);
            return tag;
        }
    }
}
