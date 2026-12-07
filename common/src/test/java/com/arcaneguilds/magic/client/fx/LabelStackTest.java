package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LabelStackTest {
    @Test
    void separateLabelsStayPut() {
        int[] steps = new int[2];
        LabelStack.place(new double[]{-1, 1}, new double[]{0, 0}, new double[]{.4, .4}, new double[]{.1, .1}, 2, steps);
        assertArrayEquals(new int[]{0, 0}, steps);
    }

    @Test
    void overlappingLabelsStackWithoutTouching() {
        double[] x = {0, .2, -.1}, y = {0, .02, 0}, w = {.5, .5, .5}, h = {.1, .1, .1};
        int[] steps = new int[3];
        LabelStack.place(x, y, w, h, 3, steps);
        assertEquals(0, steps[0], "the nearest label keeps its spot");
        assertTrue(steps[1] > 0 && steps[2] > 0);
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < i; j++) {
                double bi = LabelStack.bottom(y[i], h[i], steps[i]), bj = LabelStack.bottom(y[j], h[j], steps[j]);
                assertTrue(bi >= bj + h[j] - 1e-9 || bj >= bi + h[i] - 1e-9, "labels " + i + " and " + j + " overlap");
            }
    }

    @Test
    void climbingIsCapped() {
        int n = 8;
        double[] x = new double[n], y = new double[n], w = new double[n], h = new double[n];
        java.util.Arrays.fill(w, .5);
        java.util.Arrays.fill(h, .1);
        int[] steps = new int[n];
        LabelStack.place(x, y, w, h, n, steps);
        for (int s : steps) assertTrue(s <= LabelStack.MAX_STEPS);
    }
}
