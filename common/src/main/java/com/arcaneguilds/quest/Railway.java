package com.arcaneguilds.quest;

import com.arcaneguilds.quest.RailRoute.Bend;
import com.arcaneguilds.quest.RailRoute.Fixed;
import com.arcaneguilds.quest.RailRoute.Run;
import com.arcaneguilds.quest.RailRoute.Stop;
import com.arcaneguilds.quest.RailRoute.Table;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Fiore Railway as it lies in the world: one round trip through the five outer towns and over the old viaduct of
 * Eisenwald and Oshibana. {@code /fc quest setup} lays it after the towns, a piece at a time ({@link Groundwork.Track}).
 * A piece whose ground is somebody's, or was explored before, is left out: there the train runs in the dark from one stone
 * gate to the next, so the line is always whole. {@link Trains} runs on what lies.
 */
public final class Railway {
    private Railway() {}

    /** What the track's pieces are called among the landmarks. Numbers from {@link #GATES} on are the gates at its ends. */
    static final String PIECE = "rail_";
    private static final int GATES = 1000, LENGTH = 48, SAMPLE = 4, NEAR = 160;
    /** Blocks from each town's middle to its track, and whether that runs along x. */
    record Through(boolean alongX, int off) {}

    static final Map<String, Through> THROUGH = Map.of("crocus", new Through(true, -68), "shirotsume", new Through(true, 47), "hosenka", new Through(false, 47),
            "acalypha", new Through(false, -51), "onibus", new Through(true, 49));
    /** The towns in the order the train reaches them, then the stations on the old viaduct. */
    static final List<String> ORDER = List.of("acalypha", "crocus", "hosenka", "shirotsume", "onibus"), VIADUCT = List.of("eisenwald", "oshibana");

