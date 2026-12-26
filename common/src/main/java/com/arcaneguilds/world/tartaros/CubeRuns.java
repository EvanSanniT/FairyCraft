package com.arcaneguilds.world.tartaros;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Step T1.8: Cube runs ({@link CubeRunRules}). {@code /tartaros run} claims a private copy of the Cube for a party:
 * the leader goes in at once and the players near them get a clickable invitation. Each copy has its own gate bosses
 * and Barrier clouds, so several parties can climb at the same time without meeting. A run climbs floor by floor
 * ({@link CubeClimb}): each floor's demons rise by themselves and the party is lifted on when the floor is cleared.
 *
 * <p>Server cost: the copies are raised in the background after the first start (and after a layout update); a check
 * every two seconds while anyone is in Tartaros. Runs are not saved: after a restart a copy is free again once
 * nobody is in it, and players who were inside can still walk out with {@code /tartaros leave}.
 */
public final class CubeRuns {
    private CubeRuns() {}

    private static final int EMBER = 0xD2452B;

    /** A party's claim on a copy of the Cube. */
    static final class Run {
        final int instance;
        final UUID leader;
        final Set<UUID> members = new LinkedHashSet<>();
        final Map<UUID, Long> invited = new HashMap<>();
        /** Members who chose to leave; they share in no drops until they come back. */
        final Set<UUID> left = new java.util.HashSet<>();
        /** Members who died in the Cube: when the Cube pulls each back, and when it stops waiting. */
        final Map<UUID, long[]> fallen = new HashMap<>();
        long emptySince = -1;
        /** The floor climb: which fight the party is on. */
        final CubeClimb.State climb = new CubeClimb.State();

        Run(int instance, UUID leader) {
            this.instance = instance;
            this.leader = leader;
            members.add(leader);
        }
    }

    private static final Map<Integer, Run> RUNS = new HashMap<>();

    /** The run a copy is claimed by, or null. */
    static Run run(int instance) {
        return RUNS.get(instance);
    }

    /** Whether a party's run holds this copy of the Cube. */
    public static boolean claimed(int instance) {
        return RUNS.containsKey(instance);
    }

    public static int count() {
        return RUNS.size();
    }

    static Run runOf(UUID player) {
        for (Run r : RUNS.values()) if (r.members.contains(player)) return r;
        return null;
    }

    /** Which copies are busy: claimed by a run, or with anyone in them (a run lost to a restart). */
    static boolean[] busy(ServerLevel level) {
        boolean[] busy = new boolean[CubeRunRules.MAX_RUNS + 1];
        busy[0] = true;
        for (int k : RUNS.keySet()) busy[k] = true;
        if (level != null) for (ServerPlayer p : level.players()) busy[Tartaros.instanceOf(p)] = true;
        return busy;
    }

    /** A free copy for a new run, one that already stands if there is one, or -1. */
    private static int freeCopy(ServerLevel level) {
        boolean[] busy = busy(level), unready = busy.clone();
        for (int k = 1; k < unready.length; k++) unready[k] |= !Tartaros.built(level.getServer(), k);
        int ready = CubeRunRules.freeSlot(unready);
        return ready >= 0 ? ready : CubeRunRules.freeSlot(busy);
    }

    /** Whether a copy of the Cube is free for a new run. */
    static boolean hasRoom(ServerLevel level) {
        return CubeRunRules.freeSlot(busy(level)) >= 0;
    }

    /** {@code /tartaros run}: claims a copy, takes the leader in and invites those nearby. Returns the copy, or -1. */
    public static int start(ServerPlayer leader) {
        return start(leader, Set.of());
    }

