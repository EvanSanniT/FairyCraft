package com.arcaneguilds.land;

/**
 * Pure rules for {@code /duel}: a challenge, a countdown, then a fight nobody truly dies in. The loser is left on
 * half a heart and keeps everything. A wager is taken from both players when the duel is accepted and the winner
 * gets the whole pot; a draw or a cancelled duel pays both back.
 */
public final class DuelRules {
    private DuelRules() {}

    /** Seconds a challenge waits for an answer. */
    public static final int CHALLENGE_SECONDS = 60;
    /** Countdown before the first hit counts. */
    public static final int COUNTDOWN_SECONDS = 5;
    /** A duel nobody wins by then is a draw. */
    public static final int TIME_LIMIT_SECONDS = 180;
    /** Blocks the two may be apart to start. */
    public static final double START_RANGE = 32;
    /** Blocks from the duel's centre a duellist may stray before forfeiting. */
    public static final double ARENA_RADIUS = 48;
    /** Seconds between a player's duels (each duel heals both to full). */
    public static final int COOLDOWN_SECONDS = 60;
    /** Seconds after a fight with somebody else before a duel may start (the same wait as a warp's). */
    public static final int CALM_SECONDS = 15;
    /** Largest wager, in Jewels. */
    public static final long MAX_WAGER = 10_000_000L;

    /** What a fair duel does, said in the challenge. */
    public static final String FAIR_NOTE = "Levels, prestige and armour are evened out, so only magic and skill count. ";

    /** Who you are up against; {@code power} is the real power score, since a prestige badge alone can mislead. */
    public static String strength(String name, int level, int prestige, int power, String compared) {
        return name + " is Level " + level + (prestige > 0 ? ", Prestige " + prestige : "") + ", power " + power
                + ": " + compared + ". ";
    }

    public enum End {
        /** The loser took a blow that would have killed them. */
        DEFEATED,
        /** The loser gave up, left the arena, changed world or logged out. */
        FORFEIT,
        /** Time ran out, or the server stopped. */
        DRAW
    }

    /** Facts about a challenge, gathered by the server. */
    public record Challenge(
            boolean self,
            boolean targetOnline,
            boolean sameWorld,
            double distance,
            boolean challengerBusy,   // in a duel or has a challenge out
            boolean targetBusy,       // in a duel
            boolean challengerCreative,
            boolean targetCreative,
            int challengerCooldown,   // seconds left
            int targetCooldown,
            long wager,
            long challengerBalance,
            long targetBalance,
            boolean protectedRealm) {} // a realm where nobody can be hurt (the Spirit World)

    /** Why a challenge (or its acceptance) can't go ahead, or null. */
    public static String refusal(Challenge c) {
        if (c.self()) return "You can't duel yourself.";
        if (!c.targetOnline()) return "That player isn't online.";
        if (c.challengerBusy()) return "Finish your current duel or challenge first (/duel cancel).";
        if (c.targetBusy()) return "That player is already in a duel.";
        if (c.challengerCreative() || c.targetCreative()) return "Duels are for survival and adventure mode.";
        if (!c.sameWorld()) return "You need to be in the same world to duel.";
        if (c.protectedRealm()) return "Nobody can be hurt here. Duel somewhere else.";
        if (c.distance() > START_RANGE) return "Stand within " + (int) START_RANGE + " blocks of each other to duel.";
        if (c.challengerCooldown() > 0) return "You can duel again in " + c.challengerCooldown() + "s.";
        if (c.targetCooldown() > 0) return "That player can duel again in " + c.targetCooldown() + "s.";
        if (c.wager() < 0) return "A wager can't be negative.";
        if (c.wager() > MAX_WAGER) return "The largest wager is " + LandRules.jewels(MAX_WAGER) + ".";
        if (c.wager() > 0 && c.challengerBalance() < c.wager())
            return "You don't have " + LandRules.jewels(c.wager()) + " to wager.";
        if (c.wager() > 0 && c.targetBalance() < c.wager())
            return "That player doesn't have " + LandRules.jewels(c.wager()) + " to wager.";
        return null;
    }

    /** What the winner is paid: both stakes. A draw pays each player their own stake back. */
    public static long pot(long wager) {
        return wager * 2;
    }

    /** The countdown line for {@code secondsLeft}, or "Fight!" at zero. */
    public static String countdown(int secondsLeft) {
        return secondsLeft <= 0 ? "Fight!" : String.valueOf(secondsLeft);
    }

    /** The result line everyone nearby sees. */
    public static String result(String winner, String loser, End how, long wager) {
        String stake = wager > 0 ? " and wins " + LandRules.jewels(pot(wager)) : "";
        return switch (how) {
            case DEFEATED -> winner + " defeats " + loser + " in a duel" + stake + "!";
            case FORFEIT -> loser + " forfeits the duel. " + winner + (wager > 0 ? stake.substring(4) : " wins") + ".";
            case DRAW -> "The duel between " + winner + " and " + loser + " is a draw"
                    + (wager > 0 ? "; both stakes are returned." : ".");
        };
    }
}
