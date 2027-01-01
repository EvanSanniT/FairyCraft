package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import net.minecraft.nbt.CompoundTag;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Milestones A, B, and C: explicit field-report links for the Greenhollow Hills expedition,
 * explicit daily hunt remote-report allowlist (with period checks), and the optional
 * {@code the_drum_below} route choice ({@code horde} default vs {@code seal} drum sites).
 * Unknown IDs, missing data, or unexpected task layouts always retain normal NPC behavior.
 */
public final class QuestFlow {
    private QuestFlow() {}

    static final String CHAPTER = "land_clover_hills";
    static final String DAILY_CHAPTER = "dailies";
    public static final String STAGE_1 = "land_clover_hills/one_hill_too_many";
    public static final String STAGE_2 = "land_clover_hills/the_missing_shepherd";
    public static final String STAGE_3 = "land_clover_hills/the_drum_below";
    public static final String STAGE_4 = "land_clover_hills/the_hill_stands_up";

    public static final String DAILY_SWEEP = "dailies/daily_monster_sweep";
    public static final String DAILY_BIG_GAME = "dailies/daily_big_game";
    public static final Set<String> DAILY_REPORTABLE = Set.of(DAILY_SWEEP, DAILY_BIG_GAME);

    public static final String ROUTE_HORDE = "horde";
    public static final String ROUTE_SEAL = "seal";
    public static final Set<String> DRUM_ROUTES = Set.of(ROUTE_HORDE, ROUTE_SEAL);

    public record Link(String from, String to, String actionKey, String leadKey) {}

    /** Exactly the three directed links in Milestone A. Stage 1 starts at the NPC; stage 4 finishes at the NPC. */
    public static final List<Link> LINKS = List.of(
            new Link(STAGE_1, STAGE_2, "quest.arcaneguilds.flow.follow_trail", "quest.arcaneguilds.flow.lead_1"),
            new Link(STAGE_2, STAGE_3, "quest.arcaneguilds.flow.defend_hill", "quest.arcaneguilds.flow.lead_2"),
            new Link(STAGE_3, STAGE_4, "quest.arcaneguilds.flow.pursue_drummers", "quest.arcaneguilds.flow.lead_3"));

    private static final Map<String, Link> BY_FROM = Map.of(
            STAGE_1, LINKS.get(0),
            STAGE_2, LINKS.get(1),
            STAGE_3, LINKS.get(2));

    private static final Map<String, Link> BY_TO = Map.of(
            STAGE_2, LINKS.get(0),
            STAGE_3, LINKS.get(1),
            STAGE_4, LINKS.get(2));

    private static final Map<String, Integer> EXPECTED_TASKS = Map.of(
            STAGE_1, 3,
            STAGE_2, 4,
            STAGE_3, 2,
            STAGE_4, 3);

    public static final Set<String> REPORTABLE = BY_FROM.keySet();
    public static final Set<String> CONTINUABLE = BY_TO.keySet();

    /** True only when {@code q} matches its authored Greenhollow expedition layout and has no delivery tasks. */
    public static boolean validLayout(Quest q) {
        if (q == null || !CHAPTER.equals(q.chapter())) return false;
        Integer expected = EXPECTED_TASKS.get(q.id());
        if (expected == null || q.tasks().size() != expected) return false;
        if (q.tasks().isEmpty() || q.tasks().get(0).type() != TaskType.FIND) return false;
        return q.tasks().stream().noneMatch(t -> t.type() == TaskType.COLLECT);
    }

    /** True only when {@code q} matches one of the two explicitly allowed daily combat hunts (Milestone B). */
    public static boolean validDailyLayout(Quest q) {
        if (q == null || !DAILY_CHAPTER.equals(q.chapter())) return false;
        if (q.tasks().stream().anyMatch(t -> t.type() == TaskType.COLLECT)) return false;
        if (DAILY_SWEEP.equals(q.id())) {
            return q.tasks().size() == 1
                    && q.tasks().get(0).type() == TaskType.KILL
                    && "any".equals(q.tasks().get(0).target())
                    && q.tasks().get(0).need() == 10;
        }
        if (DAILY_BIG_GAME.equals(q.id())) {
            return q.tasks().size() == 2
                    && q.tasks().get(0).type() == TaskType.DEFEAT
                    && q.tasks().get(0).need() == 4
                    && q.tasks().get(1).type() == TaskType.DEFEAT
                    && q.tasks().get(1).role() == Role.MINIBOSS
                    && q.tasks().get(1).need() == 1;
        }
        return false;
    }

