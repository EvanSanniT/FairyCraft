package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A movement spell from the loadout, or a hold or slow that lands, opens the foe up: the mage's next attack within
 * three seconds hits harder ({@link FairFights#openingDamage}). It makes a slot spent on such a spell worth as much as
 * a fourth attack. The dodge key never opens anything, because every mage has it for free.
 */
public final class Openings {
    private Openings() {}

    /** Hits of the opened cast keep the bonus this long, for spells that strike over time. */
    static final int HITS_TICKS = 200;

    public record Snapshot(int percent, long until) {
        public static final Snapshot NONE = new Snapshot(0, 0);
    }

    static final class State {
        FairFights.Opening opening;
        long until;
        String move = "";
        double damage = 1;
        long hitsUntil;
        /** The hold or slow cast last. */
        MoveDef control;
        /** Holds and slows that already opened a foe up since they were cast, so one long hold opens only once. */
        final Set<String> landed = new HashSet<>();

        void open(FairFights.Opening by, long now) {
            // A hold landing right after a movement spell never swaps the bigger bonus for the smaller one.
            if (now < until && FairFights.openingDamage(opening) > FairFights.openingDamage(by)) by = opening;
            opening = by;
            until = now + FairFights.openingTicks();
        }

        /** Called just before {@code m} is cast, so that hits that land at once count too. */
        void prepare(MoveDef m, long now) {
            landed.remove(m.id());
            if (FairFights.opens(m) == FairFights.Opening.CONTROL) control = m;
            if (!uses(m)) return;
            boolean open = now < until;
            if (!open && !m.id().equals(move)) return;
            move = m.id();
            damage = open ? FairFights.openingDamage(opening) : 1;
            hitsUntil = now + HITS_TICKS;
        }

        void spend(MoveDef m) {
            if (uses(m)) until = 0;
        }

        double damage(MoveDef m, long now) {
            return now < hitsUntil && move.equals(m.id()) ? damage : 1;
        }

        Snapshot snapshot(long now) {
            return now >= until ? Snapshot.NONE
                    : new Snapshot((int) Math.round((FairFights.openingDamage(opening) - 1) * 100), until);
        }
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    static boolean uses(MoveDef m) {
        return m != null && m.damage() > 0 && FairFights.opens(m) == null;
    }

    static void prepare(ServerPlayer p, MoveDef m, long now) {
        var s = FairFights.opens(m) == FairFights.Opening.CONTROL
                ? STATES.computeIfAbsent(p.getUUID(), k -> new State()) : STATES.get(p.getUUID());
        if (s != null) s.prepare(m, now);
    }

    /** {@code m} was cast: an attack uses the opening up, and a movement spell from the loadout makes one. */
    static void cast(ServerPlayer p, MoveDef m, long now, boolean dodgeKey) {
        if (!dodgeKey && FairFights.opens(m) == FairFights.Opening.MOVEMENT) {
            if (FairFights.openingDamage(FairFights.Opening.MOVEMENT) > 1)
                STATES.computeIfAbsent(p.getUUID(), k -> new State()).open(FairFights.Opening.MOVEMENT, now);
            return;
        }
        var s = STATES.get(p.getUUID());
        if (s != null) s.spend(m);
    }

    /** {@code source} slowed a foe for {@code ticks}; the half-second drag of Control magics is too short to count. */
    static void slowed(Entity source, int ticks, long now) {
        if (!(source instanceof ServerPlayer p) || ticks < 20) return;
        var s = STATES.get(p.getUUID());
        if (s != null && s.control != null) control(p, s.control, now);
    }

    /** {@code m} holds or slows a foe now. */
    static void control(ServerPlayer p, MoveDef m, long now) {
        if (FairFights.opens(m) != FairFights.Opening.CONTROL
                || FairFights.openingDamage(FairFights.Opening.CONTROL) <= 1) return;
        var s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        if (!s.landed.add(m.id())) return;
        s.open(FairFights.Opening.CONTROL, now);
        if (p.connection != null) ModNetwork.sync(p);
    }

    static double damage(ServerPlayer p, MoveDef m, long now) {
        var s = STATES.get(p.getUUID());
        return s == null ? 1 : s.damage(m, now);
    }

    /** What the HUD shows. */
    public static Snapshot snapshot(UUID player, long now) {
        var s = player == null ? null : STATES.get(player);
        return s == null ? Snapshot.NONE : s.snapshot(now);
    }

    static void clear(UUID player) {
        STATES.remove(player);
    }

    static void reset() {
        STATES.clear();
    }
}
