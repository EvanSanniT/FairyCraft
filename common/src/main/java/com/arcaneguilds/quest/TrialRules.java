package com.arcaneguilds.quest;

import java.util.Locale;

/**
 * Step 4.14 Part C: pure rules for the five solo Mastery Trials (no world or registry access).
 *
 * <p>Ranks: Bronze, Silver, Gold, Platinum. Earning Platinum in all five
 * trials grants the title {@value #ALL_PLATINUM_TITLE}; clearing {@value #AURA_UNLOCK_CLEARS} trials unlocks
 * {@value #AURA_COSMETIC_ID}.
 */
public final class TrialRules {
    private TrialRules() {}

    public static final int COUNTDOWN_SECONDS = 3;
    public static final int COUNTDOWN_TICKS = COUNTDOWN_SECONDS * 20;
    public static final int REPEAT_DAILY_LIMIT = 5;
    public static final double REPEAT_PAY_SHARE = 0.10;
    /** The four ranks' pay multipliers added up. */
    public static final double ALL_RANKS = 7.5;
    public static final int AURA_UNLOCK_CLEARS = 10;
    public static final String ALL_PLATINUM_TITLE = "Trial Virtuoso";
    public static final String AURA_COSMETIC_ID = "aura_breeze_jade";

    public enum Rank {
        NONE("None", 0.0),
        BRONZE("Bronze", 1.0),
        SILVER("Silver", 1.5),
        GOLD("Gold", 2.0),
        PLATINUM("Platinum", 3.0);

        public final String label;
        public final double payMult;

        Rank(String label, double payMult) {
            this.label = label;
            this.payMult = payMult;
        }

        public int bit() {
            return this == NONE ? 0 : 1 << (ordinal() - 1);
        }

        public static Rank fromOrdinal(int ord) {
            Rank[] vals = values();
            return ord >= 0 && ord < vals.length ? vals[ord] : NONE;
        }
    }

    /**
     * One mastery trial definition.
     *
     * <p>For timed trials ({@code lowerIsBetter == true}), the result is elapsed seconds (lower is better, up to
     * {@code limitSeconds}). For score trials ({@code lowerIsBetter == false}), higher is better.
     * {@link Trial#HOLD_THE_LINE} encodes {@code survivedSeconds * 100 + hpPercent} via {@link #holdScore(int, double)}.
     */
    public enum Trial {
        MOVING_TARGETS("moving_targets", "Moving Targets", 90, 20, true, 90.0, 60.0, 40.0, 25.0,
                "Hit 20 moving targets with your spells."),
        HOLD_THE_LINE("hold_the_line", "Hold the Line", 45, 45, false, 2000.0, 3500.0, 4530.0, 4570.0,
                "Survive waves for 45 seconds."),
        /** Sprinting the whole course takes about 12 seconds, so Gold and Platinum need movement magic. */
        LONG_DASH("long_dash", "The Long Dash", 60, 12, true, 60.0, 13.0, 10.0, 7.0,
                "Dash through 12 rings using movement spells."),
        COMBO_CHAIN("combo_chain", "Combo Chain", 45, 0, false, 1.0, 3.0, 5.0, 8.0,
                "Build 3-move chains on the target in 45 seconds."),
        AGAINST_THE_CLOCK("against_the_clock", "Against the Clock", 90, 0, true, 90.0, 60.0, 40.0, 25.0,
                "Break the scaled training target as fast as you can.");

        public final String id;
        public final String title;
        public final int limitSeconds;
        public final int goal;
        public final boolean lowerIsBetter;
        public final double bronze;
        public final double silver;
        public final double gold;
        public final double platinum;
        public final String summary;

        Trial(String id, String title, int limitSeconds, int goal, boolean lowerIsBetter,
              double bronze, double silver, double gold, double platinum, String summary) {
            this.id = id;
            this.title = title;
            this.limitSeconds = limitSeconds;
            this.goal = goal;
            this.lowerIsBetter = lowerIsBetter;
            this.bronze = bronze;
            this.silver = silver;
            this.gold = gold;
            this.platinum = platinum;
            this.summary = summary;
        }

        public int limitTicks() {
            return limitSeconds * 20;
        }

        public static Trial byId(String raw) {
            if (raw == null || raw.isBlank()) return null;
            String key = raw.trim().toLowerCase(Locale.ROOT);
            for (Trial t : values()) {
                if (t.id.equals(key) || t.name().equalsIgnoreCase(key)) return t;
            }
            return null;
        }
    }

    /** Encodes Hold the Line result: seconds survived plus tie-breaking remaining health percentage (0..100). */
    public static double holdScore(int survivedSeconds, double hpRatio) {
        int secs = Math.max(0, Math.min(Trial.HOLD_THE_LINE.limitSeconds, survivedSeconds));
        int pct = Math.max(0, Math.min(100, (int) Math.round(hpRatio * 100.0)));
        return secs * 100.0 + pct;
    }

