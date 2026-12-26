package com.arcaneguilds.world.tartaros;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Parties;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A {@code /party} goes into Tartaros together, wherever its members are. {@code /tartaros enter} asks every mate who may
 * go; when all of them are ready (or the one who called says go, or a minute has passed), a five-second countdown runs
 * and everyone ready is taken in at once. Nobody is moved who didn't press ready. Alone, a mage goes straight in.
 */
public final class CubeGather {
    private CubeGather() {}

    static final int WAIT_TICKS = 20 * 60, COUNT_TICKS = 20 * 5;
    private static final int EMBER = 0xD2452B;

    private static final class Call {
        final UUID leader;
        final Set<UUID> asked = new LinkedHashSet<>(), ready = new LinkedHashSet<>();
        final long until;
        long leaves = -1;

        Call(UUID leader, long until) {
            this.leader = leader;
            this.until = until;
        }
    }

    private static final Map<UUID, Call> CALLS = new HashMap<>();

    private static Call callOf(UUID id) {
        for (Call c : CALLS.values()) if (c.leader.equals(id) || c.asked.contains(id)) return c;
        return null;
    }

    /** Whether this player's party is getting ready to go in. */
    public static boolean waiting(ServerPlayer p) {
        return callOf(p.getUUID()) != null;
    }

    /** Why a player can't be taken in this moment (they may be able to soon), or null. */
    static String busy(ServerPlayer p) {
        if (!p.isAlive()) return "is down";
        if (Duels.inDuel(p)) return "is in a duel";
        if (PracticeArena.active(p)) return "is in the practice arena";
        if (EdolasSpawn.combatLeft(p) > 0) return "is in a fight";
        return null;
    }

