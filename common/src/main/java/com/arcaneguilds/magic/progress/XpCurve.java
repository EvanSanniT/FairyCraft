package com.arcaneguilds.magic.progress;

/**
 * Pure XP curve math: total XP to reach level {@code L} is {@code L^3.5 / 63 * (1 + 0.2 * prestige)},
 * capped at level 100 per prestige run. Step 2.17 (Evan, Dec 10: "the curves for growth in the
 * stats and the levels are not steep enough") raised the exponent from 3 to 3.5: early levels cost
 * the same as before (Lv 10 = 50 XP), S rank about three times as much (Lv 100 = 158,730 XP).
 */
public final class XpCurve {
    private XpCurve() {}

    /** Step 2.17: the curve's power (was 3). */
    public static final double EXPONENT = 3.5;

    /** Total cumulative XP required to stand at {@code level} for the given {@code prestige}. */
    public static long xpForLevel(int level, int prestige, ProgressionConfig cfg) {
        ProgressionConfig c = cfg == null ? ProgressionConfig.DEFAULT : cfg;
        int lv = Math.clamp(level, 1, c.maxLevel());
        if (lv <= 1) return 0L;
        int p = Math.clamp(prestige, 0, c.prestigeMax());
        double raw = (Math.pow(lv, EXPONENT) / c.xpDivisor()) * (1.0 + c.prestigeStep() * p);
        return Math.max(lv - 1L, Math.round(raw));
    }

    public static long xpForLevel(int level, int prestige) {
        return xpForLevel(level, prestige, ProgressionConfig.DEFAULT);
    }

    /** Highest level {@code [1..maxLevel]} attained at cumulative {@code xp}. */
    public static int levelForXp(long xp, int prestige, ProgressionConfig cfg) {
        ProgressionConfig c = cfg == null ? ProgressionConfig.DEFAULT : cfg;
        long clamped = Math.max(0L, xp);
        int lo = 1, hi = c.maxLevel();
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (clamped >= xpForLevel(mid, prestige, c)) lo = mid;
            else hi = mid - 1;
        }
        return lo;
    }

    /** Fraction {@code [0..1]} toward the next level for the HUD XP bar; 1.0 at max level. */
    public static float progressFraction(long xp, int level, int prestige, ProgressionConfig cfg) {
        ProgressionConfig c = cfg == null ? ProgressionConfig.DEFAULT : cfg;
        int lv = Math.clamp(level, 1, c.maxLevel());
        if (lv >= c.maxLevel()) return 1.0f;
        long floorXp = xpForLevel(lv, prestige, c);
        long nextXp = xpForLevel(lv + 1, prestige, c);
        if (nextXp <= floorXp) return 1.0f;
        return Math.clamp((float) (xp - floorXp) / (float) (nextXp - floorXp), 0f, 1f);
    }

    /** Mob kill XP scaled by mob max health, clamped between config min and max. */
    public static int mobKillXp(double maxHealth, ProgressionConfig cfg) {
        ProgressionConfig c = cfg == null ? ProgressionConfig.DEFAULT : cfg;
        int scaled = (int) Math.round(c.mobKillPer20Hp() * (maxHealth / 20.0));
        return Math.clamp(scaled, c.mobKillMin(), c.mobKillMax());
    }
}
