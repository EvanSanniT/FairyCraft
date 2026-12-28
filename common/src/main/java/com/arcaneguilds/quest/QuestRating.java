package com.arcaneguilds.quest;

import com.arcaneguilds.magic.kit.PowerConfig;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.ProgressionConfig;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.magic.progress.StatsConfig;
import com.arcaneguilds.magic.progress.XpCurve;

/**
 * Step 4.3: the numbers behind quests (plan sections 2 and 2b). Pure math, so JUnit can play the story through.
 *
 * <ul><li><b>Power rating</b> = prestige x 100 + level: Prestige V level 100 is 600.</li>
 * <li><b>XP budget</b> of a story chapter = the XP between its rating and the next chapter's. Story quests give
 * {@link #STORY_SHARE} of it, split by how hard each quest is ({@link QuestPay}); other quests and mobs make up the rest.</li>
 * <li><b>Quest foes</b> scale with the rating: health with what a mage of that rating deals, damage with what one can
 * take. Mini-bosses are 5% over, bosses 10% over.</li></ul>
 * Shares, the start margin and the fall-off are Claude's numbers (plan section 2b), checked by {@code QuestPaceTest}.
 */
public final class QuestRating {
    private QuestRating() {}

    public static final int MAX = 600;
    /** Story quests give 55% of a chapter's XP budget (other quests ~35%, mobs ~10%). */
    public static final double STORY_SHARE = .55;
    /** A quest can be started up to 10% under its rating; below that the giver warns first. */
    public static final double START_MARGIN = .10;
    /** An other quest with no XP of its own gives this many levels' worth of XP at its rating per {@link QuestPay#effort}. */
    public static final double OTHER_LEVELS_PER_EFFORT = .125;
    /** Repeatable quests well under your rating fall off: full XP up to this far over, then down to {@link #FLOOR}. */
    public static final int FALL_START = 10, FALL_END = 60;
    public static final double FLOOR = .10;

    public static int of(int prestige, int level) {
        return Math.max(0, prestige) * 100 + Math.max(1, level);
    }

    public static int prestige(int rating) {
        return Math.clamp((Math.max(1, rating) - 1) / 100, 0, 5);
    }

    public static int level(int rating) {
        return Math.clamp(Math.max(1, rating) - prestige(rating) * 100, 1, 100);
    }

    /** Cumulative XP from Prestige 0 level 1 to {@code rating}, across prestige runs. */
    public static long totalXp(int rating) {
        int p = prestige(rating);
        long sum = 0;
        for (int i = 0; i < p; i++) sum += XpCurve.xpForLevel(100, i, ProgressionConfig.DEFAULT);
        return sum + XpCurve.xpForLevel(level(rating), p, ProgressionConfig.DEFAULT);
    }

    /** What a quest pays, in Jewels: 100 J is worth 1 US dollar, so 200 to 500 dollars (Brad, Dec 21 2026). */
    public static final int PAY_MIN = 20_000, PAY_MAX = 50_000;

    /** The pay of a world event at {@code rating}: 24,000 J for a new mage, 44,000 J at the top. */
    public static int pay(int rating) {
        return 24_000 + 500 * Math.round(40f * Math.clamp(rating, 0, MAX) / MAX);
    }

    /** XP between two ratings (0 if {@code to <= from}). */
    public static long between(int from, int to) {
        return to <= from ? 0 : totalXp(to) - totalXp(from);
    }

    /**
     * Plan section 3: the rating each story chapter opens at, by story order (1 Mt. Hakobe ... 15 Tartaros). Placed by
     * play time, not level (about 140 hours for Part 1). A chapter not written yet still has its place here, so the
     * chapter before it knows its XP budget.
     */
    public static final int[] ARCS = {1, 15, 30, 43, 58, 67, 75, 88, 125, 193, 279, 354, 394, 473, 529};

    /** The rating after story chapter {@code c}: the next written chapter's, else the plan's next arc, else {@link #MAX}. */
    public static int nextStoryRating(QuestCatalog catalog, QuestCatalog.Chapter c) {
        if (c.budgetTo() > 0) return Math.max(c.budgetTo(), c.rating());
        int next = c.order() >= 1 && c.order() < ARCS.length ? ARCS[c.order()] : MAX;
        for (var s : catalog.story()) if (s.order() > c.order()) { next = Math.min(next, s.rating()); break; }
        return Math.max(next, c.rating());
    }

