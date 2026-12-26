package com.arcaneguilds.world.tartaros;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;

/**
 * The floor climb of a party's Cube run ({@link ClimbRules}). Runs it: raises each floor's demons by themselves when the
 * party reaches them, and lifts the party to the next floor when the floor is cleared.
 *
 * <p>Server cost: a check every half second per claimed run, only while someone is in Tartaros. Progress lives on the
 * run, so it is not saved: after a restart a party starts the climb again from the Gate Hall.
 */
public final class CubeClimb {
    private CubeClimb() {}

    private static final int EMBER = 0xD2452B;

    /** Where a run's climb stands. */
    enum Phase { WAITING, RISING, FIGHTING, LIFTING, DONE }

    /** A run's climb: the fight it is on, its phase, and when the next step is due (game time). */
    static final class State {
        int stage;
        Phase phase = Phase.WAITING;
        long due;
    }

    /** The run members in their copy of the Cube who can fight: alive, not spectating or in creative. */
    static List<ServerPlayer> party(ServerLevel level, CubeRuns.Run r) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players())
            if (r.members.contains(p.getUUID()) && Tartaros.instanceOf(p) == r.instance && p.isAlive()
                    && !p.isSpectator() && !p.isCreative()) out.add(p);
        return out;
    }

    static BlockPos spot(MinecraftServer server, String name, int instance) {
        BlockPos at = TartarosBuilds.BUILDS.layout(server).spot(name);
        return at == null ? null : at.offset(CubeRunRules.offsetX(instance), 0, 0);
    }

    /** Every half second, from {@link Tartaros#tick}. */
    static void tick(MinecraftServer server, ServerLevel level) {
        long now = level.getGameTime();
        for (int k = 1; k <= CubeRunRules.MAX_RUNS; k++) {
            CubeRuns.Run r = CubeRuns.run(k);
            if (r != null) step(server, level, r, now);
        }
    }

    static void step(MinecraftServer server, ServerLevel level, CubeRuns.Run r, long now) {
        State s = r.climb;
        if (s.phase == Phase.DONE) return;
        List<ServerPlayer> party = party(level, r);
        if (party.isEmpty()) return;
        ClimbRules.Stage stage = ClimbRules.stage(s.stage);
        BlockPos centre = spot(server, stage.spot(), r.instance);
        if (centre == null) return;
        switch (s.phase) {
            case WAITING -> {                    // the climb begins when the party steps into the Gate Hall
                for (ServerPlayer p : party)
                    if (Tartaros.floorOf(server, p) >= 0) {
                        s.phase = Phase.RISING;
                        s.due = now + ClimbRules.RISE_TICKS;
                        tell(level, r, "The Gate Hall stirs. Something wakes at its far end.");
                        break;
                    }
            }
            case RISING -> {
                if (now < s.due) return;
                GateDemon old = GateBosses.active(r.instance, stage.kind());
                if (old != null) old.discard();
                GateBosses.spawn(level, stage.kind(), centre, party.size(), party);
                s.phase = Phase.FIGHTING;
            }
            case FIGHTING -> {                   // a demon left alone gives up its arena; it rises again when someone comes back
                if (GateBosses.active(r.instance, stage.kind()) != null) return;
                if (!GateBosses.arena(level, stage.kind(), centre).isEmpty()) {
                    s.phase = Phase.RISING;
                    s.due = now + ClimbRules.RISE_TICKS;
                }
            }
            case LIFTING -> {
                if (now < s.due) return;
                BlockPos to = spot(server, stage.entry(), r.instance);
                if (to == null) return;
                for (ServerPlayer p : party) lift(p, to, centre);
                level.playSound(null, to, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, .6f);
                s.phase = Phase.RISING;
                s.due = now + ClimbRules.RISE_TICKS;
            }
            default -> { }
        }
    }

    /** Sets a player down at a fight's landing, facing the demon. */
    static void lift(ServerPlayer p, BlockPos to, BlockPos facing) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(facing.getX() - to.getX()), facing.getZ() - to.getZ()));
        p.teleportTo(p.serverLevel(), to.getX() + .5, to.getY(), to.getZ() + .5, yaw, 0);
        p.resetFallDistance();
    }

    /** From {@link GateBosses#defeated}: a demon of a run's climb fell. */
    static void defeated(GateDemon d) {
        int instance = CubeRunRules.instanceAt(d.home().getX() + .5);
        CubeRuns.Run r = CubeRuns.run(instance);
        if (r == null || !(d.level() instanceof ServerLevel level)) return;
        State s = r.climb;
        ClimbRules.Stage stage = ClimbRules.stage(s.stage);
        if (stage == null || stage.kind() != d.kind() || s.phase != Phase.FIGHTING) return;
        long now = level.getGameTime();
        boolean cleared = ClimbRules.floorClearedAfter(s.stage), lifts = ClimbRules.liftsAfter(s.stage);
        int left = ClimbRules.leftOnFloor(s.stage);
        s.stage++;
        if (ClimbRules.done(s.stage)) {
            s.phase = Phase.DONE;
            tell(level, r, "The Cube is conquered. /tartaros leave takes you home when you're ready.");
            for (var p : level.players())                                         // those who fell on the last demon too
                if (r.members.contains(p.getUUID()) && Tartaros.instanceOf(p) == r.instance && !p.isCreative() && !p.isSpectator())
                    com.arcaneguilds.crate.Crates.weekly(p, "tartaros", com.arcaneguilds.crate.CrateKind.COSMETIC, 6);
            return;
        }
        ClimbRules.Stage next = ClimbRules.stage(s.stage);
        if (lifts) {
            s.phase = Phase.LIFTING;
            s.due = now + ClimbRules.LIFT_TICKS;
            tell(level, r, cleared
                    ? TartarosRules.FLOOR_NAMES.get(stage.floor()) + " is cleared. The Cube lifts your party to "
                        + TartarosRules.FLOOR_NAMES.get(next.floor()) + " in " + ClimbRules.LIFT_TICKS / 20 + " seconds."
                    : "Gate " + GateBossRules.gate(stage.kind()) + " is broken. The Cube takes your party to gate "
                        + GateBossRules.gate(next.kind()) + " in " + ClimbRules.LIFT_TICKS / 20 + " seconds.");
        } else {
            s.phase = Phase.RISING;
            s.due = now + ClimbRules.RISE_TICKS;
            tell(level, r, left == 1 ? "One more demon keeps this floor." : left + " more demons keep this floor.");
        }
    }

    /** A member going back in ({@code /tartaros run join}) is set down at the fight their party is on. */
    static void rejoined(ServerPlayer p, CubeRuns.Run r) {
        State s = r.climb;
        if (s.phase == Phase.WAITING || s.phase == Phase.DONE) return;
        BlockPos centre = spot(p.server, ClimbRules.stage(s.stage).spot(), r.instance);
        BlockPos to = spot(p.server, ClimbRules.stage(s.stage).entry(), r.instance);
        if (to != null && centre != null) lift(p, to, centre);
    }

    static String status(CubeRuns.Run r) {
        return ClimbRules.statusLine(r.climb.stage, r.climb.phase == Phase.FIGHTING);
    }

    private static void tell(ServerLevel level, CubeRuns.Run r, String line) {
        for (ServerPlayer p : level.players())
            if (r.members.contains(p.getUUID()) && Tartaros.instanceOf(p) == r.instance)
                p.sendSystemMessage(Component.literal(line).withStyle(st -> st.withColor(EMBER)));
    }
}
