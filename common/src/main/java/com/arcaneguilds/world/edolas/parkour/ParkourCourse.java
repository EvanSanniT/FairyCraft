package com.arcaneguilds.world.edolas.parkour;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Where a course may be stood on, section by section, so a runner who lands anywhere else is known to have fallen.
 * Section n runs from checkpoint n-1 (the start pad for 1) to checkpoint n, both included. Read from the "course" list
 * in royal_city.json and parkour.json, which the generators write: each jump's take-off and landing, or the ladder it
 * catches. Coordinates are the file's own. Free of game classes so it can be unit-tested.
 */
public final class ParkourCourse {
    /** Room to stand beside a foothold, and beside the checkpoint a section starts from. */
    private static final double EDGE = 1, PAD_EDGE = 3;
    /** A runner this far (blocks, sideways) from everything in their section went somewhere else. */
    public static final double GONE = 32;
    /** Below everything in the section by this much: a fall, whatever the runner is floating on. */
    private static final double UNDER = 2.5;

    /** A box a runner's feet may be in while standing, and how many jumps into the section it is. */
    private record Zone(int step, double x0, double z0, double x1, double z1, double y0, double y1, double edge) {
        boolean holds(double x, double y, double z) {
            return x >= x0 - edge && x <= x1 + edge && z >= z0 - edge && z <= z1 + edge && y >= y0 - .6 && y <= y1 + 1.6;
        }

        double away(double x, double z) {
            return Math.hypot(Math.max(0, Math.max(x0 - x, x - x1)), Math.max(0, Math.max(z0 - z, z - z1)));
        }

        Zone with(Zone o) {
            return new Zone(step, Math.min(x0, o.x0), Math.min(z0, o.z0), Math.max(x1, o.x1), Math.max(z1, o.z1),
                    Math.min(y0, o.y0), Math.max(y1, o.y1), EDGE);
        }
    }

    private final Map<Integer, List<Zone>> sections = new TreeMap<>();

    public ParkourCourse(JsonArray jumps) {
        Zone last = null;
        int lastSection = 0;
        for (var e : jumps) {
            JsonObject j = e.getAsJsonObject();
            int section = j.get("stage").getAsInt();
            boolean first = !sections.containsKey(section);
            int step = first ? 0 : last.step;
            Zone from = stand(step, j.getAsJsonArray("from"), first ? PAD_EDGE : EDGE);
            // A ladder's top, or a roof, is walked to where the next jump starts: that way is part of the section before.
            if (last != null) sections.get(lastSection).add(last.with(from));
            Zone to = j.has("ladder") ? ladder(step + 1, j.getAsJsonArray("ladder")) : stand(step + 1, j.getAsJsonArray("to"), EDGE);
            var zones = sections.computeIfAbsent(section, k -> new ArrayList<>());
            zones.add(from);
            zones.add(to);
            last = to;
            lastSection = section;
        }
    }

    /** [x0, z0, x1, z1, feet y]. */
    private static Zone stand(int step, JsonArray a, double edge) {
        double y = a.get(4).getAsDouble();
        return new Zone(step, a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(), a.get(3).getAsDouble(), y, y, edge);
    }

    /** [x, z, lowest rung, highest rung]. */
    private static Zone ladder(int step, JsonArray a) {
        double x = a.get(0).getAsDouble(), z = a.get(1).getAsDouble();
        return new Zone(step, x, z, x + 1, z + 1, a.get(2).getAsDouble(), a.get(3).getAsDouble() + 1, EDGE);
    }

    public int sections() {
        return sections.size();
    }

    private List<Zone> zones(int section) {
        return sections.getOrDefault(section, List.of());
    }

    public boolean knows(int section) {
        return !zones(section).isEmpty();
    }

    /** How many jumps into the section someone standing with their feet here has come (0: its first pad), or -1 off the course. */
    public int step(int section, double x, double y, double z) {
        return zones(section).stream().filter(s -> s.holds(x, y, z)).mapToInt(Zone::step).max().orElse(-1);
    }

    /**
     * Whether landing on {@code step} after standing on {@code before} is a fall: off the course, well back along it, or
     * {@code down} blocks lower without getting any further.
     */
    public static boolean fell(int before, int step, double down) {
        return step < 0 || step < before - 2 || step <= before && down > 2;
    }

    /** Lower than anything in the section: falling, however slowly. */
    public boolean under(int section, double y) {
        var zones = zones(section);
        return !zones.isEmpty() && y < zones.stream().mapToDouble(Zone::y0).min().orElse(y) - UNDER;
    }

    /** Blocks sideways to the nearest part of the section. */
    public double away(int section, double x, double z) {
        return zones(section).stream().mapToDouble(s -> s.away(x, z)).min().orElse(0);
    }

    /** The way from the section's first pad to its first jump's landing, as a yaw in degrees, or NaN. */
    public float facing(int section) {
        var zones = zones(section);
        if (zones.size() < 2) return Float.NaN;
        Zone a = zones.get(0), b = zones.get(1);
        double dx = (b.x0 + b.x1 - a.x0 - a.x1) / 2, dz = (b.z0 + b.z1 - a.z0 - a.z1) / 2;
        return (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90);
    }
}
