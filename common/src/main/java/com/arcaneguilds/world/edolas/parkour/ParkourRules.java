package com.arcaneguilds.world.edolas.parkour;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** E2.5 Capital Parkour: the rules with no world in them (unit-tested). */
public final class ParkourRules {
    private ParkourRules() {}

    /** The placeholder course (and the plan) has five stages. */
    public static final int DEFAULT_STAGES = 8;
    /** Falling further than this (blocks) mid-run takes you back to your last checkpoint. */
    public static final float FALL_RESET = 6.0F;
    /** On a course with no list of its blocks: landing this much lower than you last stood is a fall. */
    public static final double DROP = 3;
    /** Blocks sideways from the last checkpoint at which a runner on such a course has left it. */
    public static final double GONE = 96;
    /** Blocks from the start pad at which someone who hasn't jumped yet is only passing by. */
    public static final double STROLL = 10;
    /** How long a message takes the clock's place above the hotbar. */
    public static final int NOTICE_TICKS = 50;
    /** A run left going this long is dropped (ticks: one hour). */
    public static final int MAX_RUN_TICKS = 20 * 60 * 60;
    public static final int TOP = 10, FIRST_CLEAR_SHARDS = 32;

    public enum Step { NEW, SAME, SKIPPED }

    /** What touching a checkpoint of {@code pad} does when you've reached {@code current}: no skipping stages. */
    public static Step checkpoint(int current, int pad) {
        if (pad > current + 1) return Step.SKIPPED;
        return pad == current + 1 ? Step.NEW : Step.SAME;
    }

    /** A finish only counts once every stage's checkpoint is reached. */
    public static boolean canFinish(int current, int stages) {
        return current >= stages;
    }

    public static boolean dropped(double stood, double now) {
        return stood - now > DROP;
    }

    /** Ticks as m:ss.cc (one tick is five hundredths). */
    public static String time(int ticks) {
        int cs = ticks * 5;
        return String.format(java.util.Locale.ROOT, "%d:%02d.%02d", cs / 6000, cs / 100 % 60, cs % 100);
    }

    /** The leaderboard week (ISO weeks, UTC), e.g. "2026-W50". */
    public static String week(long epochMillis) {
        var date = Instant.ofEpochMilli(epochMillis).atZone(ZoneOffset.UTC).toLocalDate();
        return date.get(IsoFields.WEEK_BASED_YEAR) + "-W" + String.format("%02d", date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
    }

    public record Entry(UUID id, String name, int ticks) {}

    /** Best times, one per player. */
    public static final class Board {
        private final Map<UUID, Entry> best = new HashMap<>();

        /** Records a finish; true if it's this player's new best (or first). */
        public boolean submit(Entry e) {
            Entry old = best.get(e.id());
            if (old != null && old.ticks() <= e.ticks()) {
                if (!old.name().equals(e.name())) best.put(e.id(), new Entry(e.id(), e.name(), old.ticks()));  // renamed
                return false;
            }
            best.put(e.id(), e);
            return true;
        }

        /** Fastest first; ties go to the name, so the order never flickers. */
        public List<Entry> top(int n) {
            var all = new ArrayList<>(best.values());
            all.sort(Comparator.comparingInt(Entry::ticks).thenComparing(Entry::name));
            return all.subList(0, Math.min(n, all.size()));
        }

        /** 1-based place, or 0 if not on the board. */
        public int rank(UUID id) {
            var all = top(Integer.MAX_VALUE);
            for (int i = 0; i < all.size(); i++) if (all.get(i).id().equals(id)) return i + 1;
            return 0;
        }

        public Entry best(UUID id) {
            return best.get(id);
        }

        public java.util.Collection<Entry> all() {
            return best.values();
        }

        public void clear() {
            best.clear();
        }

        public void remove(UUID id) {
            best.remove(id);
        }

        public boolean isEmpty() {
            return best.isEmpty();
        }
    }
}
