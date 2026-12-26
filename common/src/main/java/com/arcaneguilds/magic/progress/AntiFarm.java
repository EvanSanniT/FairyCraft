package com.arcaneguilds.magic.progress;

import com.arcaneguilds.quest.QuestRating;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Step 4.18 (Phase 4 Part 9a): Anti-farm falloff for magic XP and spell mastery.
 *
 * <p>Repeated hits/kills against the same mob type within the same Minecraft day halve in value
 * each time down to a 10% floor, reusing {@link QuestRating#repeatShare(int)} so mob farms match
 * the quest repeat rule. Mastery uses a fractional accumulator so the 10% floor grants 1 use per
 * 10 hits instead of rounding permanently to zero.
 */
public final class AntiFarm {
    private AntiFarm() {}

    /**
     * Evan (Dec 21, card "Free amount, then fall off"): normal play stays full value. Per mob type per day the first
     * FREE_KILLS kills and FREE_HITS spell hits pay in full; after that the value halves every FALLOFF_STEP more,
     * down to the 10% floor.
     */
    public static final int FREE_KILLS = 30, FREE_HITS = 150, FALLOFF_STEP = 10;

    /** Multiplier for the repeat numbered {@code prior} (0-based) with {@code free} full-value repeats first. */
    public static double share(int prior, int free) {
        if (prior < free) return 1.0;
        return QuestRating.repeatShare(1 + (prior - free) / FALLOFF_STEP);
    }

    /** Pure Java per-player tracker for unit tests and live server checks. */
    public static final class Tracker {
        private final Map<UUID, DayState> byPlayer = new HashMap<>();
        private final Map<UUID, Map<String, Double>> masteryCredit = new HashMap<>();

        private static final class DayState {
            long day;
            final Map<String, Integer> hits = new HashMap<>();
            final Map<String, Integer> kills = new HashMap<>();

            DayState(long day) {
                this.day = day;
            }
        }

        public void clear() {
            byPlayer.clear();
            masteryCredit.clear();
        }

        private DayState state(UUID player, long day) {
            if (byPlayer.size() > 512) byPlayer.values().removeIf(old -> old.day != day);   // today's stay, however many play
            DayState s = byPlayer.computeIfAbsent(player, ignored -> new DayState(day));
            if (s.day != day) {
                s.day = day;
                s.hits.clear();
                s.kills.clear();
            }
            return s;
        }

        /** Records one spell hit against {@code targetTypeId} and returns the XP/mastery multiplier (1.0 .. 0.1). */
        public double recordHit(UUID player, long day, String targetTypeId) {
            if (player == null || targetTypeId == null || targetTypeId.isBlank()) return 1.0;
            DayState s = state(player, day);
            int prior = s.hits.getOrDefault(targetTypeId, 0);
            s.hits.put(targetTypeId, prior + 1);
            return share(prior, FREE_HITS);
        }

        /** Returns the multiplier applied to the most recent recorded hit against {@code targetTypeId} (1.0 if none). */
        public double lastHitMult(UUID player, long day, String targetTypeId) {
            if (player == null || targetTypeId == null || targetTypeId.isBlank()) return 1.0;
            DayState s = state(player, day);
            int count = s.hits.getOrDefault(targetTypeId, 0);
            return count <= 0 ? 1.0 : share(count - 1, FREE_HITS);
        }

        /** Returns the next hit multiplier without recording a hit. */
        public double peekHit(UUID player, long day, String targetTypeId) {
            if (player == null || targetTypeId == null || targetTypeId.isBlank()) return 1.0;
            DayState s = state(player, day);
            return share(s.hits.getOrDefault(targetTypeId, 0), FREE_HITS);
        }

        /** Records one mob kill of {@code targetTypeId} and returns the XP multiplier (1.0 .. 0.1). */
        public double recordKill(UUID player, long day, String targetTypeId) {
            if (player == null || targetTypeId == null || targetTypeId.isBlank()) return 1.0;
            DayState s = state(player, day);
            int prior = s.kills.getOrDefault(targetTypeId, 0);
            s.kills.put(targetTypeId, prior + 1);
            return share(prior, FREE_KILLS);
        }

        /** Adds fractional mastery credit and returns whole mastery uses earned (never silently loses 0.1 hits). */
        public int addMasteryCredit(UUID player, String moveId, double credit) {
            if (player == null || moveId == null || credit <= 0) return 0;
            if (masteryCredit.size() > 512) masteryCredit.clear();
            var map = masteryCredit.computeIfAbsent(player, ignored -> new HashMap<>());
            double total = map.getOrDefault(moveId, 0.0) + credit;
            int whole = (int) Math.floor(total + 1e-9);
            map.put(moveId, Math.max(0.0, total - whole));
            return whole;
        }
    }

    private static final Tracker TRACKER = new Tracker();

    public static void reset() {
        TRACKER.clear();
    }

    /** Exact repeat falloff curve (shared with quest repeats: halve each time, floor 0.1). */
    public static double multiplier(int priorRepeats) {
        return QuestRating.repeatShare(priorRepeats);
    }

    public static int scaleXp(int baseXp, double mult) {
        if (baseXp <= 0) return 0;
        return Math.max(1, (int) Math.round(baseXp * Math.max(QuestRating.REPEAT_FLOOR, mult)));
    }

    public static double recordHit(UUID player, long day, String targetTypeId) {
        return TRACKER.recordHit(player, day, targetTypeId);
    }

    public static double peekHit(UUID player, long day, String targetTypeId) {
        return TRACKER.peekHit(player, day, targetTypeId);
    }

    public static double lastHitMult(UUID player, long day, String targetTypeId) {
        return TRACKER.lastHitMult(player, day, targetTypeId);
    }

    public static double recordKill(UUID player, long day, String targetTypeId) {
        return TRACKER.recordKill(player, day, targetTypeId);
    }

    public static int addMasteryCredit(UUID player, String moveId, double credit) {
        return TRACKER.addMasteryCredit(player, moveId, credit);
    }
}
