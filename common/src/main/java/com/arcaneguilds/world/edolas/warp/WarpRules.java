package com.arcaneguilds.world.edolas.warp;

/**
 * E4.5: the rules for {@code /warp}, kept free of Minecraft types so they can be unit-tested.
 * {@code /warp edolas} is a shortcut for the Anima Gate: the same unlock, a 5-second warm-up,
 * no fights, and the same cooldown as {@code /spawn}. {@code /warp earthland} is {@code /spawn}. {@code /warp bank}
 * goes to the Sky Bank from anywhere in the Overworld, with the same warm-up and timers.
 */
public final class WarpRules {
    public static final String EDOLAS = "edolas", EARTHLAND = "earthland", BANK = "bank";
    public static final String CLOSED = "/warp edolas is closed right now. Use the Anima Gate in the guild hall.";
    public static final String ALREADY_THERE = "You're already in Edolas.";
    public static final String AWAY = "You're already in Earth Land.";
    public static final String BANK_NOT_BUILT = "The Sky Bank hasn't been built on this server yet.";
    public static final String BANK_FROM_EARTH = "/warp bank works from Earth Land. Head home first.";
    public static final String AT_BANK = "You're already at the Sky Bank.";

    private WarpRules() {}

    /** Warp names a player can type, in the order /warp lists them. */
    public static java.util.List<String> names() {
        return java.util.List.of(EDOLAS, EARTHLAND, BANK);
    }

    /**
     * Why {@code /warp edolas} can't start, or null if it can. Checked in this order: where you are,
     * whether staff have closed it (staff skip this and the gate), the gate unlock, then timers.
     *
     * @param gate        the Anima Gate's refusal for this player, or null if the gate would let them in
     * @param warming     already on a warm-up
     * @param combatLeft  ticks until the last fight stops blocking travel (0 or less: none)
     * @param cooldownLeft ticks until travel is ready again (0 or less: ready)
     */
    public static String edolas(boolean inEdolas, boolean open, boolean staff, String gate,
                                boolean warming, long combatLeft, long cooldownLeft) {
        if (inEdolas) return ALREADY_THERE;
        if (!staff) {
            if (!open) return CLOSED;
            if (gate != null) return gate;
        }
        if (warming) return "You're already on your way.";
        if (combatLeft > 0) return "You can't leave during a fight (" + secs(combatLeft) + "s).";
        if (cooldownLeft > 0) return "/warp is recharging (" + secs(cooldownLeft) + "s).";
        return null;
    }

    /**
     * Why {@code /warp bank} can't start, or null if it can: it must be built, you must be in the Overworld and not
     * already there, then the same timers as every other warp.
     */
    public static String bank(boolean built, boolean inOverworld, boolean atBank, boolean warming, long combatLeft,
                              long cooldownLeft) {
        if (!built) return BANK_NOT_BUILT;
        if (!inOverworld) return BANK_FROM_EARTH;
        if (atBank) return AT_BANK;
        if (warming) return "You're already on your way.";
        if (combatLeft > 0) return "You can't leave during a fight (" + secs(combatLeft) + "s).";
        if (cooldownLeft > 0) return "/warp is recharging (" + secs(cooldownLeft) + "s).";
        return null;
    }

    public static long secs(long ticks) {
        return (ticks + 19) / 20;
    }
}
