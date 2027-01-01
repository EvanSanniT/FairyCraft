package com.arcaneguilds.core.launch;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** The launch features' pure rules: bounty weeks and hunts, the firsts and founding lines. */
class LaunchRulesTest {
    @Test
    void weeksStartOnMonday() {
        long mon = LocalDate.of(2026, 12, 14).toEpochDay(), sun = LocalDate.of(2026, 12, 20).toEpochDay();
        assertEquals(LaunchRules.week(mon), LaunchRules.week(sun));
        assertEquals(LaunchRules.week(mon) + 1, LaunchRules.week(sun + 1));
        assertEquals(LaunchRules.week(mon) - 1, LaunchRules.week(mon - 1));
    }

    @Test
    void huntsAreStableAndNeverRepeatTwoWeeksRunning() {
        for (long w = 2900; w < 3100; w++) {
            assertSame(LaunchRules.huntFor(w), LaunchRules.huntFor(w));
            assertNotEquals(LaunchRules.huntFor(w), LaunchRules.huntFor(w + 1), "week " + w);
        }
        for (var h : LaunchRules.HUNTS) {
            assertTrue(h.mob().startsWith("arcaneguilds:") || java.util.Set.of("minecraft:blaze",
                    "minecraft:magma_cube", "minecraft:wither_skeleton", "minecraft:enderman").contains(h.mob()), h.mob());
            assertTrue(h.count() > 0 && h.jewel() > 0 && h.xp() > 0);
        }
    }

    @Test
    void lines() {
        var h = LaunchRules.HUNTS.get(0);
        assertTrue(LaunchRules.progress(h, 99, false).contains("(" + h.count() + "/" + h.count() + ")"));
        assertTrue(LaunchRules.progress(h, 0, true).startsWith("Weekly bounty done"));
        assertEquals("\u2605 FIRST IN BRIGHTMARCH \u2605 Ann is the first mage to reach rank S!",
                LaunchRules.firstLine("Ann", "mage to reach rank S"));
        assertTrue(LaunchRules.firstLine("Ann, Bo", "to bring down the Dread Engine").contains("Ann, Bo are the first"));
        assertNotNull(LaunchRules.foundingLine("Phoenix", 4));
        assertNull(LaunchRules.foundingLine("Late", 5));
    }

    @Test
    void fairPlayCodeIsXaeros() {
        assertEquals("\u00a7f\u00a7a\u00a7i\u00a7r\u00a7x\u00a7a\u00a7e\u00a7r\u00a7o", LaunchRules.XAERO_FAIR_PLAY);
    }
}
