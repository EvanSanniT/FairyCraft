package com.arcaneguilds.magic.progress;

import com.google.gson.JsonObject;

import java.util.Arrays;

/**
 * Per-school growth weights across the seven {@link Stat}s. Stored in school JSON under
 * {@code "stat_weights"} and normalized defensively when allocating points.
 */
public final class StatWeights {
    private static final int COUNT = Stat.values().length;
    public static final StatWeights BALANCED = new StatWeights(
            new double[] {0.14, 0.14, 0.14, 0.15, 0.15, 0.14, 0.14});

    private final double[] values;

    public StatWeights(double[] raw) {
        if (raw == null || raw.length != COUNT) throw new IllegalArgumentException("stat_weights must have 7 entries");
        this.values = new double[COUNT];
        for (int i = 0; i < COUNT; i++) {
            double v = raw[i];
            if (!Double.isFinite(v) || v < 0.0) throw new IllegalArgumentException("stat weight must be >= 0");
            this.values[i] = v;
        }
    }

    public static StatWeights parse(JsonObject obj) {
        if (obj == null) return BALANCED;
        double[] raw = new double[COUNT];
        Stat[] all = Stat.values();
        for (int i = 0; i < COUNT; i++) {
            String key = all[i].id;
            if (!obj.has(key) || !obj.get(key).isJsonPrimitive()) {
                throw new IllegalArgumentException("missing stat_weights." + key);
            }
            raw[i] = obj.get(key).getAsDouble();
        }
        return new StatWeights(raw);
    }

    public double get(Stat stat) {
        return values[stat.ordinal()];
    }

    public double sum() {
        double total = 0.0;
        for (double v : values) total += v;
        return total;
    }

    public double max() {
        double best = 0.0;
        for (double v : values) best = Math.max(best, v);
        return best;
    }

    /** Normalized weights summing to 1.0 for allocation (falls back to equal weights if zero). */
    public double[] normalized() {
        double s = sum();
        double[] out = new double[COUNT];
        if (s <= 1e-9) {
            Arrays.fill(out, 1.0 / COUNT);
            return out;
        }
        for (int i = 0; i < COUNT; i++) out[i] = values[i] / s;
        return out;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof StatWeights other && Arrays.equals(values, other.values);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(values);
    }
}