    /** {@code /tartaros enter} and {@code /tartaros run}: join the party's run, gather the party, or go in alone. */
    static int begin(ServerPlayer p) {
        String no = Tartaros.refusal(p);
        if (no == null && busy(p) != null) no = "You can't go into Tartaros now: you are "
                + busy(p).substring("is ".length()) + ".";
        if (no != null) {
            p.sendSystemMessage(Component.literal(no));
            return 0;
        }
        Parties.Party party = Parties.of(p);
        if (party != null && CubeRuns.runOf(p.getUUID()) == null)
            for (UUID m : party.members()) {                     // a mate is already climbing: go to them
                CubeRuns.Run r = CubeRuns.runOf(m);
                if (r != null && !m.equals(p.getUUID())) return CubeRuns.join(p, r) ? 1 : 0;
            }
        if (callOf(p.getUUID()) != null) return ready(p);
        Call call = new Call(p.getUUID(), p.server.overworld().getGameTime() + WAIT_TICKS);
        StringBuilder out = new StringBuilder();
        for (ServerPlayer m : Parties.mates(p)) {
            String why = Tartaros.refusal(m);
            if (why == null) call.asked.add(m.getUUID());
            else out.append(out.isEmpty() ? "" : " ").append(m.getGameProfile().getName()).append(": ").append(why);
        }
        if (!out.isEmpty()) p.sendSystemMessage(Component.literal("Not everyone can come. " + out).withStyle(s -> s.withColor(0xE8A060)));
        if (call.asked.isEmpty()) return CubeRuns.start(p) >= 0 ? 1 : 0;
        call.ready.add(p.getUUID());
        CALLS.put(p.getUUID(), call);
        String name = p.getGameProfile().getName();
        for (UUID id : call.asked) {
            ServerPlayer m = p.server.getPlayerList().getPlayer(id);
            if (m == null) continue;
            m.sendSystemMessage(line(name + " is taking the party into Tartaros. ")
                    .append(Welcome.button(Component.literal("I'm ready"), "/tartaros run ready")));
            m.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1f, .8f);
        }
        p.sendSystemMessage(line("Asked " + call.asked.size() + (call.asked.size() == 1 ? " party mate" : " party mates")
                + ". You all go in together when everyone is ready. ")
                .append(Welcome.button(Component.literal("Go now"), "/tartaros run go")).append(" ")
                .append(Welcome.button(Component.literal("Call it off"), "/tartaros run cancel")));
        return 1;
    }

    /** {@code /tartaros run ready}. */
    static int ready(ServerPlayer p) {
        Call c = callOf(p.getUUID());
        if (c == null) {
            p.sendSystemMessage(Component.literal("Your party isn't gathering for Tartaros. /tartaros enter calls them."));
            return 0;
        }
        String no = Tartaros.refusal(p);
        if (no != null) {
            p.sendSystemMessage(Component.literal(no));
            return 0;
        }
        if (c.ready.add(p.getUUID()))
            tell(p.server, c, p.getGameProfile().getName() + " is ready (" + c.ready.size() + " of " + (c.asked.size() + 1) + ").");
        return 1;
    }

    /** {@code /tartaros run go}: whoever called the party leaves with those who are ready. */
    static int go(ServerPlayer p) {
        Call c = CALLS.get(p.getUUID());
        if (c == null) {
            p.sendSystemMessage(Component.literal("Only whoever called the party can say go. /tartaros enter calls yours."));
            return 0;
        }
        if (c.leaves < 0) count(p.server, c);
        return 1;
    }

    /** {@code /tartaros run cancel}: the caller calls it off; anyone else stays behind. */
    static int cancel(ServerPlayer p) {
        Call c = callOf(p.getUUID());
        if (c == null) return 0;
        if (c.leader.equals(p.getUUID())) {
            tell(p.server, c, "The trip to Tartaros is called off.");
            CALLS.remove(c.leader);
        } else {
            tell(p.server, c, p.getGameProfile().getName() + " stays behind.");
            c.asked.remove(p.getUUID());
            c.ready.remove(p.getUUID());
        }
        return 1;
    }

    private static void count(MinecraftServer server, Call c) {
        c.leaves = server.overworld().getGameTime() + COUNT_TICKS;
        tell(server, c, "The Cube opens in " + COUNT_TICKS / 20 + " seconds.");
    }

    /** Twice a second, from {@link Tartaros#tick}. */
    static void tick(MinecraftServer server) {
        if (CALLS.isEmpty()) return;
        long now = server.overworld().getGameTime();
        for (Call c : List.copyOf(CALLS.values())) {
            ServerPlayer leader = server.getPlayerList().getPlayer(c.leader);
            if (leader == null) {
                CALLS.remove(c.leader);
                tell(server, c, "The trip to Tartaros is called off: whoever called it left.");
                continue;
            }
            c.asked.removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            c.ready.removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            if (c.leaves < 0) {
                if (c.ready.size() > c.asked.size() || now >= c.until) count(server, c);
                continue;
            }
            long left = c.leaves - now;
            if (left > 0) {
                for (ServerPlayer p : those(server, c.ready))
                    p.displayClientMessage(Component.literal("Into Tartaros in " + (left + 19) / 20 + "...").withStyle(s -> s.withColor(EMBER)), true);
                continue;
            }
            CALLS.remove(c.leader);
            depart(server, c, leader);
        }
    }

    private static void depart(MinecraftServer server, Call c, ServerPlayer leader) {
        String no = busy(leader);
        if (no != null) {
            tell(server, c, leader.getGameProfile().getName() + " " + no + ", so the Cube stays shut. /tartaros enter tries again.");
            return;
        }
        List<ServerPlayer> coming = new ArrayList<>();
        for (ServerPlayer p : those(server, c.ready)) {
            if (p == leader) continue;
            String why = Tartaros.refusal(p) != null ? "can't go in now" : busy(p);
            if (why == null) coming.add(p);
            else tell(server, c, p.getGameProfile().getName() + " " + why + " and is left behind. /tartaros enter takes them to you.");
        }
        Set<UUID> ids = new LinkedHashSet<>();
        for (ServerPlayer p : coming) ids.add(p.getUUID());
        int k = CubeRuns.start(leader, ids);
        if (k < 0) {
            tell(server, c, CubeRunRules.NO_ROOM);
            return;
        }
        for (ServerPlayer p : coming) CubeRuns.join(p, CubeRuns.run(k));
    }

    private static List<ServerPlayer> those(MinecraftServer server, Set<UUID> ids) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : ids) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) out.add(p);
        }
        return out;
    }

    private static void tell(MinecraftServer server, Call c, String text) {
        Set<UUID> all = new LinkedHashSet<>(c.asked);
        all.add(c.leader);
        for (ServerPlayer p : those(server, all)) p.sendSystemMessage(line(text));
    }

    private static MutableComponent line(String text) {
        return Component.literal(text).withStyle(s -> s.withColor(EMBER));
    }

    static void reset() {
        CALLS.clear();
    }
}
