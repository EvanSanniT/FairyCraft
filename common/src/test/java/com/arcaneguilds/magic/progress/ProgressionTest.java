package com.arcaneguilds.magic.progress;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.magic.MagicKits;

import org.junit.jupiter.api.Test;

import java.util.UUID;

class ProgressionTest {
    @Test
    void xpCurveFollowsTheStep217CurveAndPrestigeScaling() {
        var cfg = MagicKits.progression();
        assertEquals(0L, XpCurve.xpForLevel(1, 0, cfg));
        // Dec 10 (Evan: Lv 1 to 5 took 3 minutes): 100 (L-1)^2 + 3 L^3.5 / 63.
        assertEquals(1613L, XpCurve.xpForLevel(5, 0, cfg));
        assertEquals(8251L, XpCurve.xpForLevel(10, 0, cfg));
        assertEquals(282190L, XpCurve.xpForLevel(50, 0, cfg));
        assertEquals(427773L, XpCurve.xpForLevel(60, 0, cfg));
        assertEquals(612754L, XpCurve.xpForLevel(70, 0, cfg));
        assertEquals(1456290L, XpCurve.xpForLevel(100, 0, cfg));

        // Each prestige adds +20% total XP required per level.
        assertEquals(338628L, XpCurve.xpForLevel(50, 1, cfg));
        assertEquals(1747549L, XpCurve.xpForLevel(100, 1, cfg));
        assertEquals(2912581L, XpCurve.xpForLevel(100, 5, cfg));

        long prev = -1;
        for (int lv = 1; lv <= cfg.maxLevel(); lv++) {
            long req = XpCurve.xpForLevel(lv, 0, cfg);
            assertTrue(req > prev, "Curve strictly increasing at level " + lv);
            assertEquals(lv, XpCurve.levelForXp(req, 0, cfg));
            prev = req;
        }
        assertEquals(100, XpCurve.levelForXp(Long.MAX_VALUE / 4, 0, cfg));
    }

    @Test
    void rankCutoffsMatchApprovedBands() {
        assertEquals(MageRank.D, MageRank.forLevel(1));
        assertEquals(MageRank.D, MageRank.forLevel(49));
        assertEquals(MageRank.C, MageRank.forLevel(50));
        assertEquals(MageRank.C, MageRank.forLevel(59));
        assertEquals(MageRank.B, MageRank.forLevel(60));
        assertEquals(MageRank.B, MageRank.forLevel(69));
        assertEquals(MageRank.A, MageRank.forLevel(70));
        assertEquals(MageRank.A, MageRank.forLevel(84));
        assertEquals(MageRank.S, MageRank.forLevel(85));
        assertEquals(MageRank.S, MageRank.forLevel(100));

        assertEquals("Lv 63 · B", MageRank.formatLabel(63, 0));
        assertEquals("Lv 63 · B II", MageRank.formatLabel(63, 2));
        assertEquals("V", MageRank.prestigeRoman(5));
    }

    @Test
    void mobKillAndTrackerRateLimitsEnforced() {
        var cfg = MagicKits.progression();
        assertEquals(5, XpCurve.mobKillXp(10.0, cfg));
        assertEquals(10, XpCurve.mobKillXp(20.0, cfg));
        assertEquals(50, XpCurve.mobKillXp(100.0, cfg));
        assertEquals(60, XpCurve.mobKillXp(500.0, cfg));

        var tracker = new Progression.Tracker();
        UUID p = UUID.randomUUID();
        UUID m1 = UUID.randomUUID(), m2 = UUID.randomUUID(), m3 = UUID.randomUUID(), m4 = UUID.randomUUID();
        // Mob hits: max 3 unique targets per cast stamp.
        assertTrue(tracker.recordMobHit(p, 100L, m1, cfg.mobHitMaxTargets()));
        assertFalse(tracker.recordMobHit(p, 100L, m1, cfg.mobHitMaxTargets()));
        assertTrue(tracker.recordMobHit(p, 100L, m2, cfg.mobHitMaxTargets()));
        assertTrue(tracker.recordMobHit(p, 100L, m3, cfg.mobHitMaxTargets()));
        assertFalse(tracker.recordMobHit(p, 100L, m4, cfg.mobHitMaxTargets()));

        // PvP pair limit: once per 1200 ticks.
        assertTrue(tracker.recordPvpHit(p, m1, 100L, cfg.pvpHitCooldownTicks()));
        assertFalse(tracker.recordPvpHit(p, m1, 1299L, cfg.pvpHitCooldownTicks()));
        assertTrue(tracker.recordPvpHit(p, m1, 1300L, cfg.pvpHitCooldownTicks()));

        // Boss daily kill: once per boss type per in-game day.
        assertTrue(tracker.recordBossKill(p, 0L, "minecraft:wither"));
        assertFalse(tracker.recordBossKill(p, 0L, "minecraft:wither"));
        assertTrue(tracker.recordBossKill(p, 0L, "minecraft:warden"));
        assertTrue(tracker.recordBossKill(p, 1L, "minecraft:wither"));

        // Clash wins: 10 per 1200-tick rolling minute.
        for (int i = 0; i < 10; i++) {
            assertTrue(tracker.recordClashWin(p, 100L + i, cfg.clashWinMaxPerMin(), cfg.clashWinWindowTicks()));
        }
        assertFalse(tracker.recordClashWin(p, 500L, cfg.clashWinMaxPerMin(), cfg.clashWinWindowTicks()));
        assertTrue(tracker.recordClashWin(p, 1300L, cfg.clashWinMaxPerMin(), cfg.clashWinWindowTicks()));

        // Dummy cap: 400 per in-game day.
        assertEquals(200, tracker.consumeDummyXp(p, 0L, 200, cfg.dummyDailyCap()));
        assertEquals(200, tracker.consumeDummyXp(p, 0L, 250, cfg.dummyDailyCap()));
        assertEquals(0, tracker.consumeDummyXp(p, 0L, 2, cfg.dummyDailyCap()));
        assertEquals(2, tracker.consumeDummyXp(p, 1L, 2, cfg.dummyDailyCap()));
    }
}
