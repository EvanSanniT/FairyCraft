package com.arcaneguilds.quest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Step 4.11: world event pay and wave sizes. */
class WorldEventsTest {
    @Test
    void helpersGetAtLeastHalfAndTheFairShareGetsAll() {
        assertEquals(0, WorldEvents.share(0, 100, 2));
        assertEquals(0.5, WorldEvents.share(0.001, 100, 2), 0.01);
        assertEquals(1.0, WorldEvents.share(50, 100, 2), 1e-9);
        assertEquals(1.0, WorldEvents.share(90, 100, 2), 1e-9);
        assertEquals(0.75, WorldEvents.share(25, 100, 2), 1e-9);
    }

    @Test
    void healersAndProtectorsArePaidToo() {
        assertEquals(1, Helpers.share(Helpers.points(0, 0, 0, Helpers.FULL_CARE)), 1e-9, "care alone earns it all");
        assertEquals(.75, Helpers.share(Helpers.points(0, 100, 2, Helpers.FULL_CARE / 2)), 1e-9);
        assertEquals(1, Helpers.share(Helpers.points(25, 100, 2, Helpers.FULL_CARE / 2)), 1e-9, "some of both");
        assertEquals(0, Helpers.share(Helpers.points(0, 100, 2, 0)), "standing by earns nothing");
    }

    @Test
    void threeFriendsOnlineMakeEventsFrequent() {
        var rng = net.minecraft.util.RandomSource.create(7);
        int minute = 20 * 60;
        for (int i = 0; i < 200; i++) {
            int busy = WorldEvents.wait(3, false, rng), quiet = WorldEvents.wait(2, false, rng);
            assertTrue(busy >= 60 * minute && busy <= 90 * minute, "60 to 90 minutes: " + busy / minute);
            assertTrue(quiet >= 180 * minute && quiet <= 240 * minute, "3 to 4 hours: " + quiet / minute);
        }
        assertTrue(WorldEvents.sooner(200 * minute, 0, 3, rng) <= 90 * minute, "a long wait gets shorter when friends come online");
        assertEquals(200 * minute, WorldEvents.sooner(200 * minute, 0, 2, rng));
        assertEquals(80 * minute, WorldEvents.sooner(80 * minute, 0, 5, rng));
    }

    @Test
    void questsCloseTogetherAreOneTrip() {
        var trips = Trips.group(java.util.List.of(new Trips.Stop("a", "", 0, 0), new Trips.Stop("b", "Frostspine", 300, 0), new Trips.Stop("c", "", 5000, 0),
                new Trips.Stop("d", "", 300, 300), new Trips.Stop("e", "Railford", 9000, 9000), new Trips.Stop("f", "", 9100, 9000)));
        assertEquals(2, trips.size(), "the lone one is no trip");
        assertEquals("Frostspine", trips.get(0).name());
        assertEquals(3, trips.get(0).stops().size());
        assertEquals(2, trips.get(1).stops().size());
    }

    @Test
    void wavesGrowWithHelpersAndWaves() {
        assertEquals(2, WorldEvents.waveCount(2, 1, 1));
        assertTrue(WorldEvents.waveCount(2, 4, 1) > WorldEvents.waveCount(2, 1, 1));
        assertTrue(WorldEvents.waveCount(2, 1, 3) > WorldEvents.waveCount(2, 1, 1));
        assertTrue(WorldEvents.waveCount(0.1, 1, 1) >= 1);
    }

    @Test
    void payGrowsWithRating() {
        assertTrue(WorldEvents.jewel(500) > WorldEvents.jewel(5));
        assertTrue(WorldEvents.xp(90) > 0);
        assertEquals(6, WorldEvents.Kind.values().length, "the six approved events");
    }

    @Test
    void aBusyServerGetsMoreEventsAtOnce() {
        assertEquals(1, WorldEvents.most(0));
        assertEquals(1, WorldEvents.most(39));
        assertEquals(2, WorldEvents.most(40));
        assertEquals(6, WorldEvents.most(200));
    }
}
