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

    /** How much a rescue hurts: never enough to kill, always leaves at least one heart. */
    public static float rescueDamage(float health) {
        return Math.max(0f, Math.min(RESCUE_COST, health - 2f));
    }
}
