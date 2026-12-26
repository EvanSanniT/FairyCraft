package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Step 2.14 item loadouts (Evan, Dec 10): every item a Holder magic collects on its Arsenal shelf (a Requip
 * armour or weapon, a gun, a card, a Celestial key) carries spells of its own and its own loadout. The swap key
 * (G) draws the next item; while one is drawn the spell bar is that item's loadout, and its spells cast only
 * with it in hand. Item spells are form-only moves ({@code "form_only": true}) whose {@code "form"} is the
 * Arsenal entry id and whose behavior sets {@code "item": true}. A full transformation's loadout wins over an
 * item's. Per-item loadouts are saved in the loadout's form slots under the entry id.
 */
public final class ItemKits {
    private ItemKits() {}

    /** True for a spell that belongs to an Arsenal item. */
    public static boolean isItemSpell(MoveDef m) {
        return LoadoutRules.isFormOnly(m) && m.behavior().flag("item", false);
    }

    /**
     * Evan (Dec 24, "how they work in the show too"): a mage who owns an item can call on it in the middle of a fight.
     * Its spells may sit in any loadout; casting one puts that armour on, draws that weapon or opens that gate for the
     * spell, and what they held before comes back after. Souls keep their own rules.
     */
    public static boolean quickDraw(KitCatalog catalog, MagicData d, MoveDef m) {
        var owner = owner(catalog, m);
        if (owner == null || owner.isSoul() || item(catalog, d, owner.id()) == null) return false;
        return HolderItems.linked(catalog, d)
                ? HolderItems.carries(catalog, d, owner.id()) && has(HolderItems.opened(catalog, d, owner), m)
                : has(spells(catalog, owner), m);
    }

    /** By id, because a spell being cast can reach further than its entry in the kit (FairFights.grown). */
    private static boolean has(java.util.Collection<MoveDef> spells, MoveDef m) {
        for (MoveDef s : spells) if (s.id().equals(m.id())) return true;
        return false;
    }

    /** Step 3.10: true when this Arsenal entry is a Take Over soul with partial and full forms. */
    public static boolean isSoul(ArsenalEntry e) {
        return e != null && e.isSoul();
    }

    /** True when item spell {@code m} belongs to the Arsenal entry {@code entryId}. */
    public static boolean belongsTo(MoveDef m, String entryId) {
        return isItemSpell(m) && entryId != null && m.form().equals(entryId);
    }

    /** An item's own spells, in a steady order (its {@code item_order}, or else its slot, then id). */
    public static List<MoveDef> spells(KitCatalog catalog, ArsenalEntry item) {
        if (item == null) return List.of();
        return catalog.movesOfForm(item.id()).stream()
                .filter(m -> belongsTo(m, item.id()))
                .filter(m -> item.weapon() == null || !m.id().equals(item.weapon().art()))
                .filter(m -> item.weapon() == null || !m.id().equals(item.weapon().signature())
                        || item.rarity() == ArsenalEntry.Rarity.LEGENDARY)
                .sorted(java.util.Comparator.comparingInt((MoveDef m) -> m.behavior().integer("item_order", m.slot()))
                        .thenComparing(MoveDef::id))
                .toList();
    }

    /** The items on this mage's shelf that carry spells, in shelf order. */
    public static List<ArsenalEntry> items(KitCatalog catalog, MagicData d) {
        var out = new ArrayList<ArsenalEntry>();
        for (var e : ArsenalRules.shelf(catalog, d)) if (e.weapon() != null || !spells(catalog, e).isEmpty()) out.add(e);
        return out;
    }

    /** The item {@code entryId} if this mage holds it on their shelf and it carries spells, else null. */
    public static ArsenalEntry item(KitCatalog catalog, MagicData d, String entryId) {
        if (entryId == null || entryId.isEmpty()) return null;
        for (var e : ArsenalRules.shelf(catalog, d))
            if (e.id().equals(entryId)) return e.weapon() != null || !spells(catalog, e).isEmpty() ? e : null;
        return null;
    }

    /** What the swap key cycles through: the whole shelf, or the four items a mage carries when items hold every spell. */
    public static List<ArsenalEntry> cycle(KitCatalog catalog, MagicData d) {
        return HolderItems.linked(catalog, d) ? HolderItems.carried(catalog, d) : items(catalog, d);
    }

    /** The item after {@code current} in the swap order, or "" (empty hands) after the last one. */
    public static String next(KitCatalog catalog, MagicData d, String current) {
        return step(catalog, d, current, 1);
    }

    /** The item before {@code current} in the swap order, or "" (empty hands) before the first one. */
    public static String previous(KitCatalog catalog, MagicData d, String current) {
        return step(catalog, d, current, -1);
    }

    private static String step(KitCatalog catalog, MagicData d, String current, int by) {
        var order = new ArrayList<String>(List.of(""));
        for (var e : cycle(catalog, d)) order.add(e.id());
        return order.get(Math.floorMod(Math.max(0, order.indexOf(current)) + by, order.size()));
    }

