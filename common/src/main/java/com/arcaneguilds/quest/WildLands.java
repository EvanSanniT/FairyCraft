package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.quest.QuestSite.Site;
import com.mojang.logging.LogUtils;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.utils.GameInstance;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The wilds: beyond the hub the Overworld is a random mix of Minecraft's own biomes and Fairy Tail ones, some 3,000
 * blocks across (Hakobe Snowfields, Clover Canyonlands, Desierto...). On the hub map Fiore's outer {@link Provinces} come first. Ours have their own ground, plants, sky, rocks and
 * folk, and the quest landmarks stand in the biome they belong to. Minecraft's are left just as Minecraft makes them.
 *
 * <p>Which biome lies where, and which landmark stands in it, follows from the world's seed and the shape of its land
 * alone, so the biome (painted before the ground is made), the ground and plants, and the landmark ({@link WildLandmark},
 * an ordinary Minecraft structure) all agree without telling each other.</p>
 *
 * <p>Nothing changes near the hub or in land that was made before this was added ({@link OldLand}), so it never cuts
 * through anything players built. The data is written by {@code tools/art/quest_world/make_wild.py}.</p>
 */
public final class WildLands {
    private WildLands() {}

    private static final Logger LOG = LogUtils.getLogger();
    /** Blocks from the middle of the world (the hub) to where the wilds begin and to the nearest landmark, and how ragged that edge is. */
    static final int WILDS = 1240, NEAREST = 1500, RAGGED = 50;
    /** Of a hundred biomes in the wilds, how many are Minecraft's own. */
    private static final int VANILLA = 50;
    /** What those are in a world that has only one biome, as the hub's has. Other worlds keep the ones they have. */
    private static final String[] VANILLA_LAND = {"plains", "forest", "birch_forest", "dark_forest", "flower_forest", "taiga", "old_growth_pine_taiga", "snowy_plains", "snowy_taiga",
            "savanna", "desert", "jungle", "badlands", "meadow", "cherry_grove", "swamp", "sunflower_plains", "windswept_forest"},
            VANILLA_SEA = {"ocean", "warm_ocean", "lukewarm_ocean", "cold_ocean", "frozen_ocean"};
    /** How far apart the biomes' middles are, and how far their borders wander. */
    static final int BIOME = 3000, WANDER = 300;
    /** Below this continentalness Minecraft makes open sea. */
    private static final double SEA = -.18;
    /** How uneven the land under a landmark may be, and how many chunks away a village has to be. */
    private static final int RELIEF = 20, VILLAGE = 8;

    /** A landmark somewhere in the wild. {@code at}: its middle; y is the sea's surface, or the ground's top block. */
    record Stand(Site site, BlockPos at, boolean sea, Country country) {
        int[] box() {
            int[] b = site.box();
            return new int[]{at.getX() + b[0], at.getY() + b[1], at.getZ() + b[2], at.getX() + b[3], at.getY() + b[4], at.getZ() + b[5]};
        }

        boolean contains(BlockPos p, int margin) {
            int[] b = box();
            return p.getX() >= b[0] - margin && p.getX() <= b[3] + margin && p.getY() >= b[1] - margin && p.getY() <= b[4] + margin
                    && p.getZ() >= b[2] - margin && p.getZ() <= b[5] + margin;
        }

        boolean touches(ChunkPos c) {
            int[] b = box();
            return c.getMinBlockX() <= b[3] && c.getMaxBlockX() >= b[0] && c.getMinBlockZ() <= b[5] && c.getMaxBlockZ() >= b[2];
        }
    }

    /** One thing scattered over a biome: how many a chunk tries for (below 1: how likely one is), and what it is. */
    record Plant(Holder<ConfiguredFeature<?, ?>> feature, double tries) {}

    record Prop(String kind, BlockState[] blocks, double tries, double from, double to) {}

    /** A biome: what its ground is made of, the layers seen where it is steep, and what stands on it. {@code camp}: a chunk's chance to try for a camp. */
    record Country(String name, @Nullable Holder<Biome> biome, boolean sea, BlockState[] ground, BlockState soil, BlockState[] bed, BlockState[] rock, List<Plant> plants, List<Prop> props,
                   double camp) {
        /** One of Minecraft's own biomes. No {@code biome}: whichever the world has there. */
        static Country vanilla(@Nullable Holder<Biome> biome, boolean sea) {
            var none = new BlockState[0];
            return new Country("", biome, sea, none, Blocks.DIRT.defaultBlockState(), none, none, List.of(), List.of(), 0);
        }

        boolean ours() {
            return ground.length > 0;
        }
    }

    private record Kind(Site site, boolean sea, Country country) {}

    // ---- the world this runs in ----

    /** The Overworld's generator and everything read once from the data. */
    private static final class World {
        final ChunkGenerator generator;
        final RandomState random;
        final LevelHeightAccessor heights;
        final long seed;
        final int sea;
        final RandomSpreadStructurePlacement spread;
        final Map<Long, ChunkPos> spots = new ConcurrentHashMap<>();
        final @Nullable RandomSpreadStructurePlacement villages;
        final List<Kind> kinds;
        final List<Country> land = new ArrayList<>(), seas = new ArrayList<>(), vanillaLand = new ArrayList<>(), vanillaSeas = new ArrayList<>();
        /** Minecraft's biomes that this world's own generator doesn't know, so it won't grow anything in them. */
        final java.util.Set<Holder<Biome>> strange = new java.util.HashSet<>();
        final Map<Biome, Country> countries = new java.util.IdentityHashMap<>();
        final OldLand old;
        final SimplexNoise edge, patches;
        final Map<Long, List<Stand>> squares = new ConcurrentHashMap<>();
        final Map<Long, Integer> ground = new ConcurrentHashMap<>();
        final Map<String, Country> byName;

