package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.XpCurve;

import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Step 2.14 item loadouts (Evan, Dec 10): each Arsenal item of a Holder magic (Requip armour, gun, card,
 * Celestial key) has spells of its own and its own loadout; they cast only with the item drawn (G swaps).
 */
class Step214RulesTest {
    static final String HW = "arcaneguilds:armor_heavens_wheel", MS = "arcaneguilds:armor_morning_star",
            TRINITY = "arcaneguilds:trinity_sword", STORM = "arcaneguilds:heavens_wheel_sword_storm",
            PHOTON = "arcaneguilds:photon_slicer", MOON = "arcaneguilds:black_wing_moon_flash",
            BLUMEN = "arcaneguilds:heavens_wheel_blumenblatt", LEO = "arcaneguilds:key_leo",
            REGULUS = "arcaneguilds:regulus_impact";

    private static MagicData mage(School s, int level) {
        var d = new MagicData();
        assertTrue(d.bind(s, 0));
        d.setProgress(level, XpCurve.xpForLevel(level, 0, MagicKits.progression()), 0);
        return d;
    }

    private static List<String> ids(List<MoveDef> moves) {
        return moves.stream().map(MoveDef::id).toList();
    }

    @Test
    void everyHolderMagicHasTwoItemsWithSpells() {
        var c = MagicKits.active();
        for (School s : List.of(School.SWORD_MAGIC, School.GUNS_MAGIC, School.CARD_MAGIC, School.CELESTIAL_SPIRIT)) {
            var school = c.schools().get(s.id);
            long items = school.arsenal().stream().filter(e -> !ItemKits.spells(c, e).isEmpty()).count();
            // Step 3.10 finishes every Holder magic's item count: Requip 24, Guns 20, Cards 20, Celestial 42.
            int expected = switch (s) {
                case SWORD_MAGIC -> 24;
                case GUNS_MAGIC, CARD_MAGIC -> 20;
                default -> 42;
            };
            assertEquals(expected, items, s.id + " items with spells");
        }
        for (var m : c.moves().values())
            if (ItemKits.isItemSpell(m)) assertNotNull(ItemKits.owner(c, m), m.id() + " names a real Arsenal item");
        assertEquals(List.of(TRINITY, STORM), ids(ItemKits.spells(c, c.schools().get(School.SWORD_MAGIC.id).arsenalEntry(HW))));
    }

    @Test
    void itemSpellsComeWithTheItemAndStayOutOfTheNormalBar() {
        var c = MagicKits.active();
        var d = mage(School.SWORD_MAGIC, 63);
        assertFalse(LoadoutRules.known(c, d).contains(c.move(TRINITY)), "Not known without the armour");
        assertTrue(ItemKits.items(c, d).isEmpty());
        assertEquals("", ItemKits.next(c, d, ""), "Nothing to draw");
        assertTrue(ArsenalRules.grant(c, d, HW));
        assertTrue(ArsenalRules.grant(c, d, MS));
        assertTrue(LoadoutRules.known(c, d).contains(c.move(TRINITY)), "Known once the armour is on the shelf");
        assertNull(LoadoutRules.problem(c, d, List.of(TRINITY, MOON)), "Dec 24: an owned armour's spell calls it mid-fight");
        assertNotNull(LoadoutRules.problem(c, mage(School.SWORD_MAGIC, 63), List.of(TRINITY, MOON)), "Not without the armour");
        assertEquals(List.of(MOON, BLUMEN), ids(LoadoutRules.active(c, d)), "Normal bar unchanged");
        // Swap order: Heaven's Wheel, Morning Star, then empty hands.
        assertEquals(HW, ItemKits.next(c, d, ""));
        assertEquals(MS, ItemKits.next(c, d, HW));
        assertEquals("", ItemKits.next(c, d, MS));
    }

    @Test
    void eachItemHasItsOwnLoadout() {
        var c = MagicKits.active();
        var d = mage(School.SWORD_MAGIC, 63);
        ArsenalRules.grant(c, d, HW);
        ArsenalRules.grant(c, d, MS);
        var hw = ItemKits.item(c, d, HW);
        assertEquals(List.of(TRINITY, STORM, MOON, BLUMEN), ids(ItemKits.active(c, d, hw)),
                "Unsaved: the item's spells first, then the normal moves");
        assertTrue(ItemKits.choices(c, d, hw).contains(c.move(PHOTON)), "Dec 24: another owned item's spell calls that item");
        assertNull(ItemKits.problem(c, d, hw, List.of(PHOTON)));
        assertNull(ItemKits.problem(c, d, hw, List.of(STORM, MOON)));
        assertTrue(ItemKits.set(c, d, hw, List.of(STORM, MOON)));
        assertEquals(List.of(STORM, MOON), ids(ItemKits.active(c, d, hw)), "Saved item loadout");
        assertEquals(PHOTON, ItemKits.active(c, d, ItemKits.item(c, d, MS)).getFirst().id(), "Morning Star keeps its own");
        assertEquals(List.of(MOON, BLUMEN), ids(LoadoutRules.active(c, d)), "Normal loadout untouched");
    }

    @Test
    void itemsStayWithTheirMagic() {
        var c = MagicKits.active();
        var fire = mage(School.FIRE, 63);
        assertFalse(ArsenalRules.grant(c, fire, LEO), "Fire can't hold Leo's key");
        var celestial = mage(School.CELESTIAL_SPIRIT, 63);
        assertTrue(ArsenalRules.grant(c, celestial, LEO));
        assertEquals(REGULUS, ItemKits.active(c, celestial, ItemKits.item(c, celestial, LEO)).getFirst().id());
        assertNull(ItemKits.item(c, celestial, HW), "Not another magic's item");
    }
}