    /** XP a quest gives when finished at its own rating (before fall-off). */
    public static long xp(QuestCatalog catalog, QuestCatalog.Quest q) {
        if (q.reward().xp() >= 0) return q.reward().xp();
        var c = catalog.chapter(q.chapter());
        if (c != null && c.kind() == QuestCatalog.Kind.STORY) {
            long budget = between(c.rating(), nextStoryRating(catalog, c));
            double all = 0;
            for (var other : catalog.quests(c)) all += QuestPay.effort(other);
            return Math.round(budget * STORY_SHARE * QuestPay.effort(q) / Math.max(1, all));
        }
        return Math.round(between(q.rating(), Math.min(MAX, q.rating() + 1)) * OTHER_LEVELS_PER_EFFORT * QuestPay.effort(q));
    }

    /** Each clear after the first pays half the XP of the one before, down to this floor; items only come once. */
    public static final double REPEAT_FLOOR = 0.1;

    /** XP multiplier for the clear after {@code runs} earlier clears of the same quest (Evan, Dec 19 2026). */
    public static double repeatShare(int runs) {
        return runs <= 0 ? 1 : Math.max(REPEAT_FLOOR, Math.pow(0.5, runs));
    }

    /** XP multiplier for a repeatable quest done at {@code player} rating (story quests are done once). */
    public static double falloff(int player, int quest) {
        int over = player - quest;
        if (over <= FALL_START) return 1;
        if (over >= FALL_END) return FLOOR;
        return 1 - (1 - FLOOR) * (over - FALL_START) / (double) (FALL_END - FALL_START);
    }

    /**
     * Repeatable chores (the job board and the dailies) come back every day, so they pay this share of their listed
     * Jewel. Weeklies pay in full. Content review, Dec 28 2026: before this the job board alone paid about 398,000 J a
     * day, more in nine days than the whole story.
     */
    public static final double CHORE_JEWEL_SHARE = .5;
    public static final java.util.Set<String> CHORES = java.util.Set.of("job_board", "dailies");

    /**
     * Jewel paid for one clear of a repeatable quest: the chore share, then the same fall-off as its XP, so a mage far
     * over the quest's rating no longer earns full pay for an easy job. Rounded to 100 J.
     */
    public static int repeatJewel(int listed, String chapter, int player, int quest) {
        double share = CHORES.contains(chapter) ? CHORE_JEWEL_SHARE : 1;
        return (int) Math.round(Math.max(0, listed) * share * falloff(player, quest) / 100.0) * 100;
    }

    /**
     * Catch-up XP multiplier for non-story jobs while the player is below their next story chapter's rating
     * (plan section 2b: up to 2x XP until reaching it).
     */
    public static double catchUp(int player, int targetRating) {
        int behind = targetRating - player;
        if (behind <= 0) return 1;
        return Math.min(2.0, 1.0 + behind / 15.0);
    }

    /** True when the giver should warn before starting: the player is more than 10% under the quest's rating. */
    public static boolean underRated(int player, int quest) {
        return player < quest * (1 - START_MARGIN);
    }

    // ------------------------------------------------------------------ quest foes

    /** What a mage of this rating deals, relative to Prestige 0 level 1 (every stat's share of spell damage, prestige bonus). */
    public static double offense(int rating) {
        var pts = Stats.allocateFor(level(rating), (com.arcaneguilds.magic.School) null, StatsConfig.DEFAULT);
        return com.arcaneguilds.magic.progress.StatPower.spell(s -> pts.getOrDefault(s, 0), 0, null, StatsConfig.DEFAULT)
                * MageRank.prestigeDamage(prestige(rating));
    }

    /** What a mage of this rating can take: max health through Defense. */
    public static double toughness(int rating) {
        var pts = Stats.allocateFor(level(rating), (com.arcaneguilds.magic.School) null, StatsConfig.DEFAULT);
        double hp = Stats.maxHealth(s -> pts.getOrDefault(s, 0), prestige(rating), PowerConfig.DEFAULT, StatsConfig.DEFAULT);
        double reduction = Stats.defenseReduction(pts.getOrDefault(Stat.DEFENSE, 0), StatsConfig.DEFAULT);
        return hp / Math.max(.05, 1 - reduction);
    }

    /**
     * The rating the foes of a quest fight at. A mage who prestiged is back at level 1, and weaker for a while than the
     * quests they had reached before: those come down to the mage's own strength, so nobody is locked out by a prestige.
     */
    public static int foes(int player, int quest) {
        return player > quest && offense(player) * toughness(player) < offense(quest) * toughness(quest) ? player : quest;
    }

    /** Health multiplier for a quest foe at {@code rating} in {@code role}. */
    public static double health(int rating, QuestCatalog.Role role) {
        return offense(rating) / offense(1) * role.over;
    }

    /** Damage multiplier for a quest foe at {@code rating} in {@code role}. */
    public static double damage(int rating, QuestCatalog.Role role) {
        return toughness(rating) / toughness(1) * role.over;
    }
}
