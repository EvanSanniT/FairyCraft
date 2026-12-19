package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.SchoolDef;
import com.arcaneguilds.magic.progress.MageRank;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 4.5 pool ladder (Phase 4 plan section 5): when a school's pool moves can be learned. Moves come from Spell
 * Scrolls (quests, drops); the rank only says when a scroll can be read.
 *
 * <p>The ladder counts a school's own pool moves in their {@code pool_moves} order, skipping moves that an Arsenal
 * entry teaches (souls, Requip armour, keys, weapons), which their items gate instead. With the 2 starters, rank D
 * holds 3 moves, then C, B, A and S add 5 each, Prestige I to IV add 1 each, and Prestige V adds the last 2
 * (the Legendary moves): 29, plus the school's two movement spells outside the slots.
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
        for (String id : def.poolMoves()) if (!taught.contains(id)) out.add(id);
        return out;
    }

    /** The rung for {@code moveId} in {@code def}, or null when the ladder doesn't gate it. */
    public static Step stepFor(SchoolDef def, String moveId) {
        int i = laddered(def).indexOf(moveId);
        return i < 0 ? null : step(i);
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
        var list = laddered(def);
        for (int i = 0; i < list.size(); i++)
            if (step(i).reached(d.level(), d.prestige()) && !d.loadout().learned().contains(list.get(i))) out.add(list.get(i));
        return out;
    }
}
