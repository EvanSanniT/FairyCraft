package com.arcaneguilds.world.edolas.lacrima;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * E2.3: how fast the Magic Reserves move, in percentage points, from
 * {@code data/arcaneguilds/edolas/reserves.json} so staff can tune them without a code change.
 */
public record ReserveRates(double chargeSpent, double engineShard, double xBall, double oreMined) {
    public static final ReserveRates DEFAULT = new ReserveRates(0.001, 0.004, 0.01, 0.002);

    /** Reads the rates; any missing or invalid value falls back to its default. Drains are stored as positive numbers. */
    public static ReserveRates parse(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            return new ReserveRates(
                    read(o, "drain_per_charge_spent", DEFAULT.chargeSpent),
                    read(o, "drain_per_engine_shard", DEFAULT.engineShard),
                    read(o, "drain_per_x_ball", DEFAULT.xBall),
                    read(o, "restore_per_ore_mined", DEFAULT.oreMined));
        } catch (RuntimeException e) {
            return DEFAULT;
        }
    }

    private static double read(JsonObject o, String key, double fallback) {
        if (!o.has(key) || !o.get(key).isJsonPrimitive() || !o.get(key).getAsJsonPrimitive().isNumber()) return fallback;
        double v = Math.abs(o.get(key).getAsDouble());
        return Double.isFinite(v) && v <= 100 ? v : fallback;
    }

    /** The reserves after a change, kept within 0–100%. */
    public static double apply(double percent, double delta) {
        double next = percent + delta;
        return Double.isNaN(next) ? percent : Math.max(0, Math.min(100, next));
    }
}
