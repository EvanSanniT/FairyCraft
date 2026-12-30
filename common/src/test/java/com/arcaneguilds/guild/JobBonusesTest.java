package com.arcaneguilds.guild;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static com.arcaneguilds.guild.JobBonuses.Prize.*;

class JobBonusesTest {
    @Test void everyRollPaysAtMostOneBonusWithNoSubstitutions() {
        var totals = new java.util.EnumMap<JobBonuses.Prize, Integer>(JobBonuses.Prize.class);
        for (int roll = 0; roll < 100; roll++) {
            var prize = JobBonuses.pick(roll, true, true);
            totals.merge(prize, 1, Integer::sum);
            assertEquals(NONE, JobBonuses.pick(roll, false, false));
            assertEquals(prize == CACHE_COMMON || prize == CACHE_UNCOMMON ? prize : NONE, JobBonuses.pick(roll, true, false));
            assertEquals(prize == SATCHEL_COMMON || prize == SATCHEL_UNCOMMON ? prize : NONE, JobBonuses.pick(roll, false, true));
        }
        assertEquals(java.util.Map.of(NONE, 85, CACHE_COMMON, 8, CACHE_UNCOMMON, 2, SATCHEL_COMMON, 4, SATCHEL_UNCOMMON, 1), totals);
    }
}
