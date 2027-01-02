package com.arcaneguilds.world.spirit;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.progress.Progression;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Step S1.4: the twelve Zodiac Isles. Standing on a sign's shrine on the Gate Plaza carries you to its isle; walking
 * through the isle's gold ring carries you back. Each isle's host sets a trial of its own ({@link StarTrial}, or the
 * isle's {@link StarClimb}); a clear earns the sign's star mark, saved with the player.
 *
 * <p>Server cost: shrine and ring checks every half second per player in the Spirit World; trial checks every other
 * tick, only for players in a trial; particles go only to the player in the trial. Trials and hosts live in memory:
 * a restart ends running trials (marks are saved) and hosts come back when someone is near.
 */
public final class ZodiacIsles {
    private ZodiacIsles() {}

    /** Best times of the games before January 2027 are under "zodiac_best_": other games, so not times to beat here. */
    static final String MARKS = "arcaneguilds.zodiac_marks", BEST = "arcaneguilds.zodiac_time_";
    private static final double SHRINE_REACH = 2.3, RING_REACH = 1.4;
    private static final int TRAVEL_COOLDOWN = 60;

    /** A player's running trial: the game, and where the lawn's middle is. */
    record Trial(int sign, StarTrial game, Vec3 lawn) {
        ZodiacRules.Kind kind() {
            return ZodiacRules.kind(sign);
        }
    }

    private static final Map<UUID, Trial> TRIALS = new HashMap<>();
    private static final Map<UUID, Long> TRAVELLED = new HashMap<>();
    /** The keepers who have told each player their rules, since they joined. */
    private static final Map<UUID, Set<Integer>> TOLD = new HashMap<>();
    private static final Entity[] HOSTS = new Entity[ZodiacHost.ROLES];
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> HOST_TICKET =
            net.minecraft.server.level.TicketType.create("arcaneguilds_zodiac_host",
                    java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong), 100);

    // ---- spots ----

    private static BlockPos spot(MinecraftServer server, String name) {
        return SpiritBuilds.layout(server).spot(name);
    }

    /** A sign's spot on its isle ("arrive", "return", "host", "lawn", "mote0".."mote7"), or null. */
    public static BlockPos isleSpot(MinecraftServer server, int sign, String name) {
        return spot(server, ZodiacRules.IDS.get(sign) + "_" + name);
    }

    public static BlockPos shrine(MinecraftServer server, int sign) {
        return spot(server, "shrine_" + sign);
    }

    // ---- travel ----

    /** Takes a player to a sign's isle, facing in towards its host. */
    public static boolean toIsle(ServerPlayer p, int sign) {
        ServerLevel level = p.server.getLevel(SpiritWorld.LEVEL);
        BlockPos at = isleSpot(p.server, sign, "arrive"), host = isleSpot(p.server, sign, "host");
        if (level == null || at == null || host == null) return false;
        float yaw = yawTowards(at, host);
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, yaw, 0);
        TRAVELLED.put(p.getUUID(), level.getGameTime());
        StarTasks.did(p, StarTaskRules.Type.VISIT, sign);
        level.playSound(null, at, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.2f);
        title(p, "Isle of " + ZodiacRules.sign(sign), ZodiacRules.TITLES.get(sign) + " awaits", ZodiacRules.COLOURS[sign]);
        return true;
    }

    /** Takes a player back to the plaza, just inside the sign's shrine, facing the Celestial Gate. */
    public static boolean toPlaza(ServerPlayer p, int sign) {
        ServerLevel level = p.server.getLevel(SpiritWorld.LEVEL);
        BlockPos s = shrine(p.server, sign);
        if (level == null || s == null) return false;
        double k = 15.0 / 19.0;                        // the shrines stand 19 blocks out; land 4 blocks nearer the centre
        double x = s.getX() * k + .5, z = s.getZ() * k + .5;
        p.teleportTo(level, x, SpiritWorld.ARRIVAL.getY(), z, yawTowards(x, z, 0.5, 0.5), 0);
        TRAVELLED.put(p.getUUID(), level.getGameTime());
        level.playSound(null, BlockPos.containing(x, SpiritWorld.ARRIVAL.getY(), z), SoundEvents.AMETHYST_BLOCK_RESONATE,
                SoundSource.PLAYERS, 1f, .9f);
        return true;
    }

    private static float yawTowards(BlockPos from, BlockPos to) {
        return yawTowards(from.getX(), from.getZ(), to.getX(), to.getZ());
    }

    private static float yawTowards(double fx, double fz, double tx, double tz) {
        return (float) (Mth.atan2(tz - fz, tx - fx) * Mth.RAD_TO_DEG) - 90f;
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        ServerLevel level = server.getLevel(SpiritWorld.LEVEL);
        if (level == null) return;
        long now = level.getGameTime();
        int t = server.getTickCount();
        if (!TRIALS.isEmpty() && t % StarTrial.STEP == 0) {
            for (var e : java.util.List.copyOf(TRIALS.entrySet())) {
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p == null || !SpiritWorld.contains(p)) {
                    TRIALS.remove(e.getKey());
                    continue;
                }
                trialTick(level, p, e.getValue());
            }
        }
        if (t % 10 == 3) {
            for (ServerPlayer p : java.util.List.copyOf(level.players())) {
                if (p.isSpectator()) continue;
                Long last = TRAVELLED.get(p.getUUID());
                if (last != null && now - last < TRAVEL_COOLDOWN) continue;
                travelCheck(p);
            }
        }
        if (t % 40 == 17) hosts(level);
    }

    private static void travelCheck(ServerPlayer p) {
        MinecraftServer server = p.server;
        for (int k = 0; k < 12; k++) {
            BlockPos s = shrine(server, k);
            if (s != null && near(p, s, SHRINE_REACH) && p.getY() >= s.getY() + .2 && p.getY() <= s.getY() + 2.5
                    && !inTrial(p)) {
                toIsle(p, k);
                return;
            }
            BlockPos r = isleSpot(server, k, "return");
            if (r != null && near(p, r, RING_REACH) && Math.abs(p.getY() - r.getY()) < 2) {
                Trial tr = TRIALS.get(p.getUUID());
                if (tr != null) fail(p, tr, "You left the isle. The trial is over.");
                StarClimb.stop(p, null);
                toPlaza(p, k);
                return;
            }
        }
    }

    private static boolean near(ServerPlayer p, BlockPos s, double reach) {
        double dx = p.getX() - (s.getX() + .5), dz = p.getZ() - (s.getZ() + .5);
        return dx * dx + dz * dz <= reach * reach;
    }

    /** Puts each isle's host back if a player is near and it is missing. */
    static void hosts(ServerLevel level) {
        MinecraftServer server = level.getServer();
        for (int k = 0; k < ZodiacHost.ROLES; k++) {
            // the twelve isle keepers, then the Silver Garden's gardener and steward
            BlockPos at = k < 12 ? isleSpot(server, k, "host") : spot(server, k == 12 ? "gardener" : "steward");
            if (at == null) continue;
            Entity have = HOSTS[k];
            boolean someone = false;
            for (ServerPlayer p : level.players())
                if (p.distanceToSqr(at.getX(), at.getY(), at.getZ()) < 64 * 64) someone = true;
            if (!someone) continue;
            // Hold the pavilion's chunk while someone is near (the ticket lapses a few seconds after they go), so
            // the host isn't unloaded on servers with a short view distance.
            level.getChunkSource().addRegionTicket(HOST_TICKET, new net.minecraft.world.level.ChunkPos(at), 1,
                    new net.minecraft.world.level.ChunkPos(at));
            boolean alive = have != null && have.isAlive() && have.level() == level;
            if (alive) continue;
            ZodiacHost host = ModRegistry.ZODIAC_HOST.get().create(level);
            if (host == null) continue;
            host.setSign(k);
            BlockPos arrive = k < 12 ? isleSpot(server, k, "arrive") : spot(server, "garden_arrive");
            float yaw = arrive == null ? 0 : yawTowards(at, arrive);
            host.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, yaw, 0);
            host.setYHeadRot(yaw);
            host.setYBodyRot(yaw);
            if (level.addFreshEntity(host)) HOSTS[k] = host;
        }
    }

    /** The host of a sign, if it is in the world now (for tests and staff). */
    public static Entity host(int sign) {
        Entity e = HOSTS[sign];
        return e != null && e.isAlive() ? e : null;
    }

    // ---- hosts and trials ----

    /** A player right-clicked a host. */
    public static void talk(ServerPlayer p, ZodiacHost host) {
        int k = host.sign();
        Trial tr = TRIALS.get(p.getUUID());
        if (tr != null) {
            p.displayClientMessage(say(k, "Finish the trial you began first."), true);
            return;
        }
        String sid = ZodiacRules.IDS.get(k);
        var extra = PlayerStore.INSTANCE.extra(p);
        // the rules are told once; after that a word is enough
        if (!marks(p).contains(sid) && !TOLD.computeIfAbsent(p.getUUID(), u -> new java.util.HashSet<>()).contains(k)) {
            TOLD.get(p.getUUID()).add(k);
            p.sendSystemMessage(say(k, ZodiacRules.greeting(k) + " Speak to me again to begin."));
            return;
        }
        long best = extra.getLong(BEST + sid);
        p.displayClientMessage(say(k, best > 0 ? "Your best is " + ZodiacRules.time(best) + ". Begin!" : "Begin!"), true);
        start(p, k);
    }

    private static Component say(int sign, String text) {
        return Component.literal(ZodiacRules.TITLES.get(sign) + ": ").withStyle(s -> s.withColor(ZodiacRules.COLOURS[sign]))
                .append(Component.literal(text).withStyle(s -> s.withColor(0xEDE7FF)));
    }

    /** Starts a sign's trial for a player (from the host). A climbing sign's trial is its {@link StarClimb}. */
    public static boolean start(ServerPlayer p, int sign) {
        ServerLevel level = p.server.getLevel(SpiritWorld.LEVEL);
        BlockPos lawn = isleSpot(p.server, sign, "lawn");
        if (level == null || lawn == null || !SpiritWorld.contains(p) || inTrial(p)) return false;
        StarClimb.stop(p, null);
        var kind = ZodiacRules.kind(sign);
        title(p, kind.label, "Isle of " + ZodiacRules.sign(sign) + (kind.ticks > 0 ? " · " + ZodiacRules.seconds(kind.ticks) + " s" : ""),
                ZodiacRules.COLOURS[sign]);
        if (kind == ZodiacRules.Kind.CLIMB) return StarClimb.begin(p, sign);
        Vec3 mid = lawn.getBottomCenter();
        double[][] motes = new double[ZodiacRules.MOTES][];
        for (int i = 0; i < motes.length; i++) {
            BlockPos m = isleSpot(p.server, sign, "mote" + i);
            if (m == null) return false;
            motes[i] = new double[] {m.getX() + .5 - mid.x, m.getZ() + .5 - mid.z};
        }
        if (com.arcaneguilds.magic.TravelModes.activeMode(p) != null) com.arcaneguilds.magic.TravelModes.end(p, false);
        // the games are played on the lawn: step onto it, facing away from the keeper
        p.teleportTo(level, mid.x, mid.y, mid.z, p.getYRot(), 0);
        TRIALS.put(p.getUUID(), new Trial(sign, StarTrial.of(kind, motes, level.getRandom().nextLong()), mid));
        level.playSound(null, lawn, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, .8f, 1.4f);
        return true;
    }

    /** Whether a player is in a keeper's game (a climb is not one). */
    public static boolean inTrial(ServerPlayer p) {
        return TRIALS.containsKey(p.getUUID());
    }

    /** The running trial's sign for a player, or -1. */
    public static int trialSign(ServerPlayer p) {
        Trial tr = TRIALS.get(p.getUUID());
        if (tr != null) return tr.sign;
        int climb = StarClimb.sign(p);
        return climb >= 0 && ZodiacRules.kind(climb) == ZodiacRules.Kind.CLIMB ? climb : -1;
    }

    private static void trialTick(ServerLevel level, ServerPlayer p, Trial tr) {
        if (p.getAbilities().flying || p.isFallFlying() || p.isPassenger()) {
            fail(p, tr, "The trial is done on foot.");
            return;
        }
        Vec3 look = p.getLookAngle(), at = p.position().subtract(tr.lawn);
        var state = tr.game.tick(new StarTrial.Mage(at.x, at.y, at.z, p.onGround(), p.isSprinting(), look.x, look.y, look.z), new Lights(level, p, tr));
        switch (state) {
            case CLEAR -> {
                TRIALS.remove(p.getUUID());
                cleared(p, tr.sign, tr.game.ticks(), true);
            }
            case FAILED -> fail(p, tr, tr.game.why());
            case RUNNING -> {
                if (tr.game.ticks() % 4 == 0) p.displayClientMessage(Component.literal(tr.game.progress())
                        .withStyle(s -> s.withColor(ZodiacRules.COLOURS[tr.sign])), true);
            }
        }
    }

    /** Shows a trial to its player alone: lights as particles, cues as sounds. */
    private record Lights(ServerLevel level, ServerPlayer p, Trial tr) implements StarTrial.Stage {
        @Override
        public void light(StarTrial.Light kind, double x, double y, double z) {
            boolean burst = kind == StarTrial.Light.BURST;
            if (!burst && tr.game.ticks() % 4 != 0) return;            // dust lives long enough to look steady
            net.minecraft.core.particles.ParticleOptions what = switch (kind) {
                case STAR -> dust(0xFFE38A, 1.5f);
                case SIGN -> dust(ZodiacRules.COLOURS[tr.sign], 1.1f);
                case FAINT -> dust(0x8A86B8, .7f);
                case WARN -> dust(0xFF9A4A, 1.2f);
                case WATER -> dust(0x58C8FF, 1.2f);
                case BURST -> ParticleTypes.FIREWORK;
            };
            level.sendParticles(p, what, true, tr.lawn.x + x, tr.lawn.y + y, tr.lawn.z + z, burst ? 20 : 1, burst ? .3 : 0, burst ? .3 : 0, burst ? .3 : 0, burst ? .1 : 0);
        }

        @Override
        public void cue(StarTrial.Cue cue, double x, double y, double z, float pitch) {
            var sound = switch (cue) {
                case CHIME -> SoundEvents.NOTE_BLOCK_CHIME.value();
                case WARN -> SoundEvents.AMETHYST_BLOCK_RESONATE;
                case HIT -> SoundEvents.FIREWORK_ROCKET_BLAST;
                case MISS -> SoundEvents.NOTE_BLOCK_BASS.value();
            };
            level.playSound(null, BlockPos.containing(tr.lawn.add(x, y, z)), sound, SoundSource.PLAYERS, 1f, pitch);
        }

        @Override
        public void shove(double x, double z) {
            Vec3 away = new Vec3(x, 0, z);
            away = away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize();
            p.setDeltaMovement(away.x * .35, .3, away.z * .35);
            p.hurtMarked = true;
        }
    }

    private static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), size);
    }

    /** A sign's trial is cleared: its mark and XP the first time, and the best time. {@code show}: put up the title. */
    static void cleared(ServerPlayer p, int k, long took, boolean show) {
        String sid = ZodiacRules.IDS.get(k);
        var extra = PlayerStore.INSTANCE.extra(p);
        long best = extra.getLong(BEST + sid);
        // games that always last the same have no time to beat
        boolean timed = ZodiacRules.kind(k) != ZodiacRules.Kind.VIGIL && ZodiacRules.kind(k) != ZodiacRules.Kind.SCALES;
        boolean record = timed && (best <= 0 || took < best);
        if (record) extra.putLong(BEST + sid, took);
        Set<String> marks = marks(p);
        boolean first = marks.add(sid);
        StarTasks.did(p, StarTaskRules.Type.TRIAL, k);
        if (record && show) StarTasks.did(p, StarTaskRules.Type.BETTER, k);
        ServerLevel level = p.serverLevel();
        level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .9f, 1.1f);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 40, .5, .8, .5, .3);
        if (first) {
            extra.putString(MARKS, ZodiacRules.formatMarks(marks));
            Progression.addXp(p, ZodiacRules.MARK_XP);
            title(p, "Star Mark of " + ZodiacRules.sign(k), marks.size() + " of 12 · " + ZodiacRules.time(took),
                    ZodiacRules.COLOURS[k]);
            p.sendSystemMessage(say(k, "Well done. This sign's mark is yours. " + ZodiacRules.marksLine(marks)));
            com.arcaneguilds.core.launch.Firsts.claim(p, "star_mark", "mage to earn a Star Mark");
            if (marks.size() == 12)
                com.arcaneguilds.core.launch.Firsts.claim(p, "star_marks_all", "mage to carry all twelve Star Marks");
            if (marks.size() == 12)
                p.sendSystemMessage(Component.literal("You carry all twelve star marks.").withStyle(s -> s.withColor(0xFFE38A)));
        } else if (show) {
            title(p, ZodiacRules.kind(k).label + " cleared", ZodiacRules.time(took) + (record ? " · new best" : ""), ZodiacRules.COLOURS[k]);
        }
    }

    private static void fail(ServerPlayer p, Trial tr, String why) {
        TRIALS.remove(p.getUUID());
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, .8f, 1.2f);
        p.displayClientMessage(say(tr.sign, why + " Speak to me to try again."), true);
    }

    /** Ends a player's trial without a result (they fell, left, or quit). */
    public static void abandon(ServerPlayer p, String why) {
        Trial tr = TRIALS.get(p.getUUID());
        if (tr != null) fail(p, tr, why);
        StarClimb.stop(p, why);
    }

    /** Where a falling player should be set down: their isle's arrival point if they were on or near an isle. */
    public static BlockPos rescueSpot(ServerPlayer p) {
        Trial tr = TRIALS.get(p.getUUID());
        int best = tr == null ? -1 : tr.sign;
        if (best < 0) {
            double bestD = 40 * 40;
            for (int k = 0; k < 12; k++) {
                BlockPos h = isleSpot(p.server, k, "host");
                if (h == null) continue;
                double dx = p.getX() - h.getX(), dz = p.getZ() - h.getZ(), d = dx * dx + dz * dz;
                if (d < bestD) {
                    bestD = d;
                    best = k;
                }
            }
        }
        if (tr != null) fail(p, tr, "You fell from the isle.");
        return best < 0 ? null : isleSpot(p.server, best, "arrive");
    }

    // ---- marks ----

    public static Set<String> marks(ServerPlayer p) {
        return ZodiacRules.parseMarks(PlayerStore.INSTANCE.extra(p).getString(MARKS));
    }

    /** Hands over a sign's mark without its trial, for the test bots. */
    public static void award(ServerPlayer p, int sign) {
        Set<String> marks = marks(p);
        marks.add(ZodiacRules.IDS.get(sign));
        PlayerStore.INSTANCE.extra(p).putString(MARKS, ZodiacRules.formatMarks(marks));
    }

    /** True if the player has cleared this sign's trial at least once. Star Dress (Phase 4) asks this. */
    public static boolean hasMark(ServerPlayer p, int sign) {
        return marks(p).contains(ZodiacRules.IDS.get(sign));
    }

    static void title(ServerPlayer p, String title, String sub, int colour) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 15));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title).withStyle(s -> s.withColor(colour))));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
    }

    // ---- lifecycle ----

    public static void forget(ServerPlayer p) {
        TRIALS.remove(p.getUUID());
        TRAVELLED.remove(p.getUUID());
        TOLD.remove(p.getUUID());
        StarClimb.forget(p);
    }

    public static void reset() {
        TRIALS.clear();
        TRAVELLED.clear();
        TOLD.clear();
        StarClimb.reset();
        java.util.Arrays.fill(HOSTS, null);
    }

    // ---- commands: under /spiritworld ----

    static LiteralArgumentBuilder<CommandSourceStack> isleCommand() {
        return Commands.literal("isle").requires(s -> s.hasPermission(2))
                .then(Commands.argument("sign", StringArgumentType.word())
                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(ZodiacRules.IDS, b))
                        .executes(c -> isle(c.getSource(), StringArgumentType.getString(c, "sign"), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player()).executes(c -> isle(c.getSource(),
                                StringArgumentType.getString(c, "sign"), EntityArgument.getPlayer(c, "player")))));
    }

    private static int isle(CommandSourceStack src, String id, ServerPlayer p) {
        int k = ZodiacRules.index(id);
        if (k < 0) {
            src.sendFailure(Component.literal("No such isle. Try one of: " + String.join(", ", ZodiacRules.IDS)));
            return 0;
        }
        if (!SpiritWorld.contains(p)) SpiritWorld.enter(p);
        return toIsle(p, k) ? 1 : 0;
    }

    static final String LINEUP = "arcaneguilds.host_lineup";

    /**
     * Staff: {@code /spiritworld hosts lineup <first> <count> [distance]} stands hosts in a row in front of you, facing
     * you, still (no AI), to look at them; {@code hosts clear} sends them away. They are never saved.
     */
    static LiteralArgumentBuilder<CommandSourceStack> hostsCommand() {
        return Commands.literal("hosts").requires(s -> s.hasPermission(2))
                .then(Commands.literal("clear").executes(c -> clearLineup(c.getSource().getLevel())))
                .then(Commands.literal("lineup").then(Commands.argument("first", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, ZodiacHost.ROLES - 1))
                        .then(Commands.argument("count", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, ZodiacHost.ROLES))
                                .executes(c -> lineup(c.getSource(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "first"),
                                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "count"), 7))
                                .then(Commands.argument("distance", com.mojang.brigadier.arguments.IntegerArgumentType.integer(2, 32))
                                        .executes(c -> lineup(c.getSource(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "first"),
                                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "count"),
                                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "distance")))))));
    }

    private static int clearLineup(ServerLevel level) {
        int n = 0;
        for (var e : level.getAllEntities())
            if (e instanceof ZodiacHost h && h.getTags().contains(LINEUP)) {
                h.discard();
                n++;
            }
        return n;
    }

    private static int lineup(CommandSourceStack src, int first, int count, int distance) {
        ServerLevel level = src.getLevel();
        clearLineup(level);
        var at = src.getPosition();
        double yaw = Math.toRadians(src.getRotation().y);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -fz, rz = fx;
        double cx = at.x + fx * distance, cz = at.z + fz * distance;
        int n = Math.min(count, ZodiacHost.ROLES - first);
        double gap = 2.6;
        float face = src.getRotation().y + 180f;
        for (int i = 0; i < n; i++) {
            ZodiacHost host = ModRegistry.ZODIAC_HOST.get().create(level);
            if (host == null) return i;
            host.setSign(first + i);
            host.setNoAi(true);
            host.addTag(LINEUP);
            double off = (i - (n - 1) / 2.0) * gap;
            var ground = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                    BlockPos.containing(cx + rx * off, at.y, cz + rz * off));
            double y = ground.getY() <= at.y + 4 ? ground.getY() : Math.floor(at.y);
            host.moveTo(cx + rx * off, y, cz + rz * off, face, 0);
            host.setYHeadRot(face);
            host.setYBodyRot(face);
            level.addFreshEntity(host);
        }
        src.sendSuccess(() -> Component.literal("Lined up " + n + " host(s)."), false);
        return n;
    }

    static LiteralArgumentBuilder<CommandSourceStack> marksCommand() {
        return Commands.literal("marks")
                .executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    p.sendSystemMessage(Component.literal(ZodiacRules.marksLine(marks(p))));
                    return marks(p).size();
                })
                .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2)).executes(c -> {
                    var p = EntityArgument.getPlayer(c, "player");
                    String line = p.getGameProfile().getName() + ": " + ZodiacRules.marksLine(marks(p));
                    c.getSource().sendSuccess(() -> Component.literal(line), false);
                    return marks(p).size();
                }));
    }

    static LiteralArgumentBuilder<CommandSourceStack> trialCommand() {
        return Commands.literal("trial").then(Commands.literal("abandon").executes(c -> {
            var p = c.getSource().getPlayerOrException();
            if (!inTrial(p) && !StarClimb.running(p)) {
                p.sendSystemMessage(Component.literal("You are not in a trial."));
                return 0;
            }
            abandon(p, "You set the trial aside.");
            return 1;
        }));
    }
}
