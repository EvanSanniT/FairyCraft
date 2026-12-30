package com.arcaneguilds.world.edolas.warp;

import com.arcaneguilds.world.edolas.EdolasSpawn;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Teleports another mod carries out (FTB Essentials' /warp, /tpa, /back, /rtp and /spawn), held to the same
 * rules as our own warps in {@link EdolasSpawn} and announced by where they go. The loader's mixins call this; no
 * class of the other mod is named here. Server thread only.
 */
public final class OutsideTravel {
    private OutsideTravel() {}

    public static final int WARMUP_SECONDS = EdolasSpawn.WARMUP_TICKS / 20;
    /** The other mod times its warm-up by the real clock. Past this many ticks a trip is taken for lost. */
    private static final int LOST_TICKS = 10 * 20;

    /**
     * @param going       "Warping to market": what the countdown says
     * @param there       "Welcome to market.": what the player reads on arrival
     * @param ownCooldown keeps the other mod's own, longer cooldown as well (/back)
     * @param random      a random teleport, held to {@link RandomLimiter}
     */
    public record Trip(String going, String there, boolean ownCooldown, boolean random) {
        private Trip(String going, String there, boolean ownCooldown) {
            this(going, there, ownCooldown, false);
        }

        public static Trip warp(String name) {
            return new Trip("Warping to " + name, "Welcome to " + name + ".", false);
        }

        public static Trip player(String name) {
            return new Trip("Teleporting to " + name, "You're with " + name + ".", false);
        }

        public static Trip spawn() {
            return new Trip("Returning to spawn", "You're back at spawn.", false);
        }

        public static Trip bed() {
            return new Trip("Going to your respawn point", "You're at your respawn point.", false);
        }

        public static Trip back() {
            return new Trip("Going back to where you were", "You're back where you were.", true);
        }

        public static Trip wilds() {
            return new Trip("Warp wild", "You're somewhere in the wilds.", false, true);
        }
    }

    private record Pending(Trip trip, long lostAt) {}

    private static final Trip UNKNOWN = new Trip("Teleporting", "You've arrived.", false);
    private static final Map<UUID, Pending> pending = new HashMap<>();
    /** Kept when a player leaves, so joining again doesn't refill them. */
    private static final Map<UUID, RandomLimiter> randoms = new HashMap<>();
    /** The command running right now, and who typed it (for /tpaccept, not always the one who travels). */
    private static Trip command;
    private static ServerPlayer typedBy;
    /** The random teleport running right now found nowhere safe. */
    private static boolean nowhere;
    /** Being moved this moment. The other mod takes the change of dimension for an interruption. */
    private static UUID leaving;

    public static void begin(ServerPlayer by, Trip trip) {
        command = trip;
        typedBy = by;
        nowhere = false;
    }

    public static void end() {
        command = null;
        typedBy = null;
        nowhere = false;
    }

    public static boolean ownCooldown() {
        return command != null && command.ownCooldown();
    }

    /**
     * Counts a teleport the player asked for. Returns why it can't start, for whoever typed the command, or null if it
     * can. When somebody else accepted the request, the traveller is told the real reason.
     */
    public static String refusal(ServerPlayer p) {
        String no = EdolasSpawn.tryLeaving(p);
        if (no == null && command != null && command.random()) no = randomRefusal(p);
        if (no == null || typedBy == null || typedBy == p) return no;
        p.displayClientMessage(Component.literal(no), true);
        return p.getGameProfile().getName() + " can't teleport right now.";
    }

    /** Why this player can't teleport to a random place, or null if they can. Our own worlds are built by hand, so not there. */
    private static String randomRefusal(ServerPlayer p) {
        if (p.level().dimension().location().getNamespace().equals(com.arcaneguilds.core.ArcaneGuilds.MODID))
            return "/rtp works from the main world. Use /spawn first.";
        var limiter = randoms.get(p.getUUID());
        return limiter == null ? null : limiter.refusal(p.server.overworld().getGameTime());
    }

    /** The other mod gave up looking for a random place. Left alone it would "teleport" the player to where they stand. */
    public static void foundNowhere() {
        nowhere = true;
    }

    /** Why the trip is off now that the other mod has looked for its place, or null. It then counts for nothing. */
    public static String lost() {
        return nowhere ? "No safe place turned up this time. You're still where you were and it didn't count, so try again." : null;
    }

    /** The other mod starts its warm-up. */
    public static void warmUp(ServerPlayer p) {
        pending.put(p.getUUID(), new Pending(command == null ? UNKNOWN : command, p.server.overworld().getGameTime() + LOST_TICKS));
        countdown(p, WARMUP_SECONDS);
    }

    public static void countdown(ServerPlayer p, long secs) {
        p.displayClientMessage(Component.literal(trip(p).going() + " in " + Math.max(1, secs) + "s. Don't move."), true);
    }

    public static void cancelled(ServerPlayer p) {
        if (p.getUUID().equals(leaving)) return;
        pending.remove(p.getUUID());
        p.displayClientMessage(Component.literal("Teleport cancelled: you moved or were hurt."), true);
    }

    /** Checked once more as the warm-up ends: why the player can't leave after all, or null. */
    public static String stopped(ServerPlayer p) {
        if (EdolasSpawn.combatLeft(p) <= 0) {
            leaving = p.getUUID();
            return null;
        }
        pending.remove(p.getUUID());
        return "Teleport cancelled: you're in a fight.";
    }

    public static void arrived(ServerPlayer p) {
        var trip = trip(p);
        p.displayClientMessage(Component.literal(trip.there()), true);
        if (trip.random()) randoms.computeIfAbsent(p.getUUID(), id -> new RandomLimiter()).arrived(p.server.overworld().getGameTime());
        forget(p);
        EdolasSpawn.arrived(p);
    }

    /** What the countdown of the trip under way says, without the seconds. */
    public static String going(ServerPlayer p) {
        return trip(p).going();
    }

    public static boolean warmingUp(ServerPlayer p) {
        var trip = pending.get(p.getUUID());
        return trip != null && p.server.overworld().getGameTime() < trip.lostAt;
    }

    private static Trip trip(ServerPlayer p) {
        var trip = pending.get(p.getUUID());
        return trip == null ? UNKNOWN : trip.trip;
    }

    public static void forget(ServerPlayer p) {
        if (p.getUUID().equals(leaving)) leaving = null;
        pending.remove(p.getUUID());
    }

    public static void reset() {
        pending.clear();
        randoms.clear();
        leaving = null;
        end();
    }
}
