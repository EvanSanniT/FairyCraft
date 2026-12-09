package com.arcaneguilds.magic.progress;

import com.google.gson.JsonObject;

/**
 * Reloadable XP and progression tuning loaded from {@code data/<ns>/magic/progression.json}. Pure
 * Java record so JUnit tests execute cleanly without booting Minecraft.
 */
public record ProgressionConfig(
        int maxLevel,
        int prestigeMax,
        double prestigeStep,
        double xpDivisor,
        int mobHitXp,
        int mobHitMaxTargets,
        int mobKillPer20Hp,
        int mobKillMin,
        int mobKillMax,
        int bossKillXp,
        int pvpHitXp,
        int pvpHitCooldownTicks,
        int clashWinXp,
        int clashWinMaxPerMin,
        int clashWinWindowTicks,
        int breakFreeXp,
        int guildJobXp,
        int dummyHitXp,
        int dummyDailyCap) {

    public static final ProgressionConfig DEFAULT = new ProgressionConfig(
            100, 5, 0.2, 20.0,
            4, 3,
            10, 5, 60,
            200,
            6, 1200,
            15, 10, 1200,
            10,
            300,
            2, 400);

    public ProgressionConfig {
        maxLevel = Math.clamp(maxLevel, 2, 1000);
        prestigeMax = Math.clamp(prestigeMax, 0, 20);
        prestigeStep = Math.max(0.0, prestigeStep);
        xpDivisor = Math.max(1.0, xpDivisor);
        mobHitXp = Math.max(0, mobHitXp);
        mobHitMaxTargets = Math.max(1, mobHitMaxTargets);
        mobKillPer20Hp = Math.max(0, mobKillPer20Hp);
        mobKillMin = Math.max(0, mobKillMin);
        mobKillMax = Math.max(mobKillMin, mobKillMax);
        bossKillXp = Math.max(0, bossKillXp);
        pvpHitXp = Math.max(0, pvpHitXp);
        pvpHitCooldownTicks = Math.max(0, pvpHitCooldownTicks);
        clashWinXp = Math.max(0, clashWinXp);
        clashWinMaxPerMin = Math.max(0, clashWinMaxPerMin);
        clashWinWindowTicks = Math.max(1, clashWinWindowTicks);
        breakFreeXp = Math.max(0, breakFreeXp);
        guildJobXp = Math.max(0, guildJobXp);
        dummyHitXp = Math.max(0, dummyHitXp);
        dummyDailyCap = Math.max(0, dummyDailyCap);
    }

    public static ProgressionConfig parse(JsonObject json) {
        if (json == null) return DEFAULT;
        return new ProgressionConfig(
                numInt(json, "max_level", DEFAULT.maxLevel),
                numInt(json, "prestige_max", DEFAULT.prestigeMax),
                numDouble(json, "prestige_step", DEFAULT.prestigeStep),
                numDouble(json, "xp_divisor", DEFAULT.xpDivisor),
                numInt(json, "mob_hit_xp", DEFAULT.mobHitXp),
                numInt(json, "mob_hit_max_targets", DEFAULT.mobHitMaxTargets),
                numInt(json, "mob_kill_per_20hp", DEFAULT.mobKillPer20Hp),
                numInt(json, "mob_kill_min", DEFAULT.mobKillMin),
                numInt(json, "mob_kill_max", DEFAULT.mobKillMax),
                numInt(json, "boss_kill_xp", DEFAULT.bossKillXp),
                numInt(json, "pvp_hit_xp", DEFAULT.pvpHitXp),
                numInt(json, "pvp_hit_cooldown_ticks", DEFAULT.pvpHitCooldownTicks),
                numInt(json, "clash_win_xp", DEFAULT.clashWinXp),
                numInt(json, "clash_win_max_per_min", DEFAULT.clashWinMaxPerMin),
                numInt(json, "clash_win_window_ticks", DEFAULT.clashWinWindowTicks),
                numInt(json, "break_free_xp", DEFAULT.breakFreeXp),
                numInt(json, "guild_job_xp", DEFAULT.guildJobXp),
                numInt(json, "dummy_hit_xp", DEFAULT.dummyHitXp),
                numInt(json, "dummy_daily_cap", DEFAULT.dummyDailyCap));
    }

    private static int numInt(JsonObject o, String k, int def) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsInt() : def;
    }

    private static double numDouble(JsonObject o, String k, double def) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsDouble() : def;
    }
}
