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

    /** True when {@code moveId} is a Take Over soul's partial form (drawn with G, never slotted). */
    public static boolean isDrawnSoulForm(com.arcaneguilds.magic.kit.SchoolDef def, String moveId) {
        if (def == null || moveId == null || moveId.isEmpty()) return false;
        for (var e : def.arsenal()) if (e.isSoul() && moveId.equals(e.form())) return true;
        return false;
    }

    /** True when {@code moveId} belongs to {@code school}: one of its starters, its pool, or (Holder items) its items. */
    public static boolean ofSchool(KitCatalog catalog, School school, String moveId) {
        if (school == null || moveId == null) return false;
        var def = catalog.schools().get(school.id);
        MoveDef m = catalog.move(moveId);
        if (def == null || m == null) return false;
        return def.starterMoves().contains(moveId) || def.poolMoves().contains(moveId)
                || def.itemsOnly() && def.id().equals(m.school()) && ItemKits.owner(catalog, m) != null;
    }

    /** Starters first, then learned moves of the mage's own magic, each once. */
    public static List<MoveDef> known(KitCatalog catalog, MagicData d) {
        if (d == null || d.school == null) return new ArrayList<>();
        var def = catalog.schools().get(d.school.id);
        if (def == null) return new ArrayList<>();
        var out = new java.util.LinkedHashMap<String, MoveDef>();
        // Where every spell belongs to an item, the shelf below says what this mage can cast.
        for (String id : def.itemsOnly() ? List.<String>of() : def.starterMoves()) {
            MoveDef m = catalog.move(id);
            if (m != null) out.putIfAbsent(m.id(), m);
        }
        for (String id : def.itemsOnly() ? List.<String>of() : d.loadout().learned()) {
            if (!ofSchool(catalog, d.school, id)) continue;
            MoveDef m = catalog.move(id);
            out.putIfAbsent(m.id(), m);
        }
        // Step 2.9: moves taught by Arsenal entries (a soul's spells and partial form, a card, a weapon).
        // Step 3.10: drawn souls enter their partial form via G (like Requip weapons), so skip their partial form here.
        for (String id : ArsenalRules.taughtMoves(catalog, d)) {
            if (isDrawnSoulForm(def, id)) continue;
            MoveDef m = catalog.move(id);
            if (m == null || !d.school.id.equals(m.school()) || slotless(m)) continue;
            out.putIfAbsent(m.id(), m);
        }
        // Step 2.11: each full transformation the mage can equip brings its full-form spells (Evil Spark in
        // Satan Soul). They only go in that form's loadout; formChoices and active() keep them out of the rest.
        for (MoveDef full : FormSlots.equippable(catalog, d))
            for (MoveDef m : formSpells(catalog, full))
                if (d.school.id.equals(m.school())) out.putIfAbsent(m.id(), m);
        // Step 2.14: each item on the shelf brings its own spells; they only go in that item's loadout.
        for (var item : ArsenalRules.shelf(catalog, d))
            for (MoveDef m : HolderItems.opened(catalog, d, item))
                if (d.school.id.equals(m.school())) out.putIfAbsent(m.id(), m);
        return new ArrayList<>(out.values());
    }

    // ---------------------------------------------------------------- step 2.9: form loadouts

    /**
     * Step 2.9 (Evan, Dec 9): a move that only works inside its transformation (Evil Explosion in Satan
     * Soul). It names the form in {@code "form"} and sets {@code "form_only": true} in its behavior.
     */
    public static boolean isFormOnly(MoveDef m) {
        return m != null && m.form() != null && !m.form().isEmpty() && m.behavior().flag("form_only", false);
    }

    /** The form key a held form move stands for ({@code "form"} in its JSON, else its own id). */
    public static String formKey(MoveDef heldForm) {
        if (heldForm == null) return "";
        return heldForm.form() != null && !heldForm.form().isEmpty() ? heldForm.form() : heldForm.id();
    }

    /** Evan (Dec 10): each full form should eventually carry this many spells of its own. */
    public static final int FULL_FORM_SPELLS = 4;

    /** A full form's own spells, in a steady order (slot, then id); step 2.12. */
    public static List<MoveDef> formSpells(KitCatalog catalog, MoveDef full) {
        return catalog.movesOfForm(formKey(full)).stream()
                .filter(m -> belongsTo(m, full) && full.school().equals(m.school()))
                .sorted(java.util.Comparator.comparingInt(MoveDef::slot).thenComparing(MoveDef::id))
                .toList();
    }

    /** True when form-only move {@code m} belongs to held form {@code heldForm}. */
    public static boolean belongsTo(MoveDef m, MoveDef heldForm) {
        return isFormOnly(m) && heldForm != null && m.form().equals(formKey(heldForm));
    }

    /**
     * Step 2.10 (Evan, Dec 9): a FULL transformation never takes a spell slot. V transforms into the one
     * equipped in the Forms tab, and V again lets it go. Partial forms (Iron Bull) are ordinary spells.
     */
    public static boolean slotless(MoveDef m) {
        return FormSlots.isFullForm(m);
    }

    /** Moves that can go in {@code heldForm}'s loadout: its own form-only moves, then the mage's other spells. */
    public static List<MoveDef> formChoices(KitCatalog catalog, MagicData d, MoveDef heldForm) {
        return formChoices(known(catalog, d), heldForm);
    }

    /** The same from the moves this mage knows, for callers that go through every form. */
    public static List<MoveDef> formChoices(List<MoveDef> known, MoveDef heldForm) {
        var out = new ArrayList<MoveDef>();
        if (heldForm == null) return out;
        for (MoveDef m : known) if (belongsTo(m, heldForm)) out.add(m);
        for (MoveDef m : known)
            if (!isFormOnly(m) && !slotless(m)) out.add(m);
        return out;
    }

    /** Held transformations with a loadout of their own: the ones the mage can equip. */
    public static List<MoveDef> loadoutForms(KitCatalog catalog, MagicData d) {
        return FormSlots.equippable(catalog, d);
    }

    /**
     * What casts while in {@code heldForm}: its saved form loadout, or (unsaved) its form-only moves and then
     * the normal loadout's moves, up to every slot the rank carries.
     */
    public static List<MoveDef> activeInForm(KitCatalog catalog, MagicData d, MoveDef heldForm) {
        return activeInForm(catalog, d, heldForm, formChoices(catalog, d, heldForm));
    }

    /** The same from the form's {@link #formChoices}. */
    public static List<MoveDef> activeInForm(KitCatalog catalog, MagicData d, MoveDef heldForm, List<MoveDef> choices) {
        var out = new ArrayList<MoveDef>();
        if (d == null || d.school == null || heldForm == null) return out;
        int room = slots(d);
        var saved = d.loadout().formSlots(heldForm.id());
        for (String id : saved) {
            if (out.size() >= room) break;
            MoveDef m = catalog.move(id);
            if (m != null && choices.contains(m) && !out.contains(m)) out.add(m);
        }
        if (saved.isEmpty()) {
            for (MoveDef m : choices) {
                if (out.size() >= room) break;
                if (belongsTo(m, heldForm)) out.add(m);
            }
            for (MoveDef m : active(catalog, d)) {
                if (out.size() >= room) break;
                if (choices.contains(m) && !out.contains(m)) out.add(m);
            }
        }
        return out;
    }

    /** Why {@code ids} can't be {@code heldForm}'s loadout, or null. */
    public static String formProblem(KitCatalog catalog, MagicData d, MoveDef heldForm, List<String> ids) {
        if (d == null || d.school == null) return "Pick your magic first.";
        if (heldForm == null || !loadoutForms(catalog, d).contains(heldForm)) return "You can't take that form.";
        if (ids == null) return "Keep at least one move.";
        int room = slots(d);
        if (ids.size() > room) return "Your rank carries " + room + " moves.";
        var choices = formChoices(catalog, d, heldForm);
        Set<String> seen = new HashSet<>();
        int signatures = 0;
        for (String id : ids) {
            MoveDef m = catalog.move(id);
            if (m == null || !known(catalog, d).contains(m)) return "You haven't learned that move.";
            if (!choices.contains(m)) return isFormOnly(m) ? "That move belongs to another form."
                    : "Full transformations have their own key, not a slot.";
            if (!seen.add(id)) return "Each move goes in one slot.";
            if (m.signature()) signatures++;
        }
        if (signatures > 1) return "Only one signature move at a time.";
        return null;
    }

    /** Saves {@code heldForm}'s loadout; false (nothing changes) when {@link #formProblem} finds one. */
    public static boolean setForm(KitCatalog catalog, MagicData d, MoveDef heldForm, List<String> ids) {
        if (formProblem(catalog, d, heldForm, ids) != null) return false;
        d.setLoadout(d.loadout().withFormSlots(heldForm.id(), ids));
        return true;
    }

    /** The moves that cast, in slot order: the saved loadout cut to the rank's slots, or the starters. */
    public static List<MoveDef> active(KitCatalog catalog, MagicData d) {
        var out = new ArrayList<MoveDef>();
        if (d == null || d.school == null || HolderItems.linked(catalog, d)) return out;   // empty hands cast nothing
        var known = known(catalog, d);
        int max = slots(d);
        for (String id : d.loadout().slots()) {
            if (out.size() >= max) break;
            MoveDef m = catalog.move(id);
            if (m != null && known.contains(m) && (!isFormOnly(m) || ItemKits.quickDraw(catalog, d, m)) && !slotless(m)
                    && !out.contains(m)) out.add(m);
        }
        if (out.isEmpty()) {
            // No saved loadout (older saves) or nothing valid left: the starters, as before step 2.6,
            // without full forms (step 2.10: they go on V) or moves that need one.
            var def = catalog.schools().get(d.school.id);
            if (def != null)
                for (int slot = 1; slot <= 2; slot++) {
                    MoveDef m = catalog.starter(d.school.id, slot);
                    if (m != null && !isFormOnly(m) && !slotless(m) && !out.contains(m)) out.add(m);
                }
        }
        return out;
    }

    /** Why {@code ids} can't be this mage's loadout, or null when it can. */
    public static String problem(KitCatalog catalog, MagicData d, List<String> ids) {
        if (d == null || d.school == null) return "Pick your magic first.";
        if (HolderItems.linked(catalog, d)) return "Your spells sit on your items. Pick an item to change its loadout.";
        if (ids == null || ids.isEmpty()) return "Keep at least one move.";
        int max = slots(d);
        if (ids.size() > max) return "Your rank carries " + max + " moves.";
        var known = known(catalog, d);
        Set<String> seen = new HashSet<>();
        int signatures = 0;
        for (String id : ids) {
            MoveDef m = catalog.move(id);
            if (m == null || !known.contains(m)) return "You haven't learned that move.";
            if (isFormOnly(m) && !ItemKits.quickDraw(catalog, d, m)) return "That move only works in its form. Put it in the form's loadout.";
            if (slotless(m)) return "Full transformations have their own key, not a slot.";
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
        if (index < 0 || index >= MagicData.Loadout.PRESETS || d.school == null || HolderItems.linked(catalog, d)) return false;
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

    /**
     * A starter that later became a pool move (Evan, Dec 11: Purple Rain moved later, Fire Blast is Fire's first
     * spell) stays learned for mages who already carry it, so nobody loses a move they had. Returns true when
     * something was learned.
     */
    public static boolean keepCarriedMoves(KitCatalog catalog, MagicData d) {
        if (d == null || d.school == null) return false;
        var def = catalog.schools().get(d.school.id);
        if (def == null || def.itemsOnly()) return false;   // HolderItems.start looks after those
        boolean changed = false;
        for (String id : d.loadout().slots())
            if (id != null && def.poolMoves().contains(id) && !d.loadout().learned().contains(id))
                changed |= learn(catalog, d, id);
        return changed;
    }

    /** Step 4.5 spell wheel: the slot list after putting {@code pick} into {@code slot}; a move carried elsewhere trades places. */
    public static List<String> place(List<String> active, int slot, String pick) {
        var next = new ArrayList<>(active);
        while (next.size() <= slot) next.add("");
        int was = next.indexOf(pick);
        String old = next.get(slot);
        next.set(slot, pick);
        if (was >= 0 && was != slot) next.set(was, old);
        next.removeIf(String::isEmpty);
        return next;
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
        if (HolderItems.linked(catalog, d)) {
            var item = ItemKits.owner(catalog, m);
            if (item == null) return "This scroll teaches nothing you can learn.";
            return ItemKits.item(catalog, d, item.id()) == null ? "This spell belongs to " + item.title() + ". Find it first." : null;
        }
        if (!ofSchool(catalog, d.school, m.id()) || m.behavior().flag("item", false) || isFormOnly(m))
            return "This scroll teaches nothing you can learn.";
        // Step 4.5: the rank (or prestige) says when a pool move's scroll can be read.
        return PoolLadder.tooEarly(catalog.schools().get(d.school.id), m.id(), d.level(), d.prestige());
    }

    /** Op support ({@code /fc move revoke}): forgets a learned move and takes it out of the loadout. */
    public static boolean forget(MagicData d, String moveId) {
        if (!d.loadout().learned().contains(moveId)) return false;
        var learned = new ArrayList<>(d.loadout().learned());
        learned.remove(moveId);
        var slots = new ArrayList<>(d.loadout().slots());
        slots.remove(moveId);
        var forms = new java.util.LinkedHashMap<String, List<String>>();
        for (var e : d.loadout().formSlots().entrySet()) {
            var f = new ArrayList<>(e.getValue());
            f.remove(moveId);
            forms.put(e.getKey(), f);
        }
        d.setLoadout(new MagicData.Loadout(slots, d.loadout().presets(), learned, forms));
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

    /** Staff test setups: loadout changes anywhere, on or off. */
    public static void setBypass(ServerPlayer p, boolean on) {
        if (on) BYPASS.add(p.getUUID());
        else BYPASS.remove(p.getUUID());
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