        World(MinecraftServer server, ServerLevel level) throws IOException, com.mojang.brigadier.exceptions.CommandSyntaxException {
            generator = level.getChunkSource().getGenerator();
            random = level.getChunkSource().randomState();
            heights = LevelHeightAccessor.create(level.getMinBuildHeight(), level.getHeight());
            seed = level.getSeed();
            sea = generator.getSeaLevel();
            var sets = server.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
            spread = (RandomSpreadStructurePlacement) sets.getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, ArcaneGuilds.id("wild_landmarks"))).placement();
            StructureSet v = sets.get(ResourceLocation.withDefaultNamespace("villages"));
            villages = v != null && v.placement() instanceof RandomSpreadStructurePlacement r ? r : null;
            var all = countries(server);
            byName = all;
            for (var c : all.values()) {
                (c.sea ? seas : land).add(c);
                countries.put(c.biome.value(), c);
            }
            var known = generator.getBiomeSource().possibleBiomes();
            if (known.size() > 5) {
                vanillaLand.add(Country.vanilla(null, false));
                vanillaSeas.add(Country.vanilla(null, true));
            } else {
                var biomes = server.registryAccess().lookupOrThrow(Registries.BIOME);
                for (String n : VANILLA_LAND) vanillaLand.add(Country.vanilla(biomes.getOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace(n))), false));
                for (String n : VANILLA_SEA) vanillaSeas.add(Country.vanilla(biomes.getOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace(n))), true));
                vanillaLand.forEach(c -> strange.add(c.biome));
                vanillaSeas.forEach(c -> strange.add(c.biome));
                strange.removeAll(known);
            }
            Collections.shuffle(land, new Random(seed));                    // each world has its own order of neighbours
            kinds = kinds(server, all);
            old = OldLand.of(server);
            edge = new SimplexNoise(new LegacyRandomSource(seed ^ 0x51AFD7ED558CCDL));
            patches = new SimplexNoise(new LegacyRandomSource(seed ^ 0x2545F4914F6CDDL));
        }

        /** Where Fiore's outer provinces end: 0 in a world that has none. */
        int outer() {
            return QuestWorld.hub() ? Provinces.OUTER : 0;
        }

        /** The height of new land at one corner of the grid {@link #rise} works on, before it is rounded. 0: the world's own ground stays. */
        private int corner(int x, int z) {
            if (Math.hypot(x, z) > outer() + 60) return 0;
            double inland = random.router().continents().compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(x, 64, z));
            if (inland >= -.13) return 0;
            double hills = .7 * patches.getValue(x / 260.0, z / 260.0) + .3 * patches.getValue(x / 70.0, z / 70.0), ridge = edge.getValue(x / 340.0 + 40, z / 340.0);
            return Provinces.top(x, z, inland, hills, ridge, old.distance(x, z, Provinces.SHORE + 40) + 40 * edge.getValue(x / 75.0, z / 75.0) - 20);
        }

        /** The top block of the land that rises from the sea at a column, or 0. */
        int rise(int x, int z) {
            if (Math.hypot(x, z) > outer() + 70) return 0;
            if (corners.size() > 200_000) corners.clear();                  // a cache: some 700 chunks' worth
            int gx = x & ~3, gz = z & ~3;
            double fx = (x & 3) / 4.0, fz = (z & 3) / 4.0;
            double a = corners.computeIfAbsent(ChunkPos.asLong(gx, gz), k -> corner(gx, gz)), b = corners.computeIfAbsent(ChunkPos.asLong(gx + 4, gz), k -> corner(gx + 4, gz)),
                    c = corners.computeIfAbsent(ChunkPos.asLong(gx, gz + 4), k -> corner(gx, gz + 4)), d = corners.computeIfAbsent(ChunkPos.asLong(gx + 4, gz + 4), k -> corner(gx + 4, gz + 4));
            if (a == 0 || b == 0 || c == 0 || d == 0) return 0;
            return (int) Math.round(Mth.lerp2(fx, fz, a, b, c, d));
        }

        private final Map<Long, Integer> corners = new ConcurrentHashMap<>();

        /** The ground's height at a block, or the sea bed's as a negative number when it is under water. */
        int look(int x, int z) {
            return ground.computeIfAbsent(ChunkPos.asLong(x, z), k -> {
                int top = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heights, random) - 1;
                if (top >= sea) return top;
                int bed = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heights, random) - 1;
                return bed == top ? top : bed - 1000;
            });
        }
    }

    private static volatile @Nullable World world;
    private static volatile boolean broken;

    static void init() {
        LifecycleEvent.SERVER_BEFORE_START.register(s -> {
            reset();
            OldLand.of(s);
        });
        LifecycleEvent.SERVER_STOPPED.register(s -> reset());
    }

    private static void reset() {
        world = null;
        broken = false;
        FOUND.clear();
        OldLand.forget();
    }

    /** The running world, if {@code generator} makes its Overworld. Called from the threads that make land. */
    private static @Nullable World world(ChunkGenerator generator) {
        var w = world;
        if (w != null) return w.generator == generator ? w : null;
        var server = GameInstance.getServer();
        var level = server == null || broken ? null : server.overworld();
        if (level == null || level.getChunkSource().getGenerator() != generator) return null;
        synchronized (WildLands.class) {
            if (world == null && !broken) {
                try {
                    world = new World(server, level);
                } catch (IOException | com.mojang.brigadier.exceptions.CommandSyntaxException | RuntimeException e) {
                    broken = true;
                    LOG.error("The wild quest landmarks can't be read, so none will appear", e);
                }
            }
            return world;
        }
    }

    private static Map<String, Country> countries(MinecraftServer server) throws IOException, com.mojang.brigadier.exceptions.CommandSyntaxException {
        var manager = server.getResourceManager();
        var json = QuestSite.json(manager, "wild");
        var biomes = server.registryAccess().lookupOrThrow(Registries.BIOME);
        var features = server.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE);
        var countries = new java.util.LinkedHashMap<String, Country>();
        for (var e : json.getAsJsonObject("biomes").entrySet()) {
            var o = e.getValue().getAsJsonObject();
            var plants = new ArrayList<Plant>();
            for (var p : o.getAsJsonArray("plants")) {
                var key = ResourceKey.create(Registries.CONFIGURED_FEATURE, ResourceLocation.parse(p.getAsJsonObject().get("feature").getAsString()));
                plants.add(new Plant(features.getOrThrow(key), p.getAsJsonObject().get("tries").getAsDouble()));
            }
            var props = new ArrayList<Prop>();
            for (var p : o.getAsJsonArray("props")) {
                var q = p.getAsJsonObject();
                var size = q.getAsJsonArray("size");
                props.add(new Prop(q.get("kind").getAsString(), states(q.getAsJsonArray("blocks")), q.get("tries").getAsDouble(), size.get(0).getAsDouble(), size.get(1).getAsDouble()));
            }
            countries.put(e.getKey(), new Country(e.getKey(), biomes.getOrThrow(ResourceKey.create(Registries.BIOME, ArcaneGuilds.id(e.getKey()))), o.get("sea").getAsBoolean(),
                    states(o.getAsJsonArray("ground")), state(o.get("soil").getAsString()), states(o.getAsJsonArray("bed")), states(o.getAsJsonArray("rock")), List.copyOf(plants),
                    List.copyOf(props), o.get("camp").getAsDouble()));
        }
        return countries;
    }

    private static List<Kind> kinds(MinecraftServer server, Map<String, Country> countries) throws IOException {
        var manager = server.getResourceManager();
        var json = QuestSite.json(manager, "wild");
        var sites = QuestSite.sites(QuestSite.json(manager, "sites"));
        var dry = QuestSite.sites(QuestSite.json(manager, "wild_sites"));
        var out = new ArrayList<Kind>();
        for (var e : json.getAsJsonObject("landmarks").entrySet()) {
            var o = e.getValue().getAsJsonObject();
            boolean sea = o.get("sea").getAsBoolean();
            var site = (sea ? sites : dry).get(e.getKey());
            var country = countries.get(o.get("biome").getAsString());
            if (site == null || country == null) throw new IOException("the wild landmark " + e.getKey() + " has no blocks or no biome");
            out.add(new Kind(site, sea, country));
        }
        return out;
    }

    private static BlockState state(String text) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
    }

    private static BlockState[] states(com.google.gson.JsonArray a) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var out = new BlockState[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = state(a.get(i).getAsString());
        return out;
    }

    // ---- which biome lies where ----

    /** Whether the wilds reach a spot: away from the hub and from land that was there before, with a ragged edge. */
    private static boolean wild(World w, int x, int z) {
        double far = Math.hypot(x, z), rough = w.edge.getValue(x / 60.0, z / 60.0) * .7 + w.edge.getValue(x / 15.0, z / 15.0) * .3;
        if (far < WILDS + RAGGED * rough) return false;
        int gap = (int) (28 + 20 * rough);
        return !w.old.any(x - gap, z - gap, x + gap, z + gap);
    }

    private static boolean openSea(World w, int x, int z) {
        if (w.rise(x, z) >= w.sea) return false;
        return Climate.unquantizeCoord(w.random.sampler().sample(x >> 2, 16, z >> 2).continentalness()) < SEA;
    }

    /**
     * The biome of a spot in the wilds. The land is cut into squares with a middle somewhere in each; a spot belongs to the
     * nearest middle, and its open sea to that middle's sea. A roll of the dice makes a square ours or Minecraft's. The
     * numbers in the pattern make two of ours side by side always differ and every one of them turn up not far from anywhere.
     */
    private static Country country(World w, int x, int z) {
        double px = x + WANDER * (w.edge.getValue(x / 900.0, z / 900.0) + .2 * w.edge.getValue(x / 110.0, z / 110.0));
        double pz = z + WANDER * (w.edge.getValue(z / 900.0 + 91, x / 900.0) + .2 * w.edge.getValue(z / 110.0 + 91, x / 110.0));
        if (Math.hypot(x, z) + 100 * (1 + w.edge.getValue(x / 330.0, z / 330.0)) + 12 * (1 + w.edge.getValue(x / 40.0, z / 40.0)) < w.outer())
            return w.byName.get(!openSea(w, x, z) ? Provinces.at(px, pz).biome() : x < z ? "sunlit_sea" : "storm_sea");
        int cx = Mth.floor(px / BIOME), cz = Mth.floor(pz / BIOME), bx = 0, bz = 0;
        long dice = 0;
        double best = Double.MAX_VALUE;
        for (int gx = cx - 1; gx <= cx + 1; gx++)
            for (int gz = cz - 1; gz <= cz + 1; gz++) {
                long h = net.minecraft.world.level.levelgen.RandomSupport.mixStafford13(w.seed ^ ChunkPos.asLong(gx, gz) * 0x9E3779B97F4A7C15L);
                double dx = (gx + .2 + .6 * ((h & 0xFFFF) / 65536.0)) * BIOME - px, dz = (gz + .2 + .6 * ((h >>> 16 & 0xFFFF) / 65536.0)) * BIOME - pz;
                if (dx * dx + dz * dz < best) {
                    best = dx * dx + dz * dz;
                    bx = gx;
                    bz = gz;
                    dice = h >>> 32;
                }
            }
        boolean sea = openSea(w, x, z);
        if (dice % 100 < VANILLA) {
            var from = sea ? w.vanillaSeas : w.vanillaLand;
            return from.get((int) (dice / 100 % from.size()));
        }
        var from = sea ? w.seas : w.land;
        return from.get(Math.floorMod(bx + 5 * bz, from.size()));
    }

    // ---- which landmark stands where ----

    /**
     * The chunk in a square of the land where a landmark suits the land best: of a dozen spots, the most level one that is
     * clear of the hub, of old land and of villages. For {@link WildSpread}. Null: the world isn't running yet.
     */
    static @Nullable ChunkPos spot(int sx, int sz) {
        var w = world;
        if (w == null) {
            var server = GameInstance.getServer();
            var level = server == null ? null : server.overworld();
            w = level == null ? null : world(level.getChunkSource().getGenerator());
        }
        return w == null ? null : around(w, sx, sz);
    }

    private static ChunkPos around(World w, int sx, int sz) {
        return w.spots.computeIfAbsent(ChunkPos.asLong(sx, sz), k -> {
            var r = new Random(w.seed * 31 + k * 0x9E3779B97F4A7C15L);
            int room = w.spread.spacing() - w.spread.separation();
            ChunkPos best = null;
            double least = Double.MAX_VALUE;
            for (int i = 0; i < 12; i++) {
                var c = new ChunkPos(sx * w.spread.spacing() + r.nextInt(room), sz * w.spread.spacing() + r.nextInt(room));
                int x = c.getMiddleBlockX(), z = c.getMiddleBlockZ();
                if (best == null) best = c;
                if (Math.hypot(x, z) < NEAREST || w.old.any(x - 150, z - 150, x + 150, z + 150) || villageNear(w, c)) continue;
                var here = country(w, x, z);                                // well inside its own biome, if it can be
                if (!here.ours()) continue;
                double rough = Math.abs(guess(w, x, z));
                for (int q = 0; q < 4; q++) if (country(w, x + 120 * ((q & 1) * 2 - 1), z + 120 * ((q >> 1) * 2 - 1)) != here) rough += 9;
                if (rough < least) {
                    least = rough;
                    best = c;
                }
            }
            return best;
        });
    }

    /**
     * Whether a spot is out at sea or within {@code gap} blocks of a wild landmark, made yet or not. It reads the pattern
     * of the land, so no chunk is loaded for it.
     */
    static boolean seaOrLandmark(ServerLevel level, int x, int z, int gap) {
        var w = world(level.getChunkSource().getGenerator());
        if (w == null) return false;
        if (openSea(w, x, z)) return true;
        int size = w.spread.spacing(), sx = Math.floorDiv(x >> 4, size), sz = Math.floorDiv(z >> 4, size), reach = gap + 9 * 16;
        for (int i = sx - 1; i <= sx + 1; i++)
            for (int j = sz - 1; j <= sz + 1; j++) {
                var c = spot(i, j);                                         // a landmark reaches 9 chunks at most: see near()
                if (Math.abs(c.getMiddleBlockX() - x) > reach || Math.abs(c.getMiddleBlockZ() - z) > reach) continue;
                for (var s : square(w, i, j)) {
                    int[] b = s.box();
                    if (x >= b[0] - gap && x <= b[3] + gap && z >= b[2] - gap && z <= b[5] + gap) return true;
                }
            }
        return false;
    }

    /** The landmark in one square of the land, as a list of one or none. */
    private static List<Stand> square(World w, int sx, int sz) {
        long key = ChunkPos.asLong(sx, sz);
        var known = w.squares.get(key);
        if (known != null) return known;
        var found = choose(w, spot(sx, sz), new Random(w.seed * 37 + key * 0x9E3779B97F4A7C15L));
        w.squares.put(key, found);
        return found;
    }

    private static List<Stand> choose(World w, ChunkPos c, Random r) {
        int x = c.getMiddleBlockX(), z = c.getMiddleBlockZ();
        if (Math.hypot(x, z) < NEAREST || w.old.any(x - 150, z - 150, x + 150, z + 150) || villageNear(w, c)
                || w.outer() > 0 && Railway.keepsClear(x, z)) return List.of();
        var country = country(w, x, z);
        if (!country.ours()) return List.of();
        double guess = guess(w, x, z);
        if (Math.abs(guess) > RELIEF * 2.5 || country.sea != guess < 0) return List.of();
        var order = new ArrayList<>(w.kinds);
        order.removeIf(o -> o.country != country);
        Collections.shuffle(order, r);
        for (var kind : order) {
            Integer y = fits(w, kind, x, z);
            if (y != null) return List.of(new Stand(kind.site, new BlockPos(x, y, z), kind.sea, kind.country));
        }
        return List.of();
    }

    /**
     * How uneven the land round a spot is by its climate alone, in blocks: above 0 for land, below for open sea, and huge where
     * the two meet. Asking the generator for real heights takes a thousand times longer, so this rules most spots out first.
     */
    private static double guess(World w, int x, int z) {
        double low = 999, high = -999;
        for (int dx = -90; dx <= 90; dx += 45)
            for (int dz = -90; dz <= 90; dz += 45) {
                // a depth of 1 is 128 blocks of ground overhead
                double y = Math.max(w.rise(x + dx, z + dz), 64 + 128 * Climate.unquantizeCoord(w.random.sampler().sample(x + dx >> 2, 16, z + dz >> 2).depth()));
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        return high < w.sea - 6 ? -1 : low > w.sea - 8 ? 1 + high - low : 999;
    }

    static boolean villageNear(WorldGenLevel level, ChunkPos c) {
        var w = world(level.getLevel().getChunkSource().getGenerator());
        return w != null && villageNear(w, c);
    }

    private static boolean villageNear(World w, ChunkPos c) {
        if (w.villages == null) return false;
        int step = w.villages.spacing();
        for (int x = Math.floorDiv(c.x - VILLAGE, step); x <= Math.floorDiv(c.x + VILLAGE, step); x++)
            for (int z = Math.floorDiv(c.z - VILLAGE, step); z <= Math.floorDiv(c.z + VILLAGE, step); z++) {
                var v = w.villages.getPotentialStructureChunk(w.seed, x * step, z * step);
                if (Math.max(Math.abs(v.x - c.x), Math.abs(v.z - c.z)) <= VILLAGE) return true;
            }
        return false;
    }

    /** The height a landmark would stand at here, or null when the ground is too steep or too wet for it. The sea always suits. */
    private static @Nullable Integer fits(World w, Kind kind, int x, int z) {
        if (kind.sea) return w.sea - 1;
        int[] b = kind.site.box();
        int wet = 0;
        var heights = new ArrayList<Integer>();
        for (int dx = -90; dx <= 90; dx += 45)
            for (int dz = -90; dz <= 90; dz += 45) {
                if (dx < b[0] - 8 || dx > b[3] + 8 || dz < b[2] - 8 || dz > b[5] + 8) continue;
                int y = w.look(x + dx, z + dz);
                if (y < -500) wet++;
                heights.add(y < -500 ? w.sea - 1 : y);
            }
        int n = heights.size();
        Collections.sort(heights);
        int low = heights.get(n / 12), high = heights.get(n - 1 - n / 12), y = Math.max(heights.get(n / 2), w.sea);
        return wet > n * .15 || high - low > RELIEF || y + b[4] > w.heights.getMaxBuildHeight() - 2 ? null : y;
    }

    /** The landmark that stands in or beside this chunk. */
    private static @Nullable Stand near(World w, ChunkPos c) {
        int sx = Math.floorDiv(c.x, w.spread.spacing()), sz = Math.floorDiv(c.z, w.spread.spacing());
        for (int x = sx - 1; x <= sx + 1; x++)
            for (int z = sz - 1; z <= sz + 1; z++) {
                var p = spot(x, z);
                if (Math.abs(p.x - c.x) > 9 || Math.abs(p.z - c.z) > 9) continue;
                for (var s : square(w, x, z)) return s;                     // squares are far enough apart that only one can reach
            }
        return null;
    }

    /** For {@link WildLandmark}: the landmark that starts in this chunk. Null: none does. */
    static @Nullable Stand starting(ChunkGenerator generator, ChunkPos c) {
        var w = world(generator);
        if (w == null) return null;
        int sx = Math.floorDiv(c.x, w.spread.spacing()), sz = Math.floorDiv(c.z, w.spread.spacing());
        if (!c.equals(spot(sx, sz))) return null;
        for (var s : square(w, sx, sz)) return s;
        return null;
    }

    /** For {@code /place structure}: a landmark put in this chunk by hand. */
    static @Nullable Stand byHand(ChunkGenerator generator, ChunkPos c, String site) {
        var w = world(generator);
        if (w == null || w.spread.getPotentialStructureChunk(w.seed, c.x, c.z).equals(c)) return null;
        for (var k : w.kinds) if (k.site.name().equals(site)) {
            int y = w.look(c.getMiddleBlockX(), c.getMiddleBlockZ());
            return new Stand(k.site, new BlockPos(c.getMiddleBlockX(), k.sea || y < -500 ? w.sea - 1 : y, c.getMiddleBlockZ()), k.sea, k.country);
        }
        return null;
    }

    /** A landmark read back from a saved chunk. */
    static @Nullable Stand stand(ChunkGenerator generator, String site, BlockPos at) {
        var w = world(generator);
        if (w != null) for (var k : w.kinds) if (k.site.name().equals(site)) return new Stand(k.site, at, k.sea, k.country);
        return null;
    }

    // ---- making the land ----

    /** Raises new land from the sea in a chunk that has just got its stone and water, so Minecraft's own ground, caves and ores follow in it. */
    public static void raise(ChunkGenerator generator, ChunkAccess chunk) {
        var w = world(generator);
        var c = chunk.getPos();
        if (w == null || w.outer() == 0 || Math.hypot(c.getMiddleBlockX(), c.getMiddleBlockZ()) > w.outer() + 90) return;
        var p = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int i = 0; i < 256; i++) {
            int x = c.getMinBlockX() + (i & 15), z = c.getMinBlockZ() + (i >> 4), top = w.rise(x, z);
            for (int y = top; y > chunk.getMinBuildHeight(); y--) {
                var s = chunk.getBlockState(p.set(x, y, z));
                if (!s.isAir() && s.getFluidState().isEmpty()) break;
                chunk.getSection(chunk.getSectionIndex(y)).setBlockState(x & 15, y & 15, z & 15, Blocks.STONE.defaultBlockState(), false);
                any = true;
            }
        }
        if (any) Heightmap.primeHeightmaps(chunk, java.util.EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
    }

    /** The first free height over the land at a column, as Minecraft's structures ask for it: {@code height}, or higher where new land rises. */
    public static int height(ChunkGenerator generator, int x, int z, int height) {
        var w = world(generator);
        return w == null || w.outer() == 0 ? height : Math.max(height, w.rise(x, z) + 1);
    }

    /** Whether a spot is new land in Fiore's outer provinces. Land that was there before them stays free to build on. */
    public static boolean province(ServerLevel level, BlockPos pos, int margin) {
        return Math.hypot(pos.getX(), pos.getZ()) < Provinces.OUTER + margin && QuestWorld.hub()
                && !OldLand.of(level.getServer()).any(pos.getX(), pos.getZ(), pos.getX(), pos.getZ());
    }

    /** Paints the biomes into a chunk that is being made, from a little under the ground up (caves keep theirs). */
    public static void paint(ChunkGenerator generator, ChunkAccess chunk) {
        var w = world(generator);
        var c = chunk.getPos();
        if (w == null || Math.hypot(c.getMiddleBlockX(), c.getMiddleBlockZ()) < WILDS - RAGGED - 16) return;
        var in = new Country[16];
        boolean any = false;
        for (int i = 0; i < 16; i++) {
            int x = c.getMinBlockX() + (i & 3) * 4 + 2, z = c.getMinBlockZ() + (i >> 2) * 4 + 2;
            if (wild(w, x, z)) in[i] = country(w, x, z);
            if (in[i] != null && in[i].biome == null) in[i] = null;            // Minecraft's own stays
            any |= in[i] != null;
        }
        if (!any) return;
        int from = w.sea - 23 >> 2;
        chunk.fillBiomesFromNoise((x, y, z, sampler) -> {
            var here = y >= from ? in[(x & 3) + (z & 3) * 4] : null;
            // the chunk itself won't tell its biomes until it is done with them, but its sections will
            return here != null ? here.biome : chunk.getSection(chunk.getSectionIndexFromSectionY(y >> 2)).getNoiseBiome(x & 3, y & 3, z & 3);
        }, w.random.sampler());
    }

    /** Whether the ground here was made by the world itself, not by a tree, a floating isle or an arch that a neighbour put over it. */
    private static boolean earth(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.SAND) || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.ICE) || s.is(BlockTags.SNOW)
                || s.is(BlockTags.DIRT) && !s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE);
    }

    /** Lays the biomes' ground and sets their plants, rocks and camps, before Minecraft adds its own ores, snow and structures. */
    public static void dress(ChunkGenerator generator, WorldGenLevel level, ChunkAccess chunk) {
        var w = world(generator);
        var c = chunk.getPos();
        if (w == null || Math.hypot(c.getMiddleBlockX(), c.getMiddleBlockZ()) < WILDS - RAGGED - 32) return;
        if (!w.strange.isEmpty()) grow(w, level, chunk);
        int x0 = c.getMinBlockX(), z0 = c.getMinBlockZ(), wet = 0, inside = 0;
        var p = new BlockPos.MutableBlockPos();
        int[] tops = new int[256];
        var here = new Country[256];
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4), y = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
            while (y > w.sea - 40 && !earth(chunk.getBlockState(p.set(x, y, z)))) y--;
            tops[i] = y;
            here[i] = w.countries.get(level.getBiome(p.set(x, Math.max(y, w.sea - 12), z)).value());
            if (here[i] != null) inside++;
        }
        if (inside == 0) return;
        var s = near(w, c);
        if (s == null) s = begun(level, chunk);
        var foot = s == null ? null : WildLandmark.footprint(level.getLevel(), s);
        for (int i = 0; i < 256; i++) {
            var land = here[i];
            int x = x0 + (i & 15), z = z0 + (i >> 4), y = tops[i];
            if (land == null || foot != null && foot.near(x, z, 0) || !earth(chunk.getBlockState(p.set(x, y, z)))) continue;
            boolean water = !level.getFluidState(p.set(x, y + 1, z)).isEmpty();
            if (water) wet++;
            int low = y, high = y;
            for (int j : new int[]{(i & 15) > 0 ? i - 1 : i, (i & 15) < 15 ? i + 1 : i, i > 15 ? i - 16 : i, i < 240 ? i + 16 : i}) {
                low = Math.min(low, tops[j]);
                high = Math.max(high, tops[j]);
            }
            boolean steep = high - low >= 3 && !water;
            var top = water || y <= w.sea - 1 ? land.bed : land.ground;
            for (int d = 0; d <= (steep ? Math.min(12, y - low + 1) : 3); d++) {
                var old = chunk.getBlockState(p.set(x, y - d, z));
                if (!earth(old)) break;
                level.setBlock(p, ground(w, land, top, x, y - d, z, d, steep), Block.UPDATE_CLIENTS);
            }
        }
        var r = RandomSource.create(w.seed ^ c.toLong() * 0x5DEECE66DL);
        boolean sea = wet > 128, fiore = w.outer() > 0 && Math.hypot(c.getMiddleBlockX(), c.getMiddleBlockZ()) < w.outer();
        if (fiore) Roads.lay(level, c, tops, here, foot, w.sea, r);
        var most = here[8 + 8 * 16];
        if (inside < 200 || most == null) return;                           // the wilds' edge stays bare, so the two sides run into each other
        if (sea && !most.sea) return;                                       // a lake: nothing of the land's grows on its bed
        boolean camp = !sea && Waysides.place(level, c, most, foot, r, fiore), road = fiore && Roads.keepsClear(c.getMiddleBlockX(), c.getMiddleBlockZ(), 26);
        camp |= !camp && !sea && !road && r.nextDouble() < most.camp && WildCamp.pitch(level, c, most, foot, r);
        camp |= !camp && !sea && !road && WildFinds.place(level, c, most, foot, r);    // keeps what grows here off it, too
        for (var prop : most.props) for (int i = count(prop.tries, r); i > 0; i--) {
            boolean big = WildProps.big(prop);
            if (camp && big) continue;
            var at = open(level, c, r, foot, big ? 18 : 9, sea, fiore);
            if (at != null && (!camp || c.getMiddleBlockPosition(at.getY()).distManhattan(at) > 13)) WildProps.place(level, prop, at, r);
        }
        for (var plant : most.plants) for (int i = count(plant.tries, r); i > 0; i--) {
            var at = open(level, c, r, foot, 5, sea, fiore);
            if (at != null && here[(at.getX() & 15) + (at.getZ() & 15) * 16] == most && (!camp || c.getMiddleBlockPosition(at.getY()).distManhattan(at) > 12)) plant.feature.value().place(level, generator, r, at);
        }
    }

    /** A landmark that reaches into this chunk from land made before the map grew, or null. */
    private static @Nullable Stand begun(WorldGenLevel level, ChunkAccess chunk) {
        for (var e : chunk.getAllReferences().entrySet()) {
            if (!(e.getKey() instanceof WildLandmark mark)) continue;
            for (long at : e.getValue()) {
                var start = level.getChunk(ChunkPos.getX(at), ChunkPos.getZ(at), net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(mark);
                if (start != null && !start.getPieces().isEmpty() && start.getPieces().getFirst() instanceof WildLandmark.Piece piece) return piece.stand(level.getLevel());
            }
        }
        return null;
    }

    /** Grows what belongs in Minecraft's own biomes where the world's generator doesn't know them: everything it won't do itself. */
    private static void grow(World w, WorldGenLevel level, ChunkAccess chunk) {
        var found = new java.util.LinkedHashSet<Holder<Biome>>();
        for (var section : chunk.getSections()) section.getBiomes().getAll(b -> {
            if (w.strange.contains(b)) found.add(b);
        });
        if (found.isEmpty()) return;
        var done = new java.util.HashSet<net.minecraft.world.level.levelgen.placement.PlacedFeature>();
        for (var b : w.generator.getBiomeSource().possibleBiomes()) b.value().getGenerationSettings().features().forEach(step -> step.forEach(f -> done.add(f.value())));
        var r = new net.minecraft.world.level.levelgen.WorldgenRandom(new net.minecraft.world.level.levelgen.XoroshiroRandomSource(w.seed));
        var at = new BlockPos(chunk.getPos().getMinBlockX(), level.getMinBuildHeight(), chunk.getPos().getMinBlockZ());
        long seed = r.setDecorationSeed(level.getSeed(), at.getX(), at.getZ());
        int steps = net.minecraft.world.level.levelgen.GenerationStep.Decoration.values().length, n = 0;
        for (int step = 0; step < steps; step++)
            for (var b : found) {
                var features = b.value().getGenerationSettings().features();
                if (step >= features.size()) continue;
                for (var f : features.get(step)) {
                    if (!done.add(f.value())) continue;
                    r.setFeatureSeed(seed, 1000 + n++, step);
                    f.value().placeWithBiomeCheck(level, w.generator, r, at);
                }
            }
    }

    /** A biome by name. Null: there is none, or the Overworld isn't one these are made for. */
    static @Nullable Country country(ServerLevel level, String name) {
        var w = world(level.getChunkSource().getGenerator());
        if (w != null) for (var c : w.countries.values()) if (c.name.equals(name)) return c;
        return null;
    }

    /** A biome's block at a depth {@code d} below the top: its ground in patches, the soil under it, or layers of rock where it is steep. */
    static BlockState ground(ServerLevel level, Country land, int x, int y, int z, int d, boolean steep) {
        var w = world(level.getChunkSource().getGenerator());
        return w == null ? land.soil : ground(w, land, land.ground, x, y, z, d, steep);
    }

    private static BlockState ground(World w, Country land, BlockState[] top, int x, int y, int z, int d, boolean steep) {
        if (steep) return land.rock[Math.floorMod(Mth.floor((y + 3 * w.patches.getValue(x / 48.0, z / 48.0)) / 2.6), land.rock.length)];
        if (d > 0) return land.soil;
        double n = .75 * w.patches.getValue(x / 21.0, z / 21.0) + .4 * w.patches.getValue(x / 5.0, z / 5.0);
        return top[Math.clamp((int) ((n * .62 + .5) * top.length), 0, top.length - 1)];
    }

    static int count(double tries, RandomSource r) {
        int n = (int) tries;
        return n + (r.nextDouble() < tries - n ? 1 : 0);
    }

    /** A random spot on the ground (or the sea bed) of a chunk, clear of the landmark. */
    private static @Nullable BlockPos open(WorldGenLevel level, ChunkPos c, RandomSource r, WildLandmark.@Nullable Footprint foot, int margin, boolean sea, boolean fiore) {
        int x = c.getMinBlockX() + r.nextInt(16), z = c.getMinBlockZ() + r.nextInt(16);
        if (foot != null && foot.near(x, z, margin) || fiore && Roads.keepsClear(x, z, margin)) return null;
        var p = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
        var under = level.getBlockState(p.below());
        return level.getFluidState(p).isEmpty() == sea || !QuestWorld.natural(under) || under.is(BlockTags.LEAVES) || under.is(BlockTags.LOGS) ? null : p;
    }

    // ---- afterwards: what stands where in the finished world ----

    /** Landmarks looked up so far, by structure and the chunk they start in. */
    private static final Map<String, Stand> FOUND = new HashMap<>();

    private static List<Stand> around(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD || !level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) return List.of();
        List<Stand> out = List.of();
        for (var e : level.structureManager().getAllStructuresAt(pos).entrySet()) {
            if (!(e.getKey() instanceof WildLandmark mark)) continue;
            for (long start : e.getValue()) {
                var s = FOUND.computeIfAbsent(mark.site() + start, k -> {
                    var c = level.getChunk(ChunkPos.getX(start), ChunkPos.getZ(start), net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS);
                    var found = c.getStartForStructure(mark);
                    return found == null || found.getPieces().isEmpty() || !(found.getPieces().getFirst() instanceof WildLandmark.Piece piece) ? null : piece.stand(level);
                });
                if (s == null) continue;
                if (out.isEmpty()) out = new ArrayList<>(1);
                out.add(s);
            }
        }
        return out;
    }

    /** The wild landmark a spot is in. */
    static @Nullable Stand standing(ServerLevel level, BlockPos pos) {
        for (var s : around(level, pos)) if (s.contains(pos, 0)) return s;
        return null;
    }

    static boolean touches(ServerLevel level, ChunkPos c) {
        for (var s : around(level, c.getMiddleBlockPosition(0))) if (s.touches(c)) return true;
        return false;
    }

    /** A quest place at the wild landmark the player is at, or null. Its spots count as well as the ones by the hub. */
    static @Nullable QuestPlaces.Place place(ServerLevel level, BlockPos player, String id) {
        if (id == null || id.isBlank()) return null;
        for (var s : around(level, player)) {
            int[] q = id.startsWith(QuestPlaces.NPC) ? s.site.people().get(id.substring(QuestPlaces.NPC.length())) : s.site.places().get(id);
            if (q != null) return new QuestPlaces.Place(level.dimension(), s.at.offset(q[0], q[1], q[2]), id.startsWith(QuestPlaces.NPC) ? 3 : Math.max(2, q[3]));
        }
        return null;
    }

    // ---- land from before ----

    /**
     * The chunks that were there before the wild landmarks were added, noted once from the region files. Landmarks keep clear
     * of them, or their edge would cut through. Chunks that staff delete to refresh the wilds stop counting.
     */
    static final class OldLand {
        /** Noted afresh when the map grew (0.9.5): what the first wilds had made by then is old land too, so nothing changes in it. */
        private static final String FILE = "data/arcaneguilds_old_land_2.dat";
        private static @Nullable OldLand current;
        private final Map<Long, BitSet> regions = new HashMap<>();

        static synchronized OldLand of(MinecraftServer server) {
            if (current == null) current = load(server.getWorldPath(LevelResource.ROOT));
            return current;
        }

        static synchronized void forget() {
            current = null;
        }

        static OldLand load(Path root) {
            var now = scan(root.resolve("region"));
            var file = root.resolve(FILE);
            try {
                if (Files.exists(file)) {
                    var tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
                    now.regions.entrySet().removeIf(e -> {
                        e.getValue().and(BitSet.valueOf(tag.getByteArray(Long.toString(e.getKey()))));
                        return e.getValue().isEmpty();
                    });
                }
                var tag = new CompoundTag();
                now.regions.forEach((k, v) -> tag.putByteArray(Long.toString(k), v.toByteArray()));
                Files.createDirectories(file.getParent());
                NbtIo.writeCompressed(tag, file);
            } catch (IOException e) {
                LOG.error("The note of old land can't be read or written, so all land made so far counts as old", e);
            }
            return now;
        }

        private static OldLand scan(Path folder) {
            var out = new OldLand();
            if (!Files.isDirectory(folder)) return out;
            try (var files = Files.newDirectoryStream(folder, "r.*.mca")) {
                for (var f : files) {
                    var name = f.getFileName().toString().split("\\.");
                    var head = ByteBuffer.allocate(4096);
                    try (var in = FileChannel.open(f)) {
                        while (head.hasRemaining() && in.read(head) > 0) ;
                    }
                    if (head.hasRemaining() || name.length != 4) continue;
                    var bits = new BitSet(1024);
                    for (int i = 0; i < 1024; i++) if (head.getInt(i * 4) != 0) bits.set(i);
                    if (!bits.isEmpty()) out.regions.put(ChunkPos.asLong(Integer.parseInt(name[1]), Integer.parseInt(name[2])), bits);
                }
            } catch (IOException | NumberFormatException e) {
                LOG.error("The region files can't be listed", e);
            }
            return out;
        }

        private boolean has(int x, int z) {
            var r = regions.get(ChunkPos.asLong(x >> 5, z >> 5));
            return r != null && r.get((x & 31) + (z & 31) * 32);
        }

        /** Blocks to the nearest chunk of old land, or {@code reach} if it is further than that. */
        double distance(int x, int z, int reach) {
            double best = reach;
            boolean near = false;
            for (int rx = x - reach >> 9; rx <= x + reach >> 9; rx++) for (int rz = z - reach >> 9; rz <= z + reach >> 9; rz++) near |= regions.containsKey(ChunkPos.asLong(rx, rz));
            if (!near) return best;
            for (int cx = x - reach >> 4; cx <= x + reach >> 4; cx++)
                for (int cz = z - reach >> 4; cz <= z + reach >> 4; cz++) {
                    if (!has(cx, cz)) continue;
                    int dx = Math.max(Math.max((cx << 4) - x, x - (cx << 4) - 15), 0), dz = Math.max(Math.max((cz << 4) - z, z - (cz << 4) - 15), 0);
                    best = Math.min(best, Math.hypot(dx, dz));
                }
            return best;
        }

        boolean any(int x0, int z0, int x1, int z1) {
            for (int x = x0 >> 4; x <= x1 >> 4; x++)
                for (int z = z0 >> 4; z <= z1 >> 4; z++) if (has(x, z)) return true;
            return false;
        }
    }
}
