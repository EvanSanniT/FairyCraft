package com.arcaneguilds.world.tartaros;

/**
 * Pure rules for Tartaros (docs/tartaros/PLAN.md, step T1.1), kept free of game classes so they can be unit-tested.
 * Unlike the Spirit World, Tartaros is a place of battle: damage is real and death is real. Only the void is
 * softened: anyone who falls is dragged back to the landing ledge, hurt.
 */
public final class TartarosRules {
    private TartarosRules() {}

    /** The mage level needed to go in without staff help. */
    public static final int MIN_LEVEL = 40;
    /** Below this height a falling player is caught by the Cube's chains. */
    public static final int RESCUE_Y = 40;
    /** What being caught costs, in health points (half hearts). */
    public static final float RESCUE_COST = 6f;

    public static final String CLOSED = "The Cube is sealed. Staff have closed Tartaros for now.",
            NO_MAGIC = "Only mages can find the Cube. Choose your magic first.",
            ALREADY_THERE = "You are already inside the Cube.",
            NOT_THERE = "You are not in Tartaros.";

    public static String tooWeak(int level) {
        return "The Cube would swallow you whole. Reach mage level " + MIN_LEVEL + " first (you are level " + level + ").";
    }

    /** Why a player can't go in, or null if they may. Staff pass every check but "already there". */
    public static String entryRefusal(boolean staff, boolean hasMagic, int level, boolean open, boolean inside) {
        if (inside) return ALREADY_THERE;
        if (staff) return null;
        if (!open) return CLOSED;
        if (!hasMagic) return NO_MAGIC;
        if (level < MIN_LEVEL) return tooWeak(level);
        return null;
    }

    /** The Cube's floors, bottom to top (the same list as {@code floors} in tartaros/layout.json). */
    public static final java.util.List<String> FLOOR_NAMES = java.util.List.of("The Gate Hall", "The Rebirth Hall",
            "The Nine Gates", "The Shade's Room", "Throne of the Book", "The Crown");

    /**
     * Which floor a player standing at feet height {@code y} is on, given each floor's walking height (ascending):
     * the highest floor whose walking height they have reached. -1 below the first.
     */
    public static int floorAt(double y, int[] floorY) {
        int at = -1;
        for (int i = 0; i < floorY.length; i++) if (y >= floorY[i] - 0.5) at = i;
        return at;
    }

    /** The subtitle shown on reaching a floor, e.g. "Floor 3 of 6". The Crown is the roof. */
    public static String floorLine(int floor) {
        return floor == FLOOR_NAMES.size() - 1 ? "The roof of the Cube" : "Floor " + (floor + 1) + " of " + (FLOOR_NAMES.size() - 1);
    }

    /** How much a rescue hurts: never enough to kill, always leaves at least one heart. */
    public static float rescueDamage(float health) {
        return Math.max(0f, Math.min(RESCUE_COST, health - 2f));
    }
}
