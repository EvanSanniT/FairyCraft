package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.MageRank;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Step 2.6: the move loadout (Pokémon style). A mage carries 2 moves at rank D, 3 at C and 4 from B
 * (prestiged mages keep 4), out of the starters plus moves they learned; at most one signature move.
 * Moves change only at the guild hall: until Brad's hall exists, beside an op-placed Loadout Lacrima.
 */
public final class LoadoutRules {
    private LoadoutRules() {}

    /** Blocks around a Loadout Lacrima where swapping works. */
    public static final int LACRIMA_RANGE = 6;

    /** Slots by rank: D 2, C 3, B and above 4; any prestige keeps 4. */
    public static int slots(int level, int prestige) {
        if (prestige >= 1) return 4;
        return switch (MageRank.forLevel(Math.max(1, level))) {
            case D -> 2;
            case C -> 3;
            default -> 4;
        };
    }

    public static int slots(MagicData d) {
        return slots(d.level(), d.prestige());
    }

    /** The rank letter that opens slot {@code n} (1-based) for an unprestiged mage: "", "", "C", "B". */
    public static String rankFor(int slot) {
        return slot <= 2 ? "" : slot == 3 ? "C" : "B";
    }

    /** True when {@code moveId} belongs to {@code school}: one of its starters or its pool. */
    public static boolean ofSchool(KitCatalog catalog, School school, String moveId) {
        if (school == null || moveId == null) return false;
        var def = catalog.schools().get(school.id);
        return def != null && (def.starterMoves().contains(moveId) || def.poolMoves().contains(moveId))
                && catalog.move(moveId) != null;
    }

    /** Starters first, then learned moves of the mage's own magic, each once. */
    public static List<MoveDef> known(KitCatalog catalog, MagicData d) {
        var out = new ArrayList<MoveDef>();
        if (d == null || d.school == null) return out;
        var def = catalog.schools().get(d.school.id);
        if (def == null) return out;
        for (String id : def.starterMoves()) {
            MoveDef m = catalog.move(id);
            if (m != null && !out.contains(m)) out.add(m);
        }
        for (String id : d.loadout().learned()) {
            if (!ofSchool(catalog, d.school, id)) continue;
            MoveDef m = catalog.move(id);
            if (!out.contains(m)) out.add(m);
        }
        return out;
    }

    /** The moves that cast, in slot order: the saved loadout cut to the rank's slots, or the starters. */
    public static List<MoveDef> active(KitCatalog catalog, MagicData d) {
        var out = new ArrayList<MoveDef>();
        if (d == null || d.school == null) return out;
        var known = known(catalog, d);
        int max = slots(d);
        for (String id : d.loadout().slots()) {
            if (out.size() >= max) break;
            MoveDef m = catalog.move(id);
            if (m != null && known.contains(m) && !out.contains(m)) out.add(m);
        }
        if (out.isEmpty()) {
            // No saved loadout (older saves) or nothing valid left: the starters, as before step 2.6.
            var def = catalog.schools().get(d.school.id);
            if (def != null)
                for (int slot = 1; slot <= 2; slot++) {
                    MoveDef m = catalog.starter(d.school.id, slot);
                    if (m != null && !out.contains(m)) out.add(m);
                }
        }
        return out;
    }

    /** Why {@code ids} can't be this mage's loadout, or null when it can. */
    public static String problem(KitCatalog catalog, MagicData d, List<String> ids) {
        if (d == null || d.school == null) return "Pick your magic first.";
        if (ids == null || ids.isEmpty()) return "Keep at least one move.";
        int max = slots(d);
        if (ids.size() > max) return "Your rank carries " + max + " moves.";
        var known = known(catalog, d);
        Set<String> seen = new HashSet<>();
        int signatures = 0;
        for (String id : ids) {
            MoveDef m = catalog.move(id);
            if (m == null || !known.contains(m)) return "You haven't learned that move.";
            if (!seen.add(id)) return "Each move goes in one slot.";
            if (m.signature()) signatures++;
        }
        if (signatures > 1) return "Only one signature move at a time.";
        return null;
    }

    /** Saves {@code ids} as the loadout; false (nothing changes) when {@link #problem} finds one. */
    public static boolean set(KitCatalog catalog, MagicData d, List<String> ids) {
        if (problem(catalog, d, ids) != null) return false;
        d.setLoadout(d.loadout().withSlots(ids));
        return true;
    }

