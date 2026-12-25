package com.arcaneguilds.magic.kit;

import com.arcaneguilds.magic.progress.StatWeights;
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
                flag(o, "inventory_focus", false),
                text(o, "form", null),
                text(o, "title", id),
                BehaviorDef.parse(o),
                fx(o),
                text(o, "element", "none"),
                text(o, "damage_type", "magic"),
                flag(o, "signature", false));
    }

    private static MoveDef.Fx fx(JsonObject o) {
        if (!o.has("fx") || o.get("fx").isJsonNull()) return MoveDef.Fx.NONE;
        if (!o.get("fx").isJsonObject()) throw new IllegalArgumentException("fx must be an object");
        JsonObject fx = o.getAsJsonObject("fx");
        String preset = text(fx, "preset", null);
        String seal = text(fx, "seal", null);
        String pose = text(fx, "pose", null);
        String tintRaw = text(fx, "tint", null);
        boolean rainbow = tintRaw != null && tintRaw.equalsIgnoreCase("rainbow");
        Integer tint = tintRaw == null || rainbow ? null : rgb(tintRaw, "fx.tint");
        Integer ring = fx.has("ring_tint") && !fx.get("ring_tint").isJsonNull()
                ? rgb(text(fx, "ring_tint", null), "fx.ring_tint")
                : null;
        return new MoveDef.Fx(preset, seal, tint, ring, rainbow, pose);
    }

    private static int rgb(String raw, String field) {
        if (raw == null) throw new IllegalArgumentException("missing " + field);
        String s = raw.trim();
        if (s.startsWith("#")) s = s.substring(1);
        else if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
        if (s.length() != 6) throw new IllegalArgumentException("invalid " + field + " \"" + raw + "\"");
        try {
            return Integer.parseInt(s, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid " + field + " \"" + raw + "\"");
        }
    }

    public static SchoolDef school(String id, JsonObject o) {
        String path = text(o, "path", null);
        StatWeights weights = StatWeights.BALANCED;
        if (o.has("stat_weights") && !o.get("stat_weights").isJsonNull()) {
            if (!o.get("stat_weights").isJsonObject()) throw new IllegalArgumentException("stat_weights must be an object");
            weights = StatWeights.parse(o.getAsJsonObject("stat_weights"));
        }
        return new SchoolDef(
                id,
                path == null ? null : enumOf(SchoolDef.Path.class, path, "path"),
                o.has("lost_magic") && o.get("lost_magic").getAsBoolean(),
                strings(o.get("starter_moves")),
                o.has("legacy_kit") && o.get("legacy_kit").getAsBoolean(),
                strings(o.get("pool_moves")),
                weights,
                growsMap(o.get("grows")),
                arsenal(o.get("arsenal")),
                MagicRole.of(text(o, "role", null)),
                strings(o.get("full_forms")), o.has("wip") && o.get("wip").getAsBoolean(),
                o.has("lost") ? lost(o.getAsJsonObject("lost")) : null,
                arsenalTarget(o.get("arsenal_target")),
                text(o, "chain_name", "Chain!"),
                strings(o.get("movement_moves")), strings(o.get("start_items")));
    }

    private static java.util.Map<ArsenalEntry.Rarity, Integer> arsenalTarget(JsonElement e) {
        var out = new java.util.EnumMap<ArsenalEntry.Rarity, Integer>(ArsenalEntry.Rarity.class);
        if (e == null || e.isJsonNull()) return java.util.Map.of();
        if (!e.isJsonObject()) throw new IllegalArgumentException("arsenal_target must be an object");
        for (var en : e.getAsJsonObject().entrySet()) {
            out.put(ArsenalEntry.Rarity.parse(en.getKey()), en.getValue().getAsInt());
        }
        return out;
    }

    private static LostDef lost(JsonObject o) {
        var meal = o.getAsJsonObject("meal");
        var immune = o.getAsJsonObject("immune");
        var generations = new java.util.HashSet<Integer>();
        o.getAsJsonArray("generations").forEach(g -> generations.add(g.getAsInt()));
        return new LostDef(o.get("family").getAsString(), o.get("element").getAsString(), java.util.Set.copyOf(generations),
                meal.get("type").getAsString(), meal.get("mana").getAsInt(), meal.get("cooldown_ticks").getAsInt(),
                o.get("slays").getAsString(), o.get("slay_bonus").getAsDouble(), strings(immune.get("damage_tags")),
                strings(immune.get("elements")), strings(immune.get("effects")), strings(immune.get("not_from")));
    }

    /**
     * {@code "arsenal": [{"id", "title", "rarity", "source"}]} (step 2.7), plus step 2.9's optional
     * {@code "form", "moves", "full_form", "full_moves", "source_mob"}.
     */
    private static List<ArsenalEntry> arsenal(JsonElement e) {
        var out = new ArrayList<ArsenalEntry>();
        if (e == null || e.isJsonNull()) return out;
        if (!e.isJsonArray()) throw new IllegalArgumentException("arsenal must be a list");
        for (var x : e.getAsJsonArray()) {
            var o = x.getAsJsonObject();
            var w = o.getAsJsonObject("weapon");
            var weapon = w == null ? null : new ArsenalEntry.Weapon(ArsenalEntry.Kind.parse(text(w, "kind", "")),
                    text(w, "art", ""), text(w, "signature", ""));
            out.add(new ArsenalEntry(text(o, "id", null), text(o, "title", null),
                    ArsenalEntry.Rarity.parse(text(o, "rarity", "common")), text(o, "source", ""),
                    text(o, "form", ""), strings(o.get("moves")), text(o, "full_form", ""),
                    strings(o.get("full_moves")), text(o, "source_mob", ""), text(o, "icon", ""), weapon,
                    text(o, "kind", "")));
        }
        return out;
    }

    /** {@code "grows": {"<pool move>": "<move it grows from>"}} (step 2.7). */
    private static java.util.Map<String, String> growsMap(JsonElement e) {
        var out = new java.util.LinkedHashMap<String, String>();
        if (e == null || e.isJsonNull()) return out;
        if (!e.isJsonObject()) throw new IllegalArgumentException("grows must be an object");
        for (var en : e.getAsJsonObject().entrySet()) out.put(en.getKey(), en.getValue().getAsString());
        return out;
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

    private static boolean flag(JsonObject o, String key, boolean fallback) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsBoolean() : fallback;
    }
}
