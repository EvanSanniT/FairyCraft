package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.KitCatalogNbt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class Step37RulesTest {
    @Test
    void powerUpsLoadAndSyncThroughTheKitCatalog() {
        var catalog = MagicKits.bundled();
        var defs = catalog.powerUps();
        assertTrue(defs.keySet().containsAll(Set.of("arcaneguilds:dragon_force", "arcaneguilds:white_drive", "arcaneguilds:shadow_drive",
                "arcaneguilds:demonization", "arcaneguilds:god_slayer_state", "arcaneguilds:fire_dragon_king_mode")));
        assertEquals(defs, KitCatalogNbt.read(KitCatalogNbt.write(catalog)).powerUps());
        for (var def : defs.values()) {
            assertTrue(def.drainPerSec() > 0);
            assertTrue(def.startCost() > 0);
        }
    }

    @Test
    void prestigeAndSchoolLocksMatchTheSlayerRules() {
        var defs = MagicKits.bundled().powerUps();
        var force = defs.get("arcaneguilds:dragon_force");
        // Evan, Dec 19 2026: every Slayer power-up opens at Prestige III, whatever the level, rank or generation.
        assertNotNull(PowerUps.lockReason(force, School.FIRE_DRAGON_SLAYER.id, 1, 100, 2));
        assertNull(PowerUps.lockReason(force, School.FIRE_DRAGON_SLAYER.id, 1, 1, 3));
        assertNotNull(PowerUps.lockReason(force, School.IRON_DRAGON_SLAYER.id, 3, 100, 2));
        assertNull(PowerUps.lockReason(force, School.IRON_DRAGON_SLAYER.id, 3, 20, 5));
        assertNotNull(PowerUps.lockReason(force, School.FIRE.id, 3, 100, 5));

        assertNull(PowerUps.lockReason(defs.get("arcaneguilds:white_drive"), School.WHITE_DRAGON_SLAYER.id, 2, 60, 3));
        assertNotNull(PowerUps.lockReason(defs.get("arcaneguilds:white_drive"), School.WHITE_DRAGON_SLAYER.id, 2, 100, 2));
        assertNull(PowerUps.lockReason(defs.get("arcaneguilds:shadow_drive"), School.SHADOW_DRAGON_SLAYER.id, 2, 60, 3));
        assertNotNull(PowerUps.lockReason(defs.get("arcaneguilds:shadow_drive"), School.WHITE_DRAGON_SLAYER.id, 2, 100, 5));

        var demon = defs.get("arcaneguilds:demonization");
        assertNull(PowerUps.lockReason(demon, School.ICE_DEVIL_SLAYER.id, 0, 85, 3));
        assertNotNull(PowerUps.lockReason(demon, School.DEMON.id, 0, 100, 5));
        assertNotNull(PowerUps.lockReason(demon, School.ICE_DEVIL_SLAYER.id, 0, 100, 2));
        var wrath = defs.get("arcaneguilds:god_slayer_state");
        assertEquals("God's Wrath", wrath.title());
        for (School god : Set.of(School.SKY_GOD_SLAYER, School.LIGHTNING_GOD_SLAYER, School.FIRE_GOD_SLAYER)) {
            assertNull(PowerUps.lockReason(wrath, god.id, 0, 85, 3));
            assertNotNull(PowerUps.lockReason(wrath, god.id, 0, 100, 2));
        }
        assertNotNull(PowerUps.lockReason(wrath, School.FIRE_DRAGON_SLAYER.id, 0, 100, 5));
        assertNotNull(PowerUps.lockReason(defs.get("arcaneguilds:fire_dragon_king_mode"),
                School.FIRE_DRAGON_SLAYER.id, 3, 100, 5));
        for (var e : defs.entrySet())
            if (e.getValue().locked().isEmpty()) assertEquals(3, e.getValue().unlock().prestige(), e.getKey());
    }

    @Test
    void powerUpSlotAndCooldownMigrateAndRoundTripWithoutAnActiveForm() {
        var old = new CompoundTag();
        old.putInt("ledger_schema", 9);
        old.putString("school", School.FIRE_DRAGON_SLAYER.id);
        var d = MagicData.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow();
        assertEquals("", d.lost().equippedPowerup());
        assertEquals(0L, d.lost().powerupReady());

        d.setLost(d.lost().withPowerUp("arcaneguilds:dragon_force", 12345L));
        var newTag = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        assertEquals(11, newTag.getInt("ledger_schema"));
        assertFalse(newTag.getCompound("lost").contains("active"));
        var roundTrip = MagicData.CODEC.parse(NbtOps.INSTANCE, newTag).getOrThrow();
        assertEquals(d.lost(), roundTrip.lost());
        assertEquals(12345L, roundTrip.lost().awakened().powerupReady());
        newTag.putInt("ledger_schema", 9);
        assertEquals(d.lost(), MagicData.CODEC.parse(NbtOps.INSTANCE, newTag).getOrThrow().lost());
    }

    @Test
    void feastAndFinisherNumbersAndTheFeastTimerSaves() {
        // Evan's picks 4 and 5 (Dec 13).
        assertEquals(0.3f, PowerUps.FEAST_HEALTH);
        assertEquals(24000, PowerUps.FEAST_COOLDOWN);
        assertEquals(0.5f, PowerUps.FINISHER_SHARE);
        assertEquals(20, PowerUps.ERUPT_TICKS, "Round 2 pick 1: a one-second eruption");
        assertTrue(PowerUps.FINISHER_RADIUS > 2 && PowerUps.FINISHER_RADIUS < 5);
        var lost = MagicData.Lost.EMPTY.withPowerUp("arcaneguilds:dragon_force", 90).withFeast(1234);
        var tag = MagicData.Lost.CODEC.encodeStart(NbtOps.INSTANCE, lost).getOrThrow();
        var back = MagicData.Lost.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(1234, back.feastReady());
        assertEquals(90, back.powerupReady());
        assertEquals(0, MagicData.Lost.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow().feastReady(),
                "Old saves have no feast timer");
        assertEquals(1234, lost.awakened().feastReady(), "Switching Lost Magic keeps the daily timer");
    }
}
