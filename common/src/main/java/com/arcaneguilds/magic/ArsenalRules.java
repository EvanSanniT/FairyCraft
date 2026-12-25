package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.progress.MageRank;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 2.7 Arsenal shelf (Evan's pick 4, Dec 9): each magic collects its own entries (keys, armours,
 * souls...). Entries have a rarity (Common grey to Legendary gold). The shelf holds 3 at rank D, 5 at C,
 * 8 at B, 12 at A and 16 at S; any prestige keeps 16. Content steps call {@link #grant}; ops use
 * {@code /fc arsenal give}.
 */
public final class ArsenalRules {
    private ArsenalRules() {}

    public static final int MAX = 16;

    public static int capacity(int level, int prestige) {
        if (prestige >= 1) return MAX;
        return switch (MageRank.forLevel(Math.max(1, level))) {
            case D -> 3;
            case C -> 5;
            case B -> 8;
            case A -> 12;
            case S -> MAX;
        };
    }

    public static int capacity(MagicData d) {
        return capacity(d.level(), d.prestige()) + startRoom(MagicKits.active(), d.schoolId());
    }

    /** Holder items: what a magic starts with has shelf room of its own, so the first finds still fit at Rank D. */
    public static int startRoom(KitCatalog catalog, String schoolId) {
        var school = catalog.schools().get(schoolId);
        return school == null ? 0 : school.startItems().size();
    }

    /** The rank letter that opens shelf slot {@code n} (1-based) for an unprestiged mage. */
    public static String rankFor(int n) {
        return n <= 3 ? "D" : n <= 5 ? "C" : n <= 8 ? "B" : n <= 12 ? "A" : "S";
    }

    /** The mage's entries of their own magic, in the order collected (others stay saved but hidden). */
    public static List<ArsenalEntry> shelf(KitCatalog catalog, MagicData d) {
        var out = new ArrayList<ArsenalEntry>();
        if (d == null || d.school == null) return out;
        var school = catalog.schools().get(d.school.id);
        if (school == null) return out;
        for (String id : d.collection().arsenal()) {
            var e = school.arsenalEntry(id);
            if (e != null) out.add(e);
        }
        return out;
    }

    /** Why {@code entryId} can't go on this mage's shelf, or null when it can. */
    public static String problem(KitCatalog catalog, MagicData d, String entryId) {
        if (d == null || d.school == null) return "Pick your magic first.";
        var school = catalog.schools().get(d.school.id);
        if (school == null || school.arsenalEntry(entryId) == null) return "That isn't part of your magic's Arsenal.";
        if (d.collection().arsenal().contains(entryId)) return "Already on your shelf.";
        if (shelf(catalog, d).size() >= capacity(d)) return "Your Arsenal is full. It grows with your rank.";
        return null;
    }

    /** Adds an entry; false (nothing changes) when {@link #problem} finds one. */
    public static boolean grant(KitCatalog catalog, MagicData d, String entryId) {
        if (problem(catalog, d, entryId) != null) return false;
        var next = new ArrayList<>(d.collection().arsenal());
        next.add(entryId);
        d.setCollection(d.collection().withArsenal(next));
        return true;
    }

    public static boolean remove(MagicData d, String entryId) {
        if (!d.collection().arsenal().contains(entryId)) return false;
        var next = new ArrayList<>(d.collection().arsenal());
        next.remove(entryId);
        d.setCollection(d.collection().withArsenal(next));
        return true;
    }

    // ---------------------------------------------------------------- step 2.9: entries that teach

    /**
     * Moves the mage's shelf teaches: each entry's partial "form" (a spell, as Iron Bull is) and "moves", and
     * its "full_moves" from Prestige I.
     */
    public static List<String> taughtMoves(KitCatalog catalog, MagicData d) {
        var out = new ArrayList<String>();
        boolean full = d != null && d.prestige() >= 1;
        for (var e : shelf(catalog, d)) {
            if (!e.form().isEmpty() && !out.contains(e.form())) out.add(e.form());
            for (String m : e.moves()) if (!out.contains(m)) out.add(m);
            if (full) for (String m : e.fullMoves()) if (!out.contains(m)) out.add(m);
        }
        return out;
    }

    /** Full transformations the mage's shelf unlocks: each entry's "full_form", from Prestige I. */
    public static List<String> taughtForms(KitCatalog catalog, MagicData d) {
        var out = new ArrayList<String>();
        boolean full = d != null && d.prestige() >= 1;
        for (var e : shelf(catalog, d)) {
            if (full && !e.fullForm().isEmpty() && !out.contains(e.fullForm())) out.add(e.fullForm());
        }
        return out;
    }

    /**
     * The entry of the mage's magic whose {@code source_mob} matches a defeated mob: its entity id
     * ({@code minecraft:warden}) or one of its tags ({@code #arcaneguilds:soul_bosses}); null when none does.
     */
    public static ArsenalEntry forMob(KitCatalog catalog, MagicData d, String entityId, java.util.Collection<String> tags) {
        if (d == null || d.school == null) return null;
        var school = catalog.schools().get(d.school.id);
        if (school == null) return null;
        for (var e : school.arsenal()) {
            String src = e.sourceMob();
            if (src.isEmpty() || d.collection().arsenal().contains(e.id())) continue;
            if (src.startsWith("#") ? tags.contains(src.substring(1)) : src.equals(entityId)) return e;
        }
        return null;
    }

    /**
     * Step 2.9 hook (Evan, Dec 9: souls come from defeating mini boss and legendary boss mobs): when a mage
     * defeats a mob some entry of their magic names as {@code source_mob}, that entry joins their shelf and
     * teaches its moves. The bosses themselves arrive with the content phase; ops grant with
     * {@code /fc arsenal give}. Returns the entry claimed, or null.
     */
    public static ArsenalEntry onMobDefeated(net.minecraft.server.level.ServerPlayer killer,
                                             net.minecraft.world.entity.LivingEntity mob) {
        if (killer == null || mob == null || mob instanceof net.minecraft.server.level.ServerPlayer) return null;
        var d = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(killer);
        var catalog = MagicKits.active();
        String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        var tags = mob.getType().builtInRegistryHolder().tags().map(t -> t.location().toString()).toList();
        var e = forMob(catalog, d, id, tags);
        if (e == null) return null;
        String why = problem(catalog, d, e.id());
        if (why != null) {
            killer.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    e.title() + " slips away. " + why), true);
            return null;
        }
        grant(catalog, d, e.id());
        com.arcaneguilds.magic.progress.Mastery.banner(killer, "Claimed " + e.title() + "!");
        com.arcaneguilds.core.network.ModNetwork.sync(killer);
        return e;
    }
}
