package com.arcaneguilds.bounty;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BountyRulesTest {
    @Test
    void placingNeedsTheBankAndEnoughInIt() {
        assertNull(BountyRules.placeRefusal(true, false, 5_000, 5_000));
        assertEquals(BountyRules.NO_BANK, BountyRules.placeRefusal(false, false, 5_000, 99_999));
        assertEquals(BountyRules.SELF, BountyRules.placeRefusal(true, true, 5_000, 99_999));
        assertNotNull(BountyRules.placeRefusal(true, false, BountyRules.MIN - 1, 99_999), "too small");
        assertNotNull(BountyRules.placeRefusal(true, false, BountyRules.MAX + 1, Long.MAX_VALUE), "too big");
        assertTrue(BountyRules.placeRefusal(true, false, 5_000, 4_999).contains("4,999 J"), "only the bank counts");
    }

    @Test
    void onlyAPlayerFromAnotherGuildClaimsIt() {
        assertTrue(BountyRules.claims(true, false, false));
        assertFalse(BountyRules.claims(true, false, true), "guildmates can't claim");
        assertFalse(BountyRules.claims(false, false, false), "a mob or the void claims nothing");
        assertFalse(BountyRules.claims(true, true, false), "nor does dying by your own hand");
    }
}
