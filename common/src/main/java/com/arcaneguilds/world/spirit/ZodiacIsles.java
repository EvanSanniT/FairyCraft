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
 * through the isle's gold ring carries you back. Each isle's host sets a trial (see {@link ZodiacRules.Kind}); a clear
 * earns the sign's star mark, saved with the player.
 *
 * <p>Server cost: shrine and ring checks every half second per player in the Spirit World; trial checks every other
 * tick, only for players in a trial; particles go only to the player in the trial. Trials and hosts live in memory:
 * a restart ends running trials (marks are saved) and hosts come back when someone is near.
 */
public final class ZodiacIsles {
    private ZodiacIsles() {}

    static final String MARKS = "arcaneguilds.zodiac_marks", BEST = "arcaneguilds.zodiac_best_";
    private static final double SHRINE_REACH = 2.3, RING_REACH = 1.4;
    private static final int TRAVEL_COOLDOWN = 60;

    /** A player's running trial. */
    static final class Trial {
        final int sign;
        final ZodiacRules.Kind kind;
        final long start;
        final boolean[] got = new boolean[ZodiacRules.MOTES];
        int gathered, hits;
        long nextStrike;
        Vec3 strike;
        long strikeLands;

        Trial(int sign, long start) {
            this.sign = sign;
            this.kind = ZodiacRules.kind(sign);
            this.start = start;
            this.nextStrike = start + 40;
        }
    }

