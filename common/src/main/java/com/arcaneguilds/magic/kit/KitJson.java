package com.arcaneguilds.magic.kit;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Reads move and school JSON. Throws {@link IllegalArgumentException} with a readable reason on bad data. */
public final class KitJson {
    private KitJson() {}

    public static MoveDef move(String id, JsonObject o) {
        JsonObject cast = o.has("cast") && o.get("cast").isJsonObject() ? o.getAsJsonObject("cast") : new JsonObject();
        return new MoveDef(
                id,
                text(o, "school", null),
                integer(o, "slot", 0),
                enumOf(MoveRole.class, text(o, "role", null), "role"),
                enumOf(MoveShape.class, text(o, "shape", null), "shape"),
                "charge".equals(text(cast, "type", "instant")),
                integer(cast, "windup_ticks", 0),
                integer(o, "cost", 0),
                integer(o, "cooldown_ticks", 0),
                number(o, "damage", 0),
                number(o, "range", 0),
                number(o, "radius", 0),
                integer(o, "max_targets", 1),
                strings(o.get("requires_item")),
                text(o, "form", null),
                text(o, "title", id));
    }

    public static SchoolDef school(String id, JsonObject o) {
        String path = text(o, "path", null);
        return new SchoolDef(
                id,
                path == null ? null : enumOf(SchoolDef.Path.class, path, "path"),
                o.has("lost_magic") && o.get("lost_magic").getAsBoolean(),
                strings(o.get("starter_moves")),
                o.has("legacy_kit") && o.get("legacy_kit").getAsBoolean(),
                strings(o.get("pool_moves")));
    }

    private static List<String> strings(JsonElement e) {
        List<String> out = new ArrayList<>();
        if (e == null || e.isJsonNull()) return out;
        if (e.isJsonArray()) e.getAsJsonArray().forEach(x -> out.add(x.getAsString()));
        else out.add(e.getAsString());
        return out;
    }

    private static <E extends Enum<E>> E enumOf(Class<E> type, String value, String field) {
        if (value == null) throw new IllegalArgumentException("missing " + field);
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown " + field + " \"" + value + "\"");
        }
    }

    private static String text(JsonObject o, String key, String fallback) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : fallback;
    }

    private static int integer(JsonObject o, String key, int fallback) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsInt() : fallback;
    }

    private static double number(JsonObject o, String key, double fallback) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsDouble() : fallback;
    }
}
