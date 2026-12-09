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
        assertEquals(2, FormSlots.transformationSlot(c, School.DEMON), "Satan Soul");
        assertEquals(2, FormSlots.transformationSlot(c, School.BEAST), "Lizardman, not Iron Bull");
        assertEquals(0, FormSlots.transformationSlot(c, School.FIRE));
        assertEquals(0, FormSlots.transformationSlot(c, School.ANIMAL_SOUL), "Cat and Penguin are attack forms");
    }

    @Test
    void equipOnlyWhatThisMageMayEquip() {
        var c = MagicKits.active();
        var beast = mage(School.BEAST);
        assertEquals("arcaneguilds:beast_soul_lizardman", FormSlots.equipped(c, beast).id(), "Starter form by default");
        assertFalse(FormSlots.equip(c, beast, "arcaneguilds:beast_arm_iron_bull"), "Iron Bull stays a move in slot 1");
        assertFalse(FormSlots.equip(c, beast, "arcaneguilds:satan_soul"), "Another magic's form");
        assertTrue(FormSlots.equip(c, beast, "arcaneguilds:beast_soul_lizardman"));
        FormSlots.unlock(beast, "arcaneguilds:satan_soul");
        assertEquals(1, FormSlots.equippable(c, beast).size(), "Unlocking another magic's form adds nothing");
        assertNull(FormSlots.equipped(c, mage(School.FIRE)), "Fire has no transformation");
        assertFalse(FormSlots.equip(c, mage(School.FIRE), "arcaneguilds:satan_soul"));
    }

    @Test
    void theTransformationSlotCastsTheEquippedForm() {
        var demon = mage(School.DEMON);
        assertEquals("arcaneguilds:satan_soul", Casting.slotDef(demon, 2).id());
        assertEquals("arcaneguilds:soul_extinctor", Casting.slotDef(demon, 1).id(), "Other slot untouched");
        var fire = mage(School.FIRE);
        assertTrue(Casting.slotDef(fire, 1) != null && Casting.slotDef(fire, 2) != null, "No-form magics unchanged");
    }

    @Test
    void equippedFormSurvivesARestartAndClearsOnRebind() {
        var c = MagicKits.active();
        var d = mage(School.DEMON);
        assertTrue(FormSlots.equip(c, d, "arcaneguilds:satan_soul"));
        FormSlots.unlock(d, "arcaneguilds:some_future_form");
        var tag = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        assertTrue(tag.contains("forms"), "Own nested block");
        var back = MagicData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals("arcaneguilds:satan_soul", back.forms().equipped());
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
