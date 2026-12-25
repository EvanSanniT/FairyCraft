package com.arcaneguilds.world.edolas.city;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Spire Climb, played jump by jump in {@link JumpSim}: hard, but every jump can be made. Section 1 is the warm-up. */
class SpireClimbTest {
    /** A jump a practised player lands less often than this is a hard one. */
    private static final double HARD = 0.65;

    private static List<JumpSim.Jump> course() throws Exception {
        Path p = Path.of("src/main/resources/data/arcaneguilds/edolas/royal_city.json");
        if (!Files.exists(p)) p = Path.of("common").resolve(p);
        return JumpSim.course(JsonParser.parseString(Files.readString(p)).getAsJsonObject().getAsJsonArray("course"));
    }

    @Test
    void everyJumpCanBeMadeAndEverySectionAfterTheWarmUpHasAHardOne() throws Exception {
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
        for (int s = 2; s <= 9; s++) {
            int stage = s;
            assertTrue(course.stream().anyMatch(j -> j.stage() == stage && rated.get(j).practised() < HARD), "stage " + s + " has no hard jump");
        }
    }

    /**
     * The best line of every jump, for the game test that has a real player run them (SpireClimbTests in neoforge). After
     * changing the course: ./gradlew :common:test --tests '*SpireClimbTest' with SPIRE_LINES set to the file to write.
     */
    @Test
    void theLinesTheGameTestRunsMatchTheCourse() throws Exception {
        String out = System.getenv("SPIRE_LINES");
        var course = course();
        if (out != null) {
            var sim = new JumpSim(RoyalCityRulesTest.layout(), 48, 2, 112, 50);
            var rows = course.parallelStream().map(j -> {
                var r = sim.rate(j, 400_000, 600, 11);
                var b = new StringBuilder("  {\"name\": \"" + j.stage() + " " + j.name() + "\", \"line\": [");
                for (double d : r.line()) b.append(String.format(java.util.Locale.ROOT, b.charAt(b.length() - 1) == '[' ? "%.4f" : ", %.4f", d));
                return b.append("]}").toString();
            }).toList();
            Files.writeString(Path.of(out), "[\n" + String.join(",\n", rows) + "\n]\n");
        }
        Path p = Path.of("neoforge/src/main/resources/data/arcaneguilds/edolas/spire_lines.json");
        if (!Files.exists(p)) p = Path.of("..").resolve(p);
        var lines = JsonParser.parseString(Files.readString(p)).getAsJsonArray();
        assertEquals(course.size(), lines.size());
        for (int i = 0; i < course.size(); i++)
            assertEquals(course.get(i).stage() + " " + course.get(i).name(), lines.get(i).getAsJsonObject().get("name").getAsString());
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
