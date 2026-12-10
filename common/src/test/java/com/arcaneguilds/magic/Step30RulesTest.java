package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.BalanceBands;
import com.arcaneguilds.magic.balance.BalanceReport;
import com.arcaneguilds.magic.balance.PowerScore;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import com.arcaneguilds.magic.kit.MoveShape;
import com.arcaneguilds.magic.kit.SchoolDef;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Step30RulesTest {
    @Test
    void scoresKnownExamples() {
        MoveDef bolt = move("bolt", 12, 20, 0, 1, 6, 20, BehaviorDef.NONE);
        MoveDef bind = move("bind", 10, 0, 8, 40, 0, 0,
                BehaviorDef.of(KnownBehaviors.BIND, Map.of("slow_ticks", 40, "duration_ticks", 20, "form_only", true)));
        MoveDef blink = move("blink", 0, 0, 0, 0, 4, 20, BehaviorDef.of(KnownBehaviors.BLINK));
        assertEquals(3, PowerScore.score(bolt), 1e-9);
        assertEquals(84, PowerScore.score(bind), 1e-9);
        assertEquals(0.3, PowerScore.score(blink), 1e-9);
    }

    @Test
    void tiersDistinguishLostMagicFormsAndItems() {
        var lost = new SchoolDef("arcaneguilds:test", SchoolDef.Path.CASTER, true,
                List.of("arcaneguilds:starter"), false);
        var starter = move("starter", 1, 0, 0, 1, 1, 20, BehaviorDef.NONE);
        var pool = move("pool", 1, 0, 0, 1, 1, 20, BehaviorDef.NONE);
        var form = move("form", 1, 0, 0, 1, 1, 20, BehaviorDef.of(KnownBehaviors.STRIKE, Map.of("form_only", true)));
        var rare = new ArsenalEntry("arcaneguilds:test_item", "", ArsenalEntry.Rarity.RARE, "");
        assertEquals("lost_starter", PowerScore.tier(starter, lost, null));
        assertEquals("lost_pool", PowerScore.tier(pool, lost, null));
        assertEquals("form", PowerScore.tier(form, lost, null));
        assertEquals("item_rare", PowerScore.tier(form, lost, rare));
    }

    @Test
    void calibrationSkipsKnownOutliersAndUsesEvenMedian() {
        var settings = BalanceBands.DEFAULT;
        var calibrated = BalanceReport.calibrate(List.of(sample("low", 2), sample("high", 6),
                sample("direct_line", 40), sample("homing_shot", 80)), settings);
        assertEquals(4, calibrated.band("starter").mid(), 1e-9);
        assertEquals(3.4, calibrated.band("starter").lo(), 1e-9);
        assertEquals(4.6, calibrated.band("starter").hi(), 1e-9);
        assertEquals(5, calibrated.percentOff(4.2, "starter"), 1e-9);
        assertTrue(calibrated.band("starter").contains(4.2));
        assertFalse(calibrated.band("starter").contains(4.7));
        assertEquals("Power 42 · band 34-46 (+5%)",
                new BalanceReport.Row("example", "school", "starter", 42,
                        new BalanceBands.Band(40, 34, 46)).tooltip());
    }

    @Test
    void authoredMovesScoreAndPhaseThreeFitsTheCommittedBands() throws IOException {
        var catalog = MagicKits.bundled();
        var bands = BalanceBands.bundled();
        var rows = BalanceReport.rows(catalog, bands);
        assertFalse(rows.isEmpty(), "No move data found");
        assertEquals(catalog.moves().size(), rows.stream().map(BalanceReport.Row::move).distinct().count());
        System.out.print(BalanceReport.csv(rows));

        Map<String, Integer> phases = new HashMap<>();
        for (String school : catalog.schools().keySet()) phases.put(school, schoolPhase(school));
        List<String> failures = new ArrayList<>();
        for (var row : rows) {
            assertTrue(Double.isFinite(row.score()) && row.score() > 0, row.move() + " must score above zero");
            if (row.band() != null && row.band().contains(row.score())) continue;
            String message = row.move() + " [" + row.tier() + "] · " + row.tooltip();
            if (phases.getOrDefault(row.school(), 0) == 3) failures.add(message);
            else System.out.println("WARNING: " + message);
        }
        assertTrue(failures.isEmpty(), () -> "Phase 3 moves outside their calibrated band:\n" + String.join("\n", failures));
    }

    private static int schoolPhase(String id) throws IOException {
        String[] parts = id.split(":", 2);
        String path = "data/" + parts[0] + "/magic/schools/" + parts[1] + ".json";
        try (var in = Step30RulesTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                var school = JsonParser.parseReader(reader).getAsJsonObject();
                return school.has("phase") ? school.get("phase").getAsInt() : 0;
            }
        }
    }

    private static BalanceReport.Row sample(String name, double score) {
        return new BalanceReport.Row("arcaneguilds:" + name, "arcaneguilds:test", "starter", score, null);
    }

    private static MoveDef move(String name, double damage, double range, double radius, int targets,
                                int cost, int cooldown, BehaviorDef behavior) {
        return new MoveDef("arcaneguilds:" + name, "arcaneguilds:test", 1, MoveRole.SINGLE_TARGET, MoveShape.BOLT,
                false, 0, cost, cooldown, damage, range, radius, targets, List.of(), false, null, name, behavior,
                MoveDef.Fx.NONE, "none", "magic", false);
    }
}
