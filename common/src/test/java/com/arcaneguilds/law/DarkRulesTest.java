package com.arcaneguilds.law;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class DarkRulesTest {
    @Test
    void infamyOpensBiggerJobs() {
        assertEquals(0, DarkRules.jobs(0));
        assertEquals(1, DarkRules.jobs(DarkRules.from(1)));
        assertEquals(2, DarkRules.jobs(1_000_000));
        for (int t = 0; t < 3; t++) assertTrue(DarkRules.infamy(t, true) > DarkRules.infamy(t, false));
        assertTrue(DarkRules.infamy(2, false) > DarkRules.infamy(0, true));
    }

    /** Evan, Dec 25 2026: dark jobs don't hurt a mage's own reputation; being seen still brings the Knights. */
    @Test
    void jobsBringABountyButNoShame() {
        assertEquals(0, LawRules.shame(LawRules.Crime.DARK_JOB));
        assertEquals(1, LawRules.stars(LawRules.Crime.DARK_JOB.price));
        assertTrue(DarkRules.infamy(com.arcaneguilds.quest.DarkJobs.SRANK, false) >= DarkRules.infamy(2, false) * 2);
    }

    @Test
    void papersAreCheaperThanTheFineButNotForNothing() {
        for (long bounty : new long[]{100_000, 400_000, 2_000_000}) {
            assertTrue(DarkRules.papersPrice(bounty) < LawRules.fine(DarkRules.papersOff(bounty)));
            assertTrue(DarkRules.papersPrice(bounty) >= bounty / 5 - 500);
        }
    }

    @Test
    void theStockChanges() {
        var seen = new HashSet<Object>();
        for (int part = 0; part < 60; part++) {
            var s = Broker.stock(part);
            assertEquals(Broker.STOCK, new HashSet<>(s).size());
            assertEquals(s, Broker.stock(part), "the same for everybody");
            s.forEach(w -> seen.add(w.id()));
        }
        assertEquals(Broker.WARES.size(), seen.size(), "everything turns up some time");
    }
}
