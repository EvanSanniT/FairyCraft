package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.progress.XpCurve;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Playtest 0.9.7: the server froze for 60 s and shut itself down while it worked out what a mage can cast, which it
 * did again every time their Mana came back. A mage who owns every item and spell of their magic must stay cheap.
 */
class MagicSyncCostTest {
    private final KitCatalog catalog = MagicKits.active();

    static MagicData everything(KitCatalog catalog, School school) {
        var d = new MagicData();
        d.rebind(school);
        d.setProgress(100, XpCurve.xpForLevel(100, 5, MagicKits.progression()), 5);
        var def = catalog.schools().get(school.id);
        var learned = new java.util.LinkedHashSet<>(def.poolMoves());
        for (var m : catalog.moves().values()) if (ItemKits.owner(catalog, m) != null && m.school().equals(school.id)) learned.add(m.id());
        d.setLoadout(d.loadout().withLearned(java.util.List.copyOf(learned)));
        d.setCollection(d.collection().withArsenal(def.arsenal().stream().map(ArsenalEntry::id).toList()));
        return d;
    }

    /** What one sync works out: every loadout of the K menu. */
    private long work(MagicData d) {
        long size = LoadoutRules.known(catalog, d).size();
        for (var form : LoadoutRules.loadoutForms(catalog, d))
            size += LoadoutRules.activeInForm(catalog, d, form).size() + LoadoutRules.formChoices(catalog, d, form).size();
        for (var item : ItemKits.items(catalog, d))
            size += ItemKits.active(catalog, d, item).size() + ItemKits.choices(catalog, d, item).size();
        return size;
    }

    @Test
    void aMageWhoOwnsEverythingIsCheapToSync() {
        var slow = new java.util.ArrayList<String>();
        for (School school : School.values()) {
            if (!catalog.isEnabled(school.id)) continue;
            var d = everything(catalog, school);
            long t0 = System.nanoTime();
            long size = work(d);
            double ms = (System.nanoTime() - t0) / 1e6;
            assertTrue(size > 0, school.id + " knows its spells");
            if (ms > 250) slow.add(school.id + " " + Math.round(ms) + " ms");
        }
        assertTrue(slow.isEmpty(), "One sync takes too long for: " + slow);
    }
}
