package com.arcaneguilds.quest;

import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoadsTest {
    @Test
    void everyTownIsOnARoadAndTheOldLandHasNone() {
        Railway.SPOTS.forEach((town, at) -> {
            boolean met = false;
            for (int i = 0; i < 72 && !met; i++) for (int far = 60; far < 90 && !met; far += 5)
                met = Roads.near(at[0] + Math.cos(i * Math.PI / 36) * far, at[1] + Math.sin(i * Math.PI / 36) * far, 5) != null;
            assertTrue(met, "a road comes to " + town);
        });
        for (int x = -1240; x <= 1240; x += 12) for (int z = -1240; z <= 1240; z += 12)
            if (Math.hypot(x, z) < 1240) assertNull(Roads.near(x, z, 12), "a road at " + x + ", " + z);
    }

    @Test
    void somethingWaitsBesideEveryRoad() {
        var stops = new ArrayList<Roads.Stop>();
        for (int x = -290; x <= 290; x++) for (int z = -290; z <= 290; z++) stops.addAll(Roads.stops(new ChunkPos(x, z)));
        var kinds = new EnumMap<Waysides.Kind, Integer>(Waysides.Kind.class);
        for (var s : stops) {
            kinds.merge(s.kind(), 1, Integer::sum);
            var by = Roads.near(s.x() + .5, s.z() + .5, 16);
            if (s.kind().off < 16) assertNotNull(by, s + " lies by its road");
            assertTrue(Roads.keepsClear(s.x(), s.z(), 0));
            // its open side looks to the road
            int[] way = {0, -1, 1, 0, 0, 1, -1, 0};
            var back = Roads.near(s.x() + .5 + way[s.turn() * 2] * s.kind().off, s.z() + .5 + way[s.turn() * 2 + 1] * s.kind().off, 14);
            assertNotNull(back, s + " looks at its road");
        }
        for (var k : Waysides.Kind.values()) assertTrue(kinds.getOrDefault(k, 0) >= 12, k + ": " + kinds);
        int road = 0, near = 0;
        for (int x = -4400; x < 4400; x += 4) for (int z = -4400; z < 4400; z += 4) if (Roads.near(x, z, 2) != null) {
            road++;
            if (Railway.off(x, z) < 9) near++;
        }
        assertTrue(near < road / 12, near + " of " + road + " spots of road lie on the railway");
        assertTrue(stops.size() > 200, stops.size() + " places");
        assertFalse(Roads.keepsClear(0, 0, 18));
    }
}
