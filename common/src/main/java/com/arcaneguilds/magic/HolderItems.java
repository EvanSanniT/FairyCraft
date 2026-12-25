package com.arcaneguilds.magic;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Holder magic where every spell belongs to an item (Evan, Dec 24: "the 2 guns I start with shouldn't have all the
 * spells, in holder magic spells need to be linked to items"). A school joins with {@code "start_items"} in its data;
 * the rest of the rules are here:
 *
 * <ul>
 * <li>A new mage starts with the school's start items and finds or buys the others.</li>
 * <li>They carry {@link #CARRY} items of their shelf. The item key draws the next one, with Shift the one before.</li>
 * <li>The bar holds spells of the item in hand, plus one spell of another carried item (it is drawn for the cast), or
 * enough to fill the bar beside a small key with one or two spells. Empty hands cast nothing but the dodge.</li>
 * <li>An item opens with its first two spells. The others open as its weapon level grows, or early with a Spell Scroll
 * (a spell opened that way is kept in the loadout's learned moves).</li>
 * </ul>
 */
public final class HolderItems {
    private HolderItems() {}

    /** How many items a mage carries into a fight. */
    public static final int CARRY = 4;
    /** How long after a hit a fight still counts. */
    private static final int FIGHT_TICKS = 200;
    /** A bar has room for this many spells whatever the item holds: a small key leaves more room for quick draws. */
    private static final int FULL_BAR = 4;
    /** Jewel paid instead of a quest's Spell Scroll when no spell is left to open. */
    public static final int SCROLL_WORTH = 10_000;
    /** Weapon level that opens an item's 1st, 2nd, 3rd... spell. */
    private static final int[] OPENS_AT = {1, 1, 2, 3, 4, 4, 5};

    private static SchoolDef school(KitCatalog catalog, MagicData d) {
        return d == null || d.school == null ? null : catalog.schools().get(d.school.id);
    }

    /** True when every spell of this mage's magic belongs to an item. */
    public static boolean linked(KitCatalog catalog, MagicData d) {
        var def = school(catalog, d);
        return def != null && def.itemsOnly();
    }

    /** The weapon level that opens the item's {@code index}th spell (0-based). */
    public static int opensAt(int index) {
        return OPENS_AT[Math.clamp(index, 0, OPENS_AT.length - 1)];
    }

    /** The item's spells this mage can use now; in the other Holder schools that is all of them. */
    public static List<MoveDef> opened(KitCatalog catalog, MagicData d, ArsenalEntry item) {
        var spells = ItemKits.spells(catalog, item);
        if (!linked(catalog, d)) return spells;
        int level = WeaponArts.level(d, item.id());
        var out = new ArrayList<MoveDef>();
        for (int i = 0; i < spells.size(); i++)
            if (level >= opensAt(i) || d.loadout().learned().contains(spells.get(i).id())) out.add(spells.get(i));
        return out;
    }

    /** An item grows with its spells as well as its own shots and swings; says so when that opens a spell. */
    public static void used(ServerPlayer p, MagicData d, ArsenalEntry item, int count) {
        var catalog = MagicKits.active();
        if (!linked(catalog, d) || !d.collection().arsenal().contains(item.id())) return;
        int before = WeaponArts.level(d, item.id());
        var next = d.collection();
        for (int i = 0; i < count; i++) next = next.withWeaponHit(item.id());
        d.setCollection(next);
        announce(p, d, item, before);
    }

    /** Tells the mage which spells of {@code item} opened since its weapon level was {@code before}. */
    static void announce(ServerPlayer p, MagicData d, ArsenalEntry item, int before) {
        int now = WeaponArts.level(d, item.id());
        if (now <= before || !linked(MagicKits.active(), d)) return;
        var spells = ItemKits.spells(MagicKits.active(), item);
        for (int i = 0; i < spells.size(); i++) {
            if (opensAt(i) <= before || opensAt(i) > now || d.loadout().learned().contains(spells.get(i).id())) continue;
            com.arcaneguilds.magic.progress.Mastery.banner(p, item.title() + ": "
                    + Component.translatableWithFallback(spells.get(i).translationKey(), spells.get(i).title()).getString() + " is open!");
        }
    }

    /** Spells of the shelf's items that are still closed, item by item: what a Spell Scroll can open. */
    public static List<MoveDef> closed(KitCatalog catalog, MagicData d) {
        var out = new ArrayList<MoveDef>();
        if (!linked(catalog, d)) return out;
        for (var item : ArsenalRules.shelf(catalog, d)) {
            var open = opened(catalog, d, item);
            for (MoveDef m : ItemKits.spells(catalog, item)) if (!open.contains(m)) out.add(m);
        }
        return out;
    }

    /** The items this mage carries, in order: the ones they picked, then the shelf until {@link #CARRY} are full. */
    public static List<ArsenalEntry> carried(KitCatalog catalog, MagicData d) {
        var shelf = ItemKits.items(catalog, d);
        var out = new LinkedHashSet<ArsenalEntry>();
        for (String id : d.collection().carried())
            for (var e : shelf) if (e.id().equals(id) && out.size() < CARRY) out.add(e);
        for (var e : shelf) if (out.size() < CARRY) out.add(e);
        return List.copyOf(out);
    }

    public static boolean carries(KitCatalog catalog, MagicData d, String entryId) {
        for (var e : carried(catalog, d)) if (e.id().equals(entryId)) return true;
        return false;
    }

    /** Carries {@code entryId} in place {@code index} (0-based); an item that was already carried trades places. */
    public static boolean carry(KitCatalog catalog, MagicData d, int index, String entryId) {
        if (!linked(catalog, d) || index < 0 || index >= CARRY || ItemKits.item(catalog, d, entryId) == null) return false;
        var now = carried(catalog, d).stream().map(ArsenalEntry::id).toList();
        d.setCollection(d.collection().withCarried(LoadoutRules.place(now, Math.min(index, now.size()), entryId)
                .stream().limit(CARRY).toList()));
        return true;
    }

    /** How many spells of other carried items fit beside {@code own} spells of the item in hand. */
    public static int quickDrawRoom(int own) {
        return Math.max(1, FULL_BAR - own);
    }

    public static String tooManyQuickDraws(int room) {
        return "Only " + (room == 1 ? "one spell" : room + " spells") + " of another item fit" + (room == 1 ? "s" : "") + " on this bar.";
    }

    /** The same for {@code item}, by the spells it holds (not only the open ones, so opening one takes nothing away). */
    public static int quickDrawRoom(KitCatalog catalog, ArsenalEntry item) {
        return quickDrawRoom(ItemKits.spells(catalog, item).size());
    }

    /** Spells of items other than {@code item} among {@code moves}. */
    static long quickDraws(List<MoveDef> moves, ArsenalEntry item) {
        return moves.stream().filter(m -> !ItemKits.belongsTo(m, item.id())).count();
    }

    /** An older save joins in: tells the mage what changed and which items they got for it. */
    public static void login(ServerPlayer p) {
        var catalog = MagicKits.active();
        var d = PlayerStore.INSTANCE.magic(p);
        var added = start(catalog, d);
        if (added.isEmpty()) return;
        p.sendSystemMessage(Component.literal("Your spells sit on your items now. You were given "
                + String.join(", ", added.stream().map(ArsenalEntry::title).toList())
                + ", so every spell you had on your bar still works. Open the Arsenal page to pick the four you carry.")
                .withStyle(ChatFormatting.GOLD));
    }

    /** Changes a carried item, from the K menu; not in the middle of a fight. */
    public static boolean carry(ServerPlayer p, int index, String entryId) {
        var catalog = MagicKits.active();
        var d = PlayerStore.INSTANCE.magic(p);
        if (inFight(p)) {
            p.displayClientMessage(Component.literal("You can't change what you carry in a fight."), true);
            return false;
        }
        if (!carry(catalog, d, index, entryId)) return false;
        if (!Casting.drawnItem(p).isEmpty() && !carries(catalog, d, Casting.drawnItem(p))) Casting.putAway(p);
        com.arcaneguilds.core.network.ModNetwork.sync(p);
        return true;
    }

    /** Hit something, or was hit, in the last {@link #FIGHT_TICKS}. */
    public static boolean inFight(ServerPlayer p) {
        return p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < FIGHT_TICKS
                || p.getLastHurtMob() != null && p.tickCount - p.getLastHurtMobTimestamp() < FIGHT_TICKS;
    }

    /**
     * Hands over what the school starts with, once per school and mage. A mage from before items had all the spells
     * loses nothing they were using: every item that now holds a spell of one of their loadouts joins the shelf,
     * whatever its rarity and however full the shelf is, with that spell open. Spells they knew but didn't use stay
     * learned, so they are open the moment that item is found. Returns the items added.
     */
    public static List<ArsenalEntry> start(KitCatalog catalog, MagicData d) {
        var added = new ArrayList<ArsenalEntry>();
        var def = school(catalog, d);
        if (def == null || !def.itemsOnly() || d.collection().linked().contains(def.id())) return added;
        var used = new LinkedHashSet<String>(d.loadout().slots());
        for (var bar : d.loadout().formSlots().values()) used.addAll(bar);
        for (var preset : d.loadout().presets()) used.addAll(preset);
        var learned = new LinkedHashSet<>(d.loadout().learned());
        var items = new LinkedHashSet<String>();
        for (String id : used) {
            MoveDef m = catalog.move(id);
            var owner = m == null ? null : ItemKits.owner(catalog, m);
            if (owner == null || !def.id().equals(m.school())) continue;
            items.add(owner.id());
            learned.add(id);
        }
        var bar = List.copyOf(items);
        items.addAll(def.startItems());
        var shelf = new ArrayList<>(d.collection().arsenal());
        for (String id : items) if (!shelf.contains(id)) {
            shelf.add(id);
            added.add(def.arsenalEntry(id));
        }
        d.setLoadout(d.loadout().withLearned(List.copyOf(learned)));
        var next = d.collection().withArsenal(shelf).withLinked(def.id());
        d.setCollection(bar.isEmpty() || !next.carried().isEmpty() ? next
                : next.withCarried(bar.stream().limit(CARRY).toList()));
        // What was on their bar comes first on its item, before the item's own first spells.
        for (String id : bar) {
            var item = def.arsenalEntry(id);
            var mine = ItemKits.spells(catalog, item).stream().map(MoveDef::id).filter(used::contains)
                    .limit(LoadoutRules.slots(d)).toList();
            ItemKits.set(catalog, d, item, mine);
        }
        return added;
    }
}
