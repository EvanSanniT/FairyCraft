package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.TaskType;

import java.util.List;

/**
 * Step 4.14: weekly themes and seasons as pure rules. A week runs Monday to Sunday UTC and has one theme, the same for
 * everyone; a season is four weeks, then the next one starts. Numbers are Claude's; names are in NAMES-4.14.md.
 */
public final class SeasonRules {
    private SeasonRules() {}

    public static final int WEEKS = 4;
    /** Season 1 starts in this week (Monday, 28 December 2026). */
    public static final long FIRST_WEEK = 2974;

    public static final List<String> SEASONS = List.of("Season of the Harvest Festival", "Season of the Dragon King Festival",
            "Season of Falling Stars", "Season of the Eternal Flame");
    public static final List<String> TIERS = List.of("Spark", "Flame", "Blaze", "Inferno", "Legend");
    /** Season Marks each tier asks for. About 11 marks a day over the four weeks reaches Legend. */
    private static final int[] MARKS = {20, 60, 120, 200, 300};

    /** What a theme pays on top, on quests that refresh (contracts, job board, dailies, weeklies). Never on story quests. */
    public static final double THEME_JEWEL = 1.5, THEME_XP = 1.25;
    public static final int STORY_MARKS = 4, REPEAT_MARKS = 5, THEME_MARKS = 3, EVENT_MARKS = 6, CUP_ENTRY_MARKS = 10,
            CUP_WIN_MARKS = 40;

    public enum Theme {
        HUNTER("Hunter's Week", "hunting quests pay more"),
        COURIER("Courier's Week", "gathering and delivery quests pay more"),
        DUELIST("Duelist's Week", "quests against rogue mages and bosses pay more"),
        RUNE_KNIGHT("Rune Knight Week", "defence and dungeon quests pay more"),
        WORLD_IN_PERIL("World in Peril Week", "world events come twice as often"),
        SPELLCASTER("Spellcaster's Week", "quests that ask you to land spells pay more");

        public final String title, news;

        Theme(String title, String news) {
            this.title = title;
            this.news = news;
        }

        /** Whether a quest belongs to this theme, by what its tasks ask. */
        public boolean covers(QuestCatalog.Quest q) {
            return q.tasks().stream().anyMatch(t -> switch (this) {
                case HUNTER -> t.type() == TaskType.KILL;
                case COURIER -> t.type() == TaskType.COLLECT;
                case DUELIST -> t.type() == TaskType.DEFEAT && t.role() != Role.MINION;
                case RUNE_KNIGHT -> t.type() == TaskType.DEFEAT && t.role() == Role.MINION;
                case WORLD_IN_PERIL -> false;
                case SPELLCASTER -> t.type() == TaskType.HIT;
            });
        }
    }

    public static Theme theme(long week) {
        return Theme.values()[(int) Math.floorMod(week, (long) Theme.values().length)];
    }

    /** The season a week is in; 1 is the first, and the weeks before it are season 0 or less. */
    public static int season(long week) {
        return (int) Math.floorDiv(week - FIRST_WEEK, (long) WEEKS) + 1;
    }

    public static String seasonName(int season) {
        return SEASONS.get(Math.floorMod(season - 1, SEASONS.size()));
    }

    /** Whole days left in the season, today included. {@code day} is the UTC epoch day; day 0 was a Thursday. */
    public static int daysLeft(long day) {
        long week = com.arcaneguilds.core.launch.LaunchRules.week(day);
        long endWeek = FIRST_WEEK + (long) season(week) * WEEKS;
        return (int) (endWeek * 7 - 3 - day);
    }

    /** How many tiers {@code marks} has reached (0 to 5). */
    public static int tier(int marks) {
        int n = 0;
        while (n < MARKS.length && marks >= MARKS[n]) n++;
        return n;
    }

    /** Marks the next tier needs, or -1 at the top. */
    public static int nextAt(int marks) {
        int n = tier(marks);
        return n >= MARKS.length ? -1 : MARKS[n];
    }

    /** Marks for finishing a quest: a story or side quest pays only once; refreshing ones each reset, unless far too easy. */
    public static int marksFor(boolean refreshes, boolean first, int size, double falloff, boolean themed) {
        if (refreshes) return falloff < .5 ? 0 : REPEAT_MARKS + (themed ? THEME_MARKS : 0);
        return first ? STORY_MARKS * Math.max(1, size) : 0;
    }
}
