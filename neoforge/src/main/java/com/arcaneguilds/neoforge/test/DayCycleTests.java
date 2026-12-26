package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.DayCycle;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Days run slow and nights run fast in the real server clock. One batch: it moves the shared clock and restores it. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class DayCycleTests {
    private static final int TICKS = 40;

    @GameTest(template = "empty", batch = "day-cycle", timeoutTicks = 200)
    public static void daysCrawlAndNightsFly(GameTestHelper h) {
        var level = h.getLevel();
        var rule = level.getGameRules().getRule(GameRules.RULE_DAYLIGHT);
        boolean oldRule = rule.get();
        long oldTime = level.getDayTime();
        long[] day = new long[1], night = new long[1], frozen = new long[1];
        rule.set(true, level.getServer());
        level.setDayTime(6000);
        h.runAfterDelay(TICKS, () -> {
            day[0] = level.getDayTime() - 6000;
            level.setDayTime(14000);
        });
        h.runAfterDelay(2 * TICKS, () -> {
            night[0] = level.getDayTime() - 14000;
            rule.set(false, level.getServer());
            level.setDayTime(6000);
        });
        h.runAfterDelay(3 * TICKS, () -> {
            frozen[0] = level.getDayTime() - 6000;
            rule.set(oldRule, level.getServer());
            level.setDayTime(oldTime);
            h.assertTrue(Math.abs(day[0] - TICKS * 13082.0 / DayCycle.DAY_TICKS) <= 2, "Day moved " + day[0] + " in " + TICKS + " ticks");
            h.assertTrue(Math.abs(night[0] - TICKS * 10918.0 / DayCycle.NIGHT_TICKS) <= 4, "Night moved " + night[0] + " in " + TICKS + " ticks");
            h.assertTrue(frozen[0] == 0, "doDaylightCycle false still stops the clock");
            h.succeed();
        });
    }
}
