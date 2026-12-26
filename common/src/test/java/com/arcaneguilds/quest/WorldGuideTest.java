package com.arcaneguilds.quest;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.core.guide.Guidebook;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.balance.FairFights;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The Guidebook's tables about Fiore, the wilds and shorter waits say what the game really does. */
public class WorldGuideTest {
    private static final String[] WAYS = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};

    /** The world's numbers in the guidebook's {@code facts}, for GuidebookTest. */
    public static Map<String, String> facts() {
        int minute = 20 * 60;
        var out = new HashMap<String, String>();
        out.put("fiore_edge", String.format(Locale.ROOT, "%,d", Provinces.OUTER));
        out.put("lord_least", "" + WildLords.LEAST / minute);
        out.put("lord_most", "" + (WildLords.LEAST + WildLords.MORE) / minute);
        out.put("lord_stay", "" + WildLords.STAY / minute);
        out.put("map_near", "" + TreasureMap.NEAR);
        out.put("map_far", "" + TreasureMap.FAR);
        out.put("cart_least", String.format(Locale.ROOT, "%,d", Wayfarer.LEAST));
        out.put("cart_most", String.format(Locale.ROOT, "%,d", Wayfarer.MOST));
        out.put("town_least", "" + TownLife.LEAST / minute);
        out.put("town_most", "" + (TownLife.LEAST + TownLife.MORE) / minute);
        out.put("town_waves", "" + TownAttack.WAVES);
        out.put("festival_minutes", "" + Festival.LENGTH / minute);
        out.put("festival_wishes", "" + Festival.WISHES);
        out.put("festival_ogres", "" + Festival.POPS);
        out.put("requests_up", "" + QuestGen.SLOTS);
        out.put("request_minutes", "" + QuestGen.PERIOD / QuestGen.SLOTS);
        for (int level : new int[]{BossRematchRules.HARD, BossRematchRules.NIGHTMARE}) {
            var l = BossRematchRules.bundled().level(level);
            String id = "rematch_" + l.name().toLowerCase(Locale.ROOT);
            out.put(id + "_health", "" + Math.round((l.hpMult() - 1) * 100));
            out.put(id + "_damage", "" + Math.round((l.damageMult() - 1) * 100));
        }
        return out;
    }

    @Test
    void sRankQuestsComeAsOftenAsTheBookSays() {
        assertEquals(60, QuestGen.S_PERIOD, "about once an hour");
        assertEquals(30, QuestGen.S_UP, "comes down after half an hour");
    }

    private static List<List<String>> table(String chapter, String title) {
        return Guidebook.get().chapter(chapter).pages().stream().filter(p -> p.title().equals(title)).findFirst().orElseThrow().table().rows();
    }

    private static JsonObject json(String path) throws Exception {
        try (var in = new InputStreamReader(WorldGuideTest.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        }
    }

    @Test
    void theProvincesLieWhereTheBookSays() throws Exception {
        var lang = json("/assets/arcaneguilds/lang/en_us.json");
        var game = Arrays.stream(Provinces.ALL).map(p -> List.of(lang.get("biome.arcaneguilds." + p.biome()).getAsString(),
                WAYS[Math.floorMod(Math.round(Math.toDegrees(Math.atan2(p.x(), -p.z())) / 45), 8)])).toList();
        assertEquals(game, table("world", "The twelve provinces"));
    }

    @Test
    void theTownsAreTheOnesInTheGame() throws Exception {
        var data = json("/data/arcaneguilds/town_life/towns.json");
        var game = new ArrayList<List<String>>();
        for (var e : data.getAsJsonObject("towns").entrySet()) {
            var town = e.getValue().getAsJsonObject();
            String raid = town.get("raid").getAsString();
            game.add(List.of(town.get("title").getAsString(), town.get("festival").getAsString(),
                    raid.isEmpty() ? "Nobody" : data.getAsJsonObject("raids").getAsJsonObject(raid).get("guild").getAsString()));
        }
        assertEquals(game, table("world", "Towns"));
    }

    @Test
    void theMonstersHaveTheHealthTheBookSays() throws Exception {
        var lang = json("/assets/arcaneguilds/lang/en_us.json");
        var game = new HashMap<String, String>();
        for (var kind : WildBeast.Kind.values()) game.put(kind.id(), Power.shown(kind.health));
        var bandits = Arrays.stream(WildBandit.Role.values()).mapToDouble(r -> r.health).summaryStatistics();
        game.put("bandit", Power.shown(bandits.getMin()) + " to " + Power.shown(bandits.getMax()));
        game.put("dark_mage", Power.shown(WildMage.HEALTH));
        game.put("vulcan", Power.shown(WildVulcan.HEALTH));
        var named = new HashMap<String, String>();
        game.forEach((id, health) -> named.put(lang.get("entity.arcaneguilds." + id).getAsString(), health));
        var book = new HashMap<String, String>();
        for (var row : table("world", "Who lives there")) book.put(row.get(0), row.get(1));
        assertEquals(named, book);
    }

    @Test
    void waitsShrinkAsMuchAsTheBookSays() throws Exception {
        var growth = json("/data/arcaneguilds/magic/balance.json").getAsJsonObject("fair_fights").getAsJsonObject("cooldown_growth");
        var kinds = List.of("poke", "single_target", "area", "finisher", "shield/wall", "support");
        assertEquals(growth.keySet(), new java.util.HashSet<>(kinds));
        var rows = table("magic", "Shorter waits");
        for (int i = 0; i < kinds.size(); i++) {
            double most = growth.get(kinds.get(i)).getAsDouble();
            assertEquals(shorter(most, 0), rows.get(i).get(1), kinds.get(i));
            assertEquals(shorter(most, 5), rows.get(i).get(2), kinds.get(i));
        }
    }

    private static String shorter(double most, int prestige) {
        return Math.round(most * FairFights.cooldownProgress(prestige, 100) * 100) + "% shorter";
    }
}
