package com.arcaneguilds.world.tartaros;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Step T1.4: keeps the gate bosses. Walk into one of the first five chambers of the Nine Gates and its keeper rises on
 * the dais; beat it for its seal. With all five seals, the Underworld King waits on the Crown. In a party's run the
 * demons are raised floor by floor by {@link CubeClimb} instead.
 *
 * <p>Server cost: one check every half second, and only while someone is in Tartaros. One demon per arena at a time;
 * everyone in the arena fights it together (health grows with their number). Demons are never saved; seals are, with
 * the player ({@code arcaneguilds.tartaros_seals}). Respawn cooldowns are not saved: a restart resets them.
 */
public final class GateBosses {
    private GateBosses() {}

    public static final String SEALS = "arcaneguilds.tartaros_seals";
    public static final ResourceKey<DamageType> CURSE = ResourceKey.create(Registries.DAMAGE_TYPE, ArcaneGuilds.id("curse"));

    /** Per copy of the Cube (T1.8) and kind: slot = copy * KINDS + kind. */
    private static final int SLOTS = (CubeRunRules.MAX_RUNS + 1) * GateBossRules.KINDS;
    private static final GateDemon[] ACTIVE = new GateDemon[SLOTS];
    private static final long[] RESPAWN = new long[SLOTS];

    private static int slot(int instance, int kind) {
        return instance * GateBossRules.KINDS + kind;
    }

    private static int slotOf(int kind, BlockPos centre) {
        return slot(CubeRunRules.instanceAt(centre.getX() + .5), kind);
    }
    /** When each player was last told the Crown is empty, so it isn't said every half second. */
    private static final Map<UUID, Long> TOLD = new HashMap<>();

