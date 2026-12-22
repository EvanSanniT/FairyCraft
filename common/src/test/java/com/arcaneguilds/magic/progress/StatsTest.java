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
        assertEquals(Stats.BASE_POINTS, sum1, "Step 2.17: Level 1 starts with the school-weighted base points");

        EnumMap<Stat, Integer> prev = lv1;
        for (int lv = 2; lv <= 100; lv++) {
            var cur = Stats.allocateAuto(lv, weights, cfg);
            int sum = cur.values().stream().mapToInt(Integer::intValue).sum();
            assertEquals(Stats.totalPoints(lv, cfg), sum, "Exact point total at level " + lv);
            for (Stat s : Stat.values()) {
                assertTrue(cur.get(s) >= prev.get(s), "Monotonic allocation for " + s + " at lv " + lv);
            }
            prev = cur;
        }

        // Fractional carry fairness: Fire has strength weight 0.05 -> ~38 of 754 points by Lv 100, never 0.
        int fireStr100 = prev.get(Stat.STRENGTH);
        int fireMag100 = prev.get(Stat.MAGIC_POWER);
        assertEquals(38, fireStr100, 1, "Low weight (0.05) still accumulates fairly via fractional carry");
        assertEquals(264, fireMag100, 2, "Primary weight (0.35) gets ~35% of 754 points");
    }

    @Test
    void pointsGrowSteeperByRank() {
        // Step 2.17 (Evan, Dec 10): D 4, C 6, B 8, A 10, S 12 points a level, 80 at Level 1.
        var cfg = StatsConfig.DEFAULT;
        assertEquals(4, Stats.pointsAtLevel(2, cfg));
        assertEquals(6, Stats.pointsAtLevel(50, cfg));
        assertEquals(8, Stats.pointsAtLevel(60, cfg));
        assertEquals(10, Stats.pointsAtLevel(70, cfg));
        assertEquals(12, Stats.pointsAtLevel(85, cfg));
        assertEquals(80, Stats.totalPoints(1, cfg));
        assertEquals(80 + 48 * 4, Stats.totalPoints(49, cfg));
        assertEquals(754, Stats.totalPoints(100, cfg), "80 + 192 + 60 + 80 + 150 + 192");
        assertEquals(4 + 6, Stats.pointsBetween(48, 50, cfg), "Level 49 gives 4, Level 50 (rank C) gives 6");
    }

    @Test
    void speedSchoolsAreNaturallyFastFromLevelOne() {
        var cfg = StatsConfig.DEFAULT;
        int highSpeed = Stats.allocateAuto(1, Stats.weightsFor(School.HIGH_SPEED), cfg).get(Stat.SPEED);
        int earth = Stats.allocateAuto(1, Stats.weightsFor(School.EARTH), cfg).get(Stat.SPEED);
        assertTrue(Stats.speedBonus(highSpeed, cfg) >= 0.08, "High Speed runs at least 8% faster at Level 1: "
                + Stats.speedBonus(highSpeed, cfg));
        assertTrue(highSpeed > earth * 2, "and much faster than a tank school");
    }

    @Test
    void rolesStartDistinctFromLevelOne() {
        // Step 2.17 (Evan's pick 2): each role adds its own 40 points at Level 1.
        var cfg = StatsConfig.DEFAULT;
        var earth = Stats.allocateFor(1, School.EARTH, cfg);
        var highSpeed = Stats.allocateFor(1, School.HIGH_SPEED, cfg);
        int sum = 0;
        for (int v : earth.values()) sum += v;
        assertEquals(Stats.BASE_POINTS + Stats.ROLE_BASE_POINTS, sum);
        // Evan (Dec 11): tanks need strong defense, so the tank's role points lead with Defense.
        assertTrue(earth.get(Stat.DEFENSE) >= highSpeed.get(Stat.DEFENSE) + 25, "a tank starts with clearly more Defense");
        assertTrue(earth.get(Stat.HEALTH) > highSpeed.get(Stat.HEALTH), "and more HP");
        assertTrue(highSpeed.get(Stat.SPEED) >= earth.get(Stat.SPEED) + 25, "a speed mage starts clearly faster");
        for (var role : com.arcaneguilds.magic.kit.MagicRole.values()) {
            int r = 0;
            for (int v : Stats.roleBase(role).values()) r += v;
            assertEquals(role == com.arcaneguilds.magic.kit.MagicRole.NONE ? 0 : Stats.ROLE_BASE_POINTS, r, role.name());
        }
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
        assertEquals(1.20f, Stats.strengthMultiplier(25, cfg), 1e-5f);

        assertEquals(20.0, Stats.maxHealth(false, 200, power, cfg), 1e-6);
        assertEquals(100.0, Stats.maxHealth(true, 0, power, cfg), 1e-6);
        assertEquals(400.0, Stats.maxHealth(true, 150, power, cfg), 1e-6);
        assertEquals(600.0, Stats.maxHealth(true, 500, power, cfg), 1e-6);

        assertEquals(100f, Stats.maxMana(true, 0, power, cfg), 1e-5f);
        assertEquals(340f, Stats.maxMana(true, 120, power, cfg), 1e-5f);
        assertEquals(600f, Stats.maxMana(true, 600, power, cfg), 1e-5f);

        // Defense: linear 0.4%/pt up to 100 pts (40%), smooth diminishing returns above 100 toward 65% cap.
        assertEquals(0.0, Stats.defenseReduction(0, cfg), 1e-6);
        assertEquals(0.20, Stats.defenseReduction(50, cfg), 1e-6);
        assertEquals(0.40, Stats.defenseReduction(100, cfg), 1e-6);
        double at120 = Stats.defenseReduction(120, cfg);
        assertTrue(at120 > 0.40 && at120 < 0.47, "Defense diminishes past 100 pts: " + at120);
        double at500 = Stats.defenseReduction(500, cfg);
        assertTrue(at500 > at120 && at500 < 0.65, "Defense rises below 65% cap: " + at500);
        assertTrue(Stats.defenseReduction(100_000, cfg) <= 0.65 + 1e-9, "Defense never exceeds 65% cap");

        assertEquals(1.072f, Stats.magicPowerMultiplier(12, cfg), 1e-5f);
        assertEquals(1.30f, Stats.regenMultiplier(20, cfg), 1e-5f);
        assertEquals(0.08, Stats.windupReduction(20, cfg), 1e-6);
        assertEquals(0.30, Stats.windupReduction(500, cfg), 1e-6);
        assertEquals(7, Stats.windupTicks(10, 500, cfg));
        assertEquals(0, Stats.windupTicks(0, 500, cfg));

        assertEquals(0.075, Stats.speedBonus(25, cfg), 1e-6);
        assertEquals(0.40, Stats.speedBonus(500, cfg), 1e-6);
    }

    @Test
    void describeFormatsTooltipsCleanlyAndCatalogNbtRoundTripsStats() {
        var cfg = MagicKits.stats();
        var power = PowerConfig.DEFAULT;
        assertEquals("Magic Power 12: spells +7.2 %", Stats.describe(Stat.MAGIC_POWER, 12, cfg, power));
        assertEquals("Strength 10: melee +8 %", Stats.describe(Stat.STRENGTH, 10, cfg, power));
        assertEquals("Health 20: +400 max HP (total 1,400)", Stats.describe(Stat.HEALTH, 20, cfg, power));
        assertEquals("Defense 100: dmg taken -40 %", Stats.describe(Stat.DEFENSE, 100, cfg, power));
        assertEquals("Mana 15: +300 max Mana (total 1,300)", Stats.describe(Stat.ETHERNANO, 15, cfg, power));
        assertEquals("Focus 20: regen +30 %, wind-up -8 %", Stats.describe(Stat.FOCUS, 20, cfg, power));
        assertEquals("Speed 25: run speed +7.5 %", Stats.describe(Stat.SPEED, 25, cfg, power));

        var catalog = MagicKits.bundled();
        var tag = KitCatalogNbt.write(catalog, power, MagicKits.progression(), cfg);
        var readStats = KitCatalogNbt.readStats(tag);
        var readCatalog = KitCatalogNbt.read(tag);
        assertEquals(cfg, readStats);
        assertEquals(catalog.schools().get("arcaneguilds:titan").statWeights(),
                readCatalog.schools().get("arcaneguilds:titan").statWeights());
    }

    @Test
    void fromPrestigeThreeEveryStatHelpsAFightAndHealthHasNoCap() {
        var cfg = StatsConfig.DEFAULT;
        var power = com.arcaneguilds.magic.kit.PowerConfig.DEFAULT;
        java.util.function.ToIntFunction<Stat> hundredEach = s -> 100;
        assertEquals(1.6f, Stats.spellMultiplier(hundredEach, 0, 2, cfg), 1e-4f, "below Prestige III only Magic Power counts");
        assertEquals(2.2f, Stats.spellMultiplier(hundredEach, 0, 3, cfg), 1e-4f, "Focus and Strength add 0.3 % a point");
        assertEquals(2.26f, Stats.spellMultiplier(hundredEach, 10, 3, cfg), 1e-4f, "armour adds Magic Power as before");
        assertEquals(300, Stats.maxHealth(hundredEach, 2, power, cfg), 1e-6);
        assertEquals(500, Stats.maxHealth(hundredEach, 3, power, cfg), 1e-6, "Mana and Speed add 1 health a point");
        assertEquals(600, Stats.maxHealth(s -> 1000, 2, power, cfg), 1e-6);
        assertEquals(4100, Stats.maxHealth(s -> 1000, 3, power, cfg), 1e-6, "no cap, so growth never stops");
        assertEquals("Focus 20: regen +30 %, wind-up -8 %, spells +6 %", Stats.describe(Stat.FOCUS, 20, 3, cfg, power));
        assertEquals("Speed 25: run speed +7.5 %, +250 max HP", Stats.describe(Stat.SPEED, 25, 3, cfg, power));
        assertEquals("Speed 25: run speed +7.5 %", Stats.describe(Stat.SPEED, 25, 2, cfg, power));
    }
}
