package com.arcaneguilds.world.edolas.hall;

import java.util.Locale;

/** E2.2: the guild hall's timing and the Guild Sigil's pointer, kept free of game state so they can be unit-tested. */
public final class HallSchedule {
    private HallSchedule() {}

    /** The hall moves every 3 real-time hours (PLAN.md); staff can change it with /edolas hall interval. */
    public static final int DEFAULT_INTERVAL_MINUTES = 180;
    /** Warning (rumble, chunk preload) this long before a move. */
    public static final long WARNING_MS = 60_000;
    public static final int SITES = 5;

    public static boolean due(long now, long nextMove) {
        return nextMove > 0 && now >= nextMove;
    }

    public static boolean warning(long now, long nextMove) {
        return nextMove > 0 && now >= nextMove - WARNING_MS && now < nextMove;
    }

    /** After a move (even an overdue one after downtime), the next is a full interval away: no catch-up chain. */
    public static long nextAfter(long now, int intervalMinutes) {
        return now + Math.max(1, intervalMinutes) * 60_000L;
    }

    public static int nextSite(int current, int count) {
        return count <= 0 ? 0 : Math.floorMod(current + 1, count);
    }

    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    /**
     * An arrow from where the player faces toward a target {@code dx, dz} away. Minecraft yaw: 0 faces +z (south),
     * 90 faces −x (west).
     */
    public static String arrow(double dx, double dz, float yaw) {
        double bearing = Math.toDegrees(Math.atan2(-dx, dz));   // yaw that would face the target
        double rel = ((bearing - yaw) % 360 + 360) % 360;        // clockwise from straight ahead
        return ARROWS[(int) Math.round(rel / 45) % 8];
    }

    public static String countdown(long ms) {
        long s = Math.max(0, ms / 1000);
        return s >= 3600 ? String.format(Locale.ROOT, "%dh %02dm", s / 3600, s / 60 % 60)
                : String.format(Locale.ROOT, "%dm %02ds", s / 60, s % 60);
    }

    public static String sigil(double dx, double dz, float yaw) {
        int blocks = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
        if (blocks <= 16) return "The guild hall is right here.";
        return "Guild hall " + arrow(dx, dz, yaw) + " " + blocks + " blocks";
    }
}
