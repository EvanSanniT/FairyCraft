package com.arcaneguilds.magic.progress;

import com.google.gson.JsonObject;

/**
 * Reloadable stat-scaling parameters loaded from {@code data/<ns>/magic/stats.json}. Pure Java so
 * JUnit tests execute cleanly without booting Minecraft.
 */
public record StatsConfig(
        int pointsPerLevel,
        int manualPrestige,
        double strengthPerPoint,
        double healthPerPoint,
        double healthTotalCap,
        double defensePerPoint,
        int defenseSoftCapPoints,
        double defenseMaxReduction,
        int ethernanoPerPoint,
        int ethernanoTotalCap,
        double magicPowerPerPoint,
        double focusRegenPerPoint,
        double focusWindupPerPoint,
        double focusWindupMaxReduction,
        double speedPerPoint,
        double speedMaxBonus,
        double focusSpellPerPoint,
        double strengthSpellPerPoint,
        double ethernanoHealthPerPoint,
        double speedHealthPerPoint) {

    /**
     * Step 2.17 (Evan, Dec 10: stats must be felt, and grow steeper): 4 points a level at rank D, 2 more
     * per rank (S = 12), 80 school-weighted points at Level 1 ({@link Stats#BASE_POINTS}), and bigger
     * effects per point with the caps raised to match.
     */
    public static final StatsConfig DEFAULT = new StatsConfig(
            4, 3,
            0.008,
            2.0, 600.0,
            0.004, 100, 0.65,
            2, 600,
            0.006,
            0.015, 0.004, 0.30,
            0.003, 0.40,
            // Evan, Dec 22: from Prestige III (manual_prestige) every stat also helps you hit or last, see Stats.
            0.003, 0.003, 1.0, 1.0);

    public StatsConfig {
        pointsPerLevel = Math.clamp(pointsPerLevel, 0, 100);
        manualPrestige = Math.clamp(manualPrestige, 0, 20);
        strengthPerPoint = Math.max(0.0, strengthPerPoint);
        healthPerPoint = Math.max(0.0, healthPerPoint);
        healthTotalCap = Math.clamp(healthTotalCap, 20.0, 1024.0);
        defensePerPoint = Math.max(0.0, defensePerPoint);
        defenseSoftCapPoints = Math.max(1, defenseSoftCapPoints);
        defenseMaxReduction = Math.clamp(defenseMaxReduction, 0.0, 0.95);
        ethernanoPerPoint = Math.max(0, ethernanoPerPoint);
        ethernanoTotalCap = Math.clamp(ethernanoTotalCap, 1, 10000);
        magicPowerPerPoint = Math.max(0.0, magicPowerPerPoint);
        focusRegenPerPoint = Math.max(0.0, focusRegenPerPoint);
        focusWindupPerPoint = Math.max(0.0, focusWindupPerPoint);
        focusWindupMaxReduction = Math.clamp(focusWindupMaxReduction, 0.0, 0.9);
        speedPerPoint = Math.max(0.0, speedPerPoint);
        speedMaxBonus = Math.clamp(speedMaxBonus, 0.0, 2.0);
        focusSpellPerPoint = Math.max(0.0, focusSpellPerPoint);
        strengthSpellPerPoint = Math.max(0.0, strengthSpellPerPoint);
        ethernanoHealthPerPoint = Math.max(0.0, ethernanoHealthPerPoint);
        speedHealthPerPoint = Math.max(0.0, speedHealthPerPoint);
    }

    public static StatsConfig parse(JsonObject json) {
        if (json == null) return DEFAULT;
        return new StatsConfig(
                numInt(json, "points_per_level", DEFAULT.pointsPerLevel),
                numInt(json, "manual_prestige", DEFAULT.manualPrestige),
                numDouble(json, "strength_per_point", DEFAULT.strengthPerPoint),
                numDouble(json, "health_per_point", DEFAULT.healthPerPoint),
                numDouble(json, "health_total_cap", DEFAULT.healthTotalCap),
                numDouble(json, "defense_per_point", DEFAULT.defensePerPoint),
                numInt(json, "defense_soft_cap_points", DEFAULT.defenseSoftCapPoints),
                numDouble(json, "defense_max_reduction", DEFAULT.defenseMaxReduction),
                numInt(json, "ethernano_per_point", DEFAULT.ethernanoPerPoint),
                numInt(json, "ethernano_total_cap", DEFAULT.ethernanoTotalCap),
                numDouble(json, "magic_power_per_point", DEFAULT.magicPowerPerPoint),
                numDouble(json, "focus_regen_per_point", DEFAULT.focusRegenPerPoint),
                numDouble(json, "focus_windup_per_point", DEFAULT.focusWindupPerPoint),
                numDouble(json, "focus_windup_max_reduction", DEFAULT.focusWindupMaxReduction),
                numDouble(json, "speed_per_point", DEFAULT.speedPerPoint),
                numDouble(json, "speed_max_bonus", DEFAULT.speedMaxBonus),
                numDouble(json, "focus_spell_per_point", DEFAULT.focusSpellPerPoint),
                numDouble(json, "strength_spell_per_point", DEFAULT.strengthSpellPerPoint),
                numDouble(json, "ethernano_health_per_point", DEFAULT.ethernanoHealthPerPoint),
                numDouble(json, "speed_health_per_point", DEFAULT.speedHealthPerPoint));
    }

    private static int numInt(JsonObject o, String k, int def) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsInt() : def;
    }

    private static double numDouble(JsonObject o, String k, double def) {
        if (!o.has(k) || !o.get(k).isJsonPrimitive()) return def;
        double v = o.get(k).getAsDouble();
        return Double.isFinite(v) ? v : def;
    }
}
