package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;

import java.util.List;

/**
 * What a quest is worth, from what it asks (Evan, Dec 23 2026: an easy quest must not pay like a hard one or a fight).
 * An errand is the least, then gathering and crafting, then hunting, then a mini-boss, then a boss. The Jewel and the
 * XP both follow it. Between two quests of the same kind, the one with the higher rating pays more.
 *
 * <p>{@code tools/data/quest_pay.py} writes the same numbers into the quest files; {@code QuestPayTest} compares them.
 */
public final class QuestPay {
    private QuestPay() {}

    /** The least (one errand) and the most effort a quest can be. */
    public static final double LEAST = 1, MOST = 7;
    /** How much each task beside the hardest one adds, as a share of its own effort. */
    static final double EXTRA = .15;
    /** Quests of this size or more are finales and count as the most effort there is. */
    static final int FINALE = 4;
    /** A weekly comes round once a week, so it is worth at least this much. */
    static final String WEEKLIES = "weeklies";
    static final double WEEKLY_LEAST = 5;

    /** How much work one task is. */
    static double effort(TaskType type, Role role, int count) {
        return switch (type) {
            case TALK, REACH, RATING, ACTION -> LEAST;
            case COLLECT, CRAFT, HIT -> 1.5;
            case FIND -> 2.5;
            case SCENE -> role == Role.MINION ? 3.5 : 5;
            case KILL -> hunt(count);
            case BOUNTY -> 5;
            case GATE, FACE -> 6;
            case DEFEAT -> role == Role.BOSS ? 6 : role == Role.MINIBOSS
                    ? 4 + Math.min(1, (Math.max(1, count) - 1) * .25) : hunt(count);
        };
    }

    /** Ordinary foes: the more of them, the more work, but never more than a mini-boss. */
    private static double hunt(int count) {
        return 2 + Math.min(2, Math.max(1, count) / 10.);
    }

    /** How much work a quest is, from {@link #LEAST} to {@link #MOST}: its hardest task, plus a little for the others. */
    static double effort(List<Double> tasks, int size) {
        if (size >= FINALE) return MOST;
        double most = 0, sum = 0;
        for (double t : tasks) {
            most = Math.max(most, t);
            sum += t;
        }
        return Math.clamp(most + (sum - most) * EXTRA, LEAST, MOST);
    }

    public static double effort(Quest q) {
        double work = effort(q.tasks().stream().map((Task t) -> effort(t.type(), t.role(), t.count())).toList(), q.size());
        return q.chapter().equals(WEEKLIES) ? Math.max(WEEKLY_LEAST, work) : work;
    }

    /** Jewels for {@code effort} at {@code rating}, in steps of 500, from {@link QuestRating#PAY_MIN} to PAY_MAX. */
    public static int jewel(int rating, double effort) {
        double far = Math.sqrt(Math.clamp(rating, 0, QuestRating.MAX) / (double) QuestRating.MAX);
        double work = (Math.clamp(effort, LEAST, MOST) - LEAST) / (MOST - LEAST);
        double share = .10 * far + work * (.45 + .45 * far);
        return QuestRating.PAY_MIN + 500 * (int) Math.floor((QuestRating.PAY_MAX - QuestRating.PAY_MIN) / 500. * share + .5);
    }

    public static int jewel(Quest q) {
        return jewel(q.rating(), effort(q));
    }
}
