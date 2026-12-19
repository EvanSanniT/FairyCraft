package com.arcaneguilds.world.tartaros;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

/** T1.8: copies of the Cube, free slots, who is invited and who may join. */
class CubeRunRulesTest {
    @Test
    void copiesSitSideBySide() {
        assertEquals(0, CubeRunRules.instanceAt(0));
        assertEquals(0, CubeRunRules.instanceAt(-41), "the shared Cube's own edge");
        assertEquals(0, CubeRunRules.instanceAt(511.9));
        assertEquals(1, CubeRunRules.instanceAt(512));
        assertEquals(1, CubeRunRules.instanceAt(1024 - 41));
        assertEquals(3, CubeRunRules.instanceAt(3 * 1024 + 37));
        assertEquals(0, CubeRunRules.instanceAt(-2000), "nothing west of the shared Cube");
        assertEquals(0, CubeRunRules.instanceAt((CubeRunRules.MAX_RUNS + 1) * 1024.0), "nothing past the last copy");
        for (int k = 0; k <= CubeRunRules.MAX_RUNS; k++) assertEquals(k, CubeRunRules.instanceAt(CubeRunRules.offsetX(k)));
    }

    @Test
    void freeSlots() {
        boolean[] busy = new boolean[CubeRunRules.MAX_RUNS + 1];
        busy[0] = true;
        assertEquals(1, CubeRunRules.freeSlot(busy));
        busy[1] = busy[2] = true;
        assertEquals(3, CubeRunRules.freeSlot(busy));
        java.util.Arrays.fill(busy, true);
        assertEquals(-1, CubeRunRules.freeSlot(busy));
    }

    @Test
    void invitationsAndJoining() {
        var near = List.of(new CubeRunRules.Near(0, 3), new CubeRunRules.Near(1, 20), new CubeRunRules.Near(2, 1),
                new CubeRunRules.Near(3, 5), new CubeRunRules.Near(4, 6), new CubeRunRules.Near(5, 7), new CubeRunRules.Near(6, 2));
        assertEquals(List.of(2, 6, 0, 3, 4), CubeRunRules.invitees(near), "the nearest five, leaving room for the leader");
        assertNull(CubeRunRules.joinRefusal(true, false, 99999, 0, 6), "members may always come back");
        assertEquals(CubeRunRules.NOT_INVITED, CubeRunRules.joinRefusal(false, false, 0, 0, 1));
        assertEquals(CubeRunRules.NOT_INVITED, CubeRunRules.joinRefusal(false, true, 500, 400, 1), "invitations run out");
        assertEquals(CubeRunRules.FULL, CubeRunRules.joinRefusal(false, true, 0, 400, CubeRunRules.MAX_PARTY));
        assertNull(CubeRunRules.joinRefusal(false, true, 0, 400, 2));
        assertFalse(CubeRunRules.over(-1, 10_000));
        assertFalse(CubeRunRules.over(100, 100 + CubeRunRules.EMPTY_GRACE_TICKS - 1));
        assertTrue(CubeRunRules.over(100, 100 + CubeRunRules.EMPTY_GRACE_TICKS));
    }
}
