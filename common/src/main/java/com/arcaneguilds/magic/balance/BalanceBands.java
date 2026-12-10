package com.arcaneguilds.magic.balance;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Tier medians and the permitted fractional deviation from each median. */
public record BalanceBands(double tolerance, Map<String, Double> medians, Set<String> ignore) {
    public static final String RESOURCE = "data/arcaneguilds/magic/balance.json";
    public static final BalanceBands DEFAULT = new BalanceBands(0.15, Map.of(),
            Set.of("arcaneguilds:homing_shot", "arcaneguilds:direct_line"));

    public BalanceBands {
        if (!Double.isFinite(tolerance) || tolerance < 0 || tolerance >= 1) {
            throw new IllegalArgumentException("Balance tolerance must be in [0, 1)");
        }
        medians.forEach((tier, mid) -> {
            if (!Double.isFinite(mid) || mid <= 0) {
                throw new IllegalArgumentException("Balance median must be finite and positive for " + tier);
            }
        });
        medians = Map.copyOf(medians);
        ignore = Set.copyOf(ignore);
    }

    public static BalanceBands parse(JsonObject root) {
        Map<String, Double> medians = new TreeMap<>();
        root.getAsJsonObject("bands").entrySet().forEach(e ->
                medians.put(e.getKey(), e.getValue().getAsJsonObject().get("mid").getAsDouble()));
        Set<String> ignore = new TreeSet<>();
        root.getAsJsonArray("ignore").forEach(e -> ignore.add(e.getAsString()));
        return new BalanceBands(root.get("tolerance").getAsDouble(), medians, ignore);
    }

    public static BalanceBands bundled() throws IOException {
        try (var in = BalanceBands.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in == null) throw new IOException("Missing " + RESOURCE);
            try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return parse(JsonParser.parseReader(reader).getAsJsonObject());
            }
        }
    }

    public JsonObject json() {
        var root = new JsonObject();
        root.addProperty("tolerance", tolerance);
        var bands = new JsonObject();
        new TreeMap<>(medians).forEach((tier, mid) -> {
            var band = new JsonObject();
            band.addProperty("mid", mid);
            bands.add(tier, band);
        });
        root.add("bands", bands);
        var excluded = new JsonArray();
        ignore.stream().sorted().forEach(excluded::add);
        root.add("ignore", excluded);
        return root;
    }

    /** Band keys are {@code <tier>.<kind>}, e.g. {@code starter.attack}; {@code any.<kind>} is the fallback. */
    public static String key(String tier, String kind) {
        return tier + "." + kind;
    }

    public Band band(String key) {
        Double mid = medians.get(key);
        return mid == null ? null : new Band(mid, mid * (1 - tolerance), mid * (1 + tolerance));
    }

    /**
     * The tier's own band for this kind; a Lost Magic tier ({@code lost_starter}) without its own band uses the
     * normal tier's band ({@code starter}), so Lost moves are as strong as everyone else's; otherwise the
     * kind-wide {@code any.<kind>} band.
     */
    public Band band(String tier, String kind) {
        Band own = band(key(tier, kind));
        if (own != null) return own;
        if (tier.startsWith("lost_")) {
            Band normal = band(key(tier.substring("lost_".length()), kind));
            if (normal != null) return normal;
        }
        return band(key("any", kind));
    }

    /** Signed percent from the midpoint (e.g. +5 means 5% above), or NaN for an uncalibrated tier. */
    public double percentOff(double score, String key) {
        Band band = band(key);
        return band == null ? Double.NaN : band.percentOff(score);
    }

    public record Band(double mid, double lo, double hi) {
        public double percentOff(double score) {
            return (score - mid) / mid * 100;
        }

        public boolean contains(double score) {
            return score >= lo && score <= hi;
        }
    }
}