    /** {@code coming}: party mates who are taken in right after (CubeGather), so they need no invitation. */
    static int start(ServerPlayer leader, Set<UUID> coming) {
        String no = Tartaros.refusal(leader);
        if (no != null) {
            leader.sendSystemMessage(Component.literal(no));
            return -1;
        }
        ServerLevel level = leader.server.getLevel(Tartaros.LEVEL);
        if (level == null) {
            leader.sendSystemMessage(Component.literal("Tartaros is unavailable on this server."));
            return -1;
        }
        Run old = runOf(leader.getUUID());
        if (old != null) {                       // a leader's earlier run, if it's still claimed, is theirs to go back to
            leader.sendSystemMessage(Component.literal("Your party already has a run. /tartaros run join "
                    + leader.getGameProfile().getName() + " takes you back.").withStyle(s -> s.withColor(EMBER)));
            return -1;
        }
        int k = freeCopy(level);
        if (k < 0) {
            leader.sendSystemMessage(Component.literal(CubeRunRules.NO_ROOM));
            return -1;
        }
        Run r = new Run(k, leader.getUUID());
        RUNS.put(k, r);
        // who is near: other players in the leader's world who aren't already in Tartaros
        List<ServerPlayer> near = new ArrayList<>();
        List<CubeRunRules.Near> cand = new ArrayList<>();
        for (ServerPlayer o : leader.serverLevel().players()) {
            if (o == leader || o.isSpectator() || Tartaros.contains(o)) continue;
            cand.add(new CubeRunRules.Near(near.size(), o.distanceTo(leader)));
            near.add(o);
        }
        if (!Tartaros.enter(leader, k)) {
            RUNS.remove(k);
            return -1;
        }
        long now = leader.server.overworld().getGameTime();
        int asked = 0;
        // a /party goes in together, wherever its members are; without one, those standing beside the leader
        var mates = com.arcaneguilds.land.Parties.mates(leader);
        if (!mates.isEmpty()) {
            for (ServerPlayer m : mates) {
                if (asked >= CubeRunRules.MAX_PARTY - 1 || m.isSpectator() || Tartaros.contains(m)
                        || coming.contains(m.getUUID()) || Tartaros.refusal(m) != null) continue;
                invite(r, leader, m, now);
                asked++;
            }
        } else {
            for (int i : CubeRunRules.invitees(cand)) {
                invite(r, leader, near.get(i), now);
                asked++;
            }
        }
        leader.sendSystemMessage(Component.literal("The Cube opens a way for your party alone (run " + k + "). "
                + (asked == 0 && !coming.isEmpty() ? "Walk into the Gate Hall when you are ready." : asked == 0 ? "Invite friends with /tartaros run invite <player>."
                : "Invited " + asked + (asked == 1 ? " player" : " players")
                + (mates.isEmpty() ? " who stood beside you." : " from your party.")))
                .withStyle(s -> s.withColor(EMBER)));
        return k;
    }

