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
}
