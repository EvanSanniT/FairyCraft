package com.arcaneguilds.quest;

import java.util.UUID;

/** How a boss's health bar finds its boss and how big it is drawn, free of game classes so it can be unit-tested. */
public final class OverheadBarRules {
    private OverheadBarRules() {}

    /** The first half of an overhead bar's id; the second half is the boss's entity id. */
    private static final long MARK = 0x4661697279426172L;

    /** The bar's width in its own pixels (the name may make the plate wider), and its height. */
    public static final int WIDTH = 96, HEIGHT = 5;
    /** Blocks between the top of the boss and the bottom of the plate. */
    public static final double GAP = .35;
    /** A name longer than this is drawn smaller. */
    public static final int NAME = 150;

    public static UUID id(int entity) {
        return new UUID(MARK, entity);
    }

    /** The boss an overhead bar belongs to, or -1 for any other bar. */
    public static int entity(UUID id) {
        return id.getMostSignificantBits() == MARK ? (int) id.getLeastSignificantBits() : -1;
    }

    /**
     * Blocks a pixel of the plate takes up. It keeps one size on the screen from 5 to 26 blocks away, farther for a very
     * tall boss; nearer it doesn't fill the view, and beyond that it shrinks with the boss.
     */
    public static double scale(double far, double bossHeight) {
        return .0031 * Math.clamp(far, 5, Math.max(26, bossHeight * 8));
    }

    public static float nameScale(int width) {
        return width <= NAME ? 1 : NAME / (float) width;
    }

    /** Lines that split the bar, as on the screen's own boss bars. */
    public static int notches(String overlay) {
        return switch (overlay) {
            case "NOTCHED_6" -> 6;
            case "NOTCHED_10" -> 10;
            case "NOTCHED_12" -> 12;
            case "NOTCHED_20" -> 20;
            default -> 1;
        };
    }

    public static int colour(String bar) {
        return switch (bar) {
            case "PINK" -> 0xFF7AC8;
            case "BLUE" -> 0x4FB4FF;
            case "RED" -> 0xF0473E;
            case "GREEN" -> 0x58D65A;
            case "YELLOW" -> 0xFFD24A;
            case "PURPLE" -> 0xA86BFF;
            default -> 0xF4F4F8;
        };
    }
}
