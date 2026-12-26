package com.arcaneguilds.world;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.world.edolas.city.RoyalCityRules;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

class DayCycleTest {
    @Test
    void daysLastFiveTimesAsLongAsNights() {
        for (long start : new long[] {0, 777, 123_456_789L}) {
            long time = 0, day = 0, night = 0;
            for (long tick = start; time < 10L * DayCycle.CYCLE; tick++) {
                if (DayCycle.night(time)) night++;
                else day++;
                time = DayCycle.next(time, tick);
            }
            assertEquals(5.0, (double) day / night, 0.02);
            assertEquals(10.0 * DayCycle.CYCLE, day + night, 60, "ten cycles still take ten times 20 minutes");
        }
    }

    @Test
    void timeNeverRunsBackOrLeaps() {
        long time = 0;
        for (long tick = 0; tick < 3L * DayCycle.CYCLE; tick++) {
            long next = DayCycle.next(time, tick);
            assertTrue(next - time >= 0 && next - time <= 3, "step " + (next - time) + " at " + time);
            time = next;
        }
    }

    @Test
    void midnightAndTheBellAreNeverSkipped() {
        for (int offset = 0; offset < 50; offset++) {
            var seen = new HashSet<Long>();
            long time = 0;
            for (long tick = offset; time < DayCycle.CYCLE; tick++) {
                seen.add(time);
                time = DayCycle.next(time, tick);
            }
            assertTrue(seen.contains((long) DayCycle.MIDNIGHT), "siege roll, offset " + offset);
            for (int toll : RoyalCityRules.BELL_TOLLS) {
                assertTrue(seen.contains((long) toll), "dawn toll " + toll);
                assertTrue(seen.contains(12000L + toll), "dusk toll " + toll);
            }
        }
    }

    @Test
    void nightIsTheSleepingHours() {
        assertFalse(DayCycle.night(12541));
        assertTrue(DayCycle.night(12542));
        assertTrue(DayCycle.night(24000 + 18000));
        assertFalse(DayCycle.night(23460));
        assertFalse(DayCycle.night(0));
    }
}
