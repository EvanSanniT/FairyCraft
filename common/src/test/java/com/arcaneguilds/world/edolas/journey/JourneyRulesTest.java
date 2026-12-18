package com.arcaneguilds.world.edolas.journey;

import com.arcaneguilds.world.edolas.journey.JourneyRules.Step;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JourneyRulesTest {
    @Test
    void stepsRunInThePlansOrder() {
        assertEquals(Step.ARRIVE, Step.values()[0]);
        assertEquals(Step.COUNTERPART, Step.values()[Step.values().length - 1]);
        assertTrue(Step.GUILD_HALL.ordinal() < Step.STARTER.ordinal() && Step.STARTER.ordinal() < Step.MINE.ordinal());
        assertTrue(Step.CHASED.ordinal() < Step.PARKOUR.ordinal() && Step.PARKOUR.ordinal() < Step.LEGION.ordinal());
        assertEquals(1, java.util.Arrays.stream(Step.values()).filter(s -> s.optional).count(), "only the parkour is optional");
    }

    @Test
    void theMarkerShowsTheFirstStepNotDone() {
        assertEquals(Step.ARRIVE, JourneyRules.current(0));
        int d = Step.ARRIVE.bit() | Step.LEGION.bit();  // a Legion tamed early still counts
        assertEquals(Step.GUILD_HALL, JourneyRules.current(d));
        assertEquals(2, JourneyRules.count(d));
        assertEquals(Step.MINE, JourneyRules.current(JourneyRules.through(Step.STARTER)));
        assertNull(JourneyRules.current(JourneyRules.ALL));
        assertTrue(JourneyRules.finished(JourneyRules.ALL));
        assertFalse(JourneyRules.finished(JourneyRules.ALL & ~Step.COUNTERPART.bit()));
    }

    @Test
    void onlyTheOptionalStepCanBeSkipped() {
        assertFalse(JourneyRules.maySkip(0));
        assertTrue(JourneyRules.maySkip(JourneyRules.through(Step.CHASED)));
        assertFalse(JourneyRules.maySkip(JourneyRules.through(Step.PARKOUR)));
    }

    @Test
    void compassWords() {
        assertEquals("north", JourneyRules.direction(0, 0, 0, -10));
        assertEquals("south", JourneyRules.direction(0, 0, 0, 10));
        assertEquals("east", JourneyRules.direction(0, 0, 10, 0));
        assertEquals("south-west", JourneyRules.direction(0, 0, -10, 10));
    }
}
