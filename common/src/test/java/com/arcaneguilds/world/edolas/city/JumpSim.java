package com.arcaneguilds.world.edolas.city;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Plays parkour jumps with vanilla movement (sprint, jump, air control, friction, collisions, ladders) against a city
 * layout, so a test can tell a hard jump from an impossible one. Numbers are 1.21.1's: 0.42 jump, 0.08 gravity, 0.98
 * drag, 0.91 air friction, 0.6 slipperiness, a 0.6 x 1.8 player.
 */
final class JumpSim {
    /** Where feet can be: x0, z0, x1, z1 and the height. */
    record Area(double x0, double z0, double x1, double z1, double y) {}

    /** A jump from {@code from} to {@code to}, or onto the ladder cell {x, z, y0, y1} when {@code to} is null. */
    record Jump(int stage, String name, Area from, Area to, int[] ladder) {}

    /** @param possible some attempt lands; @param practised the best attempt's success rate when repeated with human-sized errors;
     *  @param line that attempt */
    record Rating(boolean possible, double practised, double[] line) {}

    private static final double HALF = 0.3, TALL = 1.8, EPS = 1e-7;
    private final Map<Long, String> blocks = new HashMap<>();
    private final Map<Long, double[][]> shapes = new HashMap<>();

    JumpSim(RoyalCityRules.Layout l, int x0, int z0, int x1, int z1) {
        for (var b : l.boxes()) {
            if (b.x1() < x0 || b.x0() > x1 || b.z1() < z0 || b.z0() > z1) continue;
            for (int x = Math.max(x0, b.x0()); x <= Math.min(x1, b.x1()); x++)
                for (int z = Math.max(z0, b.z0()); z <= Math.min(z1, b.z1()); z++)
                    for (int y = b.y0(); y <= b.y1(); y++) {
                        if (!b.sets(x, y, z)) continue;
                        if (b.mode() == RoyalCityRules.Mode.AIR) blocks.remove(key(x, y, z));
                        else blocks.put(key(x, y, z), b.block());
                    }
        }
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) blocks.putIfAbsent(key(x, -1, z), "stone");
        blocks.forEach((k, b) -> shapes.put(k, shape(b)));
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 512) << 40) | ((long) (y + 512) << 20) | (z + 512);
    }

    private static double[][] shape(String b) {
        if (b.contains("ladder")) {
            if (b.contains("east")) return new double[][] {{0, 0, 0, .1875, 1, 1}};
            if (b.contains("west")) return new double[][] {{.8125, 0, 0, 1, 1, 1}};
            if (b.contains("south")) return new double[][] {{0, 0, 0, 1, 1, .1875}};
            return new double[][] {{0, 0, .8125, 1, 1, 1}};
        }
        if (b.contains("parkour_") || b.contains("chain") || b.contains(":lantern")) return new double[0][];
        if (b.contains("fence")) return new double[][] {{.375, 0, .375, .625, 1.5, .625}};
        if (b.contains("iron_bars")) return new double[][] {{.4375, 0, .4375, .5625, 1, .5625}};
        if (b.contains("_wall")) return new double[][] {{.25, 0, .25, .75, 1.5, .75}};
        if (b.contains("trapdoor")) return b.contains("half=top") ? new double[][] {{0, .8125, 0, 1, 1, 1}} : new double[][] {{0, 0, 0, 1, .1875, 1}};
        if (b.contains("carpet")) return new double[][] {{0, 0, 0, 1, .0625, 1}};
        if (b.contains("slab")) return b.contains("top") ? new double[][] {{0, .5, 0, 1, 1, 1}} : new double[][] {{0, 0, 0, 1, .5, 1}};
        if (b.contains("stairs")) {
            double[] high = b.contains("east") ? new double[] {.5, .5, 0, 1, 1, 1} : b.contains("west") ? new double[] {0, .5, 0, .5, 1, 1}
                    : b.contains("south") ? new double[] {0, .5, .5, 1, 1, 1} : new double[] {0, .5, 0, 1, 1, .5};
            return new double[][] {{0, 0, 0, 1, .5, 1}, high};
        }
        return new double[][] {{0, 0, 0, 1, 1, 1}};
    }

    private static final class Player {
        double x, y, z, vx, vy = -0.0784, vz;
        boolean ground = true;
    }

    private double clip(Player p, int axis, double d) {
        double[] lo = {p.x - HALF, p.y, p.z - HALF}, hi = {p.x + HALF, p.y + TALL, p.z + HALF}, a = lo.clone(), b = hi.clone();
        if (d > 0) b[axis] += d;
        else a[axis] += d;
        for (int x = floor(a[0]); x <= floor(b[0]); x++)
            for (int y = floor(a[1]) - 1; y <= floor(b[1]); y++)
                for (int z = floor(a[2]); z <= floor(b[2]); z++) {
                    double[][] boxes = shapes.get(key(x, y, z));
                    if (boxes == null) continue;
                    for (double[] q : boxes) {
                        double[] l = {x + q[0], y + q[1], z + q[2]}, h = {x + q[3], y + q[4], z + q[5]};
                        boolean meets = true;
                        for (int i = 0; i < 3; i++) if (i != axis && (h[i] <= lo[i] + EPS || l[i] >= hi[i] - EPS)) meets = false;
                        if (!meets) continue;
                        if (d > 0 && l[axis] >= hi[axis] - EPS) d = Math.min(d, l[axis] - hi[axis]);
                        else if (d < 0 && h[axis] <= lo[axis] + EPS) d = Math.max(d, h[axis] - lo[axis]);
                    }
                }
        return Math.abs(d) < EPS ? 0 : d;
    }

    private static int floor(double d) {
        return (int) Math.floor(d);
    }

    /** One tick, sprinting towards {@code yaw} (radians from +x) if {@code forward}. */
    private void tick(Player p, double yaw, boolean forward, boolean jump) {
        boolean ground = p.ground;
        double cos = Math.cos(yaw), sin = Math.sin(yaw);
        if (jump && ground) {
            p.vy = 0.42;
            p.vx += 0.2 * cos;
            p.vz += 0.2 * sin;
        }
        if (forward) {
            double a = (ground ? 0.13 : 0.026) * 0.98;
            p.vx += a * cos;
            p.vz += a * sin;
        }
        double dy = clip(p, 1, p.vy);
        boolean stopped = dy != p.vy;
        p.y += dy;
        p.ground = stopped && p.vy < 0;
        boolean xFirst = Math.abs(p.vx) >= Math.abs(p.vz);
        for (int i = 0; i < 2; i++) {
            if ((i == 0) == xFirst) {
                double d = clip(p, 0, p.vx);
                p.x += d;
                if (d != p.vx) p.vx = 0;
            } else {
                double d = clip(p, 2, p.vz);
                p.z += d;
                if (d != p.vz) p.vz = 0;
            }
        }
        if (stopped) p.vy = 0;
        p.vy = (p.vy - 0.08) * 0.98;
        double f = ground ? 0.546 : 0.91;
        p.vx *= f;
        p.vz *= f;
    }

    /** Plays one attempt: {x, z, heading, run-up ticks, turn per tick, ticks holding forward, tick the turn starts, most it turns}. */
    private boolean attempt(Jump j, double[] a) {
        var p = new Player();
        p.x = a[0];
        p.y = j.from.y;
        p.z = a[1];
        for (int t = 0; t < Math.round(a[3]); t++) {
            tick(p, a[2], true, false);
            if (!p.ground) return false;
        }
        double low = Math.min(j.from.y, j.to != null ? j.to.y : j.ladder[2]) - 1;
        for (int t = 0; t < 40 && p.y > low; t++) {
            tick(p, a[2] + Math.clamp(Math.max(0, t - a[6]) * a[4], -a[7], a[7]), t < a[5], t == 0);
            if (j.to == null) {
                if (floor(p.x) == j.ladder[0] && floor(p.z) == j.ladder[1] && p.y >= j.ladder[2] && p.y < j.ladder[3] + 1) return true;
                if (p.ground) return false;
            } else if (p.ground)
                return Math.abs(p.y - j.to.y) < 0.01 && p.x > j.to.x0 - HALF && p.x < j.to.x1 + HALF && p.z > j.to.z0 - HALF && p.z < j.to.z1 + HALF;
        }
        return false;
    }

    /** Tries {@code tries} different attempts, then repeats the good ones with small errors, as a practised player would. */
    Rating rate(Jump j, int tries, int refine, long seed) {
        var r = new Random(seed);
        double edge = 0.28;                       // how far over an edge the player's middle can be
        double x0 = j.from.x0 - edge, x1 = j.from.x1 + edge, z0 = j.from.z0 - edge, z1 = j.from.z1 + edge;
        var good = new ArrayList<double[]>();
        for (int i = 0; i < tries; i++) {
            double x = x0 + r.nextDouble() * (x1 - x0), z = z0 + r.nextDouble() * (z1 - z0);
            double tx = j.to == null ? j.ladder[0] + .5 : Math.clamp(x, j.to.x0, j.to.x1), tz = j.to == null ? j.ladder[1] + .5 : Math.clamp(z, j.to.z0, j.to.z1);
            boolean wide = i % 2 == 0;
            double[] a = {x, z, Math.atan2(tz - z, tx - x) + Math.toRadians((r.nextDouble() * 2 - 1) * (wide ? 100 : 15)), r.nextInt(14),
                    Math.toRadians((r.nextDouble() * 2 - 1) * (wide ? 45 : 3)), 3 + r.nextInt(18), r.nextInt(7), wide ? Math.toRadians(20 + r.nextDouble() * 170) : Math.PI};
            if (attempt(j, a)) good.add(a);
        }
        Collections.shuffle(good, r);
        double best = 0;
        double[] line = good.isEmpty() ? null : good.get(0);
        for (double[] a : good.subList(0, Math.min(refine, good.size()))) {
            int hit = 0, n = 100;
            for (int i = 0; i < n; i++) {
                double[] b = {Math.clamp(a[0] + r.nextGaussian() * .08, x0, x1), Math.clamp(a[1] + r.nextGaussian() * .08, z0, z1),
                        a[2] + Math.toRadians(r.nextGaussian() * 3), Math.max(0, a[3] + Math.round(r.nextGaussian() * .8)),
                        a[4] * (1 + r.nextGaussian() * .12), a[5] + Math.round(r.nextGaussian() * 1.2), a[6], a[7] * (1 + r.nextGaussian() * .05)};
                if (attempt(j, b)) hit++;
            }
            if (hit / (double) n > best) {
                best = hit / (double) n;
                line = a;
            }
        }
        return new Rating(!good.isEmpty(), best, line);
    }

    static List<Jump> course(com.google.gson.JsonArray json) {
        var out = new ArrayList<Jump>();
        for (var e : json) {
            var o = e.getAsJsonObject();
            int[] ladder = null;
            if (o.has("ladder")) {
                var a = o.getAsJsonArray("ladder");
                ladder = new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt()};
            }
            out.add(new Jump(o.get("stage").getAsInt(), o.get("name").getAsString(), area(o.getAsJsonArray("from")),
                    ladder == null ? area(o.getAsJsonArray("to")) : null, ladder));
        }
        return out;
    }

    private static Area area(com.google.gson.JsonArray a) {
        return new Area(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(), a.get(3).getAsDouble(), a.get(4).getAsDouble());
    }
}
