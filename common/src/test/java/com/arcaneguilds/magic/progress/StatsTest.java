package com.arcaneguilds.magic.progress;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.KitCatalogNbt;
import com.arcaneguilds.magic.kit.PowerConfig;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;

class StatsTest {
    @Test
    void allocationMatchesLevelWeightsAndCarriesFractionsFairly() {
        var cfg = MagicKits.stats();
        var weights = Stats.weightsFor(School.FIRE);

        var lv1 = Stats.allocateAuto(1, weights, cfg);
        int sum1 = lv1.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(0, sum1, "Level 1 starts with 0 allocated bonus points");

        EnumMap<Stat, Integer> prev = lv1;
        for (int lv = 2; lv <= 100; lv++) {
            var cur = Stats.allocateAuto(lv, weights, cfg);
            int sum = cur.values().stream().mapToInt(Integer::intValue).sum();
            assertEquals((lv - 1) * cfg.pointsPerLevel(), sum, "Exact point total at level " + lv);
            for (Stat s : Stat.values()) {
                assertTrue(cur.get(s) >= prev.get(s), "Monotonic allocation for " + s + " at lv " + lv);
            }
            prev = cur;
        }

        // Fractional carry fairness: Fire has strength weight 0.05 (0.15/lv) -> ~15 pts by Lv 100, never 0.
        int fireStr100 = prev.get(Stat.STRENGTH);
        int fireMag100 = prev.get(Stat.MAGIC_POWER);
        assertEquals(15, fireStr100, 1, "Low weight (0.05) still accumulates fairly via fractional carry");
        assertEquals(104, fireMag100, 2, "Primary weight (0.35) gets ~35% of 297 points");
    }

    @Test
    void everySchoolHasWeightsSummingToOneAndRespectingCap() {
        var catalog = MagicKits.bundled();
        for (School s : School.values()) {
            var def = catalog.schools().get(s.id);
            assertNotNull(def, "Missing school def for " + s.id);
            StatWeights w = def.statWeights();
            assertEquals(1.0, w.sum(), 1e-6, "Weights must sum to 1.0 for " + s.id);
            assertTrue(w.max() <= 0.4 + 1e-9, "Max weight > 0.4 for " + s.id + ": " + w.max());
            for (Stat st : Stat.values()) {
                assertTrue(w.get(st) >= 0.0, "Negative weight for " + s.id + "." + st.id);
            }
        }
    }

    @Test
    void statEffectsAndCapsMatchSpec() {
        var cfg = MagicKits.stats();
        var power = PowerConfig.DEFAULT;

        assertEquals(1.0f, Stats.strengthMultiplier(0, cfg), 1e-5f);
        assertEquals(1.25f, Stats.strengthMultiplier(25, cfg), 1e-5f);

        assertEquals(20.0, Stats.maxHealth(false, 200, power, cfg), 1e-6);
        assertEquals(100.0, Stats.maxHealth(true, 0, power, cfg), 1e-6);
        assertEquals(250.0, Stats.maxHealth(true, 150, power, cfg), 1e-6);
        assertEquals(400.0, Stats.maxHealth(true, 500, power, cfg), 1e-6);

        assertEquals(100f, Stats.maxMana(true, 0, power, cfg), 1e-5f);
        assertEquals(220f, Stats.maxMana(true, 120, power, cfg), 1e-5f);
        assertEquals(400f, Stats.maxMana(true, 600, power, cfg), 1e-5f);

        // Defense: linear 0.3%/pt up to 100 pts (30%), smooth diminishing returns above 100 toward 60% cap.
        assertEquals(0.0, Stats.defenseReduction(0, cfg), 1e-6);
        assertEquals(0.15, Stats.defenseReduction(50, cfg), 1e-6);
        assertEquals(0.30, Stats.defenseReduction(100, cfg), 1e-6);
        double at120 = Stats.defenseReduction(120, cfg);
        assertTrue(at120 > 0.30 && at120 < 0.36, "Defense diminishes past 100 pts: " + at120);
        double at500 = Stats.defenseReduction(500, cfg);
        assertTrue(at500 > at120 && at500 < 0.60, "Defense rises below 60% cap: " + at500);
        assertTrue(Stats.defenseReduction(100_000, cfg) <= 0.60 + 1e-9, "Defense never exceeds 60% cap");

        assertEquals(1.09f, Stats.magicPowerMultiplier(12, cfg), 1e-5f);
        assertEquals(1.20f, Stats.regenMultiplier(20, cfg), 1e-5f);
        assertEquals(0.06, Stats.windupReduction(20, cfg), 1e-6);
        assertEquals(0.30, Stats.windupReduction(500, cfg), 1e-6);
        assertEquals(7, Stats.windupTicks(10, 500, cfg));
        assertEquals(0, Stats.windupTicks(0, 500, cfg));

        assertEquals(0.05, Stats.speedBonus(25, cfg), 1e-6);
        assertEquals(0.25, Stats.speedBonus(500, cfg), 1e-6);
    }

    @Test
    void describeFormatsTooltipsCleanlyAndCatalogNbtRoundTripsStats() {
        var cfg = MagicKits.stats();
        var power = PowerConfig.DEFAULT;
        assertEquals("Magic Power 12: spells +9 %", Stats.describe(Stat.MAGIC_POWER, 12, cfg, power));
        assertEquals("Strength 10: melee +10 %", Stats.describe(Stat.STRENGTH, 10, cfg, power));
        assertEquals("Health 20: +20 max HP (total 120)", Stats.describe(Stat.HEALTH, 20, cfg, power));
        assertEquals("Defense 100: dmg taken -30 %", Stats.describe(Stat.DEFENSE, 100, cfg, power));
        assertEquals("Ethernano 15: +15 max Ethernano (total 115)", Stats.describe(Stat.ETHERNANO, 15, cfg, power));
        assertEquals("Focus 20: regen +20 %, wind-up -6 %", Stats.describe(Stat.FOCUS, 20, cfg, power));
        assertEquals("Speed 25: speed +5 %", Stats.describe(Stat.SPEED, 25, cfg, power));

        var catalog = MagicKits.bundled();
        var tag = KitCatalogNbt.write(catalog, power, MagicKits.progression(), cfg);
        var readStats = KitCatalogNbt.readStats(tag);
        var readCatalog = KitCatalogNbt.read(tag);
        assertEquals(cfg, readStats);
        assertEquals(catalog.schools().get("arcaneguilds:titan").statWeights(),
                readCatalog.schools().get("arcaneguilds:titan").statWeights());
    }
}
