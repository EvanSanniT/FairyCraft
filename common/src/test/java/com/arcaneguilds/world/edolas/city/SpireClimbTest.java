package com.arcaneguilds.world.edolas.city;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Spire Climb, played jump by jump in {@link JumpSim}: hard, but every jump can be made. */
class SpireClimbTest {
    /** A jump a practised player lands less often than this is a hard one. */
    private static final double HARD = 0.65;

    private static List<JumpSim.Jump> course() throws Exception {
        Path p = Path.of("src/main/resources/data/arcaneguilds/edolas/royal_city.json");
        if (!Files.exists(p)) p = Path.of("common").resolve(p);
        return JumpSim.course(JsonParser.parseString(Files.readString(p)).getAsJsonObject().getAsJsonArray("course"));
    }

    @Test
    void everyJumpCanBeMadeAndEverySectionHasAHardOne() throws Exception {
        var sim = new JumpSim(RoyalCityRulesTest.layout(), 48, 2, 112, 50);
        var rated = new ConcurrentHashMap<JumpSim.Jump, JumpSim.Rating>();
        var course = course();
        course.parallelStream().forEach(j -> {
            var r = sim.rate(j, 60_000, 200, 7);
            if (r.practised() < 0.25) r = sim.rate(j, 400_000, 400, 7);  // a narrow jump: look harder for its best line
            rated.put(j, r);
        });
        for (var j : course) {
            assertTrue(rated.get(j).possible(), "stage " + j.stage() + ", " + j.name() + " can't be made");
            assertTrue(rated.get(j).practised() >= 0.15, "stage " + j.stage() + ", " + j.name() + " is down to luck: " + rated.get(j));
        }
        for (int s = 1; s <= 9; s++) {
            int stage = s;
            assertTrue(course.stream().anyMatch(j -> j.stage() == stage && rated.get(j).practised() < HARD), "stage " + s + " has no hard jump");
        }
    }

    @Test
    void theSimulatorKnowsAnImpossibleJump() {
        var step = new RoyalCityRules.Box(0, 0, 0, 0, 0, 0, "minecraft:stone", RoyalCityRules.Mode.FILL);
        for (int gap : new int[] {3, 5}) {
            var land = new RoyalCityRules.Box(gap + 1, 0, 0, gap + 1, 0, 0, "minecraft:stone", RoyalCityRules.Mode.FILL);
            var l = new RoyalCityRules.Layout(1, 192, 8, 12, 64, 8, java.util.Map.of(), java.util.Map.of(), List.of(step, land), List.of());
            var jump = new JumpSim.Jump(1, "gap", new JumpSim.Area(0, 0, 1, 1, 1), new JumpSim.Area(gap + 1, 0, gap + 2, 1, 1), null);
            assertEquals(gap == 3, new JumpSim(l, -4, -4, 12, 4).rate(jump, 40_000, 20, 7).possible(), "a flat " + gap + " block gap from one block");
        }
    }

    @Test
    void reachingTheStartDoesNotWakeTheChiefOfStaff() throws Exception {
        var l = RoyalCityRulesTest.layout();
        int[] s = l.spot("spire_start"), chief = l.spot("palace_forecourt");
        assertTrue(Math.hypot(s[0] - chief[0], s[2] - chief[2]) > com.arcaneguilds.world.edolas.boss.BossRules.WAKE + 2, "the start pad is out of his range");
    }
}