    /** Keeps an arena's chunks ticking while its fight is on (refreshed every half second, lapses 5 s after). */
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> FIGHT_TICKET =
            net.minecraft.server.level.TicketType.create("arcaneguilds_gate_fight",
                    java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong), 100);

    private static void hold(ServerLevel level, BlockPos at) {
        var chunk = new net.minecraft.world.level.ChunkPos(at);
        level.getChunkSource().addRegionTicket(FIGHT_TICKET, chunk, 3, chunk);      // 3: entities tick in it and its neighbours
    }

    public static DamageSource curse(ServerLevel level, Entity demon) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(CURSE), demon);
    }

    /** The centre of a demon's arena in the shared Cube: a keeper's dais, or the Crown. */
    public static BlockPos centre(MinecraftServer server, int kind) {
        return centre(server, kind, 0);
    }

    /** The centre of a demon's arena in one copy of the Cube. */
    public static BlockPos centre(MinecraftServer server, int kind, int instance) {
        var layout = TartarosBuilds.BUILDS.layout(server);
        BlockPos at = layout.spot(GateBossRules.spot(kind));
        return at == null ? null : at.offset(CubeRunRules.offsetX(instance), 0, 0);
    }

    static boolean inArena(int kind, BlockPos centre, ServerPlayer p) {
        double dx = p.getX() - centre.getX() - .5, dy = p.getY() - centre.getY(), dz = p.getZ() - centre.getZ() - .5;
        return kind == GateBossRules.KING ? GateBossRules.onCrown(dx, dy, dz) : GateBossRules.inChamber(dx, dy, dz);
    }

    /**
     * The players fighting in an arena: alive, not spectating or in creative. A keeper's chamber or the Crown counts
     * who stands in it. An open hall arena of a party's climb ({@code arena_<floor>}, see {@link ClimbRules}) counts
     * everyone on that floor of the copy: the party walks in at the far end of the hall, and a demon that only saw
     * its 13 x 13 square gave up after 20 s before they reached it (Brad, Dec 21: "the boss isn't automatically
     * spawning when I go in").
     */
    public static List<ServerPlayer> arena(ServerLevel level, int kind, BlockPos centre) {
        MinecraftServer server = level.getServer();
        int instance = CubeRunRules.instanceAt(centre.getX() + .5);
        int floor = hallFloor(server, kind, centre, instance);
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) continue;
            boolean in = floor >= 0
                    ? Tartaros.instanceOf(p) == instance && Tartaros.floorOf(server, p) == floor
                    : inArena(kind, centre, p);
            if (in) out.add(p);
        }
        return out;
    }

    /** The floor of an open hall arena, or -1 for a keeper's own chamber or the Crown. */
    static int hallFloor(MinecraftServer server, int kind, BlockPos centre, int instance) {
        if (kind == GateBossRules.KING) return -1;
        BlockPos own = centre(server, kind, instance);
        if (own == null || own.equals(centre)) return -1;
        return TartarosRules.floorAt(centre.getY(), Tartaros.floorHeights(server));
    }

    public static int seals(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getInt(SEALS);
    }

    /** Every demon now awake in a copy of the Cube. */
    public static List<GateDemon> activeIn(int instance) {
        List<GateDemon> out = new java.util.ArrayList<>();
        for (int kind = 0; kind < GateBossRules.KINDS; kind++) {
            GateDemon d = active(instance, kind);
            if (d != null) out.add(d);
        }
        return out;
    }

    /** The demon awake in an arena of the shared Cube, or null. */
    public static GateDemon active(int kind) {
        return active(0, kind);
    }

    public static GateDemon active(int instance, int kind) {
        GateDemon d = ACTIVE[slot(instance, kind)];
        return d == null || d.isRemoved() ? null : d;
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 3) return;
        ServerLevel level = server.getLevel(Tartaros.LEVEL);
        if (level == null || level.players().isEmpty()) return;
        long now = level.getGameTime();
        java.util.BitSet copies = new java.util.BitSet();
        for (ServerPlayer p : level.players()) copies.set(Tartaros.instanceOf(p));
        for (int i = 0; i < SLOTS; i++) {
            GateDemon d = ACTIVE[i];
            if (d != null && !d.isRemoved()) hold(level, d.home());
        }
        for (int copy = copies.nextSetBit(0); copy >= 0; copy = copies.nextSetBit(copy + 1))
          for (int k = 0; k < GateBossRules.KINDS; k++) {
            if (copy > 0 && CubeRuns.claimed(copy)) break;   // a party's run raises its own demons (CubeClimb)
            if (active(copy, k) != null) continue;
            BlockPos c = centre(server, k, copy);
            if (c == null) continue;
            List<ServerPlayer> arena = arena(level, k, c);
            if (arena.isEmpty() || now < RESPAWN[slot(copy, k)]) continue;
            if (k == GateBossRules.KING) {
                boolean worthy = false;
                for (ServerPlayer p : arena) worthy |= GateBossRules.kingAwaits(seals(p));
                if (!worthy) {
                    for (ServerPlayer p : arena) {
                        Long told = TOLD.get(p.getUUID());
                        if (told != null && now - told < 20 * 60) continue;
                        TOLD.put(p.getUUID(), now);
                        p.sendSystemMessage(Component.literal("The Crown is empty. Its King waits for whoever holds the "
                                + "seals of all five gates.").withStyle(s -> s.withColor(0xD2452B)));
                    }
                    continue;
                }
            }
            spawn(level, k, c, arena.size(), arena);
        }
    }

    /** Raises a demon in its arena now. */
    public static GateDemon spawn(ServerLevel level, int kind, BlockPos centre, int players, List<ServerPlayer> arena) {
        hold(level, centre);
        GateDemon d = ModRegistry.GATE_DEMON.get().create(level);
        if (d == null) return null;
        d.setup(kind, centre, Math.max(1, players));
        d.moveTo(centre.getX() + .5, centre.getY(), centre.getZ() + .5, 180, 0);
        d.finalizeSpawn(level, level.getCurrentDifficultyAt(centre), MobSpawnType.EVENT, null);
        level.addFreshEntity(d);
        ACTIVE[slotOf(kind, centre)] = d;
        level.playSound(null, centre, kind == GateBossRules.KING ? SoundEvents.WITHER_SPAWN : SoundEvents.WARDEN_EMERGE,
                SoundSource.HOSTILE, 1.4f, kind == GateBossRules.KING ? .7f : 1f);
        for (ServerPlayer p : arena) title(p, GateBossRules.title(kind),
                kind == GateBossRules.KING ? "The master of Tartaros rises from the Crown" : "The keeper of gate " + GateBossRules.gate(kind) + " wakes");
        return d;
    }

    /** Pays everyone who fought alike ({@link GateSpoils}), and closes the arena for a while. */
    static void defeated(GateDemon d) {
        int kind = d.kind();
        if (!(d.level() instanceof ServerLevel level)) return;
        int slot = slotOf(kind, d.home());
        RESPAWN[slot] = level.getGameTime() + GateBossRules.RESPAWN_TICKS;
        ACTIVE[slot] = null;
        List<ServerPlayer> paid = new ArrayList<>();
        var run = CubeClimb.runFighting(d);
        var drop = GateSpoils.roll(kind, run != null, level.random);   // one roll: everyone gets the same
        if (run != null) {                                        // a run pays its whole party, wherever they are just now
            for (UUID id : run.members) {
                if (run.left.contains(id)) continue;
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
                if (p != null && p.isAlive()) GateSpoils.pay(p, drop, false);
                else GateSpoils.owe(level.getServer(), id, drop);
                if (p != null) paid.add(p);
            }
        } else for (ServerPlayer p : List.copyOf(level.players())) {
            boolean there = inArena(kind, d.home(), p);
            if (!there && !(d.fighters().contains(p.getUUID()) && p.distanceTo(d) < 48)) continue;
            if (p.isAlive()) GateSpoils.pay(p, drop, false);
            else GateSpoils.owe(level.getServer(), p.getUUID(), drop);
            paid.add(p);
        }
        level.playSound(null, d.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, .8f);
        if (!paid.isEmpty()) com.arcaneguilds.core.launch.Firsts.claimGroup(paid,
                kind == GateBossRules.KING ? "underworld_king" : "tartaros_gate",
                kind == GateBossRules.KING ? "to bring down the Underworld King" : "to break a gate of Tartaros");
        CubeClimb.defeated(d);
        if (kind == GateBossRules.KING && !paid.isEmpty()) {
            StringBuilder names = new StringBuilder();
            for (ServerPlayer p : paid) names.append(names.length() > 0 ? ", " : "").append(p.getGameProfile().getName());
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(names + " brought down the Underworld King in Tartaros.")
                    .withStyle(s -> s.withColor(0xD2452B)), false);
        }
    }

    static void title(ServerPlayer p, String title, String sub) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title).withStyle(s -> s.withColor(0xD2452B))));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
    }

    // ---- lifecycle ----

    public static void forget(ServerPlayer p) {
        TOLD.remove(p.getUUID());
    }

    public static void reset() {
        for (int i = 0; i < SLOTS; i++) {
            if (ACTIVE[i] != null && !ACTIVE[i].isRemoved()) ACTIVE[i].discard();
            ACTIVE[i] = null;
            RESPAWN[i] = 0;
        }
        TOLD.clear();
    }

    /** A party's run is over: put its copy's demons to sleep and clear their cooldowns for the next party. */
    static void clearInstance(int instance) {
        for (int k = 0; k < GateBossRules.KINDS; k++) {
            int i = slot(instance, k);
            if (ACTIVE[i] != null && !ACTIVE[i].isRemoved()) ACTIVE[i].discard();
            ACTIVE[i] = null;
            RESPAWN[i] = 0;
        }
    }

    /** Clears an arena's cooldown in the shared Cube (staff, tests). */
    public static void ready(int kind) {
        ready(0, kind);
    }

    public static void ready(int instance, int kind) {
        RESPAWN[slot(instance, kind)] = 0;
    }

    // ---- commands (under /tartaros) ----

    public static LiteralArgumentBuilder<CommandSourceStack> sealsCommand() {
        return Commands.literal("seals")
                .executes(c -> showSeals(c.getSource(), c.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2))
                        .executes(c -> showSeals(c.getSource(), EntityArgument.getPlayer(c, "player"))));
    }

    private static int showSeals(CommandSourceStack src, ServerPlayer p) {
        int s = seals(p);
        src.sendSuccess(() -> Component.literal(p.getGameProfile().getName() + "'s seals: " + GateBossRules.sealsLine(s)), false);
        return Integer.bitCount(s);
    }

    /** Staff: in the copy you stand in, {@code /tartaros boss <gate 1-9>} or {@code boss king} raises one now in its arena,
     *  {@code boss <gate> curse <n>} makes it mark a Curse at once, {@code special} its signature, {@code guards} calls
     *  its Captain and soldiers, {@code boss king alegria|memento} casts a finale
     *  Curse at once; {@code boss reset} clears every fight. */
    private static int raise(CommandSourceStack src, int k) {
        ServerLevel level = src.getServer().getLevel(Tartaros.LEVEL);
        int copy = CubeRunRules.instanceAt(src.getPosition().x);
        BlockPos centre = level == null ? null : centre(level.getServer(), k, copy);
        if (centre == null) return 0;
        if (active(copy, k) != null) active(copy, k).discard();
        var arena = arena(level, k, centre);
        spawn(level, k, centre, arena.size(), arena);
        src.sendSuccess(() -> Component.literal("Raised the " + GateBossRules.title(k) + "."), true);
        return 1;
    }

    private static int curseNow(CommandSourceStack src, int k, int n) {
        var d = active(CubeRunRules.instanceAt(src.getPosition().x), k);
        if (d == null) return 0;
        int t = d.castNow(n - 1);
        src.sendSuccess(() -> Component.literal("The " + GateBossRules.title(k) + " marks " + d.casting().name() + " (" + t + " ticks)."), true);
        return 1;
    }

    private static int signatureNow(CommandSourceStack src, int k) {
        var d = active(CubeRunRules.instanceAt(src.getPosition().x), k);
        if (d == null) return 0;
        int t = d.castSignatureNow();
        src.sendSuccess(() -> Component.literal("The " + GateBossRules.title(k) + " calls " + GateBossRules.signature(k).name() + " (" + t + " ticks)."), true);
        return 1;
    }

    private static int guardsNow(CommandSourceStack src, int k) {
        var d = active(CubeRunRules.instanceAt(src.getPosition().x), k);
        if (d == null || !(d.level() instanceof ServerLevel level)) return 0;
        d.callGuards(level, arena(level, k, d.home()), !d.warded());
        src.sendSuccess(() -> Component.literal("The " + GateBossRules.title(k) + " calls its Captain and soldiers."), true);
        return 1;
    }

    private static int finaleNow(CommandSourceStack src, boolean memento) {
        var d = active(CubeRunRules.instanceAt(src.getPosition().x), GateBossRules.KING);
        if (d == null) return 0;
        int t = d.castFinaleNow(memento);
        src.sendSuccess(() -> Component.literal("The Underworld King casts " + d.casting().name() + " (" + t + " ticks)."), true);
        return 1;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> bossCommand() {
        return Commands.literal("boss").requires(s -> s.hasPermission(2))
                .then(Commands.literal("reset").executes(c -> {
                    reset();
                    c.getSource().sendSuccess(() -> Component.literal("Every gate fight is reset."), true);
                    return 1;
                }))
                .then(Commands.literal("health").then(Commands.argument("percent", IntegerArgumentType.integer(10, 1000)).executes(c -> {
                    var data = Tartaros.Data.get(c.getSource().getServer());
                    data.bossHealth = IntegerArgumentType.getInteger(c, "percent");
                    data.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("Demons and soldiers that rise from now on have "
                            + data.bossHealth + "% health."), true);
                    return data.bossHealth;
                })))
                .then(Commands.argument("gate", IntegerArgumentType.integer(1, GateBossRules.GATES))
                        .then(Commands.literal("special").executes(c ->
                                signatureNow(c.getSource(), GateBossRules.keeperOf(IntegerArgumentType.getInteger(c, "gate")))))
                        .then(Commands.literal("guards").executes(c ->
                                guardsNow(c.getSource(), GateBossRules.keeperOf(IntegerArgumentType.getInteger(c, "gate")))))
                        .then(Commands.literal("curse").then(Commands.argument("n", IntegerArgumentType.integer(1, 4)).executes(c ->
                                curseNow(c.getSource(), GateBossRules.keeperOf(IntegerArgumentType.getInteger(c, "gate")),
                                        IntegerArgumentType.getInteger(c, "n")))))
                        .executes(c -> raise(c.getSource(), GateBossRules.keeperOf(IntegerArgumentType.getInteger(c, "gate")))))
                .then(Commands.literal("king")
                        .then(Commands.literal("special").executes(c -> signatureNow(c.getSource(), GateBossRules.KING)))
                        .then(Commands.literal("guards").executes(c -> guardsNow(c.getSource(), GateBossRules.KING)))
                        .then(Commands.literal("curse").then(Commands.argument("n", IntegerArgumentType.integer(1, 4)).executes(c ->
                                curseNow(c.getSource(), GateBossRules.KING, IntegerArgumentType.getInteger(c, "n")))))
                        .then(Commands.literal("alegria").executes(c -> finaleNow(c.getSource(), false)))
                        .then(Commands.literal("memento").executes(c -> finaleNow(c.getSource(), true)))
                        .executes(c -> raise(c.getSource(), GateBossRules.KING)))
                .then(Commands.literal("clear").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    var p = EntityArgument.getPlayer(c, "player");
                    PlayerStore.INSTANCE.extra(p).remove(SEALS);
                    c.getSource().sendSuccess(() -> Component.literal("Cleared " + p.getGameProfile().getName() + "'s seals."), true);
                    return 1;
                })));
    }
}
