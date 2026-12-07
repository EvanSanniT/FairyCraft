package com.arcaneguilds.magic.client.fx;

/**
 * Keeps floating labels from overlapping. Labels are boxes in view space (x right, y up, both
 * divided by depth), placed nearest first. A label that overlaps one already placed climbs one
 * step at a time, by its own height plus a small gap, until it is clear or reaches {@link #MAX_STEPS}.
 */
public final class LabelStack {
    public static final int MAX_STEPS = 4;
    /** Gap between stacked labels, as a share of the label's height. */
    public static final double GAP = .15;

    private LabelStack() {}

    /**
     * @param x      box centres, nearest label first
     * @param y      box bottoms
     * @param halfW  box half widths
     * @param height box heights
     * @param n      how many labels
     * @param steps  out: how many steps each label climbs
     */
    public static void place(double[] x, double[] y, double[] halfW, double[] height, int n, int[] steps) {
        for (int i = 0; i < n; i++) {
            int s = 0;
            while (s < MAX_STEPS && overlapsPlaced(x, y, halfW, height, steps, i, s)) s++;
            steps[i] = s;
        }
    }

    /** The bottom of label {@code i} after climbing {@code s} steps. */
    public static double bottom(double y, double height, int s) {
        return y + s * height * (1 + GAP);
    }

    private static boolean overlapsPlaced(double[] x, double[] y, double[] halfW, double[] height, int[] steps,
                                          int i, int s) {
        double b = bottom(y[i], height[i], s), t = b + height[i];
        for (int j = 0; j < i; j++) {
            if (Math.abs(x[i] - x[j]) >= halfW[i] + halfW[j]) continue;
            double bj = bottom(y[j], height[j], steps[j]), tj = bj + height[j];
            if (b < tj && bj < t) return true;
        }
        return false;
    }
}