    /**
     * True when a quest ends where its last step is done, and its giver speaks by Lacrima call (Evan, Jan 1 2027: too much
     * moving back and forth). Whoever asks for things wants them brought, a new person wants to be met, requests go back
     * to a board, lessons to their teacher, and the Greenhollow expedition and two daily hunts have their own reports.
     */
    public static boolean endsInField(QuestCatalog catalog, Quest q) {
        if (q == null || q.turnIn().isBlank() || !q.turnIn().equals(q.giver())) return false;
        if (q.tasks().stream().anyMatch(t -> t.type() == TaskType.COLLECT)) return false;
        var c = catalog.chapter(q.chapter());
        return c != null && c.kind() != QuestCatalog.Kind.TUTORIAL && !CHAPTER.equals(c.id()) && !isDailyReportable(q)
                && !QuestGen.CHAPTER.equals(c.id()) && !QuestGen.CLERK.equals(q.turnIn());
    }

    /** The quest that goes on where {@code q} ends, or null: the first in its story that waited for it and is open now. */
    static Quest next(QuestCatalog catalog, CompoundTag log, Quest q) {
        var c = catalog.chapter(q.chapter());
        if (c == null || CHAPTER.equals(c.id()) || c.kind() != QuestCatalog.Kind.STORY && c.kind() != QuestCatalog.Kind.SIDE) return null;
        for (var n : catalog.quests(c)) {
            var giver = catalog.npcs().get(n.giver());
            if (n.requires().contains(q.id()) && giver != null && !giver.hidden() && !Quests.everDone(log, n.id())
                    && Quests.available(log, catalog, n)) return n;
        }
        return null;
    }

    public static boolean isDailyReportable(Quest q) {
        return q != null && DAILY_REPORTABLE.contains(q.id()) && validDailyLayout(q);
    }

    public static boolean allowsRouteChoice(Quest q) {
        return q != null && STAGE_3.equals(q.id()) && validLayout(q);
    }

    public static boolean isValidRoute(String route) {
        return route != null && DRUM_ROUTES.contains(route);
    }

    /** True when this quest may be completed via {@code quest_report} in the field. Stage 4 is always false. */
    public static boolean allowsFieldReport(Quest q) {
        return (validLayout(q) && BY_FROM.containsKey(q.id())) || isDailyReportable(q);
    }

    /** True when this quest may be started via {@code quest_continue} in the field. Stage 1 is always false. */
    public static boolean allowsFieldStart(Quest q) {
        return validLayout(q) && BY_TO.containsKey(q.id());
    }

    public static Link after(String questId) {
        return questId == null ? null : BY_FROM.get(questId);
    }

    public static Link before(String questId) {
        return questId == null ? null : BY_TO.get(questId);
    }

    /** Derived per book node: active, explicitly allowed, no deliveries, all tasks done, and not yet paid in period. */
    public static boolean canReportNow(QuestCatalog catalog, CompoundTag log, Quest q) {
        if (!allowsFieldReport(q) || catalog == null || log == null) return false;
        var active = log.getCompound("active");
        if (!active.contains(q.id()) || Quests.isDone(log, catalog, q)) return false;
        return Quests.current(q, active.getIntArray(q.id())) < 0;
    }

    /** Derived per book node: explicitly allowed, predecessor done, requires link intact, available, visible. */
    public static boolean canStartNow(QuestCatalog catalog, CompoundTag log, Quest q) {
        if (!allowsFieldStart(q) || catalog == null || log == null) return false;
        Link link = BY_TO.get(q.id());
        if (link == null || !q.requires().contains(link.from())) return false;
        Quest prev = catalog.quest(link.from());
        if (!allowsFieldReport(prev)) return false;
        if (!Quests.everDone(log, link.from())) return false;
        if (!Quests.available(log, catalog, q)) return false;
        var giver = catalog.npcs().get(q.giver());
        return giver == null || !giver.hidden();
    }

    public static String actionKey(QuestCatalog catalog, CompoundTag log, Quest q) {
        if (canReportNow(catalog, log, q)) return "quest.arcaneguilds.flow.report_here";
        if (canStartNow(catalog, log, q)) {
            Link link = BY_TO.get(q.id());
            return link == null ? "" : link.actionKey();
        }
        return "";
    }

    public static String leadKey(QuestCatalog catalog, CompoundTag log, Quest q) {
        if (!canStartNow(catalog, log, q)) return "";
        Link link = BY_TO.get(q.id());
        return link == null ? "" : link.leadKey();
    }
}
