package com.arcaneguilds.quest;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The line of the Fiore Railway as numbers: where the track runs, how high, and where a train is at any moment. Nothing here
 * needs a world, so all of it is checked without one. A train's place is worked out from the time alone; nobody has to
 * keep it moving where nobody looks.
 */
public final class RailRoute {
    private RailRoute() {}

    /** The steepest the track gets, in blocks up per block along. */
    static final double SLOPE = 1 / 9.0;
    /** Blocks a train goes in a tick at full speed, the blocks it needs to reach it, and the ticks it waits at a station. */
    static final double SPEED = 1.15, RAMP = 60;
    static final int WAIT = 300, DARK = 100;
    /** From the middle of a train to the middles of its engine and carriages, along the track. */
    static final double[] CARS = {11.5, 0, -11.5};
    /** How far a train goes past the end of a stretch until all of it is out of sight. */
    static final int OUT = 18;

    // ---- the line on the map ----

    /** A bend: the track goes straight to it and turns with this radius. */
    record Bend(double x, double z, double radius) {}

    /** The line through some bends as a point for every block along it: {x, z}. The first and the last bend are its ends. */
    static List<double[]> line(List<Bend> bends) {
        var out = new ArrayList<double[]>();
        double carry = 0, px = bends.getFirst().x, pz = bends.getFirst().z;
        out.add(new double[]{px, pz});
        for (int i = 1; i < bends.size(); i++) {
            var b = bends.get(i);
            double ax = b.x - bends.get(i - 1).x, az = b.z - bends.get(i - 1).z, al = Math.hypot(ax, az);
            ax /= al;
            az /= al;
            double tx = b.x, tz = b.z, turn = 0, r = b.radius, back = 0;
            if (i < bends.size() - 1) {
                double cx = bends.get(i + 1).x - b.x, cz = bends.get(i + 1).z - b.z, cl = Math.hypot(cx, cz);
                turn = Math.atan2(ax * cz / cl - az * cx / cl, ax * cx / cl + az * cz / cl);
                back = r * Math.tan(Math.abs(turn) / 2);
                tx -= ax * back;
                tz -= az * back;
            }
            double len = (tx - px) * ax + (tz - pz) * az;
            double t = 1 - carry;
            for (; t <= len; t++) out.add(new double[]{px + ax * t, pz + az * t});
            carry = len - (t - 1);
            px = tx;
            pz = tz;
            if (Math.abs(turn) > 1e-6) {                                        // round the bend
                double side = Math.signum(turn), ox = px - az * side * r, oz = pz + ax * side * r, from = Math.atan2(pz - oz, px - ox), arc = Math.abs(turn) * r;
                for (t = 1 - carry; t <= arc; t++) out.add(new double[]{ox + r * Math.cos(from + side * t / r), oz + r * Math.sin(from + side * t / r)});
                carry = arc - (t - 1);
                px = ox + r * Math.cos(from + turn);
                pz = oz + r * Math.sin(from + turn);
            }
        }
        return out;
    }

    /** A height the track must have at a stretch of the line (a town's street), from one index to another. */
    record Fixed(int from, int to, double y) {}

