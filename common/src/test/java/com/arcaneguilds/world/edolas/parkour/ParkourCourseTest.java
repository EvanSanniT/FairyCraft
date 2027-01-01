package com.arcaneguilds.world.edolas.parkour;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Both drawn courses: a runner who makes every jump never counts as fallen, and one who misses does. */
class ParkourCourseTest {
    private static JsonArray jumps(String file) throws Exception {
        Path p = Path.of("src/main/resources/data/arcaneguilds/edolas/" + file + ".json");
        if (!Files.exists(p)) p = Path.of("common").resolve(p);
        return JsonParser.parseString(Files.readString(p)).getAsJsonObject().getAsJsonArray("course");
    }

    private static double[] at(JsonArray a) {
        return new double[] {(a.get(0).getAsDouble() + a.get(2).getAsDouble()) / 2, a.get(4).getAsDouble(), (a.get(1).getAsDouble() + a.get(3).getAsDouble()) / 2};
    }

    private static void run(String file) throws Exception {
        var jumps = jumps(file);
        var course = new ParkourCourse(jumps);
        assertEquals(9, course.sections(), file + ": a section before each of 8 checkpoints, and one to the finish");
        int section = 0, before = 0;
        for (var e : jumps) {
            var j = e.getAsJsonObject();
            String name = file + ": " + j;
            if (j.get("stage").getAsInt() != section) {
                section = j.get("stage").getAsInt();
                before = 0;
                double[] pad = at(j.getAsJsonArray("from"));
                assertEquals(0, course.step(section, pad[0], pad[1], pad[2]), name + " starts from a pad");
                assertFalse(Float.isNaN(course.facing(section)));
            }
            double[] from = at(j.getAsJsonArray("from"));
            int step = course.step(section, from[0], from[1], from[2]);
            assertFalse(ParkourCourse.fell(before, step, 0), name + ": standing at its take-off");
            before = step;
            if (j.has("ladder")) continue;
            double[] to = at(j.getAsJsonArray("to"));
            step = course.step(section, to[0], to[1], to[2]);
            assertFalse(ParkourCourse.fell(before, step, 0), name + ": landing it");
            assertEquals(0, course.away(section, to[0], to[2]));
            assertFalse(course.under(section, to[1]));
            before = step;
            if (to[1] > 8) assertTrue(course.under(section, to[1] - 5) || ParkourCourse.fell(step, course.step(section, to[0], to[1] - 5, to[2]), 5),
                    name + ": five blocks below the landing is a fall");
        }
    }

    @Test
    void theSpireClimb() throws Exception {
        run("royal_city");
    }

    @Test
    void theCapitalParkour() throws Exception {
        run("parkour");
    }

    @Test
    void theStreetIsNotTheCourseOnceYouHaveJumped() throws Exception {
        var course = new ParkourCourse(jumps("royal_city"));
        assertTrue(ParkourCourse.fell(1, course.step(1, 54.5, 1, 45.5), 1), "down on the street below the first steps");
        assertEquals(0, course.step(1, 63.5, 1, 45.5), "but beside the start pad is fine");
        assertEquals(-1, course.step(4, 74.5, 21, 21), "on the roof beside the way out over the wing");
        assertFalse(course.knows(12));
        assertTrue(course.away(1, 200, 42) > ParkourCourse.GONE);
    }

    @Test
    void aCourseNobodyDrewGoesByHeight() {
        assertFalse(ParkourRules.dropped(20, 17), "three down is a jump");
        assertTrue(ParkourRules.dropped(20, 16.5), "more is a fall");
    }
}
