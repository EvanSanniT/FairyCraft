package com.arcaneguilds.magic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArmourUpgradesTest {
    /** A mage who ground a full +10 set is much tougher against monsters, but hardly against another mage. */
    @Test
    void aFullSetHardlyMattersAgainstPlayers() {
        int all = 4 * ArmourUpgrades.MAX;
        assertEquals(1, ArmourUpgrades.taken(0, false));
        assertTrue(ArmourUpgrades.taken(all, false) < .75, "monsters");
        assertTrue(ArmourUpgrades.taken(all, true) > .965, "players");
    }

    /** All four pieces at +10 with the same power. */
    @Test
    void powersStayWithinBounds() {
        int most = 4 * ArmourUpgrades.points(ArmourUpgrades.MAX);
        assertEquals(8, most);
        assertTrue(ArmourUpgrades.FURY * most <= .25 && ArmourUpgrades.GUARD * most <= .5 && ArmourUpgrades.FLOW * most <= .035);
    }
}