    /** Saves the current loadout (as it casts) into preset {@code index} (0-2). */
    public static boolean savePreset(KitCatalog catalog, MagicData d, int index) {
        if (index < 0 || index >= MagicData.Loadout.PRESETS || d.school == null) return false;
        var ids = active(catalog, d).stream().map(MoveDef::id).toList();
        d.setLoadout(d.loadout().withPreset(index, ids));
        return true;
    }

    /** Loads preset {@code index}; moves the rank no longer carries are cut, unknown moves refuse the load. */
    public static boolean loadPreset(KitCatalog catalog, MagicData d, int index) {
        if (index < 0 || index >= MagicData.Loadout.PRESETS) return false;
        var ids = d.loadout().presets().get(index);
        if (ids.isEmpty()) return false;
        var cut = ids.subList(0, Math.min(ids.size(), slots(d)));
        return set(catalog, d, cut);
    }

    /** Op support ({@code /fc move grant}); step 2.7's learning calls this too. */
    public static boolean learn(KitCatalog catalog, MagicData d, String moveId) {
        if (d.school == null || !ofSchool(catalog, d.school, moveId)) return false;
        if (d.loadout().learned().contains(moveId)) return true;
        var next = new ArrayList<>(d.loadout().learned());
        next.add(moveId);
        d.setLoadout(d.loadout().withLearned(next));
        return true;
    }

    /** Step 2.7 Spell Scroll: why {@code d} can't read a scroll of {@code m}, or null when they learn it. */
    public static String scrollProblem(KitCatalog catalog, MagicData d, MoveDef m) {
        if (m == null) return "The ink has faded. This scroll teaches nothing.";
        School school = School.find(m.school());
        String magic = school == null ? "another magic" : school.title().getString();
        if (d == null || !d.hasChosen() || !m.school().equals(d.schoolId()))
            return "Written in " + magic + ". Only its mages can read it.";
        if (known(catalog, d).contains(m)) return "You already know this move.";
        if (!ofSchool(catalog, d.school, m.id())) return "This scroll teaches nothing you can learn.";
        return null;
    }

    /** Op support ({@code /fc move revoke}): forgets a learned move and takes it out of the loadout. */
    public static boolean forget(MagicData d, String moveId) {
        if (!d.loadout().learned().contains(moveId)) return false;
        var learned = new ArrayList<>(d.loadout().learned());
        learned.remove(moveId);
        var slots = new ArrayList<>(d.loadout().slots());
        slots.remove(moveId);
        d.setLoadout(new MagicData.Loadout(slots, d.loadout().presets(), learned));
        return true;
    }

    // ---------------------------------------------------------------- where swapping works

    private static final List<Predicate<ServerPlayer>> SWAP_AREAS = new CopyOnWriteArrayList<>();
    private static final Set<UUID> BYPASS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    static {
        SWAP_AREAS.add(LoadoutRules::nearLacrima);
    }

    /** For the guild hall (Brad): any area check added here also allows loadout swaps. */
    public static void registerSwapArea(Predicate<ServerPlayer> area) {
        if (area != null) SWAP_AREAS.add(area);
    }

    public static boolean canSwap(ServerPlayer p) {
        if (p == null) return false;
        if (BYPASS.contains(p.getUUID())) return true;
        for (var area : SWAP_AREAS) if (area.test(p)) return true;
        return false;
    }

    /** {@code /fc loadout bypass}: toggles swapping anywhere for an op; returns the new state. */
    public static boolean toggleBypass(ServerPlayer p) {
        if (BYPASS.remove(p.getUUID())) return false;
        BYPASS.add(p.getUUID());
        return true;
    }

    public static void reset() {
        BYPASS.clear();
    }

    private static boolean nearLacrima(ServerPlayer p) {
        var lacrima = com.arcaneguilds.core.registry.ModRegistry.LOADOUT_LACRIMA.get();
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-LACRIMA_RANGE, -LACRIMA_RANGE, -LACRIMA_RANGE),
                c.offset(LACRIMA_RANGE, LACRIMA_RANGE, LACRIMA_RANGE)))
            if (p.level().getBlockState(pos).is(lacrima)) return true;
        return false;
    }
}
