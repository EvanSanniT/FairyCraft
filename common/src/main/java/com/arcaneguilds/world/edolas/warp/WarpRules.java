package com.arcaneguilds.world.edolas.warp;

/**
 * E4.5: the rules for {@code /warp}, kept free of Minecraft types so they can be unit-tested.
 * {@code /warp edolas} is a shortcut for the Anima Gate: the same unlock, a 1-second warm-up,
 * no fights, and the same wait and spam limit as {@code /spawn} ({@link WarpLimiter}). {@code /warp earthland} is {@code /spawn}. {@code /warp bank}
 * goes to the Sky Bank from anywhere in the Overworld, with the same warm-up and timers.
 */
public final class WarpRules {
    public static final String EDOLAS = "edolas", EARTHLAND = "earthland", BANK = "bank", TRAINING = "training", QUESTS = "quests";
    public static final String CLOSED = "/warp edolas is closed right now. Use the Anima Gate in the guild hall.";
    public static final String ALREADY_THERE = "You're already in Edolas.";
    public static final String NO_SPAWN_HERE = "/spawn works from Earth Land, Edolas and the Sky Bank. Use the way out of here first.";
    public static final String PRACTICING = "Leave the practice arena first.";
    public static final String BANK_NOT_BUILT = "The Sky Bank hasn't been built on this server yet.";
    public static final String BANK_FROM_EARTH = "/warp bank works from Earth Land. Head home first.";
    public static final String AT_BANK = "You're already at the Sky Bank.";

    public static final String TRAINING_NOT_BUILT = "The Training Grounds haven't been built on this server yet.";
    public static final String TRAINING_FROM_EARTH = "/warp training works from Earth Land. Head home first.";
    public static final String QUESTS_NOT_BUILT = "The Quest Village hasn't been built on this server yet.";
    public static final String QUESTS_FROM_EARTH = "/warp quests works from Earth Land. Head home first.";

    public static final String KICKED = "You were kicked for trying to teleport 10 times in 45 seconds.\n"
            + "This limit prevents teleport abuse and lag. You can join again now.";
    public static final String WARNING = "Slow down: 10 teleport tries in 45 seconds gets you kicked. This prevents teleport abuse and lag.";

    private WarpRules() {}

    /** Warp names a player can type, in the order /warp lists them. */
    public static java.util.List<String> names() {
        return java.util.List.of(EDOLAS, EARTHLAND, BANK, TRAINING, QUESTS);
    }

    /**
     * Why {@code /warp edolas} can't start, or null if it can. Checked in this order: where you are,
     * whether staff have closed it (staff skip this and the gate), the gate unlock, then timers.
     *
     * @param gate        the Anima Gate's refusal for this player, or null if the gate would let them in
     * @param warming     already on a warm-up
     * @param combatLeft  ticks until the last fight stops blocking travel (0 or less: none)
     * @param waitLeft    ticks of the wait after the last teleport still to go (0 or less: none)
     */
    public static String edolas(boolean inEdolas, boolean open, boolean staff, String gate,
                                boolean warming, long combatLeft, long waitLeft) {
        if (inEdolas) return ALREADY_THERE;
        if (!staff) {
            if (!open) return CLOSED;
            if (gate != null) return gate;
        }
        return timers(warming, combatLeft, waitLeft);
    }

    /**
     * Why {@code /warp bank} can't start, or null if it can: it must be built, you must be in the Overworld and not
     * already there, then the same timers as every other warp.
     */
    public static String bank(boolean built, boolean inOverworld, boolean atBank, boolean warming, long combatLeft,
                              long waitLeft) {
        if (!built) return BANK_NOT_BUILT;
        if (!inOverworld) return BANK_FROM_EARTH;
        if (atBank) return AT_BANK;
        return timers(warming, combatLeft, waitLeft);
    }

    /** Why {@code /warp training} can't start, or null if it can. The Training Grounds stand in the Overworld. */
    public static String training(boolean built, boolean inOverworld, boolean practicing, boolean warming, long combatLeft,
                                  long waitLeft) {
        if (!built) return TRAINING_NOT_BUILT;
        if (!inOverworld) return TRAINING_FROM_EARTH;
        if (practicing) return PRACTICING;
        return timers(warming, combatLeft, waitLeft);
    }

    /** Why {@code /warp quests} can't start, or null if it can. The Quest Village stands in the Overworld too. */
    public static String quests(boolean built, boolean inOverworld, boolean practicing, boolean warming, long combatLeft,
                                long waitLeft) {
        if (!built) return QUESTS_NOT_BUILT;
        if (!inOverworld) return QUESTS_FROM_EARTH;
        if (practicing) return PRACTICING;
        return timers(warming, combatLeft, waitLeft);
    }

    /** Why {@code /drive} can't start, or null if it can. {@code nowhere}: why it has nowhere to go from here, or null. */
    public static String ride(String nowhere, boolean warming, long combatLeft, long waitLeft) {
        return nowhere != null ? nowhere : timers(warming, combatLeft, waitLeft);
    }

    /** Why {@code /spawn} can't start, or null if it can. */
    public static String spawn(boolean worksHere, boolean practicing, boolean warming, long combatLeft, long waitLeft) {
        if (!worksHere) return NO_SPAWN_HERE;
        if (practicing) return PRACTICING;
        return timers(warming, combatLeft, waitLeft);
    }

    /** The checks every warp shares. */
    public static String timers(boolean warming, long combatLeft, long waitLeft) {
        if (warming) return "You're already on your way.";
        if (combatLeft > 0) return "You can't leave during a fight (" + secs(combatLeft) + "s).";
        if (waitLeft > 0) return "You can teleport again in " + secs(waitLeft) + "s. This prevents teleport abuse and lag.";
        return null;
    }

    public static long secs(long ticks) {
        return (ticks + 19) / 20;
    }
}
