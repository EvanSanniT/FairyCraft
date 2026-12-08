package com.arcaneguilds.magic;

/**
 * Pure math that keeps a move's hit area in step with what the players see: where the solid
 * columns of an ice wall go, where a lane crosses a wall, how far a travelling sweep has got, and
 * the reach of area blasts drawn on the client. No Minecraft types, so it is tested in plain JUnit.
 */
public final class SpellGeometry {
    private SpellGeometry() {}

    /** Ticks a sweeping strike (Water Slicer, Storm Shred) takes for a 20-block lane; the client draws it over the same ticks. */
    public static final int SWEEP_TICKS = 10;
    /** Ticks Tornado Shot and Homing Shot fly (ranges 28 and 32: about two blocks a tick). */
    public static final int TORNADO_TICKS = 14, HOMING_TICKS = 16;
    /** How long Iron Rock Spikes stand (and pin mobs), drawn for the same ticks. */
    public static final int SPIKES_TICKS = 36;

    /** Ticks before Purple Rain's bolts land; the client arcs them over the same ticks. */
    public static final int RAIN_TICKS = 12;
    /** Soul Extinctor's dome at the end of the beam: the client draws it 2.6 blocks across at its widest. */
    public static final double DOME_RADIUS = 2.6;
    /** Thunderbolt's Fate: the bolt from the sky and its burst hit this far round where it lands. */
    public static final double FATE_RADIUS = 1.3;
    /** Iron Rock Spikes: the ring of spikes reaches about 1.6 blocks out and up to 3 above the floor. */
    public static final double SPIKES_RADIUS = 1.6, SPIKES_HEIGHT = 3;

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

    /** Ticks a sweep takes down a lane {@code length} blocks long: about two blocks a tick. */
    public static int sweepTicks(double length) {
        return (int) Math.clamp(Math.round(length / 2), 6, 14);
    }

    /** How far down its lane a sweep has travelled after {@code age} ticks, as a fraction 0..1. */
    public static double sweepFront(double age, int ticks) {
        return Math.clamp(age / ticks, 0, 1);
    }

    /** Closest approach between segments A (a0..a1) and B (b0..b1), parameters tA and tB in [0, 1]. */
    public record SegmentHit(double distSq, double tA, double tB) {}

    /**
     * Squared shortest distance and closest parameters between two 3D line segments (Ericson,
     * ClosestPtSegmentSegment), used by mid-air capsule-vs-capsule spell clashes.
     */
    public static SegmentHit closestSegments(
            double ax0, double ay0, double az0, double ax1, double ay1, double az1,
            double bx0, double by0, double bz0, double bx1, double by1, double bz1) {
        double ux = ax1 - ax0, uy = ay1 - ay0, uz = az1 - az0;
        double vx = bx1 - bx0, vy = by1 - by0, vz = bz1 - bz0;
        double wx = ax0 - bx0, wy = ay0 - by0, wz = az0 - bz0;
        double a = ux * ux + uy * uy + uz * uz;
        double e = vx * vx + vy * vy + vz * vz;
        double f = vx * wx + vy * wy + vz * wz;
        final double eps = 1e-12;
        double s, t;
        if (a <= eps && e <= eps) {
            s = t = 0;
        } else if (a <= eps) {
            s = 0;
            t = Math.clamp(f / e, 0, 1);
        } else {
            double c = ux * wx + uy * wy + uz * wz;
            if (e <= eps) {
                t = 0;
                s = Math.clamp(-c / a, 0, 1);
            } else {
                double b = ux * vx + uy * vy + uz * vz;
                double denom = a * e - b * b;
                s = denom != 0 ? Math.clamp((b * f - c * e) / denom, 0, 1) : 0;
                t = (b * s + f) / e;
                if (t < 0) {
                    t = 0;
                    s = Math.clamp(-c / a, 0, 1);
                } else if (t > 1) {
                    t = 1;
                    s = Math.clamp((b - c) / a, 0, 1);
                }
            }
        }
        double dx = (ax0 + ux * s) - (bx0 + vx * t);
        double dy = (ay0 + uy * s) - (by0 + vy * t);
        double dz = (az0 + uz * s) - (bz0 + vz * t);
        return new SegmentHit(dx * dx + dy * dy + dz * dz, s, t);
    }
}