    static void invite(Run r, ServerPlayer leader, ServerPlayer who, long now) {
        r.invited.put(who.getUUID(), now + CubeRunRules.INVITE_TICKS);
        String name = leader.getGameProfile().getName();
        String cmd = "/tartaros run join " + name;
        who.sendSystemMessage(Component.literal(name + " is climbing the Cube and asks you along. ")
                .withStyle(s -> s.withColor(EMBER))
                .append(Component.literal("[Join the run]").withStyle(s -> s.withColor(ChatFormatting.GOLD).withBold(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(cmd))))));
    }

    /** {@code /tartaros run join <leader>}: accept an invitation, or go back in as a member. */
    public static boolean join(ServerPlayer p, ServerPlayer leader) {
        Run r = runOf(leader.getUUID());
        if (r == null || !r.leader.equals(leader.getUUID())) {
            p.sendSystemMessage(Component.literal(CubeRunRules.NO_RUN));
            return false;
        }
        return join(p, r);
    }

    /** Takes a player into a run: a member, someone invited, or anyone in the leader's /party. */
    static boolean join(ServerPlayer p, Run r) {
        long now = p.server.overworld().getGameTime();
        var party = com.arcaneguilds.land.Parties.of(p);
        boolean mate = party != null && party == com.arcaneguilds.land.Parties.of(r.leader);
        String no = CubeRunRules.joinRefusal(r.members.contains(p.getUUID()), mate || r.invited.containsKey(p.getUUID()), now,
                mate ? now : r.invited.getOrDefault(p.getUUID(), 0L), r.members.size());
        if (no == null) {
            no = Tartaros.refusal(p);
            if (no == null && runOf(p.getUUID()) != null && runOf(p.getUUID()) != r) no = "You're already on another party's run.";
        }
        if (no != null) {
            p.sendSystemMessage(Component.literal(no));
            return false;
        }
        if (!Tartaros.enter(p, r.instance)) return false;
        r.members.add(p.getUUID());
        r.left.remove(p.getUUID());
        r.fallen.remove(p.getUUID());
        r.invited.remove(p.getUUID());
        r.emptySince = -1;
        CubeClimb.rejoined(p, r);
        String name = p.getGameProfile().getName();
        ServerLevel level = p.serverLevel();
        for (ServerPlayer o : level.players())
            if (o != p && r.members.contains(o.getUUID()))
                o.sendSystemMessage(Component.literal(name + " joined the run.").withStyle(s -> s.withColor(EMBER)));
        return true;
    }

    /** {@code /tartaros run join} with no leader: go back into your own party's run (after dying, or if the leader is away). */
    public static boolean rejoin(ServerPlayer p) {
        Run r = runOf(p.getUUID());
        if (r == null) {
            p.sendSystemMessage(Component.literal("You aren't on a run. Start one with /tartaros run."));
            return false;
        }
        String no = Tartaros.refusal(p);
        if (no != null) {
            p.sendSystemMessage(Component.literal(no));
            return false;
        }
        if (!Tartaros.enter(p, r.instance)) return false;
        r.left.remove(p.getUUID());
        r.fallen.remove(p.getUUID());
        r.emptySince = -1;
        CubeClimb.rejoined(p, r);
        return true;
    }

    /** Every two seconds: runs whose members have all been gone for the grace time end, and their copy is reset. */
    static void tick(MinecraftServer server, ServerLevel level) {
        if (RUNS.isEmpty() || server.getTickCount() % 40 != 25) return;
        long now = server.overworld().getGameTime();
        boolean[] occupied = new boolean[CubeRunRules.MAX_RUNS + 1];
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) occupied[Tartaros.instanceOf(p)] = true;
        for (Run r : List.copyOf(RUNS.values())) {
            if (occupied[r.instance] || CubeClimb.waitsForFallen(server, r)) {
                r.emptySince = -1;
                continue;
            }
            if (r.emptySince < 0) r.emptySince = now;
            // a conquered Cube has nothing to come back to: its party can start afresh as soon as they are out
            if (r.climb.phase == CubeClimb.Phase.DONE || CubeRunRules.over(r.emptySince, now)) end(server, r.instance);
        }
    }

    /** Ends a run: anyone still in its copy goes home, and its bosses and clouds are reset for the next party. */
    public static boolean end(MinecraftServer server, int instance) {
        Run r = RUNS.remove(instance);
        if (r != null) r.climb.hideTimer();
        ServerLevel level = server.getLevel(Tartaros.LEVEL);
        if (level != null)
            for (ServerPlayer p : List.copyOf(level.players()))
                if (Tartaros.instanceOf(p) == instance) {
                    p.sendSystemMessage(Component.literal("The run is over; the Cube lets you go.").withStyle(s -> s.withColor(EMBER)));
                    Tartaros.leave(p);
                }
        GateBosses.clearInstance(instance);
        BarrierClouds.clearInstance(instance);
        return r != null;
    }

    /**
     * A player logging in inside a copy of the Cube that no run of theirs holds (the run ended while they were away,
     * or a restart forgot it) is set on the shared Cube's ledge, so they never wake up inside another party's run.
     */
    public static void joined(ServerPlayer p) {
        if (!Tartaros.contains(p)) return;
        int k = Tartaros.instanceOf(p);
        if (k == 0) return;
        Run r = runOf(p.getUUID());
        if (r != null && r.instance == k) return;
        var at = Tartaros.arrival(0);
        Tartaros.ensureBuilds(p.serverLevel(), 0);
        p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 180f, 0);
        p.sendSystemMessage(Component.literal("Your party's run ended while you were away. You wake on the ledge of the shared Cube.")
                .withStyle(s -> s.withColor(EMBER)));
    }

    public static void forget(ServerPlayer p) {
        // members stay members across a log-out, so they can rejoin; the run ends on its own once empty
    }

    /** A player died: if they are on a run, the Cube will pull them back to the fight ({@link CubeClimb}). */
    public static void died(ServerPlayer p) {
        if (!Tartaros.contains(p)) return;
        Run r = runOf(p.getUUID());
        if (r == null || r.instance != Tartaros.instanceOf(p) || r.climb.phase == CubeClimb.Phase.DONE) return;
        long now = p.serverLevel().getGameTime();
        r.fallen.put(p.getUUID(), new long[]{now + ClimbRules.FALLEN_TICKS, now + ClimbRules.FALLEN_LAPSE_TICKS});
        p.sendSystemMessage(Component.literal("You have fallen. The Cube pulls you back to your party in " + ClimbRules.FALLEN_TICKS / 20
                + " seconds, or as soon as this demon falls. ").withStyle(s -> s.withColor(EMBER))
                .append(com.arcaneguilds.core.launch.Welcome.button(Component.literal("Stay out"), "/tartaros leave")));
        for (ServerPlayer o : p.serverLevel().players())
            if (o != p && r.members.contains(o.getUUID()))
                o.sendSystemMessage(Component.literal(p.getGameProfile().getName() + " has fallen!").withStyle(s -> s.withColor(EMBER)));
    }

    /** {@code /tartaros leave}: notes that a member walked out. True if they were only waiting to be pulled back. */
    static boolean stayOut(ServerPlayer p) {
        Run r = runOf(p.getUUID());
        if (r == null) return false;
        boolean waited = r.fallen.remove(p.getUUID()) != null && !Tartaros.contains(p);
        if (waited || Tartaros.contains(p)) r.left.add(p.getUUID());
        if (waited) p.sendSystemMessage(Component.literal("You stay behind. /tartaros enter takes you back to your party while its run lasts.")
                .withStyle(s -> s.withColor(EMBER)));
        return waited;
    }

    public static void reset() {
        for (Run r : RUNS.values()) r.climb.hideTimer();
        RUNS.clear();
    }

    // ---- commands (under /tartaros) ----

    public static LiteralArgumentBuilder<CommandSourceStack> runCommand() {
        return Commands.literal("run")
                .executes(c -> CubeGather.begin(c.getSource().getPlayerOrException()))
                .then(Commands.literal("ready").executes(c -> CubeGather.ready(c.getSource().getPlayerOrException())))
                .then(Commands.literal("go").executes(c -> CubeGather.go(c.getSource().getPlayerOrException())))
                .then(Commands.literal("cancel").executes(c -> CubeGather.cancel(c.getSource().getPlayerOrException())))
                .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    ServerPlayer leader = c.getSource().getPlayerOrException();
                    Run r = runOf(leader.getUUID());
                    if (r == null || !r.leader.equals(leader.getUUID())) {
                        leader.sendSystemMessage(Component.literal(r == null ? CubeRunRules.NO_RUN : CubeRunRules.LEAD_FIRST));
                        return 0;
                    }
                    if (r.members.size() >= CubeRunRules.MAX_PARTY) {
                        leader.sendSystemMessage(Component.literal(CubeRunRules.FULL));
                        return 0;
                    }
                    ServerPlayer who = EntityArgument.getPlayer(c, "player");
                    invite(r, leader, who, leader.server.overworld().getGameTime());
                    leader.sendSystemMessage(Component.literal("Invited " + who.getGameProfile().getName() + ".")
                            .withStyle(s -> s.withColor(EMBER)));
                    return 1;
                })))
                .then(Commands.literal("status").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Run r = runOf(p.getUUID());
                    p.sendSystemMessage(Component.literal(r == null ? "You aren't on a run. Start one with /tartaros run."
                            : CubeClimb.status(r)).withStyle(s -> s.withColor(EMBER)));
                    return r == null ? 0 : 1;
                }))
                .then(Commands.literal("join").executes(c -> rejoin(c.getSource().getPlayerOrException()) ? 1 : 0)
                        .then(Commands.argument("leader", EntityArgument.player()).executes(c ->
                        join(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "leader")) ? 1 : 0)))
                .then(Commands.literal("end").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("run", IntegerArgumentType.integer(1, CubeRunRules.MAX_RUNS)).executes(c -> {
                            int k = IntegerArgumentType.getInteger(c, "run");
                            end(c.getSource().getServer(), k);
                            c.getSource().sendSuccess(() -> Component.literal("Run " + k + " ended; its copy of the Cube is free."), true);
                            return 1;
                        })));
    }

    /** Staff: {@code /tartaros runs} lists the runs and who is on them. */
    public static LiteralArgumentBuilder<CommandSourceStack> runsCommand() {
        return Commands.literal("runs").requires(s -> s.hasPermission(2))
                .then(Commands.literal("prepare").executes(c -> {
                    ServerLevel level = c.getSource().getServer().getLevel(Tartaros.LEVEL);
                    if (level == null) return 0;
                    int n = Tartaros.prepare(level);
                    c.getSource().sendSuccess(() -> Component.literal(n == 0 ? "Every free copy of the Cube is ready."
                            : "Raising " + n + " copies of the Cube in the background."), true);
                    return n;
                }))
                .executes(c -> {
            var server = c.getSource().getServer();
            ServerLevel level = server.getLevel(Tartaros.LEVEL);
            boolean[] busy = busy(level);
            StringBuilder sb = new StringBuilder("Cube runs: " + RUNS.size() + " of " + CubeRunRules.MAX_RUNS);
            for (int k = 1; k <= CubeRunRules.MAX_RUNS; k++) {
                Run r = RUNS.get(k);
                if (r == null) {
                    if (busy[k]) sb.append("\n  #").append(k).append(" unclaimed, but someone is inside");
                    continue;
                }
                sb.append("\n  #").append(k).append(" led by ").append(name(server, r.leader)).append(": ");
                int i = 0;
                for (UUID m : r.members) sb.append(i++ > 0 ? ", " : "").append(name(server, m));
                if (r.emptySince >= 0) sb.append(" (empty)");
            }
            c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
            return RUNS.size();
        });
    }

    private static String name(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        return p != null ? p.getGameProfile().getName() : id.toString().substring(0, 8);
    }
}
