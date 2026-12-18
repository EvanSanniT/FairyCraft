package com.arcaneguilds.world.bank;

/**
 * The Sky Bank's rules, kept free of Minecraft types so they can be unit-tested: where it goes by default, which
 * heights it fits at, the return pad's timing, and when a falling player is caught.
 *
 * <p>Positions are offsets from the anchor: the island's centre at the height players stand on its lawn.
 */
public final class SkyBankRules {
    private SkyBankRules() {}

    /** Default anchor: this far from the world spawn on x and z, so the island floats well away from it. */
    public static final int DEFAULT_DX = 640, DEFAULT_DZ = -640;
    /** Default lawn height: high enough to clear most mountains under it, low enough for the spires. */
    public static final int DEFAULT_WALK_Y = 220;
    /** How far the build reaches below and above the lawn (its lowest crystal and its highest finial). */
    public static final int BELOW = 66, ABOVE = 58;
    /** Standing on the return pad this long sends you to spawn. */
    public static final int RETURN_TICKS = 3 * 20;
    /** A player who has fallen this far, this far below the lawn, inside the bank's area, is caught. */
    public static final float CATCH_FALL = 12;
    public static final int CATCH_BELOW = 12;

    public static final String TELLER = "Bank Teller";
    public static final String NO_ECONOMY = "The tellers can't open accounts here: the server needs the Jewel Economy mod.";
    public static final String CAUGHT = "The bank's sky wards catch you and set you down on the plaza.";

    /** The lawn height to build at: the asked height if the whole build fits between the world's floor and roof. */
    public static int walkY(int asked, int minBuildY, int maxBuildY) {
        int lo = minBuildY + BELOW, hi = maxBuildY - 1 - ABOVE;
        if (lo > hi) return Math.max(minBuildY, Math.min(asked, maxBuildY - 1));
        return Math.max(lo, Math.min(hi, asked));
    }

    /** Whether an offset from the anchor is inside the box [min, max] (inclusive on every side). */
    public static boolean inBox(int dx, int dy, int dz, int[] min, int[] max) {
        return dx >= min[0] && dx <= max[0] && dy >= min[1] && dy <= max[1] && dz >= min[2] && dz <= max[2];
    }

    /** Whether a falling player at {@code dy} below the lawn (negative) should be caught. */
    public static boolean catches(double dy, float fallDistance, boolean flying) {
        return !flying && fallDistance >= CATCH_FALL && dy < -CATCH_BELOW;
    }

    /** The action-bar countdown on the return pad, or null once it is time to go. */
    public static String padCountdown(int ticksOnPad) {
        int left = RETURN_TICKS - ticksOnPad;
        if (left <= 0) return null;
        return "Returning to spawn in " + ((left + 19) / 20) + "s. Step off to stay.";
    }
}
