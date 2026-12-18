package com.arcaneguilds.world.edolas.faction;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * E3.1: a job a faction hands out. The list lives in {@code data/arcaneguilds/edolas/faction_requests.json}, so
 * staff can add or tune them without a code change. Each faction's requests are given out in order, one at a time.
 *
 * @param item   for {@link Goal#DELIVER}: the item id handed over on turn-in.
 */
public record FactionRequest(String id, Faction faction, Goal goal, int count, String item, int rep, int shards, String text) {
    public enum Goal {
        /** Mine Lacrima Ore in Edolas. */
        MINE_ORE,
        /** Crush Raw Lacrima at a Crusher. */
        CRUSH_RAW,
        /** Burn whole Lacrima Shards of fuel driving. */
        BURN_SHARDS,
        /** Finish the Capital Parkour. */
        CLEAR_PARKOUR,
        /** Defeat hostile mobs in Edolas (patrol bounties). */
        DEFEAT_MOBS,
        /** Hand over items on turn-in. */
        DELIVER;

        static Goal byId(String s) {
            return valueOf(s.toUpperCase(Locale.ROOT));
        }
    }

    public static final List<FactionRequest> DEFAULT = List.of(
            new FactionRequest("ore_haul", Faction.FAIRY_TAIL, Goal.MINE_ORE, 8, "", 150, 6,
                    "The guild's out of lacrima. Dig up 8 Lacrima Ore before the Army does."),
            new FactionRequest("crush_job", Faction.FAIRY_TAIL, Goal.CRUSH_RAW, 6, "", 120, 4,
                    "Run 6 Raw Lacrima through a Crusher; we can't be seen buying shards."),
            new FactionRequest("wall_run", Faction.FAIRY_TAIL, Goal.CLEAR_PARKOUR, 1, "", 200, 8,
                    "Prove you can outrun a patrol: finish the Capital Parkour."),
            new FactionRequest("smuggle_x", Faction.FAIRY_TAIL, Goal.DELIVER, 2, "arcaneguilds:x_ball", 250, 10,
                    "Smuggle 2 X-Balls to the guild hall. Don't get caught with them."),
            new FactionRequest("joyride", Faction.FAIRY_TAIL, Goal.BURN_SHARDS, 6, "", 150, 4,
                    "Burn 6 shards of fuel and keep the patrols busy chasing your dust."),
            new FactionRequest("patrol_plains", Faction.ROYAL_ARMY, Goal.DEFEAT_MOBS, 10, "", 150, 6,
                    "Patrol bounty: clear 10 hostile creatures out of Edolas."),
            new FactionRequest("supply_shards", Faction.ROYAL_ARMY, Goal.DELIVER, 16, "arcaneguilds:lacrima_shard", 150, 0,
                    "The Army is requisitioning lacrima. Bring 16 Lacrima Shards."),
            new FactionRequest("patrol_woods", Faction.ROYAL_ARMY, Goal.DEFEAT_MOBS, 20, "", 250, 10,
                    "A bigger bounty: 20 hostile creatures. The King wants the roads safe."),
            new FactionRequest("sky_survey", Faction.EXCEEDS, Goal.BURN_SHARDS, 4, "", 120, 4,
                    "Take a vehicle out and burn 4 shards of fuel charting the skies."),
            new FactionRequest("ore_offering", Faction.EXCEEDS, Goal.DELIVER, 4, "arcaneguilds:raw_lacrima", 150, 6,
                    "The Queen asks for 4 Raw Lacrima as an offering."),
            new FactionRequest("feather_hunt", Faction.EXCEEDS, Goal.DELIVER, 12, "minecraft:feather", 100, 3,
                    "Twelve feathers, for wing-practice cushions. Don't ask."));

    /** Reads the list; a bad entry is skipped, a bad file gives the default list. */
    public static List<FactionRequest> parse(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            List<FactionRequest> out = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("requests")) {
                try {
                    out.add(read(e.getAsJsonObject()));
                } catch (RuntimeException skipped) {
                    // one bad entry doesn't spoil the rest
                }
            }
            return out.isEmpty() ? DEFAULT : List.copyOf(out);
        } catch (RuntimeException e) {
            return DEFAULT;
        }
    }

    private static FactionRequest read(JsonObject o) {
        Faction f = Faction.byId(o.get("faction").getAsString());
        if (f == null) throw new IllegalArgumentException("faction");
        Goal goal = Goal.byId(o.get("goal").getAsString());
        int count = o.has("count") ? o.get("count").getAsInt() : 1;
        String item = o.has("item") ? o.get("item").getAsString() : "";
        if (goal == Goal.DELIVER && item.isEmpty()) throw new IllegalArgumentException("item");
        int rep = o.get("rep").getAsInt();
        int shards = o.has("shards") ? o.get("shards").getAsInt() : 0;
        if (count < 1 || count > 640 || rep < 0 || rep > 2000 || shards < 0 || shards > 64) throw new IllegalArgumentException("range");
        return new FactionRequest(o.get("id").getAsString(), f, goal, count, item, rep, shards,
                o.has("text") ? o.get("text").getAsString() : "");
    }

    /** One faction's requests in order. */
    public static List<FactionRequest> of(List<FactionRequest> all, Faction f) {
        return all.stream().filter(r -> r.faction == f).toList();
    }

    /** The request after the one with this id (wrapping round), or the first if the id isn't found. */
    public static FactionRequest next(List<FactionRequest> all, Faction f, String lastId) {
        var list = of(all, f);
        if (list.isEmpty()) return null;
        for (int i = 0; i < list.size(); i++) if (list.get(i).id.equals(lastId)) return list.get((i + 1) % list.size());
        return list.get(0);
    }

    public String progressLabel(int progress) {
        return switch (goal) {
            case DELIVER -> "bring " + count + " " + item.substring(item.indexOf(':') + 1).replace('_', ' ');
            case CLEAR_PARKOUR -> progress >= count ? "done" : "not yet";
            default -> Math.min(progress, count) + "/" + count;
        };
    }
}
