package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.Mastery;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 2.7 moves that grow (Evan's pick 2, Dec 9): a school's {@code grows} map says which pool move
 * grows out of which move. When the parent reaches move level {@link #GROW_AT}, the mage learns the
 * child. Step 2.8 (Evan's pick 5): the Techniques card names the child it grows into, with a progress bar.
 */
public final class MoveGrowth {
    private MoveGrowth() {}

    /** Step 2.11: Level 2 (128 uses), close to the old 2 stars (200 uses). */
    public static final int GROW_AT = 2;

    static {
        Mastery.addListener(MoveGrowth::onLevel);
    }

    /** Loads the class so its listener is registered (called at common setup). */
    public static void init() {}

    /** The pool moves that grow from {@code parentId} in its school. */
    public static List<String> children(KitCatalog catalog, String parentId) {
        var out = new ArrayList<String>();
        MoveDef parent = catalog.move(parentId);
        if (parent == null) return out;
        var school = catalog.schools().get(parent.school());
        if (school == null) return out;
        for (var e : school.grows().entrySet()) if (e.getValue().equals(parentId)) out.add(e.getKey());
        return out;
    }

    /** The move level at which something grows from this move, or 0 when nothing does. */
    public static int growsAt(KitCatalog catalog, String parentId) {
        return children(catalog, parentId).isEmpty() ? 0 : GROW_AT;
    }

    /** Pure rule: the children {@code d} learns now that {@code parent} has reached {@code level} (not yet learned ones). */
    public static List<String> due(KitCatalog catalog, MagicData d, String parentId, int level) {
        var out = new ArrayList<String>();
        if (level < GROW_AT || d == null || d.school == null) return out;
        for (String child : children(catalog, parentId))
            if (!d.loadout().learned().contains(child) && LoadoutRules.ofSchool(catalog, d.school, child)) out.add(child);
        return out;
    }

    private static void onLevel(ServerPlayer p, MagicData d, MoveDef m, int level) {
        var catalog = MagicKits.active();
        for (String child : due(catalog, d, m.id(), level)) {
            if (!LoadoutRules.learn(catalog, d, child)) continue;
            MoveDef c = catalog.move(child);
            Mastery.banner(p, name(m) + " grew into " + name(c) + "!");
        }
    }

    static String name(MoveDef m) {
        return Component.translatableWithFallback(m.translationKey(), m.title()).getString();
    }
}
