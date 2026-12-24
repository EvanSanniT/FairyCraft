package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.ShowPieceShapes.Mood;
import com.arcaneguilds.magic.cosmetic.ShowPieces;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

/** Evan (Dec 24): items from the show, each with a creative effect that fits it. */
class ShowPieceShapesTest {
    /** A piece is on all the time, so it has to stay far cheaper than a spell; a trick lasts under three seconds. */
    private static final int ALWAYS = 3_500, TRICK = 9_000;

    private static final class Counter implements FxTarget {
        int count;
        double far, sum;

        private MeshFx.Sink sink() {
            return (x, y, z, c, u, v, l) -> {
                assertTrue(Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z), "a point is not a number");
                far = Math.max(far, Math.hypot(x, z - 6));
                sum += x * 3 + y * 5 + z * 7;
                count++;
            };
        }

        @Override public MeshFx.Sink solid() { return sink(); }
        @Override public MeshFx.Sink translucent() { return sink(); }
        @Override public MeshFx.Sink ink() { return sink(); }
        @Override public MeshFx.Sink glow() { return sink(); }
        @Override public int light() { return MeshFx.FULL_BRIGHT; }
    }

    private static MoveShapes.Frame frame() {
        return new MoveShapes.Frame().set(0, -1, 6, new double[] {-1, 0, 0}, new double[] {0, 1, 0}, new double[] {0, 0, 1});
    }

    private static Mood walking(double age, boolean low) {
        var m = new Mood();
        m.age = age;
        m.low = low;
        m.moving = .8;
        m.still = 60;
        m.land = age % 40;
        m.drop = 3;
        m.raining = m.cold = m.night = true;
        m.steps = ShowPieceShapes.STEPS;
        for (int i = 0; i < m.steps; i++) {
            m.step[i * 4] = .2;
            m.step[i * 4 + 1] = -1;
            m.step[i * 4 + 2] = 6 - i * .3;
            m.step[i * 4 + 3] = 2 + i * 5;
            m.stepId[i] = i;
        }
        return m;
    }

    private static Counter draw(String id, Mood m) {
        var out = new Counter();
        ShowPieceShapes.draw(out, frame(), id, m);
        return out;
    }

    @Test
    void everyPieceDoesSomethingAndStaysCheap() {
        for (String id : ShowPieces.ALL.keySet()) {
            int most = 0, mostLow = 0;
            for (int age = 0; age < 240; age += 3) {
                var full = draw(id, walking(age, false));
                var low = draw(id, walking(age, true));
                most = Math.max(most, full.count);
                assertTrue(full.count <= ALWAYS, id + " draws " + full.count + " vertices all the time");
                mostLow = Math.max(mostLow, low.count);
                assertTrue(full.far < 4, id + " reaches " + full.far + " blocks");
            }
            assertTrue(most > 0, id + " does nothing");
            assertTrue(mostLow <= most, id + " costs more on low effects");
        }
    }

    @Test
    void everyTrickShowsForEveryOutcomeAndEnds() {
        for (String id : ShowPieces.ALL.keySet())
            for (int seed = 0; seed < 40; seed++) {
                int changed = 0;
                for (int age = 1; age < ShowPieceShapes.TRICK; age += 4) {
                    var m = new Mood();
                    m.age = 500 + age;
                    m.trick = age;
                    m.seed = seed;
                    var seen = draw(id, m);
                    if (Math.abs(seen.sum - plain(id, m.age).sum) > 1) changed++;
                    assertTrue(seen.count <= TRICK, id + " trick draws " + seen.count + " vertices");
                    assertTrue(seen.far < 4, id + " trick reaches " + seen.far + " blocks");
                }
                assertTrue(changed >= 6, id + " has no trick with seed " + seed);
                var over = new Mood();
                over.age = 600;
                over.trick = ShowPieceShapes.TRICK;
                over.seed = seed;
                assertEquals(plain(id, 600).count, draw(id, over).count, id + "'s trick never ends");
            }
    }

    private static Counter plain(String id, double age) {
        var m = new Mood();
        m.age = age;
        return draw(id, m);
    }

    @Test
    void outcomesAreRandomButInRange() {
        var signs = new HashSet<Integer>();
        var speeds = new HashSet<Integer>();
        int top = 0;
        for (int seed = 0; seed < 2000; seed++) {
            var m = new Mood();
            m.seed = seed;
            signs.add(ShowPieceShapes.pick(m, 1, 12));
            speeds.add(ShowPieceShapes.pick(m, 1, ShowPieceShapes.SPEEDS.length));
            int score = ShowPieceShapes.score(m);
            assertTrue(score >= 1 && score <= 9999, "score " + score);
            if (score == 9999) top++;
        }
        assertEquals(12, signs.size());
        assertEquals(12, ShowPieceShapes.SIGNS.size());
        assertEquals(ShowPieceShapes.SPEEDS.length, speeds.size());
        assertTrue(top > 40 && top < 200, "a top score came up " + top + " times in 2000");
    }
}
