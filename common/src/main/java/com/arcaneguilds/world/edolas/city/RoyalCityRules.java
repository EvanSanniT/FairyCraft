package com.arcaneguilds.world.edolas.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Step E2.1, the Royal City (docs/terraforming/edolas/ROYAL_CITY.md): pure rules, so JUnit can check them. The city's
 * layout lives in {@code data/arcaneguilds/edolas/royal_city.json}: every position there is local, x and z from the
 * north-west inner corner of the walls and y from street level (0 is the first block you walk in).
 */
public final class RoyalCityRules {
    private RoyalCityRules() {}

    /** A rectangle of the city, local x and z, both corners included. */
    public record Area(int x0, int z0, int x1, int z1) {
        public boolean contains(int x, int z) {
            return x >= x0 && x <= x1 && z >= z0 && z <= z1;
        }
    }

    /** How a box is filled: every block, the sides and top, the four sides, or cleared. */
    public enum Mode { FILL, SHELL, WALLS, AIR }

    /** One blockout box (Phase B), local corners included, and the block id it is made of. */
    public record Box(int x0, int y0, int z0, int x1, int y1, int z1, String block, Mode mode) {
        public long volume() {
            return (long) (x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1);
        }

        /** Whether the box puts a block at local (x, y, z) (a corner-inclusive test of its mode). */
        public boolean sets(int x, int y, int z) {
            if (x < x0 || x > x1 || y < y0 || y > y1 || z < z0 || z > z1) return false;
            boolean side = x == x0 || x == x1 || z == z0 || z == z1;
            return switch (mode) {
                case FILL, AIR -> true;
                case SHELL -> side || y == y1;
                case WALLS -> side;
            };
        }
    }

    /** Blocks of box volume placed per tick after the groundwork (a box bigger than this gets a tick to itself). */
    public static final long BOX_BUDGET = 20_000;

    /**
     * The parsed layout. {@code size} is the side inside the walls, {@code margin} the paved terrace outside them,
     * {@code depth} how far below the street the plinth and the city box go, {@code height} how high the sky is
     * cleared and the box reaches, {@code wall} the walls' height.
     */
    public record Layout(int version, int size, int margin, int depth, int height, int wall,
                         Map<String, int[]> spots, Map<String, Area> districts, List<Box> boxes, List<Integer> boxSteps) {
        public int[] spot(String name) {
            return spots.get(name);
        }

        /** Side of the whole build, terrace included. */
        public int span() {
            return size + 2 * margin;
        }

        /** Groundwork slices along one side (16 x 16 columns each). */
        public int slicesPerSide() {
            return (span() + SLICE - 1) / SLICE;
        }

        public int slices() {
            return slicesPerSide() * slicesPerSide();
        }

        /** Every tick of a build: the groundwork slices, then the box steps. */
        public int steps() {
            return slices() + boxSteps.size();
        }

        /** The boxes placed in box step {@code k} (0-based, after the slices), in order. */
        public List<Box> boxStep(int k) {
            int from = boxSteps.get(k), to = k + 1 < boxSteps.size() ? boxSteps.get(k + 1) : boxes.size();
            return boxes.subList(from, to);
        }

        /** The district a local position is in, or "streets". */
        public String district(int x, int z) {
            for (var e : districts.entrySet()) if (e.getValue().contains(x, z)) return e.getKey();
            return "streets";
        }
    }

    public static final int SLICE = 16;

