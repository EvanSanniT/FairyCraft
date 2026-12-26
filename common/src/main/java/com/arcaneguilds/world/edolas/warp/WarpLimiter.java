package com.arcaneguilds.world.edolas.warp;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * One player's teleports, whichever command starts them. After arriving they wait {@link #COOLDOWN_TICKS} before the
 * next one. Try {@link #MAX_ATTEMPTS} inside {@link #WINDOW_TICKS} is one too many and gets them kicked. Tries count
 * whether or not they go ahead: the warm-up and the wait leave no room to finish that many in time. Free of Minecraft
 * types so it can be unit-tested.
 */
public final class WarpLimiter {
    public static final int MAX_ATTEMPTS = 10, WARN_ATTEMPTS = 7, WINDOW_TICKS = 45 * 20, COOLDOWN_TICKS = 5 * 20;

    private final Deque<Long> attempts = new ArrayDeque<>();
    private long readyAt = Long.MIN_VALUE;

    /** Records a try at {@code now} and says how many fall inside the window, this one included. */
    public int attempt(long now) {
        while (!attempts.isEmpty() && now - attempts.peekFirst() >= WINDOW_TICKS) attempts.pollFirst();
        attempts.addLast(now);
        return attempts.size();
    }

    /** The player arrived somewhere: the wait before the next teleport starts. */
    public void arrived(long now) {
        readyAt = now + COOLDOWN_TICKS;
    }

    /** Ticks until this player may teleport again, or 0 if they may now. */
    public long waitLeft(long now) {
        return now < readyAt ? readyAt - now : 0;
    }
}
