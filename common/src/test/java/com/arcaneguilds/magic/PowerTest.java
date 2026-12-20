package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.magic.kit.PowerConfig;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

class PowerTest {
    @Test
    void powerJsonParsesWithExpectedStep22Defaults() throws Exception {
        Path p = Path.of("src/main/resources/data/arcaneguilds/magic/power.json");
        if (!Files.isRegularFile(p)) p = Path.of("common").resolve(p);
        var cfg = PowerConfig.parse(JsonParser.parseString(Files.readString(p)).getAsJsonObject());
        assertEquals(100.0, cfg.mageMaxHealth(), 1e-6);
        assertEquals(10.0, cfg.monsterBonus(), 1e-6);
        assertEquals(0.5, cfg.mobDamageTaken(), 1e-6);
        assertEquals(4.0, cfg.fistBonusVsPlayers(), 1e-6);
        assertEquals(4.0, cfg.fistMonsterBonus(), 1e-6);
        assertEquals(100, cfg.maxMana());
    }

    @Test
    void fistScalingHitsFiveVsPlayersAndTwentyVsMonsters() {
        var cfg = PowerConfig.DEFAULT;
        assertEquals(5.0f, Power.scaleFistAmount(1.0f, cfg, false), 1e-4f);
        assertEquals(20.0f, Power.scaleFistAmount(1.0f, cfg, true), 1e-4f);
        assertEquals(0.0f, Power.scaleFistAmount(0.0f, cfg, true), 1e-4f);
    }

    @Test
    void bossesTagIncludesAllFourBosses() throws Exception {
        Path p = Path.of("src/main/resources/data/arcaneguilds/tags/entity_type/bosses.json");
        if (!Files.isRegularFile(p)) p = Path.of("common").resolve(p);
        String text = Files.readString(p);
        assertTrue(text.contains("minecraft:wither"));
        assertTrue(text.contains("minecraft:ender_dragon"));
        assertTrue(text.contains("minecraft:warden"));
        assertTrue(text.contains("minecraft:elder_guardian"));
    }

    @Test
    void vanillaProtectionIsUndoneSoEnchantedVanillaArmourStaysUseless() {
        assertEquals(10f, Power.undoVanillaProtection(10f, 0f), 1e-4f);
        for (float prot : new float[]{4f, 12f, 20f, 32f}) {
            float pre = Power.undoVanillaProtection(10f, prot);
            float afterVanilla = pre * (1f - Math.min(20f, prot) / 25f);
            assertEquals(10f, afterVanilla, 1e-3f, "Protection " + prot + " ends at the same damage");
        }
    }
}
