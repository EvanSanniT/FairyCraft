package com.arcaneguilds.world.edolas.rift;

/**
 * E4.3: the timing of the launch event, the Anima Rift. Pure, so JUnit can check it.
 * <ul>
 *   <li>Staff mark the Fairy Tail guild building as the rift's region and schedule it. From
 *   {@link #WARN_TICKS} before T-0 the sky over it turns green (stronger as it nears) and the server is told at
 *   set times.</li>
 *   <li>At T-0 a vortex opens: everyone inside the building is lifted for {@link #LIFT_TICKS} and then moved
 *   through to Edolas, a few players a tick, fewer if the server is struggling ({@link #perTick}).</li>
 *   <li>Everyone who goes through has the Gate questline completed and gets one free X-Ball, once.</li>
 * </ul>
 */
public final class RiftRules {
    private RiftRules() {}

    /** Ticks before T-0 that the warning, the green sky and the countdown begin (10 minutes). */
    public static final int WARN_TICKS = 20 * 60 * 10;
    /** Ticks everyone is held aloft in the vortex before they go through. */
    public static final int LIFT_TICKS = 60;
    /** How far around the building (blocks) the sky turns green. */
    public static final int SKY_REACH = 160;

    /** The broadcast for {@code left} ticks before T-0, or null if none is due then. */
    public static String announce(long left) {
        if (left == WARN_TICKS) return "The sky over the guild turns green. An Anima rift will open above it in 10 minutes!";
        if (left == 20 * 60 * 5) return "The green sky deepens. The Anima rift opens in 5 minutes. Gather inside the guild hall!";
        if (left == 20 * 60) return "The Anima rift opens in 1 minute! Everyone inside the guild hall will be pulled through to Edolas.";
        if (left == 20 * 30) return "30 seconds! The wind is rising around the guild hall.";
        if (left > 0 && left <= 20 * 10 && left % 20 == 0) return String.valueOf(left / 20);
        if (left == 0) return "The Anima rift opens!";
        return null;
    }

    /** How green the sky is (0..1) {@code left} ticks before T-0: from a tint at the warning to full at T-0. */
    public static float sky(long left) {
        if (left > WARN_TICKS) return 0;
        if (left <= 0) return 1;
        return 0.25f + 0.75f * (1 - left / (float) WARN_TICKS);
    }

    /**
     * Players moved through on server tick {@code tick}, for the average milliseconds a tick takes. A healthy server
     * moves four a tick; a busy one one a tick; one that's falling behind (over 50 ms) one every ten ticks.
     */
    public static int perTick(double mspt, long tick) {
        if (mspt < 35) return 4;
        if (mspt < 50) return 1;
        return tick % 10 == 0 ? 1 : 0;
    }

    /** Whether (x, y, z) is in the box from (ax, ay, az) to (bx, by, bz), corners in any order, block-inclusive. */
    public static boolean inBox(int ax, int ay, int az, int bx, int by, int bz, double x, double y, double z) {
        return x >= Math.min(ax, bx) && x < Math.max(ax, bx) + 1
                && y >= Math.min(ay, by) && y < Math.max(ay, by) + 1
                && z >= Math.min(az, bz) && z < Math.max(az, bz) + 1;
    }
}
