package com.arcaneguilds.quest;

import com.arcaneguilds.quest.RailRoute.Fixed;
import com.arcaneguilds.quest.RailRoute.Run;
import com.arcaneguilds.quest.RailRoute.Stop;
import com.arcaneguilds.quest.RailRoute.Table;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RailRouteTest {
    private static Map<String, int[]> towns() {
        var out = new HashMap<String, int[]>();
        Railway.SPOTS.forEach((n, p) -> out.put(n, new int[]{p[0], p[1], n.equals("crocus") ? 74 : 57}));
        return out;
    }

    @Test
    void theSpotsAreTheOnesInTheLayout() throws Exception {
        try (var in = new InputStreamReader(getClass().getResourceAsStream("/data/arcaneguilds/quest_world/fiore_v15.json"))) {
            var sites = JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("sites");
            assertEquals(new HashSet<>(Railway.ORDER), Railway.SPOTS.keySet());
            Railway.SPOTS.forEach((n, p) -> {
                var at = sites.getAsJsonArray(n);
                assertArrayEquals(p, new int[]{at.get(0).getAsInt(), at.get(1).getAsInt()}, n);
            });
        }
    }

    @Test
    void theLineIsWholeAndRunsStraightThroughEveryTown() {
        var line = RailRoute.line(Railway.bends(towns()));
        for (int i = 1; i < line.size(); i++) {
            double d = Math.hypot(line.get(i)[0] - line.get(i - 1)[0], line.get(i)[1] - line.get(i - 1)[1]);
            assertTrue(d > .9 && d < 1.05, "a step of " + d + " at " + i);
        }
        towns().forEach((n, at) -> {
            var t = Railway.THROUGH.get(n);
            int on = 0;
            for (double[] p : line) {
                double x = p[0] - at[0], z = p[1] - at[1];
                if (Math.abs(x) > at[2] || Math.abs(z) > at[2]) continue;
                assertEquals(t.off(), t.alongX() ? z : x, .01, n + ": off its own track");
                on++;
            }
            assertTrue(on >= at[2] * 2 - 1, n + " has " + on + " blocks of track");
        });
        // no track where the map was already made, or in the city
        for (double[] p : line) assertTrue(Math.max(Math.abs(p[0]), Math.abs(p[1])) > 1300, "track at " + p[0] + ", " + p[1]);
    }

    @Test
    void nothingOfTheWildComesNearTheTrack() {
        for (double[] p : RailRoute.line(Railway.bends(towns()))) assertTrue(Railway.keepsClear((int) p[0] + 100, (int) p[1] - 100));
        assertTrue(!Railway.keepsClear(0, 0) && !Railway.keepsClear(-1600, 1500));
    }

    @Test
    void theTrackIsNeverTooSteepAndMeetsTheStreets() {
        var r = new Random(4);
        var ground = new double[4000];
        double h = 70;
        for (int i = 0; i < ground.length; i++) ground[i] = h = Math.clamp(h + r.nextGaussian() * 1.4, 50, 190);
        var y = RailRoute.heights(ground, List.of(new Fixed(500, 640, 120), new Fixed(3000, 3110, 68)), 67);
        for (int i = 1; i < y.length; i++) assertTrue(Math.abs(y[i] - y[i - 1]) <= RailRoute.SLOPE + 1e-6, "too steep at " + i);
        for (int i = 500; i <= 640; i++) assertEquals(120, y[i], 1e-6);
        for (int i = 3000; i <= 3110; i++) assertEquals(68, y[i], 1e-6);
        for (double v : y) assertTrue(v >= 67 - 1e-6);
    }

    @Test
    void piecesCoverTheLineOnceButForTheTowns() {
        int[] p = Railway.pieces(1000, List.of(new int[]{0, 60}, new int[]{400, 520}));
        var laid = new int[1000];
        for (int k = 0; k < p.length; k += 2) {
            assertTrue(p[k + 1] - p[k] <= 80);
            for (int i = p[k]; i < p[k + 1]; i++) laid[i]++;
        }
        for (int i = 0; i < 1000; i++) assertEquals(i < 60 || i >= 400 && i < 520 ? 0 : 1, laid[i], "at " + i);
    }

    private static Run straight(int blocks) {
        var points = new double[blocks][];
        for (int i = 0; i < blocks; i++) points[i] = new double[]{i, 70, 0};
        return new Run(points);
    }

    @Test
    void trainsKeepTheTimetable() {
        var stops = List.of(new Stop("a", 0, 60), new Stop("b", 0, 3000), new Stop("c", 1, 100));
        var table = new Table(List.of(straight(6000), straight(400)), stops);
        assertTrue(table.trains() > 1);
        for (int k = 0; k < table.trains(); k++) {
            var before = table.at(k, 0);
            var seen = new HashSet<String>();
            for (int t = 1; t <= table.round; t++) {
                var now = table.at(k, t);
                if (now.run() == before.run() && !now.dark() && !before.dark()) {
                    double d = now.s() - before.s();
                    assertTrue(d >= -1e-9 && d <= RailRoute.SPEED + 1e-6, "it jumps " + d);
                }
                if (now.stop() != null) {
                    seen.add(now.stop().town());
                    assertEquals(now.stop().s(), now.s());
                    assertEquals(0, table.until(now.stop(), t));
                }
                before = now;
            }
            assertEquals(3, seen.size());
        }
        // the board says when, and the train comes then
        int wait = table.until(stops.get(1), 17);
        assertTrue(wait > 0);
        assertEquals(1, table.until(stops.get(1), 16 + wait));
        assertEquals(0, table.until(stops.get(1), 17 + wait));
        int all = 0;
        for (int i = 0; i < 3; i++) all += table.ride(stops.get(i), stops.get((i + 1) % 3)) + RailRoute.WAIT;
        assertEquals(table.round, all);
        assertEquals("a", table.next(table.at(0, 50).leg()).town());
    }
}
