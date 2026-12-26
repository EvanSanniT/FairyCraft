package com.arcaneguilds.world.tartaros;

import com.arcaneguilds.world.BuildLayout;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The floor climb of a party's Cube run: a fight on every floor, every demon once, the King last. */
class ClimbRulesTest {
    @Test
    void everyDemonFightsOnceAndEveryFloorHasAFight() {
        Set<Integer> kinds = new HashSet<>(), floors = new HashSet<>();
        int last = -1;
        for (var s : ClimbRules.STAGES) {
            assertTrue(kinds.add(s.kind()), "once each: " + s);
            assertTrue(s.floor() >= last, "the climb only goes up: " + s);
            last = s.floor();
            floors.add(s.floor());
        }
        assertEquals(GateBossRules.KINDS, kinds.size());
        assertEquals(TartarosRules.FLOOR_NAMES.size(), floors.size(), "a fight on every floor");
        var king = ClimbRules.STAGES.get(ClimbRules.STAGES.size() - 1);
        assertEquals(GateBossRules.KING, king.kind());
        assertEquals("crown", king.spot());
        int seals = 0;
        for (var s : ClimbRules.STAGES.subList(0, ClimbRules.STAGES.size() - 1)) seals |= 1 << s.kind();
        assertTrue(GateBossRules.kingAwaits(seals), "the five seals the King asks for are won on the way");
    }

    @Test
    void tenSecondsBetweenFights() {
        assertEquals(200, ClimbRules.RISE_TICKS);
        assertEquals(200, ClimbRules.LIFT_TICKS);
        assertEquals(10, ClimbRules.seconds(200));
        assertEquals(1, ClimbRules.seconds(1));
        assertEquals(0, ClimbRules.seconds(-5));
    }

    @Test
    void thePartyIsLiftedOnlyWhenTheNextFightIsElsewhere() {
        assertFalse(ClimbRules.liftsAfter(0), "the Storm Demon rises where the Bomb Demon fell");
        assertFalse(ClimbRules.floorClearedAfter(0));
        assertEquals(1, ClimbRules.leftOnFloor(0));
        assertTrue(ClimbRules.liftsAfter(1) && ClimbRules.floorClearedAfter(1), "the Gate Hall cleared: up to the Rebirth Hall");
        assertTrue(ClimbRules.liftsAfter(4) && !ClimbRules.floorClearedAfter(4), "chamber to chamber on the Nine Gates");
        assertTrue(ClimbRules.floorClearedAfter(ClimbRules.STAGES.size() - 1), "the King's fall ends the climb");
        assertFalse(ClimbRules.liftsAfter(ClimbRules.STAGES.size() - 1));
        assertTrue(ClimbRules.done(ClimbRules.STAGES.size()));
        assertEquals("keeper_entry_4", ClimbRules.STAGES.get(4).entry());
        assertEquals("arena_0_entry", ClimbRules.STAGES.get(0).entry());
        assertEquals("floor_5", ClimbRules.STAGES.get(ClimbRules.STAGES.size() - 1).entry());
        assertTrue(ClimbRules.statusLine(0, false).startsWith("The Gate Hall: next, the Bomb Demon"));
    }

    @Test
    void everyFightAndLandingIsInTheLayout() throws Exception {
        var l = BuildLayout.parse(TartarosRulesTest.json());
        for (var s : ClimbRules.STAGES) {
            var at = l.spot(s.spot());
            var to = l.spot(s.entry());
            assertNotNull(at, s.spot());
            assertNotNull(to, s.entry());
            var floor = l.spot("floor_" + s.floor());
            assertTrue(Math.abs(to.getY() - floor.getY()) <= 1, "the landing is on the fight's floor: " + s);
            if (s.kind() != GateBossRules.KING) {
                double dx = to.getX() - at.getX(), dy = to.getY() - at.getY(), dz = to.getZ() - at.getZ();
                assertTrue(GateBossRules.inChamber(dx, dy, dz), "the party lands inside the arena: " + s);
            }
        }
    }
}
