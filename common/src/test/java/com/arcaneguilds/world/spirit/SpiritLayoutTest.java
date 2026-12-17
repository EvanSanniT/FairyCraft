package com.arcaneguilds.world.spirit;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** S1.2: the generated layout puts the plaza under the arrival point and the hall's bridge on the plaza rim. */
class SpiritLayoutTest {
    static com.arcaneguilds.world.BuildLayout.Layout real() throws Exception {
        return SpiritBuilds.parse(Files.readString(Path.of("src/main/resources/data/arcaneguilds/spirit/layout.json")));
    }

    @Test
    void piecesAndSpots() throws Exception {
        var l = real();
        assertTrue(l.version() >= 1);
        var names = java.util.List.copyOf(l.pieces().keySet());
        assertEquals(java.util.List.of("gate_plaza", "kings_hall"), names.subList(0, 2));
        assertEquals(16, names.size(), "the plaza, the hall, twelve Zodiac Isles, the star bridge and the garden: " + names);
        var arrival = l.spot("arrival");
        assertEquals(0, arrival.getX());
        assertEquals(101, arrival.getY(), "the arrival point matches SpiritWorld.ARRIVAL");
        assertEquals(0, arrival.getZ());
        for (String s : new String[] {"gate", "door", "altar", "throne"}) assertNotNull(l.spot(s), s);
    }

    @Test
    void hallIsNorthOfThePlazaAndLevelWithIt() throws Exception {
        var l = real();
        assertTrue(l.spot("door").getZ() < -22, "the hall stands beyond the plaza's north rim");
        assertEquals(101, l.spot("door").getY(), "walk straight across the bridge");
        assertTrue(l.spot("throne").getZ() < l.spot("altar").getZ(), "the altar stands before the throne");
        assertEquals(l.pieces().get("gate_plaza").origin().getY(), l.pieces().get("kings_hall").origin().getY());
    }
}
