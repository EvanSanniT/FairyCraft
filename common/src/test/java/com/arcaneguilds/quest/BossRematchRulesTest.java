package com.arcaneguilds.quest;

import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BossRematchRulesTest {
    @Test
    void configMatchesSpecNumbers() {
        var r = BossRematchRules.bundled();
        assertEquals(3, r.levels().size());
        var n = r.level(BossRematchRules.NORMAL);
        var h = r.level(BossRematchRules.HARD);
        var m = r.level(BossRematchRules.NIGHTMARE);
        assertEquals(1.0, n.hpMult());
        assertEquals(1.0, n.damageMult());
        assertEquals(0, n.extraPatterns());
        assertEquals(1.5, h.hpMult());
        assertEquals(1.25, h.damageMult());
        assertEquals(1, h.extraPatterns());
        assertEquals(2.0, m.hpMult());
        assertEquals(1.5, m.damageMult());
        assertEquals(2, m.extraPatterns());
    }

    @Test
    void unlockOrderAndRarityBump() {
        assertTrue(BossRematchRules.unlocked(0, BossRematchRules.NORMAL));
        assertFalse(BossRematchRules.unlocked(0, BossRematchRules.HARD));
        assertFalse(BossRematchRules.unlocked(0, BossRematchRules.NIGHTMARE));
        assertTrue(BossRematchRules.unlocked(1, BossRematchRules.HARD));
        assertFalse(BossRematchRules.unlocked(1, BossRematchRules.NIGHTMARE));
        assertTrue(BossRematchRules.unlocked(2, BossRematchRules.NIGHTMARE));

        assertEquals(Rarity.RARE, BossRematchRules.rewardRarity(Rarity.RARE, BossRematchRules.HARD));
        assertEquals(Rarity.EPIC, BossRematchRules.rewardRarity(Rarity.RARE, BossRematchRules.NIGHTMARE));
        assertEquals(Rarity.LEGENDARY, BossRematchRules.rewardRarity(Rarity.LEGENDARY, BossRematchRules.NIGHTMARE));
    }

    @Test
    void repeatXpHalvesWithFloorAndDailyResetsFull() {
        assertEquals(1.0, BossRematchRules.xpShare(5, true), 1e-9);
        assertEquals(1.0, BossRematchRules.xpShare(0, false), 1e-9);
        assertEquals(0.5, BossRematchRules.xpShare(1, false), 1e-9);
        assertEquals(0.25, BossRematchRules.xpShare(2, false), 1e-9);
        assertEquals(0.1, BossRematchRules.xpShare(10, false), 1e-9);
        assertEquals(250, BossRematchRules.jewelPay(250, true));
        assertEquals(0, BossRematchRules.jewelPay(250, false));
    }
}
