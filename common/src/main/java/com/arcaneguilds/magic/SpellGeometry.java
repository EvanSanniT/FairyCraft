package com.arcaneguilds.magic;

/**
 * Pure math that keeps a move's hit area in step with what the players see: where the solid
 * columns of an ice wall go, where a lane crosses a wall, how far a travelling sweep has got, and
 * the reach of area blasts drawn on the client. No Minecraft types, so it is tested in plain JUnit.
 */
public final class SpellGeometry {
    private SpellGeometry() {}

    /** Ticks a sweeping strike (Water Slicer, Storm Shred) takes to reach the end of its lane; the client draws it over the same ticks. */
    public static final int SWEEP_TICKS = 10;
    /** Ticks before Purple Rain's bolts land; the client arcs them over the same ticks. */
    public static final int RAIN_TICKS = 9;
    /** Soul Extinctor's dome at the end of the beam: the client draws it 2.6 blocks across at its widest. */
    public static final double DOME_RADIUS = 2.6;
    /** Thunderbolt's Fate: the bolt from the sky and its burst hit this far round where it lands. */
    public static final double FATE_RADIUS = 1.3;
    /** Iron Rock Spikes: the ring of spikes reaches about a block out and 1.5 up from the floor. */
    public static final double SPIKES_RADIUS = 1.15, SPIKES_HEIGHT = 1.6;

    /**
     * Sideways offsets of the solid columns along an ice wall {@code 2 * radius} wide, columns
     * {@code size} wide and at most {@code step} apart, kept inside the drawn ice.
     */
    public static double[] columnOffsets(double radius, double size, double step) {
        double span = Math.max(0, radius * 2 - size);
        int n = (int) Math.ceil(span / step - 1e-9) + 1;
        double[] out = new double[n];
        for (int i = 0; i < n; i++) out[i] = n == 1 ? 0 : -span / 2 + span * i / (n - 1);
        return out;
    }

    /**
     * Where along a segment ({@code 0..1}) it crosses a plane, given each end's signed distance
     * from the plane; {@code -1} when it does not cross.
     */
    public static double crossing(double from, double to) {
        if (from == to || from > 0 && to > 0 || from < 0 && to < 0) return -1;
        if (from == 0) return 0;
        return from / (from - to);
    }

    /** How far down its lane a sweep has travelled after {@code age} ticks, as a fraction 0..1. */
    public static double sweepFront(double age, int ticks) {
        return Math.clamp(age / ticks, 0, 1);
    }
}
