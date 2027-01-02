package com.arcaneguilds.crate;

import com.arcaneguilds.magic.cosmetic.ShowPieces;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CrateRulesTest {
    private static JsonObject file(String path) throws Exception {
        try (var in = CrateRulesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static CrateRules.Table table(CrateKind kind) throws Exception {
        var wrong = new ArrayList<String>();
        var t = CrateRules.read(file("/data/arcaneguilds/crates/" + kind.id() + ".json"), i -> true, ShowPieces::is, wrong);
        assertTrue(wrong.isEmpty(), kind + ": " + wrong);
        return t;
    }

    private static List<String> problems(String json) {
        var wrong = new ArrayList<String>();
        CrateRules.read(JsonParser.parseString(json).getAsJsonObject(), i -> i.equals("minecraft:dirt"), ShowPieces::is, wrong);
        return wrong;
    }

    @Test
    void everyCrateIsReadyToOpen() throws Exception {
        for (var kind : CrateKind.values()) {
            var t = table(kind);
            assertFalse(t.prizes().isEmpty(), kind.id());
            assertEquals(100, t.prizes().stream().mapToDouble(CrateRules.Prize::chance).sum(), .0001, kind.id());
        }
        assertEquals(ShowPieces.ALL.keySet(), Set.copyOf(table(CrateKind.COSMETIC).prizes().stream().map(CrateRules.Prize::look).toList()),
                "the trunk holds every show piece and nothing else");
    }

    @Test
    void aMistakeKeepsTheCrateShut() {
        assertTrue(problems("{\"prizes\":[{\"item\":\"minecraft:dirt\",\"chance\":100}]}").isEmpty());
        for (String bad : new String[]{
                "{}", "{\"prizes\":[{\"item\":\"minecraft:dirt\",\"chance\":99}]}", "{\"prizes\":[{\"item\":\"x:gone\",\"chance\":100}]}",
                "{\"prizes\":[{\"look\":\"nope\",\"chance\":100}],\"complete_jewel\":5}", "{\"prizes\":[{\"look\":\"acc_mato_head\",\"chance\":100}]}",
                "{\"prizes\":[{\"item\":\"minecraft:dirt\",\"count\":0,\"chance\":100}]}", "{\"prizes\":[{\"item\":\"minecraft:dirt\"}]}",
                "{\"prizes\":[{\"item\":\"minecraft:dirt\",\"chance\":100,\"rarity\":\"shiny\"}]}"})
            assertFalse(problems(bad).isEmpty(), bad);
    }

    @Test
    void anItemOfAMissingModPaysJewelInstead() {
        var wrong = new ArrayList<String>();
        var t = CrateRules.read(JsonParser.parseString("{\"prizes\":[{\"item\":\"x:gone\",\"count\":3,\"chance\":100,\"or_jewel\":5000}]}").getAsJsonObject(),
                i -> false, l -> false, wrong);
        assertTrue(wrong.isEmpty(), wrong.toString());
        assertTrue(t.prizes().getFirst().jewel());
        assertEquals(5000, t.prizes().getFirst().count());
    }

    /** What the page says is what is rolled: count a hundred thousand even rolls. */
    @Test
    void theChancesShownAreTheChancesRolled() throws Exception {
        for (var kind : CrateKind.values()) {
            var t = table(kind);
            for (var owned : List.of(Set.<String>of(), Set.of("acc_mato_head", "cape_natsu_cloak"))) {
                var chances = CrateRules.chances(t, owned);
                int n = 100_000;
                int[] hits = new int[chances.length];
                for (int i = 0; i < n; i++) hits[CrateRules.pick(chances, (i + .5) / n)]++;
                for (int i = 0; i < hits.length; i++) assertEquals(chances[i], hits[i] * 100.0 / n, .01, kind + " prize " + i);
            }
        }
    }

    @Test
    void anOwnedLookDropsOutAndACompleteSetHasNothingLeft() throws Exception {
        var t = table(CrateKind.COSMETIC);
        var chances = CrateRules.chances(t, Set.of(t.prizes().get(0).look()));
        assertEquals(0, chances[0]);
        assertEquals(100, java.util.Arrays.stream(chances).sum(), .0001);
        assertEquals(1, CrateRules.pick(chances, 0));
        assertEquals(-1, CrateRules.pick(CrateRules.chances(t, ShowPieces.ALL.keySet()), .5));
        assertTrue(t.complete() > 0);
    }

    @Test
    void theEdgesOfARollAreSafe() {
        double[] c = {25, 0, 75};
        assertEquals(0, CrateRules.pick(c, 0));
        assertEquals(0, CrateRules.pick(c, .2499));
        assertEquals(2, CrateRules.pick(c, .25));
        assertEquals(2, CrateRules.pick(c, Math.nextDown(1.0)));
        assertEquals(2, CrateRules.pick(c, 1));
    }

    @Test
    void percentsReadWell() {
        String[] want = {"2.5%", "22%", "10.71%", "100%", "10%", "0%", "0.05%"};
        double[] in = {2.5, 22, 10.714, 100, 10, 0, .05};
        for (int i = 0; i < in.length; i++) assertEquals(want[i], CrateRules.percent(in[i]));
    }

    /** A crate without fragments never drops one, and nothing drops often enough to be farmed for keys in minutes. */
    @Test
    void dropsAreRare() {
        for (var kind : CrateKind.values()) for (var foe : CrateRules.Foe.values()) {
            float d = CrateRules.drop(kind, foe);
            assertTrue(kind.fragments || d == 0, kind.id());
            assertTrue(d <= (foe == CrateRules.Foe.MONSTER ? .02 : .5), kind + " " + foe);
        }
    }

    /** Every text and sound the crates use is there; a missing one would show its raw name in game. */
    @Test
    void everyTextExists() throws Exception {
        var lang = file("/assets/arcaneguilds/lang/en_us.json");
        var sounds = file("/assets/arcaneguilds/sounds.json");
        for (var kind : CrateKind.values()) {
            var keys = new ArrayList<>(List.of("block.arcaneguilds.crate_" + kind.id(), "item.arcaneguilds.crate_key_" + kind.id()));
            if (kind.fragments) keys.add("item.arcaneguilds.key_fragment_" + kind.id());
            for (int i = 1; i <= kind.earn.size(); i++) keys.add("crate.arcaneguilds.earn." + kind.id() + "." + i);
            for (String k : keys) assertTrue(lang.has(k), k);
            assertEquals(kind.title, lang.get("block.arcaneguilds.crate_" + kind.id()).getAsString());
        }
        for (String s : new String[]{"key", "open", "pass", "win", "win_big", "shut"}) {
            assertTrue(sounds.has("crate." + s), s);
            assertTrue(lang.has(sounds.getAsJsonObject("crate." + s).get("subtitle").getAsString()), s);
        }
    }

    /** The bar at the top of a crate's page: what each rarity adds up to. */
    @Test
    void raritiesAddUpToEverything() throws Exception {
        assertArrayEquals(new double[]{30, 0, 70, 0, 0}, CrateRules.byRarity(new double[]{10, 70, 20}, new int[]{0, 2, 0}), 1e-9);
        for (var kind : CrateKind.values()) {
            var t = CrateRules.read(file("/data/arcaneguilds/crates/" + kind.id() + ".json"), i -> true, ShowPieces::is, new ArrayList<>());
            var sums = CrateRules.byRarity(CrateRules.chances(t, java.util.Set.of()), t.prizes().stream().mapToInt(CrateRules.Prize::rarity).toArray());
            assertEquals(100, java.util.Arrays.stream(sums).sum(), .01, kind.id());
            assertTrue(sums[CrateRules.LEGENDARY] <= 10, kind.id() + ": legendary prizes stay rare");
        }
    }
}
