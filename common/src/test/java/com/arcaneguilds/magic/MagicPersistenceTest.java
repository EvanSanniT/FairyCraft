package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.*;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

class MagicPersistenceTest {
    @Test
    void legacyWalletAndEnrollmentSurviveReload() {
        var legacy = new CompoundTag();
        legacy.putString("element", "FIRE");
        legacy.putString("type", "HOLDER");
        legacy.putInt("primary_xp", 36);
        legacy.putInt("jewel", 319);
        legacy.putBoolean("defense_completed", true);
        var d = MagicData.CODEC.parse(NbtOps.INSTANCE, legacy).getOrThrow();
        assertTrue(
                !d.hasChosen() && d.jewel() == 319 && d.hasCompletedDefense() && d.training == 0,
                "Legacy migration");
        assertTrue(
                d.bind(School.GUNS_MAGIC, 0) && d.pending == 3 && !d.bind(School.FIRE, 0),
                "Atomic enrollment");
        d.pending = 2;
        var tornado = MagicKits.def("arcaneguilds:tornado_shot");
        d.commit(tornado, 1000);
        d.study();
        var copy =
                MagicData.CODEC
                        .parse(
                                NbtOps.INSTANCE,
                                MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow())
                        .getOrThrow();
        assertTrue(
                copy.school == d.school
                        && copy.pending == 2
                        && copy.mana() == copy.maxMana() - tornado.cost()
                        && copy.ready == 1000 + tornado.scaledCooldown()
                        && copy.jewel() == 319,
                "Restart and migration retry");
    }

    @Test
    void schemaOneSaveMovesToPerMoveCooldowns() {
        var old = new CompoundTag();
        old.putInt("ledger_schema", 1);
        old.putString("school", School.GUNS_MAGIC.id);
        old.putInt("jewel", 50);
        old.putBoolean("defense_completed", true);
        old.putLong("ledger_ready", 5000);
        var d = MagicData.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow();
        var homing = MagicKits.def("arcaneguilds:homing_shot");
        var tornado = MagicKits.def("arcaneguilds:tornado_shot");
        assertTrue(d.school == School.GUNS_MAGIC && d.jewel() == 50 && d.hasCompletedDefense(), "School and Jewel kept");
        assertTrue(d.readyAt(homing) == 0 && d.canCast(homing, 0), "Per-move cooldowns start at 0");
        d.commit(homing, 100);
        assertTrue(!d.canCast(tornado, 100 + MagicData.CAST_GAP - 1), "Gap between casts");
        assertTrue(d.canCast(tornado, 100 + MagicData.CAST_GAP), "The other slot has its own cooldown");
        assertTrue(!d.canCast(homing, 100 + MagicData.CAST_GAP), "The cast move cools down");
        var copy =
                MagicData.CODEC
                        .parse(NbtOps.INSTANCE, MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow())
                        .getOrThrow();
        assertTrue(copy.readyAt(homing) == 100 + homing.scaledCooldown(), "Cooldowns survive a restart");
        assertTrue(copy.readyAt(tornado) == 0, "Untouched move stays ready");
    }

    @Test
    void schemaTwoSaveMigratesClashesWonCleanly() {
        var old = new CompoundTag();
        old.putInt("ledger_schema", 2);
        old.putString("school", School.FIRE.id);
        old.putFloat("ethernano", 64f);
        old.putInt("jewel", 120);
        var moveReady = new CompoundTag();
        moveReady.putLong("arcaneguilds:purple_rain", 900L);
        old.put("move_ready", moveReady);
        var d = MagicData.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow();
        assertTrue(d.school == School.FIRE && d.mana() == 64f && d.clashesWon() == 0
                && d.readyAt(MagicKits.def("arcaneguilds:purple_rain")) == 900L, "Schema 2 migrates with 0 clashesWon");
        d.recordClashWin();
        d.recordClashWin();
        var encoded = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        assertTrue(encoded.getInt("ledger_schema") == MagicData.SCHEMA, "Re-encodes as Schema 3");
        var copy = MagicData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        assertTrue(copy.clashesWon() == 2 && copy.mana() == 64f && copy.jewel() == 120,
                "clashes_won survives round-trip");
        copy.unbind();
        assertTrue(!copy.hasChosen() && copy.clashesWon() == 2, "unbind preserves lifetime clashesWon");
    }

    @Test
    void catalogContainsAllLegacyMoves() {
        var catalog = MagicKits.bundled();
        var ids = new HashSet<String>();
        for (var s : School.values()) {
            var defs = s.starterDefs();
            assertTrue(defs.size() == 2, s + " has a two-move kit");
            for (var m : defs)
                assertTrue(
                        ids.add(m.id())
                                && m.cost() > 0
                                && (s.scene.startsWith("E") || s == School.LIGHTNING),
                        "Catalog metadata");
        }
        assertTrue(
                School.values().length == 23
                        && ids.size() == 46
                        && catalog.moves().size() == 48
                        && !ids.contains("arcaneguilds:ice_make_lance")
                        && !ids.contains("arcaneguilds:ice_make_snow_dragon"),
                "Closed roster");
        assertTrue(School.find("arcaneguilds:dynamic_ice_make") == School.ICE_MAKE, "Old Dynamic Ice-Make saves load as Ice-Make");
        assertTrue(
                catalog.move("arcaneguilds:open_gate_leo").inventoryFocus()
                        && catalog.move("arcaneguilds:open_gate_aquarius").inventoryFocus()
                        && !catalog.move("arcaneguilds:line_formation").inventoryFocus()
                        && School.CELESTIAL_SPIRIT.foci().size() == 2,
                "Celestial Spirit uses both keys from inventory");
    }
}
