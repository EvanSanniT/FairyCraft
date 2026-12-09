package com.arcaneguilds.magic.kit;

import com.google.gson.JsonObject;

/**
 * Reloadable power-scale tuning loaded from {@code data/<ns>/magic/power.json}. Pure Java data so
 * unit tests run without booting Minecraft.
 */
public record PowerConfig(
        double mageMaxHealth,
        double monsterBonus,
        double mobDamageTaken,
        double fistBonusVsPlayers,
        double fistMonsterBonus,
        int maxMana,
        int displayScale) {

    /**
     * Step 2.8 (Evan, Dec 9: "inflate all the stats"): every number a player reads (health, Mana, damage,
     * costs, stats) is shown times this. The math underneath keeps the small numbers, because Minecraft
     * caps health at 1024.
     */
    public static final int DEFAULT_DISPLAY_SCALE = 10;

    public static final PowerConfig DEFAULT = new PowerConfig(100.0, 10.0, 0.5, 4.0, 4.0, 100, DEFAULT_DISPLAY_SCALE);

    public PowerConfig(double mageMaxHealth, double monsterBonus, double mobDamageTaken, double fistBonusVsPlayers,
                       double fistMonsterBonus, int maxMana) {
        this(mageMaxHealth, monsterBonus, mobDamageTaken, fistBonusVsPlayers, fistMonsterBonus, maxMana,
                DEFAULT_DISPLAY_SCALE);
    }

    public PowerConfig {
        mageMaxHealth = Math.clamp(mageMaxHealth, 1.0, 1024.0);
        monsterBonus = Math.max(1.0, monsterBonus);
        mobDamageTaken = Math.clamp(mobDamageTaken, 0.05, 2.0);
        fistBonusVsPlayers = Math.max(0.0, fistBonusVsPlayers);
        fistMonsterBonus = Math.max(1.0, fistMonsterBonus);
        maxMana = Math.max(1, maxMana);
        displayScale = Math.clamp(displayScale, 1, 1000);
    }

    /** A game number as the player reads it: times {@link #displayScale()}, rounded. */
    public long shown(double raw) {
        return Math.round(raw * displayScale);
    }

    public static PowerConfig parse(JsonObject json) {
        if (json == null) return DEFAULT;
        return new PowerConfig(
                num(json, "mage_max_health", DEFAULT.mageMaxHealth),
                num(json, "monster_bonus", DEFAULT.monsterBonus),
                num(json, "mob_damage_taken", DEFAULT.mobDamageTaken),
                num(json, "fist_bonus_vs_players", DEFAULT.fistBonusVsPlayers),
                num(json, "fist_monster_bonus", DEFAULT.fistMonsterBonus),
                Math.max(1, (int) Math.round(num(json, "max_mana", DEFAULT.maxMana))),
                (int) Math.round(num(json, "display_scale", DEFAULT.displayScale)));
    }

    private static double num(JsonObject json, String key, double fallback) {
        if (!json.has(key) || !json.get(key).isJsonPrimitive()) return fallback;
        double v = json.get(key).getAsDouble();
        return Double.isFinite(v) ? v : fallback;
    }
}