    /** The track's height along the line: near the ground, level through the towns, never steeper than {@link #SLOPE}, never under {@code least}. */
    static double[] heights(double[] ground, List<Fixed> fixed, double least) {
        int n = ground.length;
        double[] sum = new double[n + 1], y = new double[n];
        for (int i = 0; i < n; i++) sum[i + 1] = sum[i] + ground[i];
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 45), b = Math.min(n, i + 46);
            y[i] = Math.max(least, (sum[b] - sum[a]) / (b - a));
        }
        double[] low = new double[n], high = new double[n];
        java.util.Arrays.fill(low, -1e9);
        java.util.Arrays.fill(high, 1e9);
        for (var f : fixed) for (int i = Math.max(0, f.from); i <= Math.min(n - 1, f.to); i++) low[i] = high[i] = f.y;
        for (int i = 1; i < n; i++) {
            low[i] = Math.max(low[i], low[i - 1] - SLOPE);
            high[i] = Math.min(high[i], high[i - 1] + SLOPE);
        }
        for (int i = n - 2; i >= 0; i--) {
            low[i] = Math.max(low[i], low[i + 1] - SLOPE);
            high[i] = Math.min(high[i], high[i + 1] + SLOPE);
        }
        double[] up = new double[n], down = new double[n];
        for (int i = 0; i < n; i++) up[i] = down[i] = low[i] > high[i] ? (low[i] + high[i]) / 2 : Math.clamp(y[i], low[i], high[i]);
        for (int i = 1; i < n; i++) {
            up[i] = Math.max(up[i], up[i - 1] - SLOPE);
            down[i] = Math.min(down[i], down[i - 1] + SLOPE);
        }
        for (int i = n - 2; i >= 0; i--) {
            up[i] = Math.max(up[i], up[i + 1] - SLOPE);
            down[i] = Math.min(down[i], down[i + 1] + SLOPE);
        }
        for (int i = 0; i < n; i++) y[i] = (up[i] + down[i]) / 2;
        return y;
    }

    // ---- the timetable ----

    /** A stretch of real track: a point {x, y, z} for every block, y being the top of its bed. */
    public record Run(double[][] points) {
        /** Where something is that stands {@code s} blocks along; before the start and after the end it goes straight on. */
        double[] at(double s) {
            int i = Math.clamp((int) Math.floor(s), 0, points.length - 2);
            double t = s - i;
            double[] a = points[i], b = points[i + 1];
            return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * Math.clamp(t, 0, 1), a[2] + (b[2] - a[2]) * t};
        }

        double end() {
            return points.length - 1;
        }
    }

    /** A station: the town's name in the data, its run, and how far along the middle of the train stops. */
    public record Stop(String town, int run, double s) {}

    /** A part of the round trip. Moving: from s0 to s1 on a run. Waiting: at a stop. Dark: between two runs. */
    record Leg(int run, double s0, double s1, @Nullable Stop stop, boolean dark, int start, int ticks) {}

    /** Where a train is: on which run, how far along, how fast; where it stands or null; whether it is in the dark; the ticks left of this leg. */
    record Where(int run, double s, double speed, @Nullable Stop stop, boolean dark, int left, int leg) {}

    /** The whole round trip, over and over. */
    public static final class Table {
        final List<Run> runs;
        final List<Stop> stops;
        final List<Leg> legs = new ArrayList<>();
        final int round;

        /** {@code stops} are in the order they are reached: by run, then along it. */
        public Table(List<Run> runs, List<Stop> stops) {
            this.runs = List.copyOf(runs);
            this.stops = List.copyOf(stops);
            int t = 0;
            for (int r = 0; r < runs.size(); r++) {
                double s = -OUT, end = runs.get(r).end() + OUT;
                for (var stop : stops) {
                    if (stop.run != r) continue;
                    t = move(r, s, stop.s, t);
                    legs.add(new Leg(r, stop.s, stop.s, stop, false, t, WAIT));
                    t += WAIT;
                    s = stop.s;
                }
                t = move(r, s, end, t);
                legs.add(new Leg(r, end, end, null, true, t, DARK));
                t += DARK;
            }
            round = t;
        }

        private int move(int run, double from, double to, int t) {
            int ticks = Math.max(1, (int) Math.ceil(ticks(to - from)));
            legs.add(new Leg(run, from, to, null, false, t, ticks));
            return t + ticks;
        }

        /** The ticks a leg takes: speeding up over {@link #RAMP} blocks and slowing down over as many. */
        private static double ticks(double length) {
            double ramp = Math.min(RAMP, length / 2), top = SPEED * Math.sqrt(ramp / RAMP);
            return 2 * (2 * ramp / top) + (length - 2 * ramp) / top;
        }

        /** Trains on the line, evenly apart in time. */
        public int trains() {
            return runs.isEmpty() ? 0 : Math.max(1, Math.round(round / 2900f));
        }

        Where at(int train, double time) {
            double t = (time + (double) train * round / trains()) % round;
            int i = leg(t);
            var leg = legs.get(i);
            double in = t - leg.start;
            int left = (int) Math.ceil(leg.ticks - in);
            if (leg.stop != null || leg.dark) return new Where(leg.run, leg.s0, 0, leg.stop, leg.dark, left, i);
            double length = leg.s1 - leg.s0, ramp = Math.min(RAMP, length / 2), top = SPEED * Math.sqrt(ramp / RAMP), full = 2 * ramp / top, a = top / full, all = ticks(length);
            in = Math.min(in * all / leg.ticks, all);
            double s, v;
            if (in < full) {
                s = a * in * in / 2;
                v = a * in;
            } else if (in > all - full) {
                s = length - a * (all - in) * (all - in) / 2;
                v = a * (all - in);
            } else {
                s = ramp + (in - full) * top;
                v = top;
            }
            return new Where(leg.run, leg.s0 + s, v, null, false, left, i);
        }

        private int leg(double t) {
            int a = 0, b = legs.size() - 1;
            while (a < b) {
                int m = (a + b + 1) / 2;
                if (legs.get(m).start <= t) a = m;
                else b = m - 1;
            }
            return a;
        }

        /** The station a train on this leg stops at next (the one it stands at doesn't count). Null when there are none. */
        @Nullable Stop next(int leg) {
            for (int i = 1; i <= legs.size(); i++) {
                var l = legs.get((leg + i) % legs.size());
                if (l.stop != null) return l.stop;
            }
            return null;
        }

        /** Ticks until a train next arrives at a station, 0 while one stands there. */
        int until(Stop stop, double time) {
            int best = Integer.MAX_VALUE;
            for (var l : legs) {
                if (l.stop != stop) continue;
                for (int k = 0; k < trains(); k++) {
                    double t = (time + (double) k * round / trains()) % round;
                    if (t >= l.start && t < l.start + l.ticks) return 0;
                    best = Math.min(best, (int) Math.ceil(((l.start - t) % round + round) % round));
                }
            }
            return best;
        }

        /** Ticks a ride from one station to another takes, from pulling out to arriving. */
        int ride(Stop from, Stop to) {
            int a = -1, b = -1;
            for (var l : legs) {
                if (l.stop == from) a = l.start + l.ticks;
                if (l.stop == to) b = l.start;
            }
            return a < 0 || b < 0 ? 0 : ((b - a) % round + round) % round;
        }
    }
}
