package com.arcaneguilds.land;

import com.arcaneguilds.world.edolas.AnimaGate;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.arcaneguilds.world.tartaros.CubeGather;
import com.arcaneguilds.world.tartaros.CubeRuns;
import com.arcaneguilds.world.tartaros.Tartaros;
import net.minecraft.ChatFormatting;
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
 * {@code /party warp} (Brad, Dec 26 2026): the party's leader, standing in Edolas or Tartaros, brings the party there.
 * Mates see a five-second countdown and can sneak to stay. Each one still needs to be allowed in, and nobody is taken
 * out of a fight. In Edolas they land at the arrival point, in Tartaros at the fight the party is on.
 */
public final class PartyWarp {
    private PartyWarp() {}

    static final int COUNT_TICKS = 20 * 5, AGAIN_TICKS = 20 * 30;
    /** How long past the countdown the far side may take to load. */
    private static final int PATIENCE = 20 * 15;

    private static final class Call {
        final Set<UUID> coming = new LinkedHashSet<>();
        final boolean tartaros;
        final long leaves;

        Call(boolean tartaros, long leaves) {
            this.tartaros = tartaros;
            this.leaves = leaves;
        }
    }

    private static final Map<UUID, Call> CALLS = new HashMap<>();
    private static final Map<UUID, Long> AGAIN = new HashMap<>();

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("message.arcaneguilds.party.warp." + key, args);
    }

    private static int no(ServerPlayer p, String key, Object... args) {
        p.sendSystemMessage(text(key, args).withStyle(ChatFormatting.RED));
        return 0;
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    private static Component where(boolean tartaros) {
        return text(tartaros ? "tartaros" : "edolas");
    }

    static int warp(ServerPlayer p) {
        Parties.Party party = Parties.of(p);
        if (party == null) return no(p, "no_party");
        if (!party.leader().equals(p.getUUID())) return no(p, "leader_only");
        boolean tartaros = Tartaros.contains(p);
        if (!tartaros && !Edolas.contains(p)) return no(p, "wrong_place");
        if (tartaros && !CubeRuns.mayBring(p)) return no(p, "not_your_run");
        long now = now(p.server), wait = AGAIN.getOrDefault(p.getUUID(), 0L) - now;
        if (CALLS.containsKey(p.getUUID())) return no(p, "already");
        if (wait > 0) return no(p, "wait", (wait + 19) / 20);
        Call call = new Call(tartaros, now + COUNT_TICKS);
        for (ServerPlayer m : Parties.mates(p)) {
            if (there(p, m)) continue;
            Component why = refusal(p, m, tartaros);
            if (why == null) call.coming.add(m.getUUID());
            else p.sendSystemMessage(text("left_behind", m.getGameProfile().getName(), why).withStyle(ChatFormatting.GOLD));
        }
        if (call.coming.isEmpty()) return no(p, "nobody");
        CALLS.put(p.getUUID(), call);
        for (ServerPlayer m : those(p.server, call.coming)) {
            m.sendSystemMessage(text("called", p.getGameProfile().getName(), where(tartaros), COUNT_TICKS / 20).withStyle(ChatFormatting.AQUA));
            m.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1f, .8f);
        }
        p.sendSystemMessage(text("calling", call.coming.size(), where(tartaros)).withStyle(ChatFormatting.AQUA));
        return call.coming.size();
    }

    /** Whether a mate already stands where the leader does. */
    private static boolean there(ServerPlayer leader, ServerPlayer m) {
        return m.level() == leader.level() && (!Tartaros.contains(m) || Tartaros.instanceOf(m) == Tartaros.instanceOf(leader));
    }

    /** Why this mate can't be brought now, or null. */
    private static Component refusal(ServerPlayer leader, ServerPlayer m, boolean tartaros) {
        if (m.isSpectator()) return text("spectating");
        String busy = CubeGather.busy(m);
        if (busy != null) return Component.literal(busy);
        String no = tartaros ? CubeRuns.bringRefusal(leader, m)
                : Tartaros.contains(m) ? "is in the Dark Cube" : EdolasSpawn.edolasRefusal(m);
        return no == null ? null : Component.literal(no);
    }

    static void tick(MinecraftServer server) {
        if (CALLS.isEmpty()) return;
        long now = now(server);
        for (var e : List.copyOf(CALLS.entrySet())) {
            Call c = e.getValue();
            ServerPlayer leader = server.getPlayerList().getPlayer(e.getKey());
            Parties.Party party = leader == null ? null : Parties.of(leader);
            boolean still = party != null && party.leader().equals(e.getKey())
                    && (c.tartaros ? Tartaros.contains(leader) && CubeRuns.mayBring(leader) : Edolas.contains(leader));
            if (!still) {
                CALLS.remove(e.getKey());
                for (ServerPlayer m : those(server, c.coming)) m.sendSystemMessage(text("off").withStyle(ChatFormatting.AQUA));
                if (leader != null) leader.sendSystemMessage(text("off").withStyle(ChatFormatting.AQUA));
                continue;
            }
            c.coming.removeIf(id -> server.getPlayerList().getPlayer(id) == null || Parties.of(id) != party);
            for (ServerPlayer m : those(server, c.coming))
                if (m.isShiftKeyDown()) {
                    c.coming.remove(m.getUUID());
                    m.sendSystemMessage(text("you_stay").withStyle(ChatFormatting.AQUA));
                    leader.sendSystemMessage(text("stays", m.getGameProfile().getName()).withStyle(ChatFormatting.AQUA));
                }
            if (c.coming.isEmpty()) {
                CALLS.remove(e.getKey());
                continue;
            }
            long left = c.leaves - now;
            if (left > 0) {
                if (left % 20 == 0) {
                    if (!c.tartaros) AnimaGate.beyond(server);            // the arrival point loads while they wait
                    for (ServerPlayer m : those(server, c.coming))
                        m.displayClientMessage(text("count", where(c.tartaros), left / 20).withStyle(ChatFormatting.AQUA), true);
                }
                continue;
            }
            if (!c.tartaros && left > -PATIENCE && !AnimaGate.beyond(server)) continue;
            CALLS.remove(e.getKey());
            AGAIN.put(e.getKey(), now + AGAIN_TICKS);
            for (ServerPlayer m : those(server, c.coming)) {
                if (there(leader, m)) continue;
                Component why = refusal(leader, m, c.tartaros);
                if (why == null && !(c.tartaros ? CubeRuns.bring(leader, m) : AnimaGate.enter(m))) why = text("failed");
                if (why != null) {
                    leader.sendSystemMessage(text("left_behind", m.getGameProfile().getName(), why).withStyle(ChatFormatting.GOLD));
                    m.sendSystemMessage(text("you_left_behind", why).withStyle(ChatFormatting.GOLD));
                } else EdolasSpawn.arrived(m);
            }
        }
    }

    private static List<ServerPlayer> those(MinecraftServer server, Set<UUID> ids) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : ids) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) out.add(p);
        }
        return out;
    }

    static void reset() {
        CALLS.clear();
        AGAIN.clear();
    }
}
