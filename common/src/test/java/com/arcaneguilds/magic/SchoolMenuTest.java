package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

class SchoolMenuTest {
    @Test
    void everyMagicHasItsOwnArsenalText() {
        for (School s : School.values()) {
            if (s.lostMagic) continue; // First-join menu only.
            var a = SchoolMenu.arsenal(s);
            assertFalse(a.name().isBlank() || a.collects().isBlank() || a.gives().isBlank(), s.name());
            assertTrue(a.step().equals("2.7") || a.step().equals("2.8"), s + " step " + a.step());
            assertFalse(SchoolMenu.pathLabel(s).isBlank());
        }
        assertTrue(SchoolMenu.arsenal(School.CELESTIAL_SPIRIT).name().equals("Key Ring"));
        assertTrue(SchoolMenu.arsenal(School.SWORD_MAGIC).name().equals("Armory"));
    }

    @Test
    void fullFormsAreInPrestigeOrderAndUnique() {
        for (School s : School.values()) {
            int last = 1;
            var names = new HashSet<String>();
            for (var f : SchoolMenu.fullForms(s)) {
                assertTrue(f.prestige() >= 1 && f.prestige() <= 5, s + " " + f);
                assertTrue(f.prestige() >= last, s + " out of order at " + f.name());
                assertTrue(names.add(f.name()), s + " repeats " + f.name());
                last = f.prestige();
            }
        }
        assertTrue(SchoolMenu.fullForms(School.CELESTIAL_SPIRIT).getFirst().prestige() == 3, "Star Dress at Prestige III");
        assertTrue(SchoolMenu.fullForms(School.FIRE).isEmpty());
    }
}
