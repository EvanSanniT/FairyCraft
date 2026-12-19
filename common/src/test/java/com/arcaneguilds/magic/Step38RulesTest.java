package com.arcaneguilds.magic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class Step38RulesTest {
    private static final String FLAME = "arcaneguilds:lightning_flame_mode";
    private static final String IRON = "arcaneguilds:iron_shadow_mode";
    private static final String WHITE = "arcaneguilds:white_shadow_mode";

    @Test
    void modeDefinitionsUseTheirOwnSlayerMealsAndLevelGate() {
        var defs = MagicKits.bundled().powerUps();
        assertEquals(Set.of(School.LIGHTNING_DRAGON_SLAYER.id, School.LIGHTNING_GOD_SLAYER.id),
                Set.copyOf(defs.get(FLAME).unlock().eatMagic()));
        assertEquals(List.of(School.SHADOW_DRAGON_SLAYER.id), defs.get(IRON).unlock().eatMagic());
        assertEquals(List.of(School.WHITE_DRAGON_SLAYER.id), defs.get(WHITE).unlock().eatMagic());
        assertEquals(.15f, defs.get(FLAME).mods().damage());
        assertEquals(.15f, defs.get(IRON).mods().damage());
        assertEquals(.10f, defs.get(WHITE).mods().damage());
        assertTrue(defs.get(FLAME).mods().chainLightning());
        assertTrue(defs.get(IRON).mods().pierce() && defs.get(IRON).mods().shadowDive());
        assertEquals("light", defs.get(WHITE).mods().extraElement());
        for (var id : List.of(FLAME, IRON, WHITE)) {
            var mode = defs.get(id);
            var school = mode.magics().getFirst();
            assertEquals(8, mode.drainPerSec());
            assertEquals(10, mode.startCost());
            assertNotNull(PowerUps.lockReason(mode, id, school, 1, 85, 3, List.of()));
            assertNotNull(PowerUps.lockReason(mode, id, school, 1, 100, 2, List.of(id)));
            assertNotNull(PowerUps.lockReason(mode, id, School.FIRE.id, 1, 85, 3, List.of(id)));
            assertNull(PowerUps.lockReason(mode, id, school, 1, 1, 3, List.of(id)));
        }
    }

    @Test
    void learnedModesSurviveSaveAndClearOnSchoolSwitch() {
        var data = new MagicData();
        assertTrue(data.bind(School.FIRE, 0));
        LostMagic.switchSchool(data, School.FIRE_DRAGON_SLAYER);
        data.setLost(data.lost().withFeast(24000).learnPowerUp(FLAME).withPowerUp(FLAME, 1800));
        var saved = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        var reloaded = MagicData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        assertEquals(List.of(FLAME), reloaded.lost().powerups());
        LostMagic.switchSchool(reloaded, School.IRON_DRAGON_SLAYER);
        assertTrue(reloaded.lost().powerups().isEmpty());
        assertTrue(reloaded.lost().equippedPowerup().isEmpty());
        assertEquals(1800, reloaded.lost().powerupReady());
        assertEquals(24000, reloaded.lost().feastReady());
    }

    /** Step 4.2 (Evan, Dec 18): each dual-element mode carries 4 spells of the magic it belongs to. */
    @Test
    void dualModesCarryFourOwnSpells() {
        var catalog = MagicKits.bundled();
        for (String id : List.of("arcaneguilds:lightning_flame_mode", "arcaneguilds:iron_shadow_mode",
                "arcaneguilds:white_shadow_mode")) {
            var def = catalog.powerUps().get(id);
            assertNotNull(def, id);
            assertEquals(4, def.spells().size(), id + " spells");
            for (String spell : def.spells()) {
                var m = catalog.move(spell);
                assertNotNull(m, spell + " exists");
                assertTrue(def.matches(m.school()), spell + " belongs to " + def.magics());
                for (var school : catalog.schools().values())
                    assertFalse(school.starterMoves().contains(spell) || school.poolMoves().contains(spell),
                            spell + " casts only in its mode");
            }
        }
    }
}
