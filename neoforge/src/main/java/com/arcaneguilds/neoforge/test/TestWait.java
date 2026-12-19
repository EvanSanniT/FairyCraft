package com.arcaneguilds.neoforge.test;

import net.minecraft.gametest.framework.GameTestHelper;

import java.util.function.BooleanSupplier;

/**
 * Waits for an outcome instead of checking at one fixed tick. A busy CI server sometimes runs a mob's scheduled
 * action a few ticks late (seen on the Tartaros keeper, the storm wall and the Panther Captain's slice), so these
 * tests check as soon as the outcome shows, or at {@code grace} ticks past the expected time at the latest. The
 * assertions themselves are unchanged.
 */
final class TestWait {
    private TestWait() {}

    /** Runs {@code check} {@code delay} ticks from now, or later once {@code done} is true, at most {@code grace} later. */
    static void until(GameTestHelper h, int delay, int grace, BooleanSupplier done, Runnable check) {
        h.runAfterDelay(delay, () -> poll(h, grace, done, check));
    }

    private static void poll(GameTestHelper h, int left, BooleanSupplier done, Runnable check) {
        if (left <= 0 || done.getAsBoolean()) check.run();
        else h.runAfterDelay(1, () -> poll(h, left - 1, done, check));
    }
}
