package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GuildMarkArtTest {
    /** Smoothing rounds the stairs of a drawing, but a line one cell wide and a single dot must still be there. */
    @Test
    void thinLinesAndDotsSurviveSmoothing() {
        int n = 32, side = 128;
        var cells = new boolean[n * n];
        for (int y = 4; y < 28; y++) cells[y * n + 8] = true;
        cells[20 * n + 20] = true;
        var ink = GuildMarkArt.smooth(cells, n, side);
        assertTrue(ink[64 * side + 34] > .9f, "the line");
        assertTrue(ink[82 * side + 82] > .3f, "the dot");
        assertEquals(0, ink[64 * side + 60], "nothing in between");
        assertEquals(0, ink[0]);
    }
}
