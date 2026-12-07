package com.arcaneguilds.magic.kit;

import java.util.List;

/**
 * One school, as loaded from {@code data/<ns>/magic/schools/<name>.json}.
 *
 * @param path         caster, holder or transformation
 * @param starterMoves move ids, slot 1 first
 * @param legacyKit    true while the school still has its one 0.8.x move (step 1.3 adds the second
 *                     and clears this). Kit-rule problems are then logged instead of disabling it.
 */
public record SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit) {
    public enum Path {
        CASTER,
        HOLDER,
        TRANSFORMATION
    }

    public SchoolDef {
        starterMoves = starterMoves == null ? List.of() : List.copyOf(starterMoves);
    }
}
