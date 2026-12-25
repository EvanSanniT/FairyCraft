package com.arcaneguilds.quest;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

/** Fiore's outer provinces: every land biome has one, and new land only rises where it may. */
class ProvincesTest {
    private static final double OPEN_SEA = -.35, FAR = Provinces.SHORE;

    @Test
    void everyLandBiomeHasAProvince() throws Exception {
        var want = new HashSet<String>();
        try (var in = new InputStreamReader(ProvincesTest.class.getResourceAsStream("/data/arcaneguilds/quest_world/wild.json"), StandardCharsets.UTF_8)) {
            for (var e : JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("biomes").entrySet()) if (!e.getValue().getAsJsonObject().get("sea").getAsBoolean()) want.add(e.getKey());
        }
        var have = new HashSet<String>();
        for (var p : Provinces.ALL) {
            assertTrue(have.add(p.biome()), p.biome() + " once");
            double far = Math.hypot(p.x(), p.z());
            assertTrue(far > 1700 && far < Provinces.OUTER - 400, p.biome() + " lies in the ring");
            assertSame(p, Provinces.at(p.x() + 150, p.z() - 150));
            assertTrue(Provinces.top(p.x(), p.z(), OPEN_SEA, 0, .6, FAR) > 64, p.biome() + " would rise from the sea");
        }
        assertEquals(want, have);
    }

    @Test
    void theMarchesRepeatTheCountriesBesideOtherNeighbours() {
        for (int i = 0; i < Provinces.MARCHES.length; i++) {
            var p = Provinces.MARCHES[i];
            double far = Math.hypot(p.x(), p.z());
            assertTrue(far > 3000 && far < Provinces.OUTER - 400, p.biome() + " lies in the outer ring");
            assertSame(p, Provinces.at(p.x() + 150, p.z() - 150));
            assertTrue(Provinces.top(p.x(), p.z(), OPEN_SEA, 0, .6, FAR) > 64, p.biome() + " would rise from the sea");
            assertNotEquals(p.biome(), Provinces.MARCHES[(i + 1) % Provinces.MARCHES.length].biome());
        }
    }

    @Test
    void newLandStaysAwayFromOldLandAndFromTheSouthernSea() {
        assertEquals(0, Provinces.top(2350, -300, OPEN_SEA, 0, 0, 0), "nothing rises against older land");
        assertTrue(Provinces.top(2350, -300, OPEN_SEA, 0, 0, 40) < 63, "the ground sinks below the water before it reaches older land");
        assertEquals(0, Provinces.top(2350, -300, -.1, 1, 0, FAR), "land that is there already keeps its shape");
        assertEquals(0, Provinces.top(-1250, 1720, OPEN_SEA, 1, 0, FAR), "the south-west stays sea");
        assertEquals(0, Provinces.top(Provinces.OUTER + 1, 0, OPEN_SEA, -1, 0, FAR), "nothing beyond Fiore's border");
        for (double hills = -1; hills <= 1; hills += .25) for (double ridge = -1; ridge <= 1; ridge += .25) {
            int y = Provinces.top(2200, 800, -1, hills, ridge, FAR);
            assertTrue(y >= 64 && y <= 115, "a sensible height: " + y);
        }
    }

    @Test
    void oldLandKnowsHowFarItIs(@org.junit.jupiter.api.io.TempDir Path world) throws Exception {
        Files.createDirectories(world.resolve("region"));
        var head = new byte[8192];
        head[4 * (3 + 2 * 32) + 2] = 2;                                      // chunk 3, 2: blocks 48..63, 32..47
        Files.write(world.resolve("region/r.0.0.mca"), head);
        var old = WildLands.OldLand.load(world);
        assertEquals(0, old.distance(50, 40, 96));
        assertEquals(10, old.distance(73, 40, 96));
        assertEquals(5, old.distance(44, 29, 96), 1e-9);
        assertEquals(96, old.distance(-300, 40, 96));
        assertTrue(old.any(60, 40, 70, 40));
        assertFalse(old.any(64, 40, 90, 40));
    }
}
