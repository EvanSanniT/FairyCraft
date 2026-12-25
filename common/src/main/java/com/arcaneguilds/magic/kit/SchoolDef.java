package com.arcaneguilds.magic.kit;

import com.arcaneguilds.magic.progress.StatWeights;

import java.util.List;

/**
 * One school, as loaded from {@code data/<ns>/magic/schools/<name>.json}.
 *
 * @param path         caster, holder or transformation
 * @param starterMoves move ids, slot 1 first
 * @param poolMoves    moves this school can learn later (phase 2); never castable or shown before then
 * @param legacyKit    true while the school still has its one 0.8.x move (step 1.3 adds the second
 *                     and clears this). Kit-rule problems are then logged instead of disabling it.
 * @param statWeights  relative growth weights across the seven stats for automatic leveling
 * @param grows        step 2.7 moves that grow: pool move id -> the move it grows from (learned when the
 *                     parent reaches move level {@code com.arcaneguilds.magic.MoveGrowth#GROW_AT})
 * @param arsenal      step 2.7 Arsenal shelf entries this magic can collect
 * @param role         step 2.8 fighting role (attacker, tank, speed, control, support)
 * @param fullForms    step 2.10 full transformations (Prestige I and up): equipped in the Forms tab, taken with
 *                     V, each with its own loadout; never in a spell slot
 * @param chainName    step 3.11 callout text shown when a 3-move chain lands (defaults to {@code "Chain!"})
 * @param movementMoves step 3.12b per-school movement spells outside the 4 loadout slots (Level 1 + Rank C)
 * @param startItems   Holder items (Evan, Dec 24): the Arsenal entries a new mage of this school starts with. When it
 *                     isn't empty, EVERY spell of the school belongs to an item; the rules are in
 *                     {@code com.arcaneguilds.magic.HolderItems}
 */
public record SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit,
                        List<String> poolMoves, StatWeights statWeights, java.util.Map<String, String> grows,
                        List<ArsenalEntry> arsenal, MagicRole role, List<String> fullForms, boolean wip, LostDef lost,
                        java.util.Map<ArsenalEntry.Rarity, Integer> arsenalTarget, String chainName,
                        List<String> movementMoves, List<String> startItems) {
    /** True when every spell of this school belongs to an item, so empty hands cast nothing but the dodge. */
    public boolean itemsOnly() {
        return !startItems.isEmpty();
    }

    public SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit,
                     List<String> poolMoves, StatWeights statWeights, java.util.Map<String, String> grows,
                     List<ArsenalEntry> arsenal, MagicRole role, List<String> fullForms, boolean wip, LostDef lost,
                     java.util.Map<ArsenalEntry.Rarity, Integer> arsenalTarget, String chainName,
                     List<String> movementMoves) {
        this(id, path, lostMagic, starterMoves, legacyKit, poolMoves, statWeights, grows, arsenal, role, fullForms,
                wip, lost, arsenalTarget, chainName, movementMoves, List.of());
    }
    public SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit,
                     List<String> poolMoves, StatWeights statWeights, java.util.Map<String, String> grows,
                     List<ArsenalEntry> arsenal, MagicRole role, List<String> fullForms, boolean wip, LostDef lost,
                     java.util.Map<ArsenalEntry.Rarity, Integer> arsenalTarget, String chainName) {
        this(id, path, lostMagic, starterMoves, legacyKit, poolMoves, statWeights, grows, arsenal, role, fullForms,
                wip, lost, arsenalTarget, chainName, List.of());
    }
    public SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit,
                     List<String> poolMoves, StatWeights statWeights, java.util.Map<String, String> grows,
                     List<ArsenalEntry> arsenal, MagicRole role, List<String> fullForms, boolean wip, LostDef lost,
                     java.util.Map<ArsenalEntry.Rarity, Integer> arsenalTarget) {
        this(id, path, lostMagic, starterMoves, legacyKit, poolMoves, statWeights, grows, arsenal, role, fullForms,
                wip, lost, arsenalTarget, "Chain!");
    }

    public SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit,
                     List<String> poolMoves, StatWeights statWeights, java.util.Map<String, String> grows,
                     List<ArsenalEntry> arsenal, MagicRole role, List<String> fullForms, boolean wip, LostDef lost) {
        this(id, path, lostMagic, starterMoves, legacyKit, poolMoves, statWeights, grows, arsenal, role, fullForms,
                wip, lost, java.util.Map.of(), "Chain!");
    }

    public SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit,
                     List<String> poolMoves, StatWeights statWeights, java.util.Map<String, String> grows,
                     List<ArsenalEntry> arsenal, MagicRole role, List<String> fullForms) {
        this(id, path, lostMagic, starterMoves, legacyKit, poolMoves, statWeights, grows, arsenal, role, fullForms, false, null, java.util.Map.of());
    }

    public SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit,
                     List<String> poolMoves, StatWeights statWeights, java.util.Map<String, String> grows,
                     List<ArsenalEntry> arsenal, MagicRole role) {
        this(id, path, lostMagic, starterMoves, legacyKit, poolMoves, statWeights, grows, arsenal, role, List.of());
    }

    public SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit,
                     List<String> poolMoves, StatWeights statWeights, java.util.Map<String, String> grows,
                     List<ArsenalEntry> arsenal) {
        this(id, path, lostMagic, starterMoves, legacyKit, poolMoves, statWeights, grows, arsenal, MagicRole.NONE);
    }

    public SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit,
                     List<String> poolMoves, StatWeights statWeights) {
        this(id, path, lostMagic, starterMoves, legacyKit, poolMoves, statWeights, java.util.Map.of(), List.of());
    }

    public SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit) {
        this(id, path, lostMagic, starterMoves, legacyKit, List.of(), StatWeights.BALANCED);
    }

    public SchoolDef(String id, Path path, boolean lostMagic, List<String> starterMoves, boolean legacyKit,
                     List<String> poolMoves) {
        this(id, path, lostMagic, starterMoves, legacyKit, poolMoves, StatWeights.BALANCED);
    }

    /** The shelf entry with this id, or null. */
    public ArsenalEntry arsenalEntry(String entryId) {
        for (var e : arsenal) if (e.id().equals(entryId)) return e;
        return null;
    }

    public enum Path {
        CASTER,
        HOLDER,
        TRANSFORMATION,
        MISC
    }

    public SchoolDef {
        starterMoves = starterMoves == null ? List.of() : List.copyOf(starterMoves);
        poolMoves = poolMoves == null ? List.of() : List.copyOf(poolMoves);
        fullForms = fullForms == null ? List.of() : List.copyOf(fullForms);
        statWeights = statWeights == null ? StatWeights.BALANCED : statWeights;
        grows = grows == null ? java.util.Map.of() : java.util.Map.copyOf(grows);
        arsenal = arsenal == null ? List.of() : List.copyOf(arsenal);
        role = role == null ? MagicRole.NONE : role;
        arsenalTarget = arsenalTarget == null ? java.util.Map.of() : java.util.Map.copyOf(arsenalTarget);
        chainName = chainName == null || chainName.isBlank() ? "Chain!" : chainName;
        movementMoves = movementMoves == null ? List.of() : List.copyOf(movementMoves);
        startItems = startItems == null ? List.of() : List.copyOf(startItems);
    }
}
