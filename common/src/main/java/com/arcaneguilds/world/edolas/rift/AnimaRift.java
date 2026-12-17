package com.arcaneguilds.world.edolas.rift;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.world.edolas.AnimaGate;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/**
 * E4.3: the launch event. Staff mark the Fairy Tail guild building ({@code /edolas rift region <from> <to>}) and
 * schedule the rift ({@code /edolas rift schedule <minutes>}, default 10). The sky over the building greens, the
 * server is warned and counted down ({@link RiftRules#announce}), and at T-0 everyone inside the building is lifted
 * into the vortex and moved through to the Edolas arrival point (Hollow Woods) through {@link AnimaGate#enter}.
 * Each of them gets the Gate questline completed and one X-Ball, once. {@code rehearse <minutes>} runs it all with
 * no rewards; {@code now} skips the countdown; {@code cancel} calls it off. The schedule survives a restart.
 */
public final class AnimaRift {
    private static final Logger LOG = LoggerFactory.getLogger("ArcaneGuilds");
    public static final String FX_PHASE = "anima_rift";
    /** Set on a player once they've gone through a real (not rehearsal) rift and been rewarded. */
    public static final String PASSED = "arcaneguilds.anima_rift_passed";
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.55f, 0.95f, 0.35f), 2.0f);

    /** Players lifted at T-0, waiting to go through, and the tick they were lifted. */
    private static final Deque<UUID> queue = new ArrayDeque<>();
    private static long liftedAt = -1;
    private static boolean queueRehearsal;
    private static int movedThisRun;

    private AnimaRift() {}

    public static void reset() {
        queue.clear();
        liftedAt = -1;
        movedThisRun = 0;
    }

    public static boolean inRegion(RiftData d, ServerPlayer p) {
        return d.hasRegion() && p.level().dimension() == d.dimension
                && RiftRules.inBox(d.from.getX(), d.from.getY(), d.from.getZ(), d.to.getX(), d.to.getY(), d.to.getZ(),
                p.getX(), p.getY(), p.getZ());
    }

    // ---- the clock ----

    public static void tick(MinecraftServer server) {
        var d = RiftData.get(server);
        if (!queue.isEmpty()) moveThrough(server);
        if (d.opensAt < 0 || !d.hasRegion()) return;
        ServerLevel level = server.getLevel(d.dimension);
        if (level == null) return;
        long left = d.opensAt - server.overworld().getGameTime();
        if (left > RiftRules.WARN_TICKS) return;
        String say = RiftRules.announce(left);
        if (say != null) broadcast(server, say, left);
        if (server.getTickCount() % 40 == 0 || left == 0) sky(level, d, RiftRules.sky(left));
        if (left <= 20 * 60 && server.getTickCount() % 5 == 0) vortex(level, d, left);
        if (left <= 0) open(level, d);
    }

    private static void broadcast(MinecraftServer server, String text, long left) {
        boolean count = left > 0 && left <= 20 * 10;
        var msg = Component.literal(count ? text + "..." : text).withStyle(left == 0 ? ChatFormatting.GREEN : ChatFormatting.DARK_GREEN);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (count) p.displayClientMessage(msg, true);
            else p.sendSystemMessage(msg);
        }
        if (!count) LOG.info("[Rift] {}", text);
    }

    /** Tints the sky for everyone near the building ({@code strength} 0 clears it). */
    static void sky(ServerLevel level, RiftData d, float strength) {
        var c = d.centre();
        double r2 = (double) RiftRules.SKY_REACH * RiftRules.SKY_REACH;
        for (ServerPlayer p : level.players()) {
            if (strength > 0 && p.distanceToSqr(c.getX(), p.getY(), c.getZ()) > r2) continue;
            var t = new CompoundTag();
            t.putString("phase", FX_PHASE);
            t.putFloat("strength", strength);
            t.putInt("ticks", 80);
            ModNetwork.sendEffect(p, t);
        }
    }

    /** The swirl above the roof, widening as T-0 nears. */
    private static void vortex(ServerLevel level, RiftData d, long left) {
        var c = d.centre();
        double radius = 3 + 9 * (1 - Math.max(0, left) / (20.0 * 60));
        long t = level.getGameTime();
        for (int i = 0; i < 12; i++) {
            double a = t * 0.15 + i * Math.PI / 6;
            double y = c.getY() + 12 + Math.sin(t * 0.05 + i) * 1.5;
            level.sendParticles(GREEN, c.getX() + 0.5 + Math.cos(a) * radius, y, c.getZ() + 0.5 + Math.sin(a) * radius, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.PORTAL, c.getX() + 0.5 + Math.cos(a) * radius * 0.6, y - 1, c.getZ() + 0.5 + Math.sin(a) * radius * 0.6,
                    2, 0.2, 0.2, 0.2, 0.3);
        }
        if (left % 40 == 0) level.playSound(null, c.getX(), c.getY() + 10, c.getZ(), SoundEvents.PORTAL_AMBIENT, SoundSource.AMBIENT, 4f, 0.6f);
    }

    // ---- T-0 ----

    /** Opens the rift now: lifts everyone in the region and queues them to go through. Public for tests and staff. */
    public static int open(ServerLevel level, RiftData d) {
        int lifted = 0;
        queueRehearsal = d.rehearsal;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || !inRegion(d, p) || queue.contains(p.getUUID())) continue;
            p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, RiftRules.LIFT_TICKS, 1, false, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, RiftRules.LIFT_TICKS + 40, 0, false, false, false));
            queue.add(p.getUUID());
            lifted++;
        }
        liftedAt = level.getServer().getTickCount();
        movedThisRun = 0;
        var c = d.centre();
        level.playSound(null, c.getX(), c.getY() + 10, c.getZ(), SoundEvents.END_PORTAL_SPAWN, SoundSource.AMBIENT, 4f, 0.8f);
        d.opensAt = -1;
        d.runs++;
        d.setDirty();
        sky(level, d, 0);
        LOG.info("[Rift] opened{}: {} player(s) in the guild hall lifted", d.rehearsal ? " (rehearsal)" : "", lifted);
        return lifted;
    }

    /** Sends the lifted players through a few at a time once the lift is over. */
    static void moveThrough(MinecraftServer server) {
        if (server.getTickCount() - liftedAt < RiftRules.LIFT_TICKS) return;
        double mspt = server.getAverageTickTimeNanos() / 1e6;
        int n = RiftRules.perTick(mspt, server.getTickCount());
        for (int i = 0; i < n && !queue.isEmpty(); i++) {
            ServerPlayer p = server.getPlayerList().getPlayer(queue.poll());
            if (p == null || !p.isAlive()) continue;
            through(p, queueRehearsal);
            movedThisRun++;
        }
        if (queue.isEmpty()) LOG.info("[Rift] closed: {} player(s) moved through (last tick {} ms)", movedThisRun, String.format("%.1f", mspt));
    }

    /** One player through the rift, rewarded once unless it's a rehearsal. Public for tests. */
    public static boolean through(ServerPlayer p, boolean rehearsal) {
        if (!AnimaGate.enter(p)) return false;
        var extra = PlayerStore.INSTANCE.extra(p);
        if (rehearsal || extra.getBoolean(PASSED)) return true;
        extra.putBoolean(PASSED, true);
        extra.putBoolean(AnimaGate.UNLOCKED, true);  // the Gate questline, completed
        var ball = new ItemStack(ModRegistry.X_BALL.get());
        if (!p.getInventory().add(ball)) p.drop(ball, false);
        p.sendSystemMessage(Component.literal("The rift spits you out in Hollow Woods. The Anima Gate will open for you from now on, "
                + "and a stray X-Ball rolls to your feet.").withStyle(ChatFormatting.GREEN));
        return true;
    }

    public static int queued() {
        return queue.size();
    }

    // ---- staff ----

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("rift")
                .then(Commands.literal("region").then(Commands.argument("from", BlockPosArgument.blockPos())
                        .then(Commands.argument("to", BlockPosArgument.blockPos()).executes(c -> {
                            var d = RiftData.get(c.getSource().getServer());
                            d.dimension = c.getSource().getLevel().dimension();
                            d.from = BlockPosArgument.getBlockPos(c, "from");
                            d.to = BlockPosArgument.getBlockPos(c, "to");
                            d.setDirty();
                            c.getSource().sendSuccess(() -> Component.literal("The rift will take everyone between " + d.from.toShortString()
                                    + " and " + d.to.toShortString() + " in " + d.dimension.location()), true);
                            return 1;
                        }))))
                .then(Commands.literal("schedule").executes(c -> schedule(c.getSource(), 10, false))
                        .then(Commands.argument("minutes", IntegerArgumentType.integer(0, 24 * 60))
                                .executes(c -> schedule(c.getSource(), IntegerArgumentType.getInteger(c, "minutes"), false))))
                .then(Commands.literal("rehearse").executes(c -> schedule(c.getSource(), 1, true))
                        .then(Commands.argument("minutes", IntegerArgumentType.integer(0, 24 * 60))
                                .executes(c -> schedule(c.getSource(), IntegerArgumentType.getInteger(c, "minutes"), true))))
                .then(Commands.literal("now").executes(c -> {
                    var d = RiftData.get(c.getSource().getServer());
                    if (!d.hasRegion()) return noRegion(c.getSource());
                    var level = c.getSource().getServer().getLevel(d.dimension);
                    if (level == null) return 0;
                    int n = open(level, d);
                    c.getSource().sendSuccess(() -> Component.literal("The rift opens now: " + n + " player(s) lifted"), true);
                    return 1;
                }))
                .then(Commands.literal("cancel").executes(c -> {
                    var d = RiftData.get(c.getSource().getServer());
                    d.opensAt = -1;
                    d.setDirty();
                    var level = d.dimension == null ? null : c.getSource().getServer().getLevel(d.dimension);
                    if (level != null && d.hasRegion()) sky(level, d, 0);
                    broadcast(c.getSource().getServer(), "The green fades from the sky. The rift has closed before it opened.", 1000);
                    return 1;
                }))
                .then(Commands.literal("status").executes(c -> {
                    var server = c.getSource().getServer();
                    var d = RiftData.get(server);
                    String region = d.hasRegion() ? d.from.toShortString() + " to " + d.to.toShortString() + " in " + d.dimension.location() : "not set";
                    String when = d.opensAt < 0 ? "not scheduled" : "opens in " + Math.max(0, d.opensAt - server.overworld().getGameTime()) / 20
                            + " s" + (d.rehearsal ? " (rehearsal)" : "");
                    int inside = 0;
                    for (ServerPlayer p : server.getPlayerList().getPlayers()) if (inRegion(d, p)) inside++;
                    String line = "Rift region " + region + "; " + when + "; " + inside + " player(s) inside now; run " + d.runs + "x"
                            + (queue.isEmpty() ? "" : "; " + queue.size() + " still to go through");
                    c.getSource().sendSuccess(() -> Component.literal(line), false);
                    return 1;
                }));
    }

    private static int schedule(CommandSourceStack src, int minutes, boolean rehearsal) {
        var server = src.getServer();
        var d = RiftData.get(server);
        if (!d.hasRegion()) return noRegion(src);
        d.opensAt = server.overworld().getGameTime() + minutes * 20L * 60;
        d.rehearsal = rehearsal;
        d.setDirty();
        src.sendSuccess(() -> Component.literal((rehearsal ? "Rehearsal: the" : "The") + " Anima rift opens in " + minutes + " minute(s)"), true);
        return 1;
    }

    private static int noRegion(CommandSourceStack src) {
        src.sendFailure(Component.literal("Mark the guild building first: /edolas rift region <from> <to>"));
        return 0;
    }

    static List<UUID> queueCopy() {
        return new ArrayList<>(queue);
    }
}
