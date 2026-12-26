package com.arcaneguilds.magic.cosmetic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.School;
import java.util.HashSet;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class ExceedLookTest {
    @Test
    void aLookSurvivesSaving() {
        ExceedLook look = ExceedLook.DEFAULT.wish("name=Momo", 5).wish("tint_coat=5", 5).wish("tint_wings=20", 5)
                .wish("hat=wizard", 5).wish("pattern=stripes", 5).wish("wings=dragon", 5).wish("neck=scarf", 5);
        assertEquals(look, ExceedLook.fromTag(look.toTag()));
        assertEquals("Momo", look.nameOr("Happy"));
        assertEquals("wizard", look.hat());
        assertTrue(ExceedLook.DEFAULT.toTag().isEmpty(), "an Exceed left as it came takes no room");
        assertEquals(ExceedLook.DEFAULT.named("Momo"), look.wish("reset=all", 5));
    }

    @Test
    void whatIsntKnownBecomesItsOwn() {
        var t = new CompoundTag();
        t.putInt("tint_coat", 9999);
        t.putString("hat", "from_a_newer_version");
        assertEquals(ExceedLook.DEFAULT, ExceedLook.fromTag(t));
        for (String bad : new String[] {"", "hat", "hat=", "hat=nope", "tint_coat=-1", "tint_coat=99", "tint_coat=x", "speed=9", "name=123"})
            assertNull(ExceedLook.DEFAULT.wish(bad, 5), bad);
        assertNull(ExceedLook.DEFAULT.wish(null, 5));
    }

    @Test
    void namesAreSafeToShow() {
        assertEquals("Mr. Whiskers", ExceedLook.cleanName("  Mr.   Whiskers "));
        assertEquals("cRed", ExceedLook.cleanName("\u00a7cRed\n"));
        assertEquals("", ExceedLook.cleanName("12 - 3"));
        assertEquals(ExceedLook.MAX_NAME, ExceedLook.cleanName("a".repeat(400)).length());
        assertEquals("", ExceedLook.DEFAULT.named("Momo").wish("name=", 2).name(), "an empty name gives the old one back");
    }

    @Test
    void everyChoiceOpensByPrestigeFive() {
        for (var slot : ExceedLook.Slot.values()) {
            var ids = new HashSet<String>();
            assertEquals(ExceedLook.OWN, slot.choices.get(0).id());
            for (var c : slot.choices) {
                assertTrue(ids.add(c.id()), slot + " has " + c.id() + " twice");
                String wish = slot.key() + "=" + c.id();
                assertTrue(c.prestige() >= 2 && c.prestige() <= 5, wish);
                assertNotNull(ExceedLook.DEFAULT.wish(wish, c.prestige()), wish);
                assertNull(ExceedLook.DEFAULT.wish(wish, c.prestige() - 1), wish);
            }
        }
    }

    @Test
    void onlyDragonSlayersHaveOne() {
        for (School s : School.values()) if (ExceedLook.has(s.id)) assertTrue(s.id.contains("dragon"), s.id);
        assertFalse(ExceedLook.has(School.ICE_MAKE.id));
        assertTrue(ExceedLook.has(School.FIRE_DRAGON_SLAYER.id));
    }
}
