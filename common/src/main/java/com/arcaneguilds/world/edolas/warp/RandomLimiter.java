package com.arcaneguilds.world.edolas.warp;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * One player's random teleports (/rtp): {@link #MAX} in any {@link #WINDOW_TICKS}. Only finished ones count, so one that
 * is cancelled costs nothing. Free of Minecraft types so it can be unit-tested.
 */
public final class RandomLimiter {
    public static final int MAX = 3, WINDOW_TICKS = 5 * 60 * 20;

    private final Deque<Long> arrivals = new ArrayDeque<>();

    public void arrived(long now) {
        arrivals.addLast(now);
        while (arrivals.size() > MAX) arrivals.pollFirst();
    }

    /** Ticks until this player may go again, or 0 if they may now. */
    public long waitLeft(long now) {
        return arrivals.size() < MAX ? 0 : Math.max(0, arrivals.peekFirst() + WINDOW_TICKS - now);
    }

    /** Why the player has to wait, or null if they needn't. */
    public String refusal(long now) {
        long secs = WarpRules.secs(waitLeft(now));
        if (secs <= 0) return null;
        return "You've used all " + MAX + " random teleports for now. The next one is ready in "
                + (secs >= 60 ? secs / 60 + "m " : "") + secs % 60 + "s.";
    }
}