    /** Computes the rank earned for {@code result} (negative or zero for score trials means {@link Rank#NONE}). */
    public static Rank rankFor(Trial trial, double result) {
        if (trial == null || !Double.isFinite(result)) return Rank.NONE;
        if (trial.lowerIsBetter) {
            if (result <= 0.0 || result > trial.bronze) return Rank.NONE;
            if (result <= trial.platinum) return Rank.PLATINUM;
            if (result <= trial.gold) return Rank.GOLD;
            if (result <= trial.silver) return Rank.SILVER;
            return Rank.BRONZE;
        } else {
            if (result < trial.bronze) return Rank.NONE;
            if (result >= trial.platinum) return Rank.PLATINUM;
            if (result >= trial.gold) return Rank.GOLD;
            if (result >= trial.silver) return Rank.SILVER;
            return Rank.BRONZE;
        }
    }

    /** True when {@code candidate} beats {@code existing} (where {@code existing <= 0} means no recorded result). */
    public static boolean isBetter(Trial trial, double candidate, double existing) {
        if (candidate <= 0.0 || !Double.isFinite(candidate)) return false;
        if (existing <= 0.0 || !Double.isFinite(existing)) return true;
        return trial.lowerIsBetter ? candidate < existing : candidate > existing;
    }

    /** Formats a trial result for chat and command output. */
    public static String formatResult(Trial trial, double result) {
        if (result <= 0.0 || !Double.isFinite(result)) return "—";
        return switch (trial) {
            case MOVING_TARGETS, LONG_DASH, AGAINST_THE_CLOCK ->
                    String.format(Locale.ROOT, "%.1f s", result);
            case HOLD_THE_LINE -> {
                int secs = (int) (result / 100.0);
                int pct = (int) Math.round(result % 100.0);
                yield secs + " s (" + pct + "% HP)";
            }
            case COMBO_CHAIN -> {
                int chains = (int) Math.round(result);
                yield chains + (chains == 1 ? " chain" : " chains");
            }
        };
    }

    public record Payout(int jewel, long xp, int newClaimedMask, boolean repeatPaid, boolean allDone) {}

    /**
     * Computes Jewel and XP pay for clearing a trial at {@code achieved}.
     *
     * <p>Every rank cleared for the first time on that trial pays its multiplier times {@code baseJewel}/{@code baseXp}
     * (so hitting Gold immediately also pays Bronze and Silver). Once a rank is already claimed, repeat clears pay
     * 1/10th of the achieved rank's pay for up to {@value #REPEAT_DAILY_LIMIT} repeats per UTC day.
     */
    public static Payout payout(int baseJewel, long baseXp, Rank achieved, int claimedMask, int repeatsUsedToday) {
        if (achieved == null || achieved == Rank.NONE) {
            return new Payout(0, 0L, claimedMask, false, false);
        }
        int newMask = claimedMask;
        double multSum = 0.0;
        for (Rank r : new Rank[]{Rank.BRONZE, Rank.SILVER, Rank.GOLD, Rank.PLATINUM}) {
            if (r.ordinal() <= achieved.ordinal() && (newMask & r.bit()) == 0) {
                newMask |= r.bit();
                multSum += r.payMult;
            }
        }
        if (multSum > 0.0) {
            return new Payout(
                    (int) Math.round(baseJewel * multSum),
                    Math.round(baseXp * multSum),
                    newMask,
                    false,
                    newMask == (Rank.BRONZE.bit() | Rank.SILVER.bit() | Rank.GOLD.bit() | Rank.PLATINUM.bit())
            );
        }
        if (repeatsUsedToday < REPEAT_DAILY_LIMIT) {
            double share = achieved.payMult * REPEAT_PAY_SHARE;
            return new Payout(
                    (int) Math.round(baseJewel * share),
                    Math.round(baseXp * share),
                    newMask,
                    true,
                    false
            );
        }
        return new Payout(0, 0L, newMask, false, false);
    }

    /** True when every one of the 5 trials has reached Platinum. */
    public static boolean allPlatinum(java.util.function.Function<Trial, Rank> bestRank) {
        for (Trial t : Trial.values()) {
            if (bestRank.apply(t) != Rank.PLATINUM) return false;
        }
        return true;
    }

    /** Scaled wave count and mob count for Hold the Line (gets stronger every 10 seconds). */
    public static int waveForElapsedSeconds(int elapsedSeconds) {
        return Math.min(5, Math.max(1, (elapsedSeconds / 10) + 1));
    }
}
