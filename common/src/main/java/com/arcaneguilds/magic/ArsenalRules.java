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
        return capacity(d.level(), d.prestige());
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
}