    private static final Map<UUID, Trial> TRIALS = new HashMap<>();
    private static final Map<UUID, Long> TRAVELLED = new HashMap<>();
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
        if (!TRIALS.isEmpty() && t % 2 == 0) {
            for (var e : java.util.List.copyOf(TRIALS.entrySet())) {
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p == null || !SpiritWorld.contains(p)) {
                    TRIALS.remove(e.getKey());
                    continue;
                }
                trialTick(level, p, e.getValue(), now);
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
                    && !TRIALS.containsKey(p.getUUID())) {
                toIsle(p, k);
                return;
            }
            BlockPos r = isleSpot(server, k, "return");
            if (r != null && near(p, r, RING_REACH) && Math.abs(p.getY() - r.getY()) < 2) {
                Trial tr = TRIALS.get(p.getUUID());
                if (tr != null) fail(p, tr, "You left the isle. The trial is over.");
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
            p.sendSystemMessage(say(k, tr.sign == k ? "Your trial is under way. " + progress(p, tr) : "Finish the trial you began first."));
            return;
        }
        var marks = marks(p);
        p.sendSystemMessage(say(k, ZodiacRules.greeting(k)));
        String sid = ZodiacRules.IDS.get(k);
        if (marks.contains(sid)) {
            long best = PlayerStore.INSTANCE.extra(p).getLong(BEST + sid);
            p.sendSystemMessage(Component.literal("You already carry this sign's mark"
                    + (best > 0 ? " (best " + ZodiacRules.time(best) + ")" : "") + ". Run it again to beat your time.")
                    .withStyle(s -> s.withColor(0xBFB8E0)));
        }
        start(p, k);
    }

    private static Component say(int sign, String text) {
        return Component.literal(ZodiacRules.TITLES.get(sign) + ": ").withStyle(s -> s.withColor(ZodiacRules.COLOURS[sign]))
                .append(Component.literal(text).withStyle(s -> s.withColor(0xEDE7FF)));
    }

    /** Starts a sign's trial for a player (from the host, or a staff command). */
    public static boolean start(ServerPlayer p, int sign) {
        ServerLevel level = p.server.getLevel(SpiritWorld.LEVEL);
        if (level == null || !SpiritWorld.contains(p) || TRIALS.containsKey(p.getUUID())) return false;
        Trial tr = new Trial(sign, level.getGameTime());
        TRIALS.put(p.getUUID(), tr);
        title(p, tr.kind.label, "Isle of " + ZodiacRules.sign(sign) + " · " + ZodiacRules.seconds(tr.kind.ticks) + " s",
                ZodiacRules.COLOURS[sign]);
        level.playSound(null, p.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, .8f, 1.4f);
        return true;
    }

    /** The running trial's sign for a player, or -1. */
    public static int trialSign(ServerPlayer p) {
        Trial tr = TRIALS.get(p.getUUID());
        return tr == null ? -1 : tr.sign;
    }

    private static String progress(ServerPlayer p, Trial tr) {
        return switch (tr.kind) {
            case CHASE, PATH -> "Stars: " + tr.gathered + " of " + ZodiacRules.MOTES + ".";
            case VIGIL -> "Hits: " + tr.hits + " of " + (ZodiacRules.MAX_HITS + 1) + ".";
        };
    }

    private static void trialTick(ServerLevel level, ServerPlayer p, Trial tr, long now) {
        long left = tr.start + tr.kind.ticks - now;
        if (tr.kind == ZodiacRules.Kind.VIGIL) {
            vigil(level, p, tr, now);
            if (!TRIALS.containsKey(p.getUUID())) return;
            if (left <= 0) {
                succeed(p, tr, now);
                return;
            }
        } else {
            gather(level, p, tr, now);
            if (!TRIALS.containsKey(p.getUUID())) return;
            if (left <= 0) {
                fail(p, tr, "Time is up. " + progress(p, tr));
                return;
            }
        }
        if (now % 20 == 0)
            p.displayClientMessage(Component.literal(tr.kind.label + " · " + progress(p, tr) + " · "
                    + ZodiacRules.seconds((int) left) + " s").withStyle(s -> s.withColor(ZodiacRules.COLOURS[tr.sign])), true);
    }

    private static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), size);
    }

    private static void gather(ServerLevel level, ServerPlayer p, Trial tr, long now) {
        MinecraftServer server = p.server;
        int next = -1;
        for (int i = 0; i < ZodiacRules.MOTES; i++)
            if (!tr.got[i]) {
                next = i;
                break;
            }
        for (int i = 0; i < ZodiacRules.MOTES; i++) {
            if (tr.got[i]) continue;
            boolean live = tr.kind == ZodiacRules.Kind.CHASE || i == next;
            BlockPos m = isleSpot(server, tr.sign, "mote" + i);
            if (m == null) continue;
            double x = m.getX() + .5, y = m.getY() + .6, z = m.getZ() + .5;
            if (live && ZodiacRules.gathers(p.getX() - x, p.getY() + .9 - y, p.getZ() - z)) {
                tr.got[i] = true;
                tr.gathered++;
                level.sendParticles(p, ParticleTypes.FIREWORK, true, x, y, z, 14, .2, .2, .2, .08);
                level.playSound(null, m, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f,
                        .8f + .1f * tr.gathered);
                if (tr.gathered >= ZodiacRules.MOTES) {
                    succeed(p, tr, now);
                    return;
                }
                continue;
            }
            if (now % 6 == 0) {
                if (live) {
                    level.sendParticles(p, dust(0xFFE38A, 1.3f), true, x, y, z, 5, .18, .18, .18, 0);
                    level.sendParticles(p, ParticleTypes.END_ROD, true, x, y, z, 1, .1, .1, .1, .01);
                } else if (tr.kind == ZodiacRules.Kind.PATH && i == nextAfter(tr, next)) {
                    level.sendParticles(p, dust(ZodiacRules.COLOURS[tr.sign], .7f), true, x, y, z, 2, .1, .1, .1, 0);
                }
            }
        }
    }

    private static int nextAfter(Trial tr, int next) {
        for (int i = next + 1; i < ZodiacRules.MOTES; i++) if (!tr.got[i]) return i;
        return -1;
    }

    private static void vigil(ServerLevel level, ServerPlayer p, Trial tr, long now) {
        BlockPos lawn = isleSpot(p.server, tr.sign, "lawn");
        if (lawn == null) return;
        double lx = lawn.getX() + .5, lz = lawn.getZ() + .5, ly = lawn.getY();
        if (!ZodiacRules.onLawn(p.getX() - lx, p.getZ() - lz) || Math.abs(p.getY() - ly) > 4) {
            fail(p, tr, "You left the lawn. The vigil is broken.");
            return;
        }
        if (tr.strike == null && now >= tr.nextStrike) {
            var r = level.getRandom();
            double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * 1.4;
            double sx = p.getX() + Math.cos(a) * d, sz = p.getZ() + Math.sin(a) * d;
            double cx = sx - lx, cz = sz - lz, rr = Math.hypot(cx, cz), max = ZodiacRules.LAWN_RADIUS - 1;
            if (rr > max) {
                sx = lx + cx / rr * max;
                sz = lz + cz / rr * max;
            }
            tr.strike = new Vec3(sx, ly, sz);
            tr.strikeLands = now + ZodiacRules.STRIKE_DELAY;
            level.playSound(null, BlockPos.containing(sx, ly, sz), SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.PLAYERS, 1f, .6f);
        }
        if (tr.strike == null) return;
        Vec3 s = tr.strike;
        if (now < tr.strikeLands) {
            if (now % 4 == 0) {
                double rad = ZodiacRules.STRIKE_RADIUS;
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8;
                    level.sendParticles(p, dust(0xFFD36A, 1f), true, s.x + Math.cos(a) * rad, s.y + .15, s.z + Math.sin(a) * rad, 1, 0, 0, 0, 0);
                }
                double fall = (tr.strikeLands - now) * .6;
                level.sendParticles(p, ParticleTypes.END_ROD, true, s.x, s.y + fall, s.z, 2, .05, .1, .05, 0);
            }
            return;
        }
        level.sendParticles(p, ParticleTypes.FIREWORK, true, s.x, s.y + .3, s.z, 24, .5, .1, .5, .12);
        level.playSound(null, BlockPos.containing(s), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, .9f, 1.3f);
        if (ZodiacRules.struck(p.getX() - s.x, p.getZ() - s.z)) {
            tr.hits++;
            // knocked a little away from the strike; no damage, the Spirit World is a place of peace
            Vec3 away = new Vec3(p.getX() - s.x, 0, p.getZ() - s.z);
            away = away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize();
            p.setDeltaMovement(away.x * .5, .35, away.z * .5);
            p.hurtMarked = true;
            if (tr.hits > ZodiacRules.MAX_HITS) {
                tr.strike = null;
                fail(p, tr, "Struck three times. The vigil is broken.");
                return;
            }
            p.displayClientMessage(Component.literal("Struck! " + tr.hits + " of " + (ZodiacRules.MAX_HITS + 1))
                    .withStyle(st -> st.withColor(0xFF8A6A)), true);
        }
        tr.strike = null;
        tr.nextStrike = now + ZodiacRules.STRIKE_EVERY;
    }

    private static void succeed(ServerPlayer p, Trial tr, long now) {
        TRIALS.remove(p.getUUID());
        int k = tr.sign;
        String sid = ZodiacRules.IDS.get(k);
        long took = now - tr.start;
        var extra = PlayerStore.INSTANCE.extra(p);
        long best = extra.getLong(BEST + sid);
        boolean record = best <= 0 || took < best;
        if (record) extra.putLong(BEST + sid, took);
        Set<String> marks = marks(p);
        boolean first = marks.add(sid);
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
        } else {
            title(p, tr.kind.label + " cleared", ZodiacRules.time(took) + (record ? " · new best" : ""), ZodiacRules.COLOURS[k]);
        }
    }

    private static void fail(ServerPlayer p, Trial tr, String why) {
        TRIALS.remove(p.getUUID());
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, .8f, 1.2f);
        p.sendSystemMessage(say(tr.sign, why + " Speak to me to try again."));
    }

    /** Ends a player's trial without a result (they fell, left, or quit). */
    public static void abandon(ServerPlayer p, String why) {
        Trial tr = TRIALS.get(p.getUUID());
        if (tr != null) fail(p, tr, why);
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

    private static void title(ServerPlayer p, String title, String sub, int colour) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 15));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title).withStyle(s -> s.withColor(colour))));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
    }

    // ---- lifecycle ----

    public static void forget(ServerPlayer p) {
        TRIALS.remove(p.getUUID());
        TRAVELLED.remove(p.getUUID());
    }

    public static void reset() {
        TRIALS.clear();
        TRAVELLED.clear();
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
            if (!TRIALS.containsKey(p.getUUID())) {
                p.sendSystemMessage(Component.literal("You are not in a trial."));
                return 0;
            }
            abandon(p, "You set the trial aside.");
            return 1;
        }));
    }
}
