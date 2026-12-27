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
import java.util.UUID;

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
        /** The break's countdown, a bar at the top of the screen. */
        private net.minecraft.server.level.ServerBossEvent timer;
        private int span = ClimbRules.BREAK_TICKS, said = -1;

        void wait(Phase phase, long now, int ticks) {
            this.phase = phase;
            due = now + ticks;
            span = ticks;
            said = -1;
        }

        void hideTimer() {
            if (timer != null) timer.removeAllPlayers();
            timer = null;
        }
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
            if (r == null) continue;
            wiped(level, r, now);
            step(server, level, r, now);
            countDown(server, level, r, now);
        }
    }

    /** Between fights: a bar and, for the last seconds, a number on screen say what comes next and when. */
    private static void countDown(MinecraftServer server, ServerLevel level, CubeRuns.Run r, long now) {
        State s = r.climb;
        if (s.phase != Phase.RISING && s.phase != Phase.LIFTING) {
            s.hideTimer();
            return;
        }
        ClimbRules.Stage next = ClimbRules.stage(s.stage);
        int secs = ClimbRules.seconds(s.due - now);
        String what = s.phase == Phase.RISING ? "The " + GateBossRules.title(next.kind()) + " rises in "
                : (next.spot().startsWith("keeper_") && s.stage > 0 && ClimbRules.stage(s.stage - 1).floor() == next.floor()
                        ? "Gate " + GateBossRules.gate(next.kind()) : TartarosRules.FLOOR_NAMES.get(next.floor())) + " in ";
        var name = Component.literal(what + secs + (secs == 1 ? " second" : " seconds")).withStyle(st -> st.withColor(0xFFD98A));
        if (s.timer == null) s.timer = new net.minecraft.server.level.ServerBossEvent(name,
                net.minecraft.world.BossEvent.BossBarColor.YELLOW, net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_10);
        s.timer.setName(name);
        s.timer.setProgress(Math.clamp((s.due - now) / (float) s.span, 0f, 1f));
        List<ServerPlayer> party = party(level, r);
        for (ServerPlayer p : List.copyOf(s.timer.getPlayers())) if (!party.contains(p)) s.timer.removePlayer(p);
        for (ServerPlayer p : party) s.timer.addPlayer(p);
        if (secs == s.said) return;
        s.said = secs;
        if (secs < 1 || secs > 5) return;
        for (ServerPlayer p : party) {
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(0, 18, 6));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                    Component.literal("" + secs).withStyle(st -> st.withColor(0xFFD98A))));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                    Component.literal(s.phase == Phase.RISING ? GateBossRules.title(next.kind()) : "Going up")));
            p.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1f, secs == 1 ? 1.6f : 1f);
        }
    }

    // ---- the fallen ----

    /** With the whole party down or gone, the fight starts over for whoever comes back. */
    private static void wiped(ServerLevel level, CubeRuns.Run r, long now) {
        State s = r.climb;
        if (s.phase != Phase.FIGHTING || r.fallen.isEmpty() || !party(level, r).isEmpty()) return;
        GateDemon d = GateBosses.active(r.instance, ClimbRules.stage(s.stage).kind());
        if (d != null) d.discard();
        s.wait(Phase.RISING, now, ClimbRules.RISE_TICKS);
        r.left.addAll(r.fallen);                     // nobody shares in a new fight from home
        r.fallen.clear();
    }

    /** Between fights the party gets its breath back: health and Ethernano. */
    private static void rest(ServerLevel level, CubeRuns.Run r) {
        for (ServerPlayer p : party(level, r)) {
            p.setHealth(p.getMaxHealth());
            p.clearFire();
            var magic = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p);
            if (magic.hasChosen()) magic.regen(magic.maxMana());
            com.arcaneguilds.core.network.ModNetwork.sync(p);
        }
    }

    /** The run whose climb this demon is the current fight of, or null. */
    static CubeRuns.Run runFighting(GateDemon d) {
        CubeRuns.Run r = CubeRuns.run(CubeRunRules.instanceAt(d.home().getX() + .5));
        if (r == null) return null;
        ClimbRules.Stage stage = ClimbRules.stage(r.climb.stage);
        return stage != null && stage.kind() == d.kind() && r.climb.phase == Phase.FIGHTING ? r : null;
    }

    static void step(MinecraftServer server, ServerLevel level, CubeRuns.Run r, long now) {
        State s = r.climb;
        if (s.phase == Phase.DONE) {                  // the Crown is walled: nobody has to walk down to find the void
            if (now >= s.due) CubeRuns.end(server, r.instance);
            return;
        }
        List<ServerPlayer> party = party(level, r);
        if (party.isEmpty()) {
            if (s.phase == Phase.RISING) s.wait(Phase.RISING, now, ClimbRules.RISE_TICKS);     // nothing rises to an empty floor
            return;
        }
        ClimbRules.Stage stage = ClimbRules.stage(s.stage);
        BlockPos centre = spot(server, stage.spot(), r.instance);
        if (centre == null) return;
        switch (s.phase) {
            case WAITING -> {                    // the climb begins when the party steps into the Gate Hall
                for (ServerPlayer p : party)
                    if (Tartaros.floorOf(server, p) >= 0) {
                        s.wait(Phase.RISING, now, ClimbRules.RISE_TICKS);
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
                if (!GateBosses.arena(level, stage.kind(), centre).isEmpty()) s.wait(Phase.RISING, now, ClimbRules.RISE_TICKS);
            }
            case LIFTING -> {
                if (now < s.due) return;
                BlockPos to = spot(server, stage.entry(), r.instance);
                if (to == null) return;
                for (ServerPlayer p : party) lift(p, to, centre);
                level.playSound(null, to, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, .6f);
                s.wait(Phase.RISING, now, ClimbRules.ARRIVE_TICKS);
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

    /** Takes a run's climb straight to its last fight (tests). */
    public static void toTheKing(MinecraftServer server, int instance) {
        CubeRuns.Run r = CubeRuns.run(instance);
        ServerLevel level = server.getLevel(Tartaros.LEVEL);
        if (r == null || level == null) return;
        r.climb.stage = ClimbRules.STAGES.size() - 1;
        r.climb.wait(Phase.RISING, level.getGameTime(), 0);
    }

    /** From {@link GateBosses#defeated}: a demon of a run's climb fell. */
    static void defeated(GateDemon d) {
        CubeRuns.Run r = runFighting(d);
        if (r == null || !(d.level() instanceof ServerLevel level)) return;
        State s = r.climb;
        ClimbRules.Stage stage = ClimbRules.stage(s.stage);
        long now = level.getGameTime();
        rest(level, r);
        r.left.addAll(r.fallen);                     // paid for this fight; the next one pays those who come back
        r.fallen.clear();
        boolean cleared = ClimbRules.floorClearedAfter(s.stage), lifts = ClimbRules.liftsAfter(s.stage);
        int left = ClimbRules.leftOnFloor(s.stage);
        s.stage++;
        if (ClimbRules.done(s.stage)) {
            s.wait(Phase.DONE, now, ClimbRules.HOME_TICKS);
            tell(level, r, "The Cube is conquered. It lets you go in " + ClimbRules.HOME_TICKS / 20
                    + " seconds, or jump into the void to go home now.");
            return;
        }
        ClimbRules.Stage next = ClimbRules.stage(s.stage);
        if (lifts) {
            s.wait(Phase.LIFTING, now, ClimbRules.LIFT_TICKS);
            tell(level, r, cleared
                    ? TartarosRules.FLOOR_NAMES.get(stage.floor()) + " is cleared. The Cube lifts your party to "
                        + TartarosRules.FLOOR_NAMES.get(next.floor()) + " in " + ClimbRules.LIFT_TICKS / 20 + " seconds."
                    : "Gate " + GateBossRules.gate(stage.kind()) + " is broken. The Cube takes your party to gate "
                        + GateBossRules.gate(next.kind()) + " in " + ClimbRules.LIFT_TICKS / 20 + " seconds.");
        } else {
            s.wait(Phase.RISING, now, ClimbRules.RISE_TICKS);
            tell(level, r, left == 1 ? "One more demon keeps this floor." : left + " more demons keep this floor.");
        }
    }

    /** A member going back in ({@code /tartaros enter}) is set down at the fight their party is on. */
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
