package com.arcaneguilds.world.edolas.warp;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * One player's warp attempts. Warps have no cooldown of their own; only spamming them does: after
 * {@link #MAX_ATTEMPTS} attempts inside {@link #WINDOW_TICKS}, the next one starts a {@link #BLOCK_TICKS} wait.
 * Attempts made while waiting don't extend it. Free of Minecraft types so it can be unit-tested.
 */
public final class WarpLimiter {
    public static final int MAX_ATTEMPTS = 15, WINDOW_TICKS = 60 * 20, BLOCK_TICKS = 60 * 20;

    private final Deque<Long> attempts = new ArrayDeque<>();
    private long blockedUntil = Long.MIN_VALUE;

    /** Records an attempt at {@code now}; check {@link #blockedFor} afterwards to see whether it may go ahead. */
    public void attempt(long now) {
        if (blockedFor(now) > 0) return;
        while (!attempts.isEmpty() && now - attempts.peekFirst() >= WINDOW_TICKS) attempts.pollFirst();
        if (attempts.size() >= MAX_ATTEMPTS) {
            attempts.clear();
            blockedUntil = now + BLOCK_TICKS;
        } else {
            attempts.addLast(now);
        }
    }

    /** Ticks until this player may warp again, or 0 if they may now. */
    public long blockedFor(long now) {
        return now < blockedUntil ? blockedUntil - now : 0;
    }
}
