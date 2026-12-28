package com.arcaneguilds.quest;

import java.util.Comparator;
import java.util.List;

/**
 * The dailies come from a pool and change every day (content review, Dec 28 2026: the same three chores every day
 * got old fast). Each day the same few are up for everyone, picked from the day's number alone, so every player and
 * every restart agrees on them.
 */
public final class QuestRotation {
    private QuestRotation() {}

    /** How many dailies are up on one day. */
    public static final int DAILY = 4;

    /** The ids of the quests up on {@code day} out of {@code pool}. */
    public static List<String> today(List<String> pool, long day) {
        if (pool.size() <= DAILY) return pool;
        return pool.stream().sorted(Comparator.comparingLong(id -> mix(id.hashCode() * 0x9E3779B97F4A7C15L + day))).limit(DAILY).toList();
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