    public static Layout parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        var spots = new LinkedHashMap<String, int[]>();
        for (var e : root.getAsJsonObject("spots").entrySet()) {
            JsonArray a = e.getValue().getAsJsonArray();
            spots.put(e.getKey(), new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()});
        }
        var districts = new LinkedHashMap<String, Area>();
        for (var e : root.getAsJsonObject("districts").entrySet()) {
            JsonArray a = e.getValue().getAsJsonArray();
            districts.put(e.getKey(), new Area(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt()));
        }
        // A box is two corners and then either a palette index (filled; air clears) or a block id and a mode.
        var palette = new ArrayList<String>();
        if (root.has("palette")) for (var e : root.getAsJsonArray("palette")) palette.add(e.getAsString());
        var boxes = new ArrayList<Box>();
        if (root.has("boxes"))
            for (var e : root.getAsJsonArray("boxes")) {
                JsonArray a = e.getAsJsonArray();
                if (a.size() == 7) {
                    String block = palette.get(a.get(6).getAsInt());
                    boxes.add(new Box(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(),
                            a.get(4).getAsInt(), a.get(5).getAsInt(), block, block.equals("minecraft:air") ? Mode.AIR : Mode.FILL));
                    continue;
                }
                boxes.add(new Box(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(),
                        a.get(4).getAsInt(), a.get(5).getAsInt(), a.get(6).getAsString(),
                        Mode.valueOf(a.get(7).getAsString().toUpperCase(java.util.Locale.ROOT))));
            }
        return new Layout(root.get("version").getAsInt(), root.get("size").getAsInt(), root.get("margin").getAsInt(),
                root.get("depth").getAsInt(), root.get("height").getAsInt(), root.get("wall").getAsInt(), spots, districts,
                List.copyOf(boxes), steps(boxes));
    }

    /** Where each box step starts: consecutive boxes grouped until their volume passes {@link #BOX_BUDGET}. */
    static List<Integer> steps(List<Box> boxes) {
        var out = new ArrayList<Integer>();
        long used = BOX_BUDGET;
        for (int i = 0; i < boxes.size(); i++) {
            long v = boxes.get(i).volume();
            if (used + v > BOX_BUDGET) {
                out.add(i);
                used = 0;
            }
            used += v;
        }
        return List.copyOf(out);
    }

    // ---- choosing a site ----

    /** Samples per side when judging a site (a 7 x 7 grid over the whole build). */
    public static final int SAMPLES = 7;
    /**
     * The most the ground may rise and fall across a site and still count as flat. The street runs at the middle height
     * and the plinth reaches 12 below it. Edolas's mainland is rolling: 10 was never met anywhere, 20 is within about
     * 1,000 blocks of the arrival point.
     */
    public static final int MAX_RELIEF = 20;

    /** The steps (x, z) of ring {@code r} round the middle, always in the same order. */
    public static List<int[]> ring(int r) {
        var out = new ArrayList<int[]>();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++)
                if (Math.max(Math.abs(dx), Math.abs(dz)) == r) out.add(new int[] {dx, dz});
        return out;
    }

    /**
     * How good a site is, from a {@link #SAMPLES} x {@link #SAMPLES} grid of whether each point is Royal Plains and
     * the ground height there: -1 if any point is off the plains or the ground is too uneven, else higher is flatter.
     */
    public static int siteScore(boolean[] plains, int[] heights) {
        for (boolean p : plains) if (!p) return -1;
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int h : heights) {
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        int relief = max - min;
        return relief > MAX_RELIEF ? -1 : MAX_RELIEF - relief;
    }

    /** Street level for a site: the median ground height, so the plinth cuts as much as it fills. */
    public static int streetLevel(int[] heights) {
        int[] s = heights.clone();
        Arrays.sort(s);
        return s[s.length / 2];
    }

    /** Offset (blocks from the build's corner) of sample {@code i} along one side. */
    public static int sampleOffset(int i, int span) {
        return Math.round(i * (span - 1) / (float) (SAMPLES - 1));
    }

    // ---- the groundwork, column by column ----

    /** What the top block of a column is. */
    public enum Ground { TERRACE, PAVING, STREET, CONDUIT, PLAZA, WALL, GATE_TOWER, GATE }

    /** Gate opening on the south wall: local x from and to (inclusive). */
    public static final int GATE_HALF = 6;

    /**
     * What stands in a column at local {@code (x, z)} (the terrace is outside 0..size-1). Walls are two thick on the
     * inner edge; the south wall has the gate with a tower each side; two avenues cross at the plaza, with a lacrima
     * conduit down the middle of each.
     */
    public static Ground ground(Layout l, int x, int z) {
        int n = l.size(), mid = n / 2;
        if (x < 0 || z < 0 || x >= n || z >= n) return Ground.TERRACE;
        boolean wall = x <= 1 || z <= 1 || x >= n - 2 || z >= n - 2;
        if (z >= n - 2) {
            int dx = x - mid;
            if (dx >= -GATE_HALF && dx < GATE_HALF) return Ground.GATE;
            if (dx >= -GATE_HALF - 4 && dx < GATE_HALF + 4) return Ground.GATE_TOWER;
        }
        if (wall) return Ground.WALL;
        int dxp = x - mid, dzp = z - mid;
        if (dxp * dxp + dzp * dzp <= PLAZA_RADIUS * PLAZA_RADIUS) return Ground.PLAZA;
        if (x == mid - 1 || x == mid || z == mid - 1 || z == mid) return Ground.CONDUIT;
        if (Math.abs(dxp + .5) <= 4 || Math.abs(dzp + .5) <= 4) return Ground.STREET;
        return Ground.PAVING;
    }

    public static final int PLAZA_RADIUS = 18;

    /** How high a column's wall stands above the street (0 where there is none). */
    public static int wallHeight(Layout l, Ground g) {
        return switch (g) {
            case WALL -> l.wall();
            case GATE_TOWER -> l.wall() + 6;
            default -> 0;
        };
    }

    // ---- telling players where it is ----

    /** "north-east" and so on, for a step of (dx, dz) blocks (north is -z). Empty when there is no step. */
    public static String direction(double dx, double dz) {
        if (dx == 0 && dz == 0) return "";
        double angle = Math.toDegrees(Math.atan2(dx, -dz));      // 0 north, 90 east
        String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        return names[(int) Math.floorMod(Math.round(angle / 45), 8)];
    }

    /** The distance rounded for a message: to 10 blocks under 1,000, then to 50. */
    public static long roundDistance(double d) {
        return d < 1000 ? Math.round(d / 10) * 10 : Math.round(d / 50) * 50;
    }

    // ---- Phase C: who stands where ----

    /** What stands at a post: Royal garrison guards walking a beat, the black market dealer, the Royal Quartermaster. */
    public enum PostKind { GUARD, DEALER, QUARTERMASTER }

    /**
     * A post at a layout spot: {@code count} of {@code kind}, kept topped up while a player is near. Guards stay within
     * {@code beat} blocks of the spot; the others stand still on it.
     */
    public record Post(String spot, PostKind kind, int count, int beat) {}

    /**
     * The city's posts: guards on the gate, the plaza, the palace forecourt, the market and the Works (their beats
     * overlap along the avenues, so the routes between them are walked), the Quartermaster by the barracks' drill yard
     * and the dealer in the undercity vault.
     */
    public static final List<Post> POSTS = List.of(
            new Post("gate", PostKind.GUARD, 2, 8),
            new Post("plaza", PostKind.GUARD, 3, 16),
            new Post("palace_forecourt", PostKind.GUARD, 2, 10),
            new Post("market", PostKind.GUARD, 1, 14),
            new Post("works", PostKind.GUARD, 1, 14),
            new Post("barracks", PostKind.QUARTERMASTER, 1, 0),
            new Post("black_market", PostKind.DEALER, 1, 0));

    /** Posts are only manned while a player is within this many blocks of the city's centre (garrisons leave past 96). */
    public static final int POST_WATCH = 160;

    /** The tag a post's residents carry, so each post counts its own. */
    public static String postTag(Post p) {
        return "arcaneguilds.city_post." + p.spot();
    }

    /** How many more a post needs, given how many of its own are about. */
    public static int missing(Post p, int present) {
        return Math.max(0, p.count() - present);
    }

    /** The highest block of the layout above the street (the top of the Spire Climb), for Extalia's clearance. */
    public static int top(Layout l) {
        int top = 0;
        for (Box b : l.boxes()) if (b.mode() != Mode.AIR) top = Math.max(top, b.y1());
        return top;
    }

    /**
     * Extalia's centre height so its underside (it hangs {@code depth} below its centre) clears the city's top by
     * {@code margin}: the configured height, or higher if the city needs it.
     */
    public static int extaliaHeight(int configured, int depth, int cityTopY, int margin) {
        return Math.max(configured, cityTopY + depth + margin);
    }

    // ---- Phase D: the city's sounds ----

    /**
     * A sound the city plays at a spot: {@code sound} (a vanilla sound id) every {@code every} ticks, from a random
     * point up to {@code spread} blocks off the spot and {@code up} blocks above it.
     */
    public record Ambient(String spot, String sound, float volume, float pitch, int every, int spread, int up) {}

    public static final List<Ambient> AMBIENTS = List.of(
            new Ambient("plaza", "minecraft:block.water.ambient", 1.0F, 1.0F, 50, 7, 0),      // the ring fountain
            new Ambient("park", "minecraft:block.water.ambient", 0.6F, 1.2F, 70, 1, 0),      // the park's fountain
            new Ambient("works_hall", "minecraft:block.beacon.ambient", 1.4F, 0.6F, 70, 20, 4),  // the Works' hum
            new Ambient("black_market", "minecraft:block.pointed_dripstone.drip_water", 0.7F, 0.9F, 45, 5, 3),
            new Ambient("works", "minecraft:block.beacon.power_select", 0.5F, 0.5F, 400, 3, 1));  // the charging pad

    /** The palace bell tolls three times at dawn and at dusk, from the spire. */
    public static final String BELL = "minecraft:block.bell.use";
    public static final int[] BELL_TOLLS = {0, 30, 60};

    /** Whether the palace bell tolls at this time of day (0..23999). */
    public static boolean bellTolls(long dayTime) {
        long t = Math.floorMod(dayTime, 12000L);   // dawn (0) and dusk (12000)
        for (int toll : BELL_TOLLS) if (t == toll) return true;
        return false;
    }

    // ---- Phase E: placement cost ----

    /** A step slower than this is a noticeable hitch on a server (a tick is 50 ms). */
    public static final long HITCH_MS = 50;

    /** How long each build step took: the slowest (and which), the average, how many were hitches. */
    public static final class Timing {
        private long total, max;
        private int steps, slowest = -1, hitches;

        public void reset() {
            total = max = 0;
            steps = hitches = 0;
            slowest = -1;
        }

        public void add(int step, long nanos) {
            steps++;
            total += nanos;
            if (nanos > max) {
                max = nanos;
                slowest = step;
            }
            if (nanos / 1_000_000 >= HITCH_MS) hitches++;
        }

        public int steps() {
            return steps;
        }

        public long maxMs() {
            return max / 1_000_000;
        }

        public String summary() {
            if (steps == 0) return "no steps timed";
            return steps + " steps, average " + (total / steps / 1_000_000) + " ms, slowest " + maxMs() + " ms (step "
                    + slowest + ")" + (hitches == 0 ? ", no hitches" : ", " + hitches + " over " + HITCH_MS + " ms");
        }
    }
}
