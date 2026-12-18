package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.MageRank;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Step 3.12b (Evan, Dec 11): per-school movement spells sit outside the 4 spell slots on the Dodge key.
 * Each school has two: a Level 1 dash with brief shot pass-through, and a Rank C school-specific evade.
 */
public final class MovementSpells {
    public static final int DEFAULT_PASS_THROUGH_TICKS = 6;

    private MovementSpells() {}

    public static boolean isMovementSpell(MoveDef m) {
        return m != null && m.behavior().flag("dodge", false);
    }

    public static boolean isRankC(MoveDef m) {
        if (m == null) return false;
        return m.behavior().integer("dodge_tier", 1) >= 2
                || "C".equalsIgnoreCase(m.behavior().text("rank", ""));
    }

    public static boolean unlockedRankC(int level, int prestige) {
        return prestige >= 1 || MageRank.forLevel(Math.max(1, level)).ordinal() >= MageRank.C.ordinal();
    }

    public static boolean unlocked(MagicData d, MoveDef m) {
        if (!isMovementSpell(m)) return true;
        if (d == null || !d.hasChosen()) return false;
        return !isRankC(m) || unlockedRankC(d.level(), d.prestige());
    }

    public static List<MoveDef> forSchool(KitCatalog catalog, String schoolId) {
        var out = new ArrayList<MoveDef>();
        if (catalog == null || schoolId == null) return out;
        var def = catalog.schools().get(schoolId);
        if (def == null) return out;
        for (String id : def.movementMoves()) {
            MoveDef m = catalog.move(id);
            if (m != null) out.add(m);
        }
        return out;
    }

    public static MoveDef resolve(KitCatalog catalog, MagicData d, String action,
                                  Map<UUID, Integer> preferredSlots, UUID playerId) {
        if (d == null || !d.hasChosen()) return null;
        var moves = forSchool(catalog, d.schoolId());
        if (moves.isEmpty()) return null;
        if ("dodge1".equals(action)) return moves.getFirst();
        if ("dodge2".equals(action)) return moves.size() > 1 ? moves.get(1) : moves.getFirst();
        int pick = preferredSlots == null || playerId == null ? 0 : preferredSlots.getOrDefault(playerId, 0);
        if (pick == 1) return moves.getFirst();
        if (pick == 2 && moves.size() > 1 && unlocked(d, moves.get(1))) return moves.get(1);
        for (int i = moves.size() - 1; i >= 0; i--) {
            MoveDef candidate = moves.get(i);
            if (unlocked(d, candidate)) return candidate;
        }
        return moves.getFirst();
    }

    /** The dash shown on the HUD: the Level 1 one on C (B casts the Rank C one, Shift+B the movement form), Evan Dec 18. */
    public static MoveDef active(KitCatalog catalog, MagicData d, Map<UUID, Integer> preferredSlots, UUID playerId) {
        return resolve(catalog, d, "dodge1", preferredSlots, playerId);
    }
}
