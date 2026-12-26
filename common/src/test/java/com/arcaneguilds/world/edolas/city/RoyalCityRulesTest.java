package com.arcaneguilds.world.edolas.city;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoyalCityRulesTest {
    static RoyalCityRules.Layout layout() throws Exception {
        Path p = Path.of("src/main/resources/data/arcaneguilds/edolas/royal_city.json");
        if (!Files.exists(p)) p = Path.of("common").resolve(p);
        return RoyalCityRules.parse(Files.readString(p));
    }

    @Test
    void layoutHasEverySpotTheOtherSystemsNeed() throws Exception {
        var l = layout();
        for (String s : new String[] {"gate", "gate_outside", "plaza", "palace_forecourt", "hangar", "black_market", "parkour_start"})
            assertNotNull(l.spot(s), s);
        assertEquals(208, l.span());
        assertEquals(13, l.slicesPerSide());
        assertEquals(169, l.slices());
    }

    @Test
    void spotsLieInsideTheWallsAndTheirDistricts() throws Exception {
        var l = layout();
        for (var e : l.spots().entrySet()) {
            int[] s = e.getValue();
            if (e.getKey().equals("gate_outside")) {
                assertEquals(RoyalCityRules.Ground.TERRACE, RoyalCityRules.ground(l, s[0], s[2]));
                continue;
            }
            assertTrue(s[0] >= 0 && s[0] < l.size() && s[2] >= 0 && s[2] < l.size(), e.getKey());
        }
        assertEquals("central_plaza", l.district(96, 96));
        assertEquals("palace_quarter", l.district(96, 36));
        assertEquals("gate_plaza", l.district(96, 185));
    }

    @Test
    void districtsDoNotOverlap() throws Exception {
        var l = layout();
        for (int x = 0; x < l.size(); x++)
            for (int z = 0; z < l.size(); z++) {
                int n = 0;
                for (var a : l.districts().values()) if (a.contains(x, z)) n++;
                assertTrue(n <= 1, x + "," + z);
            }
    }

    @Test
    void groundHasWallsAGateAvenuesAndAPlaza() throws Exception {
        var l = layout();
        assertEquals(RoyalCityRules.Ground.WALL, RoyalCityRules.ground(l, 0, 50));
        assertEquals(RoyalCityRules.Ground.WALL, RoyalCityRules.ground(l, 50, 0));
        assertEquals(RoyalCityRules.Ground.GATE, RoyalCityRules.ground(l, 96, 191), "the gate is open");
        assertEquals(RoyalCityRules.Ground.GATE_TOWER, RoyalCityRules.ground(l, 88, 191));
        assertEquals(RoyalCityRules.Ground.PLAZA, RoyalCityRules.ground(l, 96, 96));
        assertEquals(RoyalCityRules.Ground.CONDUIT, RoyalCityRules.ground(l, 96, 40), "a conduit runs up the avenue to the palace");
        assertEquals(RoyalCityRules.Ground.STREET, RoyalCityRules.ground(l, 99, 40));
        assertEquals(RoyalCityRules.Ground.PAVING, RoyalCityRules.ground(l, 40, 40));
        assertEquals(RoyalCityRules.Ground.TERRACE, RoyalCityRules.ground(l, -3, 40));
        assertEquals(l.wall() + 6, RoyalCityRules.wallHeight(l, RoyalCityRules.Ground.GATE_TOWER));
        // the spots used as arenas are open ground, not wall
        for (String s : new String[] {"plaza", "palace_forecourt", "hangar", "gate"}) {
            int[] p = l.spot(s);
            assertEquals(0, RoyalCityRules.wallHeight(l, RoyalCityRules.ground(l, p[0], p[2])), s);
        }
    }

    @Test
    void siteScoreWantsAllPlainsAndFlatGround() {
        int n = RoyalCityRules.SAMPLES * RoyalCityRules.SAMPLES;
        boolean[] plains = new boolean[n];
        Arrays.fill(plains, true);
        int[] flat = new int[n];
        Arrays.fill(flat, 70);
        assertEquals(RoyalCityRules.MAX_RELIEF, RoyalCityRules.siteScore(plains, flat));
        int[] hilly = flat.clone();
        hilly[3] = 70 + RoyalCityRules.MAX_RELIEF + 1;
        assertEquals(-1, RoyalCityRules.siteScore(plains, hilly));
        plains[10] = false;
        assertEquals(-1, RoyalCityRules.siteScore(plains, flat));
    }

    @Test
    void ringsCoverEachStepOnce() {
        assertEquals(1, RoyalCityRules.ring(0).size());
        var seen = new java.util.HashSet<String>();
        for (int r = 0; r <= 5; r++) for (int[] d : RoyalCityRules.ring(r)) assertTrue(seen.add(d[0] + "," + d[1]));
        assertEquals(11 * 11, seen.size());
    }

    @Test
    void streetLevelIsTheMedian() {
        assertEquals(70, RoyalCityRules.streetLevel(new int[] {60, 70, 90}));
        assertEquals(66, RoyalCityRules.streetLevel(new int[] {66, 64, 66, 80, 65}));
    }

    @Test
    void samplesSpanTheWholeBuild() {
        assertEquals(0, RoyalCityRules.sampleOffset(0, 208));
        assertEquals(207, RoyalCityRules.sampleOffset(RoyalCityRules.SAMPLES - 1, 208));
    }

    @Test
    void directionsAndDistances() {
        assertEquals("north", RoyalCityRules.direction(0, -10));
        assertEquals("east", RoyalCityRules.direction(10, 0));
        assertEquals("south-west", RoyalCityRules.direction(-10, 10));
        assertEquals("", RoyalCityRules.direction(0, 0));
        assertEquals(240, RoyalCityRules.roundDistance(237));
        assertEquals(1250, RoyalCityRules.roundDistance(1262));
    }

    @Test
    void blockoutBoxesStayInsideTheBuild() throws Exception {
        var l = layout();
        assertTrue(l.boxes().size() > 100, "Phase B blockout is in the layout");
        for (var b : l.boxes()) {
            assertTrue(b.x0() >= -l.margin() && b.x1() < l.size() + l.margin(), b.toString());
            assertTrue(b.z0() >= -l.margin() && b.z1() < l.size() + l.margin(), b.toString());
            assertTrue(b.y0() >= -l.depth() && b.y1() <= l.height(), b.toString());
            // Vanilla blocks, plus the mod's own parkour pads (Phase C: the Spire Climb is the Capital Parkour).
            assertTrue(b.block().startsWith("minecraft:") || b.block().startsWith("arcaneguilds:parkour_"), "vanilla blocks or pads only: " + b);
        }
    }

    @Test
    void arenasAndTheGateStayOpen() throws Exception {
        var l = layout();
        for (String name : new String[] {"plaza", "palace_forecourt", "hangar", "gate", "gate_outside"}) {
            int[] s = l.spot(name);
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    for (int y = 0; y <= 3; y++) {
                        boolean solid = false;
                        for (var b : l.boxes())
                            if (b.sets(s[0] + dx, y, s[2] + dz)) solid = b.mode() != RoyalCityRules.Mode.AIR;
                        assertTrue(!solid, name + " is blocked at " + dx + "," + y + "," + dz);
                    }
        }
    }

    @Test
    void avenuesStayClearSouthOfThePalace() throws Exception {
        var l = layout();
        for (int t = 31; t < l.size() - 2; t++)
            for (int a = 92; a <= 99; a++)
                for (int y = 1; y <= 3; y++) {
                    boolean ns = false, ew = false;
                    for (var b : l.boxes()) {
                        if (b.sets(a, y, t)) ns = b.mode() != RoyalCityRules.Mode.AIR;
                        if (t < l.size() - 2 && t >= 2 && b.sets(t, y, a)) ew = b.mode() != RoyalCityRules.Mode.AIR;
                    }
                    assertTrue(!ns, "north-south avenue blocked at " + a + "," + y + "," + t);
                    assertTrue(!ew, "east-west avenue blocked at " + t + "," + y + "," + a);
                }
    }

    @Test
    void boxStepsCoverEveryBoxInOrderWithinBudget() throws Exception {
        var l = layout();
        int seen = 0;
        for (int k = 0; k < l.boxSteps().size(); k++) {
            var step = l.boxStep(k);
            assertTrue(!step.isEmpty());
            long v = 0;
            for (var b : step) v += b.volume();
            assertTrue(step.size() == 1 || v <= RoyalCityRules.BOX_BUDGET, "step " + k + " is " + v);
            assertEquals(l.boxes().get(seen), step.get(0));
            seen += step.size();
        }
        assertEquals(l.boxes().size(), seen);
        assertEquals(l.slices() + l.boxSteps().size(), l.steps());
    }

    @Test
    void shellsAreHollowAndWallsHaveNoLid() {
        var shell = new RoyalCityRules.Box(0, 0, 0, 4, 4, 4, "minecraft:stone", RoyalCityRules.Mode.SHELL);
        assertTrue(shell.sets(0, 2, 2));
        assertTrue(shell.sets(2, 4, 2), "a shell has a roof");
        assertTrue(!shell.sets(2, 0, 2), "and no floor");
        assertTrue(!shell.sets(2, 2, 2), "and is hollow");
        var walls = new RoyalCityRules.Box(0, 0, 0, 4, 4, 4, "minecraft:stone", RoyalCityRules.Mode.WALLS);
        assertTrue(!walls.sets(2, 4, 2));
        assertEquals(125, walls.volume());
    }

    @Test
    void spireClimbClimbsAboveTheWholeCity() throws Exception {
        var l = layout();
        int last = -1;
        for (String name : new String[]{"spire_start", "spire_cp1", "spire_cp2", "spire_cp3", "spire_cp4", "spire_cp5", "spire_cp6",
                "spire_cp7", "spire_cp8", "spire_finish"}) {
            int[] p = l.spot(name);
            assertNotNull(p, name);
            // Checkpoint 5 is the one step down: from high over the wing back to the third tier.
            assertTrue(p[1] > last || name.equals("spire_cp5") && p[1] == last - 1, name + " should be higher than the checkpoint before it");
            last = p[1];
        }
        int top = l.boxes().stream().filter(b -> b.mode() != RoyalCityRules.Mode.AIR).mapToInt(RoyalCityRules.Box::y1).max().orElse(0);
        assertTrue(last >= top - 2, "the finish (y " + last + ") should stand at the top of the city (y " + top + ")");
    }

    /** The block a layout leaves at a cell (null for air), the last box that sets it winning. */
    private static String at(RoyalCityRules.Layout l, int x, int y, int z) {
        String got = null;
        for (var b : l.boxes()) if (b.sets(x, y, z)) got = b.mode() == RoyalCityRules.Mode.AIR ? null : b.block();
        return got;
    }

    @Test
    void everyPostHasRoomToStand() throws Exception {
        var l = layout();
        for (var post : RoyalCityRules.POSTS) {
            int[] p = l.spot(post.spot());
            assertNotNull(p, post.spot());
            assertEquals(null, at(l, p[0], p[1], p[2]), post.spot() + " feet");
            assertEquals(null, at(l, p[0], p[1] + 1, p[2]), post.spot() + " head");
        }
        int[] dealer = l.spot("black_market");
        assertNotNull(at(l, dealer[0], dealer[1] - 1, dealer[2]), "the dealer stands on the vault floor");
    }

    @Test
    void theSpireClimbHasItsPads() throws Exception {
        var l = layout();
        int[] s = l.spot("spire_start"), f = l.spot("spire_finish");
        assertEquals("arcaneguilds:parkour_start", at(l, s[0], s[1], s[2]));
        assertEquals("arcaneguilds:parkour_finish", at(l, f[0], f[1], f[2]));
        for (int k = 1; k <= 8; k++) {
            int[] c = l.spot("spire_cp" + k);
            assertEquals("arcaneguilds:parkour_checkpoint[stage=" + k + "]", at(l, c[0], c[1], c[2]));
        }
        assertNotNull(l.spot("spire_board"));
    }

    @Test
    void theUndercityHasAWayDown() throws Exception {
        var l = layout();
        int[] top = l.spot("undercity_stairs");
        assertNotNull(top);
        // The stairwell's top step is open to the street, and the passage at its foot reaches the tunnel.
        assertEquals(null, at(l, top[0], 0, top[2] + 2));
        assertEquals(null, at(l, 98, -9, 170));
        assertEquals(null, at(l, 96, -9, 170));
    }

    @Test
    void extaliaRisesClearOfTheCity() {
        assertEquals(200, RoyalCityRules.extaliaHeight(200, 72, 110, 16));
        assertEquals(72 + 130 + 16, RoyalCityRules.extaliaHeight(200, 72, 130, 16));
    }

    @Test
    void postsNeedOnlyWhatIsMissing() {
        var gate = RoyalCityRules.POSTS.get(0);
        assertEquals(2, RoyalCityRules.missing(gate, 0));
        assertEquals(0, RoyalCityRules.missing(gate, 5));
        assertTrue(RoyalCityRules.postTag(gate).endsWith(".gate"));
    }

    @Test
    void everySoundHasItsSpot() throws Exception {
        var l = layout();
        for (var a : RoyalCityRules.AMBIENTS) {
            assertNotNull(l.spot(a.spot()), a.spot());
            assertEquals(0, a.every() % 5, "the ambience ticks every 5: " + a.spot());
        }
        assertNotNull(l.spot("palace"));
    }

    @Test
    void thePalaceBellTollsAtDawnAndDusk() {
        assertTrue(RoyalCityRules.bellTolls(0));
        assertTrue(RoyalCityRules.bellTolls(24000 + 30));
        assertTrue(RoyalCityRules.bellTolls(12060));
        assertTrue(!RoyalCityRules.bellTolls(6000));
        assertTrue(!RoyalCityRules.bellTolls(15));
    }

    @Test
    void thePalaceStairsClimbToTheWarRoom() throws Exception {
        var l = layout();
        for (int i = 0; i < 12; i++) {           // the throne hall to the library
            assertTrue(at(l, 108, i, 13 + i).startsWith("minecraft:quartz_stairs"), "library stair " + i);
            assertEquals(null, at(l, 108, i + 1, 13 + i), "headroom over library stair " + i);
            assertEquals(null, at(l, 108, i + 2, 13 + i), "headroom over library stair " + i);
        }
        for (int i = 0; i < 9; i++) {            // the library to the war room
            assertTrue(at(l, 100, 12 + i, 12 + i).startsWith("minecraft:quartz_stairs"), "war room stair " + i);
            assertEquals(null, at(l, 100, 13 + i, 12 + i), "headroom over war room stair " + i);
            assertEquals(null, at(l, 100, 14 + i, 12 + i), "headroom over war room stair " + i);
        }
    }

    @Test
    void theHangarIsOneTallRoom() throws Exception {
        var l = layout();
        int[] h = l.spot("hangar");
        for (int y = 0; y <= 12; y++) assertEquals(null, at(l, h[0], y, h[2]), "hangar open at y " + y);
    }

    @Test
    void timingFindsTheSlowestStep() {
        var t = new RoyalCityRules.Timing();
        assertEquals("no steps timed", t.summary());
        t.add(0, 10_000_000);
        t.add(1, 70_000_000);
        t.add(2, 20_000_000);
        assertEquals(3, t.steps());
        assertEquals(70, t.maxMs());
        assertEquals("3 steps, average 33 ms, slowest 70 ms (step 1), 1 over 50 ms", t.summary());
        t.reset();
        assertEquals(0, t.steps());
    }

    @Test
    void noStepPlacesMoreThanTheBudget() throws Exception {
        var l = layout();
        for (int k = 0; k < l.steps() - l.slices(); k++) {
            var step = l.boxStep(k);
            long v = step.stream().mapToLong(RoyalCityRules.Box::volume).sum();
            assertTrue(v <= RoyalCityRules.BOX_BUDGET || step.size() == 1, "step " + k + " places " + v);
        }
        assertTrue(l.steps() - l.slices() < 40, "the buildings go up in under 2 seconds of steps");
    }
}
