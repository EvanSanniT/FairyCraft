package com.arcaneguilds.world.spirit;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The Spirit World's daily star tasks: pure rules. Each real day (UTC) a player gets {@link #TASKS} of their own: a
 * keeper's trial, a climb, and something else to do in the realm. Each pays {@link #TASK_XP}; all three pay {@link
 * #ALL_XP} more, and that grows with every day in a row, up to {@link #STREAK_MOST} days.
 */
public final class StarTaskRules {
    private StarTaskRules() {}

    public static final int TASKS = 3, STREAK_MOST = 7;
    public static final long TASK_XP = 250, ALL_XP = 350;
    public static final double STREAK_STEP = .1;
    /** A steady climb: at most this many falls. */
    public static final int STEADY = 3;

    public enum Type {
        TRIAL(1), CLIMB(1),
        /** Reach a crown with {@link #STEADY} falls or fewer. */
        STEADY(1),
        /** Visit different isles. */
        VISIT(5),
        /** Finish the garden's chores. */
        TEND(1),
        /** Minutes in the realm. */
        STAY(10),
        /** Set a best time of your own: beat one, or finish something for the first time. */
        BETTER(1);

        public final int goal;

        Type(int goal) {
            this.goal = goal;
        }
    }

    /** One task; {@code sign} is -1 when any isle will do. */
    public record Task(Type type, int sign) {
        public String text() {
            String isle = sign < 0 ? "" : ZodiacRules.sign(sign);
            return switch (type) {
                case TRIAL -> "Clear " + ZodiacRules.kind(sign).label + " on the Isle of " + isle;
                case CLIMB -> "Reach the crown of " + isle;
                case STEADY -> "Reach the crown of " + isle + " with " + StarTaskRules.STEADY + " falls or fewer";
                case VISIT -> "Visit " + type.goal + " different isles";
                case TEND -> "Finish today's garden chores";
                case STAY -> "Train in the Spirit World for " + type.goal + " minutes";
                case BETTER -> "Set a new best time of your own, in any trial or climb";
            };
        }

        /** Whether something a player did counts toward this. */
        public boolean takes(Type did, int where) {
            return did == type && (sign < 0 || sign == where);
        }
    }

    /** A player's tasks for a day: always the same that day, on different isles. */
    public static List<Task> today(long day, long seed) {
        var rng = new SplittableRandom(day * 0xD1B54A32D192ED03L ^ seed);
        rng.nextLong();
        List<Integer> games = new ArrayList<>();
        for (int k = 0; k < 12; k++) if (ZodiacRules.kind(k) != ZodiacRules.Kind.CLIMB) games.add(k);
        int trial = games.get(rng.nextInt(games.size())), climb = (trial + 1 + rng.nextInt(11)) % 12;
        Type[] others = {Type.VISIT, Type.TEND, Type.STAY, Type.BETTER};
        return List.of(new Task(Type.TRIAL, trial), new Task(rng.nextInt(3) == 0 ? Type.STEADY : Type.CLIMB, climb),
                new Task(others[rng.nextInt(others.length)], -1));
    }

    /** The days in a row after finishing everything today, when the last full day was {@code last}. */
    public static int streak(int before, long last, long today) {
        return last == today - 1 ? before + 1 : 1;
    }

    /** What finishing all of a day's tasks pays, on the streak's {@code days}-th day. */
    public static long bonus(int days) {
        return Math.round(ALL_XP * (1 + STREAK_STEP * (Math.clamp(days, 1, STREAK_MOST) - 1)));
    }
}