    /**
     * What every item's loadout is made from. Working this out again for each item is what froze the server
     * (playtest 0.9.7), so anything that goes through the whole shelf takes it once.
     *
     * @param moves  the moves the mage knows
     * @param draws  ids of the ones they can quick-draw
     * @param normal their normal loadout
     */
    public record Known(List<MoveDef> moves, Set<String> draws, List<MoveDef> normal) {
        public static Known of(KitCatalog catalog, MagicData d) {
            var moves = LoadoutRules.known(catalog, d);
            var draws = new HashSet<String>();
            boolean linked = HolderItems.linked(catalog, d);
            for (var item : cycle(catalog, d))
                if (!item.isSoul()) for (MoveDef m : linked ? HolderItems.opened(catalog, d, item) : spells(catalog, item)) draws.add(m.id());
            return new Known(moves, draws, LoadoutRules.active(catalog, d));
        }
    }

    /** What can go in an item's loadout: its own spells, the mage's normal spells, then other items' spells. */
    public static List<MoveDef> choices(KitCatalog catalog, MagicData d, ArsenalEntry item) {
        return choices(Known.of(catalog, d), item);
    }

    public static List<MoveDef> choices(Known known, ArsenalEntry item) {
        var out = new ArrayList<MoveDef>();
        if (item == null) return out;
        for (MoveDef m : known.moves) if (belongsTo(m, item.id())) out.add(m);
        for (MoveDef m : known.moves) if (!LoadoutRules.isFormOnly(m) && !LoadoutRules.slotless(m)) out.add(m);
        for (MoveDef m : known.moves) if (known.draws.contains(m.id()) && !belongsTo(m, item.id())) out.add(m);
        return out;
    }

    /**
     * What casts while {@code item} is drawn: its saved loadout, or (unsaved) its own spells and then the
     * normal loadout's moves, up to every slot the rank carries.
     */
    public static List<MoveDef> active(KitCatalog catalog, MagicData d, ArsenalEntry item) {
        if (d == null || d.school == null || item == null) return new ArrayList<>();
        var known = Known.of(catalog, d);
        return active(catalog, d, item, known, choices(known, item));
    }

    /** The same from the item's {@link #choices}. */
    public static List<MoveDef> active(KitCatalog catalog, MagicData d, ArsenalEntry item, Known known, List<MoveDef> choices) {
        var out = new ArrayList<MoveDef>();
        if (d == null || d.school == null || item == null) return out;
        int room = LoadoutRules.slots(d);
        boolean linked = HolderItems.linked(catalog, d);
        int draws = HolderItems.quickDrawRoom(catalog, item);
        var saved = d.loadout().formSlots(item.id());
        for (String id : saved) {
            if (out.size() >= room) break;
            MoveDef m = catalog.move(id);
            if (m == null || !choices.contains(m) || out.contains(m)) continue;
            if (linked && !belongsTo(m, item.id()) && HolderItems.quickDraws(out, item) >= draws) continue;
            out.add(m);
        }
        if (linked) {
            // Spells that opened since the bar was saved fill its empty places, then quick draws.
            for (MoveDef m : choices) {
                if (out.size() >= room) break;
                if (!out.contains(m) && (belongsTo(m, item.id())
                        || HolderItems.quickDraws(out, item) < draws)) out.add(m);
            }
        } else if (saved.isEmpty()) {
            for (MoveDef m : choices) {
                if (out.size() >= room) break;
                if (belongsTo(m, item.id())) out.add(m);
            }
            for (MoveDef m : known.normal) {
                if (out.size() >= room) break;
                if (choices.contains(m) && !out.contains(m)) out.add(m);
            }
        }
        return out;
    }

    /** Why {@code ids} can't be {@code item}'s loadout, or null. */
    public static String problem(KitCatalog catalog, MagicData d, ArsenalEntry item, List<String> ids) {
        if (d == null || d.school == null) return "Pick your magic first.";
        if (item == null) return "That item isn't on your Arsenal shelf.";
        if (ids == null) return "Keep at least one move.";
        int room = LoadoutRules.slots(d);
        if (ids.size() > room) return "Your rank carries " + room + " moves.";
        var choices = choices(catalog, d, item);
        var known = LoadoutRules.known(catalog, d);
        boolean linked = HolderItems.linked(catalog, d);
        int draws = HolderItems.quickDrawRoom(catalog, item);
        Set<String> seen = new HashSet<>();
        int signatures = 0, quickDraws = 0;
        for (String id : ids) {
            MoveDef m = catalog.move(id);
            if (m == null || !known.contains(m)) return "You haven't learned that move.";
            if (linked && !belongsTo(m, item.id()) && ++quickDraws > draws)
                return HolderItems.tooManyQuickDraws(draws);
            if (!choices.contains(m)) return isItemSpell(m)
                    ? linked ? "Carry that spell's item first." : "That spell belongs to another item."
                    : LoadoutRules.slotless(m) ? "Full transformations have their own key, not a slot."
                    : "That move only works in its transformation.";
            if (!seen.add(id)) return "Each move goes in one slot.";
            if (m.signature()) signatures++;
        }
        if (signatures > 1) return "Only one signature move at a time.";
        return null;
    }

    /** Saves {@code item}'s loadout; false (nothing changes) when {@link #problem} finds one. */
    public static boolean set(KitCatalog catalog, MagicData d, ArsenalEntry item, List<String> ids) {
        if (problem(catalog, d, item, ids) != null) return false;
        d.setLoadout(d.loadout().withFormSlots(item.id(), ids));
        return true;
    }

    /** The entry an item spell belongs to, looked up on its magic's Arsenal list; null when none. */
    public static ArsenalEntry owner(KitCatalog catalog, MoveDef m) {
        if (!isItemSpell(m)) return null;
        var school = catalog.schools().get(m.school());
        return school == null ? null : school.arsenalEntry(m.form());
    }
}