    static int number(String piece) {
        try {
            return Integer.parseInt(piece.substring(PIECE.length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ---- the line on the map ----

    /** The bends of the outer line, from the towns' middles {x, z, half their width}. */
    static List<Bend> bends(Map<String, int[]> towns) {
        int[] a = towns.get("acalypha"), c = towns.get("crocus"), h = towns.get("hosenka"), s = towns.get("shirotsume"), o = towns.get("onibus");
        double east = a[0] + THROUGH.get("acalypha").off, south = c[1] + THROUGH.get("crocus").off, west = h[0] + THROUGH.get("hosenka").off,
                north = s[1] + THROUGH.get("shirotsume").off, back = o[1] + THROUGH.get("onibus").off, turn = (s[0] + o[0]) / 2.0;
        var out = new ArrayList<>(List.of(new Bend(east, a[1] - a[2], 0), new Bend(east, south, 110), new Bend(west, south, 110), new Bend(west, north, 110)));
        if (Math.abs(back - north) > 1) out.addAll(List.of(new Bend(turn - 160, north, 300), new Bend(turn + 160, back, 300)));
        out.addAll(List.of(new Bend(o[0] + 200, back, 100), new Bend(o[0] + 200, back + 190, 0)));
        return out;
    }

    private static volatile @Nullable Set<Long> clear;

    /** Whether the line runs so near that nothing of the wild may be put there. Asked while land is made, long before the line lies. */
    static boolean keepsClear(int x, int z) {
        var known = clear;
        if (known == null) {
            known = new HashSet<>();
            var towns = new LinkedHashMap<String, int[]>();
            SPOTS.forEach((n, p) -> towns.put(n, new int[]{p[0], p[1], 58}));
            for (var p : RailRoute.line(bends(towns))) near(known, p[0], p[1]);
            for (int[] p : SPOTS.values()) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) near(known, p[0] + dx * 80, p[1] + dz * 80);
            clear = known;
        }
        return known.contains(cell(x, z));
    }

    /** Where the towns stand on the hub's map, as in fiore_v15.json (checked by a test): land is made on threads that can't read it. */
    static final Map<String, int[]> SPOTS = Map.of("shirotsume", new int[]{-160, -1792}, "onibus", new int[]{880, -1760}, "crocus", new int[]{-240, 2256},
            "acalypha", new int[]{1360, 1536}, "hosenka", new int[]{-2160, -48});

    private static long cell(double x, double z) {
        return net.minecraft.world.level.ChunkPos.asLong(Mth.floor(x / 32), Mth.floor(z / 32));
    }

    private static void near(Set<Long> cells, double x, double z) {
        for (int dx = -NEAR; dx <= NEAR; dx += 32) for (int dz = -NEAR; dz <= NEAR; dz += 32) cells.add(cell(x + dx, z + dz));
    }

    // ---- what is kept ----

    static final class Data extends SavedData {
        private static final Factory<Data> FACTORY = new Factory<>(Data::new, Data::load, null);

        /** Every block of the outer line: x, z and the height of its bed, in hundredths. */
        int[] line = {};
        /** Its pieces: from one index up to another. */
        int[] pieces = {};
        /** The old viaduct, the same way as {@link #line}, and how far along its trains stop. */
        int[] viaduct = {}, stops = {};
        boolean open;

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_railway");
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putIntArray("line", line);
            tag.putIntArray("pieces", pieces);
            tag.putIntArray("viaduct", viaduct);
            tag.putIntArray("stops", stops);
            tag.putBoolean("open", open);
            return tag;
        }

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            var d = new Data();
            d.line = tag.getIntArray("line");
            d.pieces = tag.getIntArray("pieces");
            d.viaduct = tag.getIntArray("viaduct");
            d.stops = tag.getIntArray("stops");
            d.open = tag.getBoolean("open");
            return d;
        }

        /** {x, z, bed} for every block. */
        static double[][] points(int[] packed) {
            var out = new double[packed.length / 3][];
            for (int i = 0; i < out.length; i++) out[i] = new double[]{packed[i * 3] / 100.0, packed[i * 3 + 1] / 100.0, packed[i * 3 + 2] / 100.0};
            return out;
        }

        static int[] pack(List<double[]> points) {
            int[] out = new int[points.size() * 3];
            for (int i = 0; i < out.length; i++) out[i] = (int) Math.round(points.get(i / 3)[i % 3] * 100);
            return out;
        }
    }

    /** The town's middle and half its width, where it stands. */
    private static Map<String, int[]> standing(MinecraftServer server) {
        var out = new LinkedHashMap<String, int[]>();
        var stands = QuestWorld.Data.get(server).stands;
        var sites = QuestWorld.sites(server);
        for (String t : ORDER) {
            var stand = stands.get(t);
            if (stand != null) out.put(t, new int[]{stand.at().getX(), stand.at().getZ(), sites.get(t).size()[0] / 2, stand.at().getY() + 1});
        }
        return out;
    }

    /** The point of the line nearest to where a town's trains stop. */
    private static int stop(double[][] line, String town, int[] at) {
        var t = THROUGH.get(town);
        double x = at[0] + (t.alongX ? 0 : t.off), z = at[1] + (t.alongX ? t.off : 0), least = 1e9;
        int best = 0;
        for (int i = 0; i < line.length; i++) {
            double d = Mth.square(line[i][0] - x) + Mth.square(line[i][1] - z);
            if (d < least) {
                least = d;
                best = i;
            }
        }
        return best;
    }

    // ---- laying it ----

    /** Works out the line from where the towns really stand, then queues the track. */
    static final class Survey implements QuestWorld.Task {
        private final ServerLevel level;
        private @Nullable List<double[]> line;
        private double[] ground;
        private int i;

        Survey(ServerLevel level) {
            this.level = level;
        }

        @Override
        public String now() {
            return "surveying the railway";
        }

        @Override
        public boolean step(long deadline) {
            var server = level.getServer();
            var data = Data.get(server);
            if (data.line.length > 0) {
                lay(level, data);
                return true;
            }
            var towns = standing(server);
            if (towns.size() < ORDER.size()) throw new QuestWorld.Stuck("Not every town of the outer provinces stands, so the railway isn't laid.");
            if (line == null) {
                QuestWorld.tell("The towns stand. Surveying the railway between them.");
                line = RailRoute.line(bends(towns));
                ground = new double[line.size() / SAMPLE + 2];
            }
            for (; i < ground.length; i++) {
                if (System.nanoTime() > deadline) return false;
                var p = line.get(Math.min(i * SAMPLE, line.size() - 1));
                ground[i] = QuestWorld.look(level, (int) Math.round(p[0]), (int) Math.round(p[1]))[0] - 1;
            }
            int n = line.size();
            var all = new double[n];
            for (int k = 0; k < n; k++) all[k] = Mth.lerp((k % SAMPLE) / (double) SAMPLE, ground[k / SAMPLE], ground[k / SAMPLE + 1]);
            var points = line.toArray(double[][]::new);
            var level0 = new ArrayList<Fixed>();
            var through = new ArrayList<int[]>();
            for (var e : towns.entrySet()) {
                int mid = stop(points, e.getKey(), e.getValue()), half = e.getValue()[2];
                level0.add(new Fixed(mid - half - 10, mid + half + 10, e.getValue()[3]));
                through.add(new int[]{Math.max(0, mid - half), Math.min(n, mid + half + 1)});
            }
            double[] y = RailRoute.heights(all, level0, level.getSeaLevel() + 4);
            var out = new ArrayList<double[]>();
            for (int k = 0; k < n; k++) out.add(new double[]{points[k][0], points[k][1], y[k]});
            data.line = Data.pack(out);
            data.pieces = pieces(n, through);
            data.setDirty();
            lay(level, data);
            return true;
        }
    }

    /** The line without its stretches through the towns, cut into pieces. */
    static int[] pieces(int n, List<int[]> towns) {
        var sorted = new ArrayList<>(towns);
        sorted.sort(java.util.Comparator.comparingInt(t -> t[0]));
        sorted.add(new int[]{n, n});
        var out = new ArrayList<Integer>();
        int from = 0;
        for (int[] t : sorted) {
            int cuts = Math.max(1, Math.round((t[0] - from) / (float) LENGTH));
            for (int c = 0; c < cuts && t[0] > from; c++) {
                out.add(from + (t[0] - from) * c / cuts);
                out.add(from + (t[0] - from) * (c + 1) / cuts);
            }
            from = t[1];
        }
        return out.stream().mapToInt(k -> k).toArray();
    }

    private static void lay(ServerLevel level, Data data) {
        var world = QuestWorld.Data.get(level.getServer());
        var line = Data.points(data.line);
        var steps = new ArrayList<QuestWorld.Task>();
        boolean gates = world.stands.keySet().stream().anyMatch(s -> s.startsWith(PIECE) && number(s) >= GATES);      // the line is finished
        int all = data.pieces.length / 2;
        for (int k = 0; k < all && !gates; k++) {
            String name = PIECE + k;
            if (world.stands.containsKey(name)) continue;
            var track = new Groundwork.Track(level, line, data.pieces[k * 2], data.pieces[k * 2 + 1]);
            steps.add(new QuestWorld.Build(level, track.site(name), world.building.equals(name) ? world.buildingAt : null, track.middle(), true, false).shaped(track));
            if (k > 0 && k % (all / 4) == 0) {
                int percent = 100 * k / all;
                steps.add(deadline -> {
                    QuestWorld.tell("The railway is " + percent + "% laid.");
                    return true;
                });
            }
        }
        steps.add(deadline -> {
            gates(level, data, line);
            return true;
        });
        steps.add(new Old(level, data));
        steps.add(deadline -> {
            data.open = true;
            data.setDirty();
            Trains.forget();
            var table = Trains.table(level.getServer());
            QuestWorld.tell(table == null ? "The railway couldn't be laid." : "The railway is open: " + table.stops.size() + " stations, " + table.trains() + " trains, "
                    + table.round / 1200 + " minutes for the whole round.");
            return true;
        });
        QuestWorld.next(steps);
    }

    /** The stretches of the outer line that lie, {from, to} with both ends included: at least one station on each. */
    private static List<int[]> stretches(MinecraftServer server, Data data, double[][] line) {
        var stands = QuestWorld.Data.get(server).stands;
        var lies = new boolean[line.length];
        Arrays.fill(lies, true);
        for (int k = 0; k * 2 < data.pieces.length; k++)
            if (!stands.containsKey(PIECE + k)) Arrays.fill(lies, data.pieces[k * 2], data.pieces[k * 2 + 1], false);
        var stops = new ArrayList<Integer>();
        standing(server).forEach((t, at) -> stops.add(stop(line, t, at)));
        var out = new ArrayList<int[]>();
        for (int i = 0; i < lies.length; i++) {
            if (!lies[i]) continue;
            int from = i;
            while (i + 1 < lies.length && lies[i + 1]) i++;
            int to = i;
            if (stops.stream().anyMatch(s -> s >= from && s <= to)) out.add(new int[]{from, to});
        }
        return out;
    }

    private static void gates(ServerLevel level, Data data, double[][] line) {
        var world = QuestWorld.Data.get(level.getServer());
        var steps = new ArrayList<QuestWorld.Task>();
        int n = GATES;
        for (int[] s : stretches(level.getServer(), data, line))
            for (boolean start : new boolean[]{true, false}) {
                String name = PIECE + n++;
                if (world.stands.containsKey(name)) continue;
                var end = line[start ? s[0] : s[1]];
                var in = line[start ? Math.min(s[1], s[0] + 6) : Math.max(s[0], s[1] - 6)];
                double x = in[0] - end[0], z = in[1] - end[1];
                boolean alongX = Math.abs(x) > Math.abs(z);
                var gate = new Groundwork.Mouth(level, (int) Math.round(end[0]), (int) Math.round(end[2]), (int) Math.round(end[1]),
                        alongX ? (int) Math.signum(x) : 0, alongX ? 0 : (int) Math.signum(z));
                steps.add(new QuestWorld.Build(level, gate.site(name), world.building.equals(name) ? world.buildingAt : null, gate.middle(), true, false).shaped(gate));
            }
        QuestWorld.next(steps);
    }

    /** Finds the rails that already lie on the viaduct through Eisenwald and Oshibana. Nothing is built there. */
    private static final class Old implements QuestWorld.Task {
        private final ServerLevel level;
        private final Data data;
        private @Nullable QuestWorld.Chunks chunks;

        Old(ServerLevel level, Data data) {
            this.level = level;
            this.data = data;
        }

        @Override
        public boolean step(long deadline) {
            var stands = QuestWorld.Data.get(level.getServer()).stands;
            var a = stands.get("eisenwald_station");
            var b = stands.get("oshibana_station");
            if (a == null || b == null || data.viaduct.length > 0) return true;
            BlockPos north = a.at(), south = b.at();
            int z0 = north.getZ() - 80, z1 = south.getZ() + 80;
            if (chunks == null) chunks = new QuestWorld.Chunks(level, north.getX() - 2, z0, south.getX() + 3, z1);
            if (!chunks.ready()) return false;
            var points = new ArrayList<double[]>();
            var stops = new int[]{-1, -1};
            double y = Double.NaN;
            int missed = 0;
            for (int z = z0; z <= z1; z++) {
                // a goods train stands on Oshibana's first track, so ours crosses over to the second
                double t = Mth.clamp((z - (south.getZ() - 76)) / 30.0, 0, 1), x = Mth.lerp(t * t * (3 - 2 * t), north.getX() - 2, south.getX() + 3);
                int bed = rail(x, z, y, north.getY());
                if (bed == Integer.MIN_VALUE) {
                    if (points.isEmpty()) continue;
                    if (++missed > 40) break;
                } else {
                    missed = 0;
                    y = bed;
                }
                if (z == north.getZ()) stops[0] = points.size();
                if (z == south.getZ()) stops[1] = points.size();
                points.add(new double[]{x + .5, z + .5, y});
            }
            while (missed-- > 0) points.removeLast();
            close();
            if (stops[0] < 0 || stops[1] < 0 || stops[1] >= points.size()) return true;
            data.viaduct = Data.pack(points);
            data.stops = stops;
            data.setDirty();
            return true;
        }

        /** The bed under the rail at a column, nearest to the height before. */
        private int rail(double x, int z, double before, int guess) {
            double near = Double.isNaN(before) ? guess + 14 : before;
            int best = Integer.MIN_VALUE;
            var p = new BlockPos.MutableBlockPos();
            for (int dx = -1; dx <= 1; dx++)
                for (int y = guess - 20; y < guess + 50; y++)
                    if (level.getBlockState(p.set(Math.round(x) + dx, y, z)).getBlock() instanceof BaseRailBlock && Math.abs(y - 1 - near) < Math.abs(best - near)) best = y - 1;
            return best;
        }

        @Override
        public void close() {
            if (chunks != null) chunks.release();
        }

        @Override
        public void finishLoading() {
            if (chunks != null) chunks.finish();
        }
    }

    /** Stops the trains and forgets the line, before it is taken back. */
    static void close(MinecraftServer server) {
        Trains.stop(server);
        var data = Data.get(server);
        data.line = data.pieces = data.viaduct = data.stops = new int[0];
        data.open = false;
        data.setDirty();
    }

    /** The timetable for the track that lies. Null when the railway isn't open. */
    static @Nullable Table table(MinecraftServer server) {
        var data = Data.get(server);
        if (!data.open) return null;
        var line = Data.points(data.line);
        var runs = new ArrayList<Run>();
        var stops = new ArrayList<Stop>();
        var towns = standing(server);
        for (int[] s : stretches(server, data, line)) {
            towns.forEach((t, at) -> {
                int i = stop(line, t, at);
                if (i >= s[0] && i <= s[1]) stops.add(new Stop(t, runs.size(), i - s[0]));
            });
            runs.add(run(Arrays.copyOfRange(line, s[0], s[1] + 1)));
        }
        if (data.viaduct.length > 0) {
            for (int i = 0; i < 2; i++) stops.add(new Stop(VIADUCT.get(i), runs.size(), data.stops[i]));
            runs.add(run(Data.points(data.viaduct)));
        }
        return stops.isEmpty() ? null : new Table(runs, stops);
    }

    /** Smooths the steps out of the bed, so trains climb evenly. */
    private static Run run(double[][] line) {
        var out = new double[line.length][];
        for (int i = 0; i < line.length; i++) {
            double all = 0;
            for (int k = -8; k <= 8; k++) all += line[Mth.clamp(i + k, 0, line.length - 1)][2];
            out[i] = new double[]{line[i][0], all / 17, line[i][1]};
        }
        return new Run(out);
    }
}
