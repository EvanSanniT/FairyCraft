package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.*;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

class MagicPersistenceTest {
    @Test
    void devModeDefaultsOffAndPersistsPerPlayer() {
        var saved = new CompoundTag();
        saved.putInt("ledger_schema", 9);
        var mage = MagicData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        org.junit.jupiter.api.Assertions.assertFalse(mage.devMode());
        mage.setDevMode(true);
        var encoded = MagicData.CODEC.encodeStart(NbtOps.INSTANCE, mage).getOrThrow();
        assertTrue(MagicData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow().devMode());
        org.junit.jupiter.api.Assertions.assertFalse(new MagicData().devMode());
    }

    @Test
    void schemaEightHasNoPendingOfferOrRaidCollection() {
        var tag = new CompoundTag();
        tag.putInt("ledger_schema", 8);
        tag.putString("school", School.FIRE.id);
        tag.putInt("jewel", 89);
        var mage = MagicData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        org.junit.jupiter.api.Assertions.assertEquals(MagicData.Lost.EMPTY, mage.lost());
        assertTrue(mage.records().raids().isEmpty() && mage.school == School.FIRE && mage.jewel() == 89);
    }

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
                !d.hasChosen() && d.jewel() == 319 && d.hasCompletedDefense() && d.level() == 1,
                "Legacy migration");
        assertTrue(
                d.bind(School.CARD_MAGIC, 0) && d.pending == School.CARD_MAGIC.foci().size() && !d.bind(School.FIRE, 0),
                "Atomic enrollment");
        int pending = d.pending;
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
                        && copy.pending == pending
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
        // Step 2.16: a rookie Homing Shot (Level 1) has its 2 s rookie cooldown.
        assertTrue(copy.readyAt(homing) == 100 + com.arcaneguilds.magic.progress.Mastery.cooldownTicks(homing, 1),
                "Cooldowns survive a restart");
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
    void schemaThreeMigratesOldLevelsAndPersistsPrestigeAndXp() {
        var prog = MagicKits.progression();
        // Old training=0 -> old level 1 -> new level 5; training=32 -> old level 5 -> 25; training=72 -> old level 10 -> capped at 49.
        int[] trainings = {0, 32, 72};
        int[] expected = {5, 25, 49};
        for (int i = 0; i < trainings.length; i++) {
            var old = new CompoundTag();
            old.putInt("ledger_schema", 3);
            old.putString("school", School.WATER.id);
            old.putFloat("ethernano", 100f);
            old.putInt("ledger_training", trainings[i]);
            old.putInt("clashes_won", 4);
            var migrated = MagicData.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow();
            assertTrue(migrated.level() == expected[i]
                            && migrated.prestige() == 0
                            && migrated.xp() == com.arcaneguilds.magic.progress.XpCurve.xpForLevel(expected[i], 0, prog)
                            && migrated.clashesWon() == 4,
                    "Schema 3 training=" + trainings[i] + " migrates to level " + expected[i]);
        }

        var d = new MagicData();
        d.bind(School.FIRE, 0);
        d.setProgress(63, com.arcaneguilds.magic.progress.XpCurve.xpForLevel(63, 2, prog) + 250, 2);
        var encoded = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        assertTrue(encoded.getInt("ledger_schema") == MagicData.SCHEMA, "Re-encodes as Schema 4");
        var reloaded = MagicData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        assertTrue(reloaded.level() == 63
                        && reloaded.prestige() == 2
                        && reloaded.xp() == com.arcaneguilds.magic.progress.XpCurve.xpForLevel(63, 2, prog) + 250,
                "Schema 4 level, xp, and prestige survive round-trip");
        reloaded.unbind();
        assertTrue(!reloaded.hasChosen() && reloaded.level() == 63 && reloaded.prestige() == 2,
                "XP and prestige persist across unbind");
    }

    @Test
    void schemaFourMigratesStatsFromLevelAndSchoolAndPersistsSchemaFive() {
        var prog = MagicKits.progression();
        var statsCfg = MagicKits.stats();
        var s4 = new net.minecraft.nbt.CompoundTag();
        s4.putInt("ledger_schema", 4);
        s4.putString("school", School.FIRE.id);
        s4.putFloat("ethernano", 100f);
        s4.putInt("level", 50);
        s4.putLong("xp", com.arcaneguilds.magic.progress.XpCurve.xpForLevel(50, 0, prog));
        s4.putInt("prestige", 0);

        var migrated = MagicData.CODEC.parse(NbtOps.INSTANCE, s4).getOrThrow();
        var expected = com.arcaneguilds.magic.progress.Stats.allocateFor(
                50, School.FIRE, statsCfg);
        for (var st : com.arcaneguilds.magic.progress.Stat.values()) {
            assertTrue(migrated.stat(st) == expected.get(st),
                    "Schema 4 Lv 50 migration mismatch for " + st);
        }
        assertTrue(migrated.maxMana() == 100f + statsCfg.ethernanoPerPoint() * expected.get(com.arcaneguilds.magic.progress.Stat.ETHERNANO),
                "Migrated Ethernano raises maxMana");

        // Schema 5 persists saved Ethernano > 100 and manual flag without overwriting or clamping.
        migrated.setManualStats(true, 12);
        migrated.setStat(com.arcaneguilds.magic.progress.Stat.ETHERNANO, 45);
        migrated.regen(200f);
        float fullMana = migrated.mana();
        assertTrue(fullMana == 190f, "Full mana reaches 190 with 45 ETH (2 Mana a point, step 2.17)");
        var encoded = (net.minecraft.nbt.CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, migrated).getOrThrow();
        assertTrue(encoded.getInt("ledger_schema") == MagicData.SCHEMA, "Re-encodes as Schema 5");
        var reloaded = MagicData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        assertTrue(reloaded.isManualStats()
                        && reloaded.unspentPoints() == 12
                        && reloaded.stat(com.arcaneguilds.magic.progress.Stat.ETHERNANO) == 45
                        && reloaded.mana() == 190f,
                "Schema 5 stats, manual flag, unspent points, and high mana survive round-trip");
        reloaded.unbind();
        assertTrue(!reloaded.hasChosen()
                        && reloaded.stat(com.arcaneguilds.magic.progress.Stat.MAGIC_POWER) == 0
                        && reloaded.mana() == 100f,
                "unbind clears stats and clamps mana back to baseline");
    }

    @Test
    void schemaFiveGainsRecordsStartingAtTheCurrentLevel() {
        var s5 = new net.minecraft.nbt.CompoundTag();
        s5.putInt("ledger_schema", 5);
        s5.putString("school", School.ICE_MAKE.id);
        s5.putInt("level", 40);
        s5.putLong("xp", com.arcaneguilds.magic.progress.XpCurve.xpForLevel(40, 0, MagicKits.progression()));
        s5.putInt("clashes_won", 9);
        var d = MagicData.CODEC.parse(NbtOps.INSTANCE, s5).getOrThrow();
        var r = d.records();
        assertTrue(r.highestLevel() == 40 && r.biggestHit() == 0f && r.bossesDefeated() == 0,
                "Old saves start records empty, highest level = level reached");
        assertTrue(d.level() == 40 && d.clashesWon() == 9, "Schema 5 data kept");
        d.setRecords(new MagicData.Records(168f, 46.5f, 7, 3, 41));
        var encoded = (net.minecraft.nbt.CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        assertTrue(encoded.getInt("ledger_schema") == MagicData.SCHEMA && MagicData.SCHEMA >= 6, "Re-encodes at the current schema");
        assertTrue(encoded.contains("records"), "Records live in their own block");
        var back = MagicData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        assertTrue(back.records().equals(new MagicData.Records(168f, 46.5f, 7, 3, 41)), "Records survive a restart");
        assertTrue(back.school == School.ICE_MAKE && back.level() == 40, "Main block unchanged");
    }

    @Test
    void rebindKeepsProgressAndRecords() {
        var d = new MagicData();
        assertTrue(d.bind(School.FIRE, 0));
        d.setRecords(new MagicData.Records(90f, 0f, 0, 1, 20));
        assertTrue(!d.bind(School.WATER, 0), "Players can't change magic after the pick");
        int rev = d.revision;
        assertTrue(d.rebind(School.WATER), "Ops can");
        assertTrue(d.school == School.WATER && d.revision == rev + 1, "School and revision move on");
        assertTrue(d.records().biggestHit() == 90f, "Records stay");
    }

    @Test
    void catalogContainsAllLegacyMoves() {
        var catalog = MagicKits.bundled();
        var ids = new HashSet<String>();
        for (var s : School.values()) {
            if (s.lostMagic) continue;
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
                java.util.Arrays.stream(School.values()).filter(s -> !s.lostMagic).count() == 23
                        && ids.size() == 46
                        && catalog.moves().values().stream().filter(m -> !catalog.schools().get(m.school()).lostMagic()
                                && !m.behavior().flag("weapon_art", false)).count() == 118 + 77 + 36 + 180 + 256 + 46 + 10 + 23 * 16 + 15 * 12 + 60 + 18 // includes Waves A and B and Step 4.9 plus Part 8 and power balance step B4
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
