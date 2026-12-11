package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

import org.junit.jupiter.api.Test;

class FormSlotsTest {
    private static MagicData mage(School s) {
        var d = new MagicData();
        assertTrue(d.bind(s, 0));
        return d;
    }

    @Test
    void eachMagicHasAtMostOneTransformationSlot() {
        var c = MagicKits.active();
        assertEquals(0, FormSlots.transformationSlot(c, School.DEMON), "Evan (Dec 11): no partial Satan Soul spell");
        assertEquals(2, FormSlots.transformationSlot(c, School.BEAST), "Lizardman, not Iron Bull");
        assertEquals(0, FormSlots.transformationSlot(c, School.FIRE));
        assertEquals(0, FormSlots.transformationSlot(c, School.ANIMAL_SOUL), "Cat and Penguin are attack forms");
    }

    @Test
    void equipOnlyWhatThisMageMayEquip() {
        // Step 2.10: only full transformations are equipped (partial forms are spells in slots).
        var c = MagicKits.active();
        var beast = mage(School.BEAST);
        assertNull(FormSlots.equipped(c, beast), "No full form before Prestige I");
        beast.setProgress(20, com.arcaneguilds.magic.progress.XpCurve.xpForLevel(20, 1, MagicKits.progression()), 1);
        assertEquals("arcaneguilds:beast_soul_full", FormSlots.equipped(c, beast).id(), "Beast Soul at Prestige I");
        assertFalse(FormSlots.equip(c, beast, "arcaneguilds:beast_arm_iron_bull"), "Iron Bull stays a spell");
        assertFalse(FormSlots.equip(c, beast, "arcaneguilds:satan_soul_full"), "Another magic's form");
        assertTrue(FormSlots.equip(c, beast, "arcaneguilds:beast_soul_full"));
        FormSlots.unlock(beast, "arcaneguilds:satan_soul_full");
        assertEquals(1, FormSlots.equippable(c, beast).size(), "Unlocking another magic's form adds nothing");
        assertNull(FormSlots.equipped(c, mage(School.FIRE)), "Fire has no transformation");
        assertFalse(FormSlots.equip(c, mage(School.FIRE), "arcaneguilds:satan_soul_full"));
    }

    @Test
    void theTransformationSlotCastsTheEquippedForm() {
        var demon = mage(School.DEMON);
        // Evan (Dec 11): the partial Satan Soul spell is gone; Evil Explosion is Demon's second starter.
        assertEquals("arcaneguilds:evil_explosion", Casting.slotDef(demon, 2).id());
        assertEquals("arcaneguilds:soul_extinctor", Casting.slotDef(demon, 1).id(), "Other slot untouched");
        var fire = mage(School.FIRE);
        assertTrue(Casting.slotDef(fire, 1) != null && Casting.slotDef(fire, 2) != null, "No-form magics unchanged");
    }

    @Test
    void equippedFormSurvivesARestartAndClearsOnRebind() {
        var c = MagicKits.active();
        var d = mage(School.DEMON);
        d.setProgress(20, com.arcaneguilds.magic.progress.XpCurve.xpForLevel(20, 1, MagicKits.progression()), 1);
        assertTrue(FormSlots.equip(c, d, "arcaneguilds:satan_soul_full"));
        FormSlots.unlock(d, "arcaneguilds:some_future_form");
        var tag = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        assertTrue(tag.contains("forms"), "Own nested block");
        var back = MagicData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals("arcaneguilds:satan_soul_full", back.forms().equipped());
        assertEquals(java.util.List.of("arcaneguilds:some_future_form"), back.forms().unlocked());
        back.rebind(School.BEAST);
        assertEquals("", back.forms().equipped(), "A new magic starts on its own starter form");
        assertEquals(1, back.forms().unlocked().size(), "Unlocks are kept");
        var old = new CompoundTag();
        old.putInt("ledger_schema", 5);
        old.putString("school", School.DEMON.id);
        assertEquals(MagicData.Forms.EMPTY, MagicData.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow().forms(),
                "Older saves start with the starter form");
    }
}
