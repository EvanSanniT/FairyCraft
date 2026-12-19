package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.XpCurve;

import org.junit.jupiter.api.Test;

/** Step 4.5: the pool ladder (D 1 after the 2 starters, C/B/A/S 5 each, Prestige I-IV 1 each, Prestige V 2). */
class PoolLadderTest {
    private static MagicData mage(School s, int level, int prestige) {
        var d = new MagicData();
        assertTrue(d.bind(s, 0));
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
        return d;
    }

    @Test
    void theLadderMatchesThePlan() {
        assertEquals(MageRank.D, PoolLadder.step(0).rank());
        for (int i = 1; i <= 5; i++) assertEquals(MageRank.C, PoolLadder.step(i).rank(), "C at " + i);
        for (int i = 6; i <= 10; i++) assertEquals(MageRank.B, PoolLadder.step(i).rank(), "B at " + i);
        for (int i = 11; i <= 15; i++) assertEquals(MageRank.A, PoolLadder.step(i).rank(), "A at " + i);
        for (int i = 16; i <= 20; i++) assertEquals(MageRank.S, PoolLadder.step(i).rank(), "S at " + i);
        for (int p = 1; p <= 4; p++) assertEquals(p, PoolLadder.step(20 + p).prestige(), "Prestige " + p);
        assertEquals(5, PoolLadder.step(25).prestige());
        assertEquals(5, PoolLadder.step(26).prestige());
        // 2 starters + 27 laddered pool moves = 29; with the two movement spells, 30 per school at Prestige V.
    }

    @Test
    void aPrestigedMageHasPassedEveryRank() {
        var s = PoolLadder.step(20);   // rank S
        assertFalse(s.reached(84, 0));
        assertTrue(s.reached(85, 0));
        assertTrue(s.reached(1, 1), "Prestige I at level 1 has been S-Class before");
        assertFalse(PoolLadder.step(22).reached(100, 1), "Prestige II rung needs Prestige II");
        assertTrue(PoolLadder.step(22).reached(1, 2));
    }

    @Test
    void scrollsWaitForTheRank() {
        var c = MagicKits.active();
        var ice = c.schools().get(School.ICE_MAKE.id);
        var pool = PoolLadder.laddered(ice);
        assertTrue(pool.size() >= 2, "Ice-Make has at least two pool moves");
        var second = MagicKits.def(pool.get(1));                     // rung C
        assertNotNull(LoadoutRules.scrollProblem(c, mage(School.ICE_MAKE, 20, 0), second), "Rank D can't read a C scroll");
        assertNull(LoadoutRules.scrollProblem(c, mage(School.ICE_MAKE, 50, 0), second), "Rank C can");
        assertNull(LoadoutRules.scrollProblem(c, mage(School.ICE_MAKE, 1, 1), second), "a prestiged mage can");
    }

    @Test
    void itemTaughtMovesAreNotLaddered() {
        var c = MagicKits.active();
        var demon = c.schools().get(School.DEMON.id);
        for (var e : demon.arsenal())
            for (String id : e.moves()) assertFalse(PoolLadder.laddered(demon).contains(id), id + " is taught by " + e.id());
    }

    @Test
    void theWheelPutsAMoveInTheSlotAndTradesPlaces() {
        assertEquals(java.util.List.of("c", "b"), LoadoutRules.place(java.util.List.of("a", "b"), 0, "c"));
        assertEquals(java.util.List.of("b", "a"), LoadoutRules.place(java.util.List.of("a", "b"), 0, "b"), "trades places");
        assertEquals(java.util.List.of("a", "b", "c"), LoadoutRules.place(java.util.List.of("a", "b"), 2, "c"), "fills an empty slot");
    }
}
