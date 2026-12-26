package com.arcaneguilds.bounty;

import java.util.Locale;

/**
 * Player bounties (the server owner, Dec 19): pure rules. Any player can put Jewel from their Jewel Economy bank on
 * another player's head; bounties on one player add up. Whoever kills that player is paid the lot into their bank,
 * unless the killer is in the target's own guild: guildmates can never claim it, and the bounty stays up. Nor can
 * anybody collect money that they, their guild or their party put up.
 * (The limits are Claude's.)
 */
public final class BountyRules {
    private BountyRules() {}

    /** The smallest bounty one player can place at a time. */
    public static final long MIN = 500;
    /** The most one player can place at a time. */
    public static final long MAX = 10_000_000;

    public static final String NO_BANK = "Bounties are paid from your Jewel Economy bank, and Jewel Economy isn't "
            + "installed on this server.";
    public static final String SELF = "You can't put a bounty on yourself.";
    public static final String GUILDMATE_KILL = "You can't claim a bounty on a member of your own guild. It stays up.";

    public static final String OWN_MONEY = "You, your party or your guild put up that bounty, so you can't collect it. It stays up.";

    /** Why a player can't place this bounty now, or null if they can. */
    public static String placeRefusal(boolean bankAvailable, boolean self, long amount, long bank) {
        if (!bankAvailable) return NO_BANK;
        if (self) return SELF;
        if (amount < MIN) return "A bounty is at least " + jewels(MIN) + ".";
        if (amount > MAX) return "A bounty is at most " + jewels(MAX) + " at a time.";
        if (bank < amount) return "Your bank holds only " + jewels(bank) + ". Bounties are paid from the bank.";
        return null;
    }

    /** Whether a kill claims the bounty: by another player, who is not in the target's guild. */
    public static boolean claims(boolean byPlayer, boolean self, boolean sameGuild) {
        return byPlayer && !self && !sameGuild;
    }

    /**
     * What a kill earns: only the money that others put up. Whoever pays for a bounty can't collect it (nor can their
     * guild or party), or a bounty would be a free licence to kill.
     */
    public static long due(java.util.Map<java.util.UUID, Long> placed, java.util.function.Predicate<java.util.UUID> withKiller) {
        return placed.entrySet().stream().filter(e -> !withKiller.test(e.getKey())).mapToLong(java.util.Map.Entry::getValue).sum();
    }

    public static String jewels(long amount) {
        return String.format(Locale.ROOT, "%,d J", amount);
    }
}
