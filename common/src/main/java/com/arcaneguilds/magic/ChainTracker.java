package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Step 3.11 Part A: server-side per-mage chain tracker. Three different moves of the caster's own
 * magic hitting within 80 ticks grant +25% damage on the 3rd hit and trigger the school's callout.
 * Transient state only (not persisted in saves).
 */
public final class ChainTracker {
    private ChainTracker() {}

    public static final int WINDOW_TICKS = 80;
    public static final int CHAIN_LENGTH = 3;
    public static final float BONUS = 1.25f;
    public static final int CALLOUT_TICKS = 40;

    public record Snapshot(int count, long until) {
        public static final Snapshot EMPTY = new Snapshot(0, 0);
    }

    public record Result(int count, long until, boolean completed, boolean changed) {}

    static final class State {
        final List<String> moves = new ArrayList<>(CHAIN_LENGTH);
        long windowUntil;
        String lastCastMove = "";
        long lastCastStamp = Long.MIN_VALUE;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    public static void clear(UUID playerId) {
        if (playerId != null) STATES.remove(playerId);
    }

    public static void reset() {
        STATES.clear();
    }

    /** True when {@code move} counts toward the caster's school chain (excludes Weapon Arts and non-school moves). */
    public static boolean counts(MagicData data, MoveDef move, KitCatalogLike kits) {
        if (data == null || !data.hasChosen() || move == null) return false;
        if (!data.school.id.equals(move.school())) return false;
        SchoolDef def = kits.school(data.school.id);
        return !isWeaponArt(def, move);
    }

    public static boolean counts(MagicData data, MoveDef move) {
        if (data == null || !data.hasChosen() || move == null) return false;
        if (!data.school.id.equals(move.school())) return false;
        SchoolDef def = MagicKits.active().schools().get(data.school.id);
        return !isWeaponArt(def, move);
    }

    static boolean isWeaponArt(SchoolDef def, MoveDef move) {
        if (def == null || move == null) return false;
        for (ArsenalEntry entry : def.arsenal()) {
            if (entry.weapon() != null && move.id().equals(entry.weapon().art())) return true;
        }
        return false;
    }

    @FunctionalInterface
    interface KitCatalogLike {
        SchoolDef school(String id);
    }

    /** Pure check: true when this hit would be the 3rd distinct move within the 80-tick window. */
    public static boolean wouldComplete(UUID playerId, String moveId, long now, long castStamp) {
        if (playerId == null || moveId == null || moveId.isEmpty()) return false;
        State s = STATES.get(playerId);
        if (s == null || now > s.windowUntil || s.moves.size() != CHAIN_LENGTH - 1) return false;
        if (moveId.equals(s.lastCastMove) && castStamp == s.lastCastStamp) return false;
        return !s.moves.contains(moveId);
    }

    /** Records a landed qualifying hit and returns the updated counter state (resets on 3). */
    public static Result recordHit(UUID playerId, String moveId, long now, long castStamp) {
        if (playerId == null || moveId == null || moveId.isEmpty()) return new Result(0, 0, false, false);
        State s = STATES.computeIfAbsent(playerId, ignored -> new State());
        if (now > s.windowUntil) s.moves.clear();
        if (moveId.equals(s.lastCastMove) && castStamp == s.lastCastStamp) {
            return s.moves.isEmpty()
                    ? new Result(0, 0, false, false)
                    : new Result(s.moves.size(), s.windowUntil, false, false);
        }
        s.lastCastMove = moveId;
        s.lastCastStamp = castStamp;
        if (s.moves.contains(moveId)) {
            return new Result(s.moves.size(), s.windowUntil, false, false);
        }
        s.moves.add(moveId);
        s.windowUntil = now + WINDOW_TICKS;
        if (s.moves.size() >= CHAIN_LENGTH) {
            s.moves.clear();
            s.windowUntil = 0;
            return new Result(0, 0, true, true);
        }
        return new Result(s.moves.size(), s.windowUntil, false, true);
    }

    /** Current HUD counter snapshot at {@code now} (expires after 80 ticks). */
    public static Snapshot snapshot(UUID playerId, long now) {
        if (playerId == null) return Snapshot.EMPTY;
        State s = STATES.get(playerId);
        if (s == null || s.moves.isEmpty() || now > s.windowUntil) return Snapshot.EMPTY;
        return new Snapshot(s.moves.size(), s.windowUntil);
    }
}
