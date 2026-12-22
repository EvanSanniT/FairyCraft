package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.SchoolDef;
import com.arcaneguilds.magic.progress.MageRank;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Step 4.5 pool ladder (Phase 4 plan section 5): when a school's pool moves can be learned. Moves come from Spell
 * Scrolls (quests, drops); the rank only says when a scroll can be read.
 *
 * <p>The ladder counts a school's own pool moves in their {@code pool_moves} order, skipping moves that an Arsenal
 * entry teaches (souls, Requip armour, keys, weapons), which their items gate instead. With the 2 starters, rank D
 * holds 3 moves, then C, B, A and S add 5 each, Prestige I to IV add 1 each, and Prestige V adds the last 2
 * (the Legendary moves): 29, plus the school's two movement spells outside the slots.
 *
 * <p>Step 4.6: a move may pin itself to a prestige rung with {@code "ladder_prestige": 1..5} in its behavior (Iced
 * Shell sits on Prestige V wherever it is listed). Step 4.12 can likewise reserve a D–S slot with
 * {@code "ladder_rank"}. Unpinned moves fill the remaining slots in pool order.
 *
 * <p>Power balance step B4: a pinned move with {@code "ladder_extra": true} comes on top of the rung's usual moves (the
 * spells that Slayers can't eat).
 */
public final class PoolLadder {
    private PoolLadder() {}

    /** One rung: a rank letter at Prestige 0, or a prestige (1 to 5). */
    public record Step(MageRank rank, int prestige) {
        /** True when a mage at {@code level} and {@code prestige} may learn it. A prestiged mage has passed every rank. */
        public boolean reached(int level, int prestige) {
            if (this.prestige > 0) return prestige >= this.prestige;
            return prestige > 0 || level >= rank.minLevel;
        }

        public String label() {
            return prestige > 0 ? "Prestige " + MageRank.prestigeRoman(prestige) : "Rank " + rank.letter;
        }
    }

    /** Pool moves each rank adds (after the starters): D 1, C 5, B 5, A 5, S 5. */
    static final int[] RANK_ADDS = {1, 5, 5, 5, 5};
    static final MageRank[] RANKS = {MageRank.D, MageRank.C, MageRank.B, MageRank.A, MageRank.S};
    private static final int PLANNED_POOL_SLOTS = java.util.Arrays.stream(RANK_ADDS).sum() + 4 + 2;

    /** The rung for the {@code index}th laddered pool move (0-based). */
    public static Step step(int index) {
        int i = Math.max(0, index);
        for (int r = 0; r < RANKS.length; r++) {
            if (i < RANK_ADDS[r]) return new Step(RANKS[r], 0);
            i -= RANK_ADDS[r];
        }
        if (i < 4) return new Step(MageRank.S, i + 1);   // Prestige I to IV: one each
        return new Step(MageRank.S, 5);                   // Prestige V: the Legendary moves (and any beyond)
    }

    /** The school's pool moves that the ladder gates, in order (moves its Arsenal items teach are left out). */
    public static List<String> laddered(SchoolDef def) {
        var out = new ArrayList<String>();
        if (def == null) return out;
        var taught = new java.util.HashSet<String>();
        for (var e : def.arsenal()) {
            if (e.moves() != null) taught.addAll(e.moves());
            if (e.fullMoves() != null) taught.addAll(e.fullMoves());
            if (e.form() != null) taught.add(e.form());
            if (e.fullForm() != null) taught.add(e.fullForm());
        }
        var pinned = new ArrayList<String>();
        for (String id : def.poolMoves()) {
            var move = MagicKits.def(id);
            if (move == null || taught.contains(id) || move.behavior().flag("item", false)
                    || move.behavior().flag("form_only", false)) continue;
            if (pinnedPrestige(id) > 0) pinned.add(id);
            else out.add(id);
        }
        pinned.sort(java.util.Comparator.comparingInt(PoolLadder::pinnedPrestige));
        out.addAll(pinned);
        return out;
    }

    /** The prestige rung a move pins itself to ({@code behavior.ladder_prestige}), or 0 when it takes a counted rung. */
    public static int pinnedPrestige(String moveId) {
        var m = MagicKits.def(moveId);
        return m == null ? 0 : Math.clamp(m.behavior().integer("ladder_prestige", 0), 0, 5);
    }

    /** Step B4: an extra move opens at its pinned rung on top of the usual ones, so no other move has to wait longer. */
    private static boolean extra(String moveId) {
        return MagicKits.def(moveId).behavior().flag("ladder_extra", false);
    }

    private static Step pinnedStep(String id) {
        int prestige = pinnedPrestige(id);
        if (prestige > 0) return new Step(MageRank.S, prestige);
        String letter = MagicKits.def(id).behavior().text("ladder_rank", "");
        for (MageRank rank : RANKS) {
            if (rank.letter.equals(letter)) return new Step(rank, 0);
        }
        return null;
    }

    private static Map<String, Step> assignments(SchoolDef def) {
        var list = laddered(def);
        var reserved = new HashMap<Step, Integer>();
        var assigned = new LinkedHashMap<String, Step>();
        for (String id : list) {
            Step pin = pinnedStep(id);
            if (pin != null && !extra(id)) reserved.merge(pin, 1, Integer::sum);
            assigned.put(id, pin);
        }
        // Prestige V repeats from slot 26 onward. Two slots are reserved for it on the planned ladder.
        int index = 0;
        for (var entry : assigned.entrySet()) {
            if (entry.getValue() != null) continue;
            Step next = step(index++);
            while (index <= PLANNED_POOL_SLOTS && reserved.getOrDefault(next, 0) > 0) {
                reserved.compute(next, (key, count) -> count - 1);
                next = step(index++);
            }
            entry.setValue(next);
        }
        return assigned;
    }

    /** The rung for {@code moveId} in {@code def}, or null when the ladder doesn't gate it. */
    public static Step stepFor(SchoolDef def, String moveId) {
        return assignments(def).get(moveId);
    }

    /** Why a mage can't learn {@code moveId} yet, or null when the ladder allows it. */
    public static String tooEarly(SchoolDef def, String moveId, int level, int prestige) {
        Step s = stepFor(def, moveId);
        if (s == null || s.reached(level, prestige)) return null;
        return "Too advanced for you yet: this scroll opens at " + s.label() + ".";
    }

    /** The next laddered moves {@code d} could learn now and doesn't know, in ladder order (for scroll rewards). */
    public static List<String> learnableNow(SchoolDef def, MagicData d) {
        var out = new ArrayList<String>();
        if (def == null || d == null) return out;
        for (var entry : assignments(def).entrySet())
            if (entry.getValue().reached(d.level(), d.prestige()) && !d.loadout().learned().contains(entry.getKey()))
                out.add(entry.getKey());
        return out;
    }
}
