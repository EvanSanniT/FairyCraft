package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 2.5: a mage equips one transformation at a time (Evan, Dec 9). The loadout has at most one
 * transformation slot, the last carried move that is a held form (Satan Soul, Lizardman). What that
 * slot casts is the equipped transformation. Choices are the slot's own starter form plus held forms of
 * the same magic that were unlocked (step 2.11's switch fills that list; until then it is empty).
 * Attack-only forms (Cat, Penguin) are attacks, not transformations, and are never equipped.
 */
public final class FormSlots {
    private FormSlots() {}

    /** True for a form that stays on while Ethernano lasts. */
    public static boolean isHeldForm(MoveDef m) {
        return m != null && KnownBehaviors.FORM.equals(m.behavior().type()) && m.behavior().flag("persist", true);
    }

    /** The slot (1 or 2) whose starter is a held form, the later one if both are; 0 when none is. */
    public static int transformationSlot(KitCatalog catalog, School school) {
        if (school == null || catalog == null) return 0;
        for (int slot = 2; slot >= 1; slot--) if (isHeldForm(catalog.starter(school.id, slot))) return slot;
        return 0;
    }

    /**
     * The loadout slot (1-based) of the transformation: the last carried move that is a held form; 0 when
     * the loadout carries none. With the starter loadout this is the starter rule above.
     */
    public static int transformationSlot(KitCatalog catalog, MagicData d) {
        var active = LoadoutRules.active(catalog, d);
        for (int i = active.size() - 1; i >= 0; i--) if (isHeldForm(active.get(i))) return i + 1;
        return 0;
    }

    /** The transformations this mage may equip, the carried form first. Empty when none is carried. */
    public static List<MoveDef> equippable(KitCatalog catalog, MagicData d) {
        var out = new ArrayList<MoveDef>();
        if (d == null || d.school == null) return out;
        var active = LoadoutRules.active(catalog, d);
        int slot = transformationSlot(catalog, d);
        if (slot == 0) return out;
        out.add(active.get(slot - 1));
        var ids = new ArrayList<>(d.forms().unlocked());
        // Step 2.9: forms that Arsenal entries unlock (a Take Over soul's partial form, its full form at Prestige I).
        for (String id : ArsenalRules.taughtForms(catalog, d)) if (!ids.contains(id)) ids.add(id);
        for (String id : ids) {
            MoveDef m = catalog.move(id);
            if (isHeldForm(m) && d.school.id.equals(m.school()) && !out.contains(m) && !active.contains(m)) out.add(m);
        }
        return out;
    }

    /** The equipped transformation: the saved choice when it is still allowed, else the starter form. */
    public static MoveDef equipped(KitCatalog catalog, MagicData d) {
        var options = equippable(catalog, d);
        if (options.isEmpty()) return null;
        String id = d.forms().equipped();
        for (MoveDef m : options) if (m.id().equals(id)) return m;
        return options.getFirst();
    }

    /** Equips {@code moveId}; false (nothing changes) when this mage can't equip it. */
    public static boolean equip(KitCatalog catalog, MagicData d, String moveId) {
        for (MoveDef m : equippable(catalog, d)) {
            if (m.id().equals(moveId)) {
                d.setForms(new MagicData.Forms(m.id(), d.forms().unlocked()));
                return true;
            }
        }
        return false;
    }

    /** Hook for step 2.11 (and tests): adds a form to the unlocked list. */
    public static void unlock(MagicData d, String moveId) {
        if (moveId == null || moveId.isBlank() || d.forms().unlocked().contains(moveId)) return;
        var next = new ArrayList<>(d.forms().unlocked());
        next.add(moveId);
        d.setForms(new MagicData.Forms(d.forms().equipped(), next));
    }
}
