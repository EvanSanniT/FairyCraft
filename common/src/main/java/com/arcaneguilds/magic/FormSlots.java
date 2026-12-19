package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 2.10 (Evan, Dec 9): partial transformations (Iron Bull, Lizardman, Satan Soul's horns and wings) are
 * spells in slots. FULL transformations (Full-Body Take Over: Beast Soul, Satan Soul's full body) never take a
 * slot: the Forms tab equips one, V transforms into it (V again lets go), and while in it the spell bar
 * shows that form's own loadout. A full form may carry its own role (tank, speed, attacker...).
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

    /** Step 2.10: a full transformation (behavior {@code "full": true}): equipped, taken with V, never slotted. */
    public static boolean isFullForm(MoveDef m) {
        return isHeldForm(m) && m.behavior().flag("full", false);
    }

    /** The Prestige a full form needs ({@code "prestige"} in its behavior, at least I). */
    public static int prestigeFor(MoveDef m) {
        return Math.max(1, m.behavior().integer("prestige", 1));
    }

    /**
     * The full transformations this mage may equip: their magic's {@code full_forms} whose Prestige they
     * reached (the stand-in until each form's story quest exists), then unlocked and Arsenal-taught ones.
     */
    public static List<MoveDef> equippable(KitCatalog catalog, MagicData d) {
        var out = new ArrayList<MoveDef>();
        if (d == null || d.school == null) return out;
        var school = catalog.schools().get(d.school.id);
        if (school != null)
            for (String id : school.fullForms()) {
                MoveDef m = catalog.move(id);
                if (isFullForm(m) && d.prestige() >= prestigeFor(m) && !out.contains(m)) out.add(m);
            }
        var ids = new ArrayList<>(d.forms().unlocked());
        // Step 2.9: forms that Arsenal entries unlock (a soul's full form at Prestige I).
        for (String id : ArsenalRules.taughtForms(catalog, d)) if (!ids.contains(id)) ids.add(id);
        for (String id : ids) {
            MoveDef m = catalog.move(id);
            if (isFullForm(m) && d.school.id.equals(m.school()) && !out.contains(m)) out.add(m);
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
                d.setForms(new MagicData.Forms(m.id(), d.forms().unlocked(), d.forms().hold()));
                return true;
            }
        }
        return false;
    }

    /**
     * Step 4.2 (Evan, Dec 18: "every transformation besides the movement forms needs to be H"): the partial held
     * forms this mage knows (Iron Bull, Lizardman, Satan Soul partials...). Drawn soul partials stay on G.
     */
    public static List<MoveDef> heldPartials(KitCatalog catalog, MagicData d) {
        var out = new ArrayList<MoveDef>();
        if (catalog == null || d == null || d.school == null) return out;
        for (MoveDef m : LoadoutRules.known(catalog, d))
            if (isHeldForm(m) && !isFullForm(m) && d.school.id.equals(m.school()) && !out.contains(m)) out.add(m);
        return out;
    }

    /**
     * The partial form H takes: the one picked in the Forms tab, or, before any full form is open, the first
     * partial the mage knows. Null means H takes the equipped full form (like V).
     */
    public static MoveDef holdPartial(KitCatalog catalog, MagicData d) {
        var partials = heldPartials(catalog, d);
        if (partials.isEmpty()) return null;
        String id = d.forms().hold();
        if (FULL_PICK.equals(id)) return null;
        for (MoveDef m : partials) if (m.id().equals(id)) return m;
        return equippable(catalog, d).isEmpty() ? partials.getFirst() : null;
    }

    /** What {@link #pickHold} stores when the mage wants H to take the full form. */
    public static final String FULL_PICK = "full";

    /** Picks what H takes: a known partial form's id, or {@link #FULL_PICK}; false when not allowed. */
    public static boolean pickHold(KitCatalog catalog, MagicData d, String id) {
        if (d == null || id == null) return false;
        boolean ok = FULL_PICK.equals(id) ? !equippable(catalog, d).isEmpty()
                : heldPartials(catalog, d).stream().anyMatch(m -> m.id().equals(id));
        if (!ok) return false;
        d.setForms(new MagicData.Forms(d.forms().equipped(), d.forms().unlocked(), id));
        return true;
    }

    /** Hook for step 2.11 (and tests): adds a form to the unlocked list. */
    public static void unlock(MagicData d, String moveId) {
        if (moveId == null || moveId.isBlank() || d.forms().unlocked().contains(moveId)) return;
        var next = new ArrayList<>(d.forms().unlocked());
        next.add(moveId);
        d.setForms(new MagicData.Forms(d.forms().equipped(), next, d.forms().hold()));
    }

    /**
     * Step 2.12 (Evan's pick 2): the short name a full form shows in the side HUD: behavior {@code "hud_name"},
     * else its title without a "(full body)" tag or a "Full-Body Take Over:" style prefix.
     */
    public static String shortName(MoveDef m) {
        if (m == null) return "";
        String name = m.behavior().text("hud_name", "");
        if (!name.isBlank()) return name;
        name = m.title() == null ? m.id() : m.title();
        name = name.replaceAll("\\s*\\((?i:full body|full)\\)\\s*$", "");
        int colon = name.lastIndexOf(": ");
        return colon >= 0 ? name.substring(colon + 2) : name;
    }

    /** Whether casting {@code cast} drops the partial form {@code form} (see startCast). */
    public static boolean leavesForm(com.arcaneguilds.magic.kit.MoveDef form, com.arcaneguilds.magic.kit.MoveDef cast) {
        if (MovementSpells.isMovementSpell(cast)) return false;
        if (form.behavior().flag("full", false)) return false;
        if (cast.id().equals(form.id())) return false;
        String key = cast.form();
        if (key != null && !key.isEmpty() && (key.equals(form.id()) || key.equals(form.form()))) return false;
        return !com.arcaneguilds.magic.kit.KnownBehaviors.FORM.equals(cast.behavior().type());
    }
}
