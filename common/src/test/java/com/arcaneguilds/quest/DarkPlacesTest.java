package com.arcaneguilds.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

class DarkPlacesTest {
    private static final int SIDE = 32, HEIGHT = 16;
    private static final short AIR = 1 << 8, WALL = (short) (15 << 4 | 1 << 9 | 1 << 10), ROCK = (short) (15 << 4 | 1 << 9), LANTERN = 15;

    /** A closed room of 20 by 20, 5 high, in a block of {@code around}. */
    private static short[] room(short around, short walls) {
        var cells = new short[SIDE * SIDE * HEIGHT];
        for (int i = 0; i < cells.length; i++) {
            int x = i % SIDE, z = i / SIDE % SIDE, y = i / (SIDE * SIDE);
            boolean in = x >= 6 && x < 26 && z >= 6 && z < 26 && y >= 4 && y < 9, shell = x >= 5 && x < 27 && z >= 5 && z < 27 && y >= 3 && y < 10;
            cells[i] = in ? AIR : shell ? walls : around;
        }
        return cells;
    }

    private static boolean[] all() {
        var want = new boolean[SIDE * SIDE * HEIGHT];
        Arrays.fill(want, true);
        return want;
    }

    @Test
    void aDarkRoomGetsLightAndOnlyOnce() {
        var cells = room(AIR, WALL);
        var lamps = DarkPlaces.place(cells, all(), SIDE, HEIGHT);
        assertFalse(lamps.isEmpty());
        assertTrue(lamps.size() <= 24, "not a lamp in every corner: " + lamps.size());
        for (int c : lamps) {
            assertEquals(AIR, cells[c]);
            cells[c] = DarkPlaces.LAMP;
        }
        assertTrue(DarkPlaces.place(cells, all(), SIDE, HEIGHT).isEmpty(), "it is bright now");
    }

    @Test
    void cavesAndBrightRoomsStayAsTheyAre() {
        assertTrue(DarkPlaces.place(room(ROCK, ROCK), all(), SIDE, HEIGHT).isEmpty(), "nobody built this");
        var lit = room(AIR, WALL);
        for (int z = 8; z < 26; z += 4) for (int x = 8; x < 26; x += 4) lit[(7 * SIDE + z) * SIDE + x] = LANTERN;
        assertTrue(DarkPlaces.place(lit, all(), SIDE, HEIGHT).isEmpty(), "lanterns enough");
        var open = room(AIR, WALL);
        for (int i = 9 * SIDE * SIDE; i < open.length; i++) open[i] = AIR;
        assertTrue(DarkPlaces.place(open, all(), SIDE, HEIGHT).isEmpty(), "the sky does it");
    }
}
