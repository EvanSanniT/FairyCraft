package com.arcaneguilds.magic.kit;

import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.balance.PowerScore;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record RaidDef(String id, String title, List<String> first, List<String> second, MoveShape shape,
                      double damage, double range, double radius, int costEach, int tintA, int tintB, double heal) {
    public static final String GENERIC = "arcaneguilds:raid_generic";
    public static final int COOLDOWN = 1200, TARGET_CAP = 8, WINDUP = 10;
    public static final double CONE_ANGLE = 28;

    public RaidDef {
        first = List.copyOf(first);
        second = List.copyOf(second);
        if (title.isBlank() || !List.of(MoveShape.LANE, MoveShape.BURST, MoveShape.RAIN, MoveShape.CONE).contains(shape)
                || !(damage > 0 && damage <= 256) || !(range > 0 && range <= 24)
                || !(radius > 0 && radius <= 8) || costEach < 1 || costEach > 100 || !(heal >= 0 && heal <= 20))
            throw new IllegalArgumentException("Invalid raid definition " + id);
        for (var side : List.of(first, second)) {
            if (side.isEmpty()) throw new IllegalArgumentException("Missing raid schools " + id);
            for (String school : side) {
                if (!(GENERIC.equals(id) ? side.equals(List.of("*")) : School.find(school) != null))
                    throw new IllegalArgumentException("Invalid raid school: " + school);
            }
        }
    }

    public static RaidDef parse(String id, JsonObject json) {
        if (!id.equals(json.get("id").getAsString())) throw new IllegalArgumentException("Raid id must match its file");
        var schools = json.getAsJsonArray("schools");
        var colours = json.getAsJsonArray("tints");
        if (schools.size() != 2 || colours.size() != 2) throw new IllegalArgumentException("Raid needs two schools and tints");
        return new RaidDef(id, json.get("title").getAsString(), schools(schools.get(0)), schools(schools.get(1)),
                MoveShape.valueOf(json.get("shape").getAsString().toUpperCase(Locale.ROOT)),
                json.get("damage").getAsDouble(), json.get("range").getAsDouble(), json.get("radius").getAsDouble(),
                json.get("cost_each").getAsInt(), rgb(colours.get(0).getAsString()), rgb(colours.get(1).getAsString()),
                json.has("heal") ? json.get("heal").getAsDouble() : 0);
    }

    private static List<String> schools(JsonElement slot) {
        if (slot.isJsonPrimitive()) return List.of(slot.getAsString());
        var values = new ArrayList<String>();
        for (JsonElement entry : slot.getAsJsonArray()) values.add(entry.getAsString());
        return values;
    }

    private static int rgb(String value) {
        if (!value.matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Invalid raid tint " + value);
        return Integer.parseInt(value.substring(1), 16);
    }

    public boolean generic() {
        return GENERIC.equals(id);
    }

    public boolean matches(String a, String b) {
        return generic() || first.contains(a) && second.contains(b) || first.contains(b) && second.contains(a);
    }

    /** Uses the central damage pipeline without granting mastery to the synthetic move. */
    public MoveDef hitMove() {
        return move(costEach, COOLDOWN);
    }

    /** Compare damage per combined Mana at a one-second reference cadence. */
    public double powerScore() {
        return PowerScore.score(move(costEach * 2, 20));
    }

    private MoveDef move(int cost, int cooldown) {
        var behavior = BehaviorDef.of("arcaneguilds:" + shape.name().toLowerCase(Locale.ROOT),
                Map.of("heal_hp", heal, "pierce", shape == MoveShape.LANE));
        return new MoveDef(id, "", 0, MoveRole.AOE, shape, false, WINDUP, cost, cooldown,
                damage, range, radius, TARGET_CAP, List.of(), false, null, title, behavior,
                MoveDef.Fx.NONE, "none", "magic", false);
    }
}
