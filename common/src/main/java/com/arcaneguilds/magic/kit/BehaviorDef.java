package com.arcaneguilds.magic.kit;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Data-driven server behavior definition parsed from {@code "behavior": { "type": ..., ... }} in
 * move JSON. Numeric, boolean and string tuning parameters stay inside data rather than Java.
 */
public record BehaviorDef(String type, Map<String, Object> params) {
    public static final BehaviorDef NONE = new BehaviorDef("", Map.of());

    public BehaviorDef {
        type = type == null ? "" : type.trim();
        params = params == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(params));
    }

    public static BehaviorDef of(String type) {
        return new BehaviorDef(type, Map.of());
    }

    public static BehaviorDef of(String type, Map<String, Object> params) {
        return new BehaviorDef(type, params);
    }

    public boolean isPresent() {
        return !type.isEmpty();
    }

    public double num(String key, double fallback) {
        Object v = params.get(key);
        return v instanceof Number n ? n.doubleValue() : fallback;
    }

    public float flt(String key, float fallback) {
        return (float) num(key, fallback);
    }

    public int integer(String key, int fallback) {
        Object v = params.get(key);
        return v instanceof Number n ? (int) Math.round(n.doubleValue()) : fallback;
    }

    public boolean flag(String key, boolean fallback) {
        Object v = params.get(key);
        return v instanceof Boolean b ? b : fallback;
    }

    public String text(String key, String fallback) {
        Object v = params.get(key);
        return v instanceof String s ? s : fallback;
    }

    public static BehaviorDef parse(JsonObject o) {
        if (!o.has("behavior") || o.get("behavior").isJsonNull()) return NONE;
        if (!o.get("behavior").isJsonObject())
            throw new IllegalArgumentException("behavior must be an object");
        JsonObject b = o.getAsJsonObject("behavior");
        String type = b.has("type") && !b.get("type").isJsonNull() ? b.get("type").getAsString() : "";
        if (type.isBlank()) throw new IllegalArgumentException("missing behavior.type");
        Map<String, Object> params = new LinkedHashMap<>();
        for (var e : b.entrySet()) {
            if ("type".equals(e.getKey()) || e.getValue().isJsonNull()) continue;
            JsonElement val = e.getValue();
            if (!val.isJsonPrimitive())
                throw new IllegalArgumentException("behavior." + e.getKey() + " must be a primitive value");
            JsonPrimitive p = val.getAsJsonPrimitive();
            if (p.isBoolean()) params.put(e.getKey(), p.getAsBoolean());
            else if (p.isNumber()) params.put(e.getKey(), p.getAsDouble());
            else params.put(e.getKey(), p.getAsString());
        }
        return new BehaviorDef(type, params);
    }
}
