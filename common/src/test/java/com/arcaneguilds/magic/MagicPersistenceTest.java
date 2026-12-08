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
        d.commit(Move.TORNADO_SHOT, 1000);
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
                        && copy.mana() == 81
                        && copy.ready == 1000 + Move.TORNADO_SHOT.cooldown()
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
        assertTrue(d.school == School.GUNS_MAGIC && d.jewel() == 50 && d.hasCompletedDefense(), "School and Jewel kept");
        assertTrue(d.readyAt(Move.HOMING_SHOT) == 0 && d.canCast(Move.HOMING_SHOT, 0), "Per-move cooldowns start at 0");
        d.commit(Move.HOMING_SHOT, 100);
        assertTrue(!d.canCast(Move.TORNADO_SHOT, 100 + MagicData.CAST_GAP - 1), "Gap between casts");
        assertTrue(d.canCast(Move.TORNADO_SHOT, 100 + MagicData.CAST_GAP), "The other slot has its own cooldown");
        assertTrue(!d.canCast(Move.HOMING_SHOT, 100 + MagicData.CAST_GAP), "The cast move cools down");
        var copy =
                MagicData.CODEC
                        .parse(NbtOps.INSTANCE, MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow())
                        .getOrThrow();
        assertTrue(copy.readyAt(Move.HOMING_SHOT) == 100 + Move.HOMING_SHOT.cooldown(), "Cooldowns survive a restart");
        assertTrue(copy.readyAt(Move.TORNADO_SHOT) == 0, "Untouched move stays ready");
    }

    @Test
    void catalogContainsAllLegacyMoves() {
        var ids = new HashSet<String>();
        for (var s : School.values())
            for (var m : s.moves)
                assertTrue(
                        ids.add(m.id)
                                && m.cost > 0
                                && (s.scene.startsWith("E") || s == School.LIGHTNING),
                        "Catalog metadata");
        // Dec 8: 19 starting schools (Dynamic Ice-Make merged into Ice-Make) -> 38 starters, plus
        // Ice-Make's two pool moves (Lance, Snow Dragon) = 40 built-in moves.
        for (var s : School.values()) assertTrue(s.moves.size() == 2, s + " has a two-move kit");
        assertTrue(
                School.values().length == 19
                        && ids.size() == 38
                        && Move.values().length == 40
                        && !ids.contains(Move.ICE_MAKE_LANCE.id)
                        && !ids.contains(Move.ICE_MAKE_SNOW_DRAGON.id),
                "Closed roster");
        assertTrue(School.find("arcaneguilds:dynamic_ice_make") == School.ICE_MAKE, "Old Dynamic Ice-Make saves load as Ice-Make");
        assertTrue(
                Move.OPEN_GATE_LEO.inventoryFocus()
                        && Move.OPEN_GATE_AQUARIUS.inventoryFocus()
                        && !Move.LINE_FORMATION.inventoryFocus()
                        && School.CELESTIAL_SPIRIT.foci().size() == 2,
                "Celestial Spirit uses both keys from inventory");
    }
}
