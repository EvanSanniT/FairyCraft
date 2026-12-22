package com.arcaneguilds.magic.kit;

import java.util.HashMap;
import java.util.Map;

/**
 * Phase 4 Part 10: keeps big fights from turning into noise. The more spell sounds went off in the last moment,
 * the quieter the ones away from the listener get. Sounds right at the listener always keep their full volume,
 * so your own casts and the hits you take stay clear.
 */
public final class SoundCrowd {
    /** A sound this close to the listener is theirs: never turned down. */
    public static final double OWN_RANGE = 4;
    /** This many recent sounds still play at full volume (a normal duel). */
    public static final double FREE = 5;
    /** The quietest a crowded sound gets. */
    public static final float FLOOR = 0.3f;
    /** Recent sounds count half as much after this many ticks. */
    public static final double HALF_LIFE = 10;
    /** One area spell hitting many foes plays the same sound at most this many times in one tick. */
    public static final int SAME_PER_TICK = 3;

    private static final long RESYNC = 100;

    private double load;
    private long last = Long.MIN_VALUE;
    private final Map<Object, Integer> same = new HashMap<>();

    private void advance(long tick) {
        if (tick == last) return;
        // Far back in time means another world: start fresh. A few ticks back is only the clock syncing.
        if (last == Long.MIN_VALUE || tick < last - RESYNC) load = 0;
        else if (tick > last) load *= Math.pow(0.5, (tick - last) / HALF_LIFE);
        same.clear();
        last = tick;
    }

    /** Counts one spell sound and returns the volume factor it plays at. */
    public float add(long tick, double distance) {
        advance(tick);
        load++;
        return gain(tick, distance);
    }

    /** The volume factor right now, without counting a new sound. */
    public float gain(long tick, double distance) {
        advance(tick);
        if (distance <= OWN_RANGE || load <= FREE) return 1;
        return (float) Math.max(FLOOR, FREE / load);
    }

    /** False once the same sound already played often enough this tick. */
    public boolean allow(long tick, Object sound) {
        advance(tick);
        return same.merge(sound, 1, Integer::sum) <= SAME_PER_TICK;
    }
}
