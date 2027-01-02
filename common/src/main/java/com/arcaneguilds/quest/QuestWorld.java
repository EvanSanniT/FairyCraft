package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.land.LandData;
import com.arcaneguilds.quest.QuestSite.Layout;
import com.arcaneguilds.quest.QuestSite.Site;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.faction.FactionWorld;
import com.arcaneguilds.world.edolas.hall.GuildHall;
import com.arcaneguilds.world.spirit.SpiritWorld;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Puts the quest people and places into the world, so staff don't walk to each one ({@code /fc quest setup}).
 *
 * <p>On the Fiore hub map (known by its warp lodestones) people and town places go to spots picked by hand, and the
 * places the map lacks are built as landmarks in the open sea round it. On any other world the landmarks look for open
 * water or flat ground themselves and the townsfolk stand round the world spawn.</p>
 *
 * <p>It never moves a spot staff already set, never builds over anything that isn't plain terrain, and keeps a copy of
 * the ground it covers, so {@code /fc quest setup undo} puts it back. The work is spread over ticks and goes on after a
 * restart.</p>
 */
public final class QuestWorld {
    private QuestWorld() {}

    private static final Logger LOG = LogUtils.getLogger();
    /** Server time one tick may spend on building. */
    private static final long BUDGET_NANOS = 12_000_000L;
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    /** Blocks of a player's build it takes to call a spot taken, and the gap kept between landmarks. */
    private static final int BUILT = 8, GAP = 24, RELIEF = 12;
    private static final int TRIES = 60, SEARCH_FROM = 260, SEARCH_STEP = 90, SEARCH_RINGS = 22;

    // ---- saved state ----

    /** A landmark that stands: its middle (y is its waterline), its box, and which drawing of it was built. */
    record Stand(BlockPos at, int[] box, int revision) {
        boolean contains(BlockPos p) {
            return p.getX() >= box[0] && p.getX() <= box[3] && p.getY() >= box[1] && p.getY() <= box[4]
                    && p.getZ() >= box[2] && p.getZ() <= box[5];
        }

        boolean near(int x0, int z0, int x1, int z1, int gap) {
            return x0 <= box[3] + gap && x1 >= box[0] - gap && z0 <= box[5] + gap && z1 >= box[2] - gap;
        }
    }

    record Spot(ResourceKey<Level> dim, BlockPos pos) {}

    static final class Data extends SavedData {
        private static final String FILE = "arcaneguilds_quest_world";
        private static final Factory<Data> FACTORY = new Factory<>(Data::new, Data::load, null);

        final Map<String, Stand> stands = new TreeMap<>();
        /** The spots this class set, so undo never takes away one that staff chose. */
        final Map<String, Spot> ours = new TreeMap<>();
        /** A setup that should go on after a restart, and the landmark half built when the server stopped. */
        boolean running;
        String building = "";
        BlockPos buildingAt = BlockPos.ZERO;
        /** The mainland's next row of chunks to raise. 0: not begun. */
        int mainland;
        /** Which round of lights for dark places the city has had: {@link DarkPlaces#VERSION}. */
        int lit;
        /** Whether Fiore is locked against players: 0 where this is the hub map, 1 always, 2 never. */
        int lock;

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            var s = new CompoundTag();
            stands.forEach((name, st) -> {
                var t = new CompoundTag();
                t.putLong("at", st.at.asLong());
                t.putIntArray("box", st.box);
                t.putInt("revision", st.revision);
                s.put(name, t);
            });
            tag.put("stands", s);
            var o = new CompoundTag();
            ours.forEach((id, spot) -> {
                var t = new CompoundTag();
                t.putString("dim", spot.dim.location().toString());
                t.putLong("pos", spot.pos.asLong());
                o.put(id, t);
            });
            tag.put("ours", o);
            tag.putBoolean("running", running);
            tag.putString("building", building);
            tag.putLong("building_at", buildingAt.asLong());
            tag.putInt("mainland", mainland);
            tag.putInt("lock", lock);
            tag.putInt("lit", lit);
            return tag;
        }

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            var d = new Data();
            var s = tag.getCompound("stands");
            for (String name : s.getAllKeys()) {
                var t = s.getCompound(name);
                if (t.getIntArray("box").length == 6) d.stands.put(name, new Stand(BlockPos.of(t.getLong("at")), t.getIntArray("box"), t.getInt("revision")));
            }
            var o = tag.getCompound("ours");
            for (String id : o.getAllKeys()) {
                var t = o.getCompound(id);
                d.ours.put(id, new Spot(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))), BlockPos.of(t.getLong("pos"))));
            }
            d.running = tag.getBoolean("running");
            d.building = tag.getString("building");
            d.buildingAt = BlockPos.of(tag.getLong("building_at"));
            d.mainland = tag.getInt("mainland");
            d.lock = tag.getInt("lock");
            d.lit = tag.getInt("lit");
            return d;
        }
    }

    // ---- what goes where ----

    /** Every landmark in the data packs, in story order. */
    static Map<String, Site> sites(MinecraftServer server) {
        try {
            return QuestSite.sites(QuestSite.json(server.getResourceManager(), "sites"));
        } catch (IOException | RuntimeException e) {
            LOG.error("The quest landmarks can't be read", e);
            return Map.of();
        }
    }

    /** The Fiore layout when this world is that map: all its warp lodestones lie where they should. Null otherwise. */
    static @Nullable Layout fiore(MinecraftServer server) {
        var layout = layout(server, "fiore_v15");
        if (layout == null || layout.lodestones().isEmpty()) return null;
        var level = server.overworld();
        for (int[] p : layout.lodestones())
            if (!level.getBlockState(new BlockPos(p[0], p[1], p[2])).is(Blocks.LODESTONE)) return null;
        return layout;
    }

    private static @Nullable Layout layout(MinecraftServer server, String name) {
        try {
            return QuestSite.layout(QuestSite.json(server.getResourceManager(), name));
        } catch (IOException | RuntimeException e) {
            LOG.error("The quest world layout {} can't be read", name, e);
            return null;
        }
    }

    /** The landmarks as they stand on dry land, without the sea bed and beach they bring along elsewhere. */
    private static Map<String, Site> dry(MinecraftServer server) {
        try {
            return QuestSite.sites(QuestSite.json(server.getResourceManager(), "wild_sites"));
        } catch (IOException | RuntimeException e) {
            LOG.error("The landmarks for dry land can't be read", e);
            return Map.of();
        }
    }

    /** The towns that stand on wild ground in the outer provinces, joined by the {@link Railway}. */
    static final List<String> TOWNS = List.of("hosenka", "shirotsume", "onibus", "acalypha", "crocus", "malba", "clover", "margaret", "freesia", "balsam", "oak");

    /** Whether this world's sea has been turned into the mainland ({@link Mainland}), or is being turned into it. */
    static boolean mainland(MinecraftServer server) {
        return Data.get(server).mainland > 0;
    }

    private static boolean isSet(MinecraftServer server, String spot) {
        return QuestPlaces.of(server).get(spot) != null;
    }

    /** Spots nobody has set yet, of all that this class knows how to place. */
    static List<String> missing(MinecraftServer server) {
        var out = new ArrayList<String>();
        for (var s : sites(server).values()) out.addAll(s.spots());
        var layout = layout(server, "anywhere");
        if (layout != null) {
            out.addAll(layout.places().keySet());
            layout.people().keySet().forEach(p -> out.add(QuestPlaces.NPC + p));
        }
        out.addAll(QuestSite.REALM_SPOTS);
        out.removeIf(s -> isSet(server, s));
        return out;
    }

    // ---- the queue ----

    /** A piece of work done a little each tick. Returns true when finished. */
    interface Task {
        boolean step(long deadline);

        /** What it is doing, for the status command. */
        default String now() {
            return "setting people and places";
        }

        /** Lets go of anything held, when the server stops half way. */
        default void close() {}

        /** The server is stopping: see {@link Chunks#finish}. */
        default void finishLoading() {}
    }

    private static final ArrayDeque<Task> QUEUE = new ArrayDeque<>();
    private static @Nullable ServerPlayer by;
    private static final List<String> NOTES = new ArrayList<>();
    private static int total, set;

    public static boolean busy() {
        return !QUEUE.isEmpty();
    }

    /** True while anything this class set or built is still in the world. */
    public static boolean placedAny(MinecraftServer server) {
        var d = Data.get(server);
        return !d.stands.isEmpty() || !d.ours.isEmpty();
    }

    static void init() {
        TickEvent.SERVER_POST.register(QuestWorld::tick);
        dev.architectury.event.events.common.EntityEvent.LIVING_CHECK_SPAWN.register((e, level, x, y, z, type, spawner) ->
                blocksSpawn(e, level, x, y, z, type) ? dev.architectury.event.EventResult.interruptFalse()
                        : dev.architectury.event.EventResult.pass());
        LifecycleEvent.SERVER_STARTED.register(s -> {
            // the hub map knows only one biome; looking for its lodestones in another world would make land there
            var source = s.overworld().getChunkSource().getGenerator().getBiomeSource();
            hub = Data.get(s).mainland > 0 || source instanceof net.minecraft.world.level.biome.FixedBiomeSource && fiore(s) != null;
        });
        LifecycleEvent.SERVER_STOPPING.register(s -> {
            QUEUE.forEach(Task::finishLoading);
            reset();
        });
        LifecycleEvent.SERVER_STOPPED.register(s -> {
            reset();
            HubSigns.reset();
            hub = false;
        });
        Land.PROTECTED_CHUNKS.add((level, c) -> level.dimension() == Level.OVERWORLD && Data.get(level.getServer()).stands.values().stream()
                .anyMatch(s -> s.near(c.getMinBlockX(), c.getMinBlockZ(), c.getMaxBlockX(), c.getMaxBlockZ(), 0)) || WildLands.touches(level, c)
                || inFiore(level, c.getMiddleBlockPosition(0)));
    }

    static void reset() {
        QUEUE.forEach(Task::close);
        QUEUE.clear();
        NOTES.clear();
        GROUND.clear();
        LOOKED.clear();
        by = null;
    }

    private static void tick(MinecraftServer server) {
        if (hub) HubSigns.tick(server);
        if (server.getTickCount() % 200 == 0) down(server);
        if (server.getTickCount() == 100 && QUEUE.isEmpty() && Data.get(server).running) {
            LOG.info("Going on with the quest world setup");
            start(server, null);
        }
        work(server, System.nanoTime() + (server.getPlayerCount() == 0 ? 3 : 1) * BUDGET_NANOS);       // an empty server has time to spare
    }

    private static void work(MinecraftServer server, long deadline) {
        while (!QUEUE.isEmpty() && System.nanoTime() < deadline) {
            var task = QUEUE.peek();
            try {
                if (!task.step(deadline)) return;          // it is waiting for chunks, or out of time
            } catch (Stuck e) {
                note(e.getMessage());
                task.close();
            } catch (RuntimeException e) {
                LOG.error("Quest world setup: a step failed", e);
                note("a step failed, see the server log");
                task.close();
            }
            QUEUE.remove(task);
        }
    }

    /** A step that can't go on, with the reason in words for staff. */
    static final class Stuck extends RuntimeException {
        Stuck(String why) {
            super(why);
        }
    }

    private static void note(String text) {
        NOTES.add(text);
        tell(text);
    }

    static void tell(String text) {
        LOG.info("Quest world: {}", text);
        if (by != null && !by.hasDisconnected()) by.sendSystemMessage(Component.literal(text));
    }

    /** Puts steps right after the one at work now, in their order. */
    static void next(List<? extends Task> steps) {
        var now = QUEUE.poll();
        for (int i = steps.size() - 1; i >= 0; i--) QUEUE.addFirst(steps.get(i));
        if (now != null) QUEUE.addFirst(now);
    }

    /** Queues everything that is still missing. Returns how many spots that is. */
    static int start(MinecraftServer server, @Nullable ServerPlayer staff) {
        var data = Data.get(server);
        by = staff;
        NOTES.clear();
        set = 0;
        var fiore = fiore(server);
        var layout = fiore != null ? fiore : layout(server, "anywhere");
        if (layout == null) return 0;
        var sites = sites(server);
        // the royal city may have been built since its spots were guessed
        for (String s : QuestSite.REALM_SPOTS) {
            var old = data.ours.get(s);
            var now = realmSpot(server, s);
            if (old != null && now != null && old.dim == now.dim && !old.pos.closerThan(now.pos, 32)) forget(server, s);
        }
        total = missing(server).size();
        var shape = fiore == null ? null : Mainland.shape(server.getResourceManager());
        var ashore = shape == null ? Map.<String, Site>of() : dry(server);
        if (shape != null && data.mainland == 0 && !data.stands.isEmpty()) {
            tell("Landmarks already stand in the sea round the city, so the mainland can't go there. To get it, take them back with /fc quest setup undo all, then run /fc quest setup again.");
            shape = null;
        }
        if (shape != null && data.mainland <= shape.rows() + 1) QUEUE.add(new Raise(server.overworld(), shape));
        var renewed = new java.util.HashSet<String>();
        for (var e : data.stands.entrySet()) {                                      // built anew since: the old one goes, the new one takes its spot
            var site = sites.get(e.getKey());
            if (site == null || site.revision() <= e.getValue().revision || TOWNS.contains(site.name())) continue;
            boolean dry = standsDry(ashore.get(site.name()), site, e.getValue());
            QUEUE.add(new Undo(server.overworld(), site.name(), site.spots()));
            QUEUE.add(new Build(server.overworld(), dry ? ashore.get(site.name()) : site, null, e.getValue().at, fiore != null, dry));
            renewed.add(site.name());
        }
        for (var site : sites.values()) {
            boolean half = data.building.equals(site.name());
            if (TOWNS.contains(site.name())) {
                if (data.stands.containsKey(site.name())) continue;
                int[] on = layout(server, "fiore_v15").sites().get(site.name());
                var from = server.overworld().getSharedSpawnPos();
                var want = fiore != null ? new BlockPos(on[0], 0, on[1]) : new BlockPos(from.getX() + on[0] / 3, 0, from.getZ() + on[1] / 3);
                QUEUE.add(new Build(server.overworld(), site, half ? data.buildingAt : null, want, fiore != null, false).shaped(new Groundwork.Town(server.overworld(), site)));
                continue;
            }
            if (site.spots().isEmpty() && (fiore == null || !fiore.sites().containsKey(site.name()))) continue;   // a road leads nowhere on another map
            // spots this class set before the landmark existed don't count: they move there (the city's quest people to the Quest Village)
            if (!half && (data.stands.containsKey(site.name())
                    || !site.spots().isEmpty() && site.spots().stream().allMatch(s -> isSet(server, s) && !data.ours.containsKey(s)))) continue;
            int[] on = shape == null ? null : shape.land().get(site.name()), at = shape == null ? null : shape.sea().get(site.name());
            if (on != null && ashore.containsKey(site.name())) {
                QUEUE.add(new Build(server.overworld(), ashore.get(site.name()), half ? data.buildingAt : null, new BlockPos(on[0], on[2], on[1]), true, true));
                continue;
            }
            if (on != null) at = on;
            if (at == null) at = fiore == null ? null : fiore.sites().get(site.name());
            QUEUE.add(new Build(server.overworld(), site, half ? data.buildingAt : null, at == null ? null : new BlockPos(at[0], 0, at[1]), fiore != null, false));
        }
        if (fiore != null) QUEUE.add(new Railway.Survey(server.overworld()));
        // a landmark that stands but lost a person or a place gets it back
        for (var e : data.stands.entrySet()) {
            var site = sites.get(e.getKey());
            if (site == null || renewed.contains(e.getKey())) continue;
            if (standsDry(ashore.get(e.getKey()), site, e.getValue())) site = ashore.get(e.getKey());
            spotsOf(server.overworld(), site, e.getValue().at);
            bringOver(server.overworld(), site, e.getValue());
        }
        var spawn = server.overworld().getSharedSpawnPos();
        boolean hub = fiore != null;
        layout.places().forEach((id, p) -> QUEUE.add(hub
                ? new Loose(server.overworld(), id, new BlockPos(p[0], p[1], p[2]), p[3], 0, false)
                : new Loose(server.overworld(), id, spawn.offset(p[0], 0, p[1]), p[2], 0, true)));
        layout.people().forEach((id, p) -> QUEUE.add(hub
                ? new Loose(server.overworld(), QuestPlaces.NPC + id, new BlockPos(p[0], p[1], p[2]), 3, p[3], false)
                : new Loose(server.overworld(), QuestPlaces.NPC + id, spawn.offset(p[0], 0, p[1]), 3, p[2], true)));
        for (String s : QuestSite.REALM_SPOTS) {
            var spot = realmSpot(server, s);
            var level = spot == null ? null : server.getLevel(spot.dim);
            if (level == null) continue;
            QUEUE.add(new Loose(level, s, spot.pos, s.startsWith("edolas") ? 20 : 12, 180, true));
        }
        data.running = true;
        data.setDirty();
        if (data.lit < DarkPlaces.VERSION) {                                        // landmarks built from now on have their own
            if (fiore != null) light(server, new int[]{-CALM, server.overworld().getSeaLevel() - 40, -CALM, CALM, 250, CALM}, "the city");
            data.stands.forEach((name, stand) -> light(server, stand.box, TITLES.getOrDefault(name, name)));
            QUEUE.add(deadline -> {
                data.lit = DarkPlaces.VERSION;
                data.setDirty();
                return true;
            });
        }
        QUEUE.add(deadline -> {
            data.running = false;
            data.setDirty();
            GROUND.clear();
            int left = missing(server).size();
            tell("The quest world is ready: " + set + " people and places set, " + left + " still missing."
                    + (left == 0 ? "" : " Missing: " + String.join(", ", missing(server))));
            by = null;
            return true;
        });
        return total;
    }

    private static void light(MinecraftServer server, int[] box, String what) {
        QUEUE.add(new DarkPlaces(server.overworld(), box, what, false, n -> LOG.info("{} lights in dark places in {}", n, what)));
    }

    /** {@code /fc lights}: lights dark places somebody built round a staff member, or takes our lights away again. */
    static @Nullable String lights(ServerPlayer p, int r, boolean clear) {
        if (busy()) return "Already at work. /fc quest setup status shows how far it is.";
        var at = p.blockPosition();
        var level = p.serverLevel();
        QUEUE.add(new DarkPlaces(level, new int[]{at.getX() - r, Math.max(level.getMinBuildHeight(), at.getY() - r), at.getZ() - r, at.getX() + r, Math.min(level.getMaxBuildHeight() - 1, at.getY() + r), at.getZ() + r},
                "the places round you", clear, n -> p.sendSystemMessage(Component.literal(clear ? "Took away " + n + " invisible lights." : n == 0 ? "Nothing built here is too dark." : "Set " + n + " invisible lights. /fc lights clear " + r + " takes them away."))));
        return null;
    }

    /** Whether what stands is the landmark as it is on dry land. */
    private static boolean standsDry(@Nullable Site dry, @Nullable Site wet, Stand stand) {
        return dry != null && wet != null && off(dry, stand) <= off(wet, stand);              // a new drawing may be a little wider
    }

    private static int off(Site site, Stand stand) {
        return Math.abs(stand.box[3] - stand.box[0] + 1 - site.size()[0]) + Math.abs(stand.box[5] - stand.box[2] + 1 - site.size()[2]);
    }

    private static void spotsOf(ServerLevel level, Site site, BlockPos at) {
        site.places().forEach((id, p) -> QUEUE.add(new Loose(level, id, at.offset(p[0], p[1], p[2]), p[3], 0, false)));
        site.people().forEach((id, p) -> QUEUE.add(new Loose(level, QuestPlaces.NPC + id, at.offset(p[0], p[1], p[2]), 3, p[3], false)));
    }

    /** Sets a spot the way an earlier version's setup did, for tests: its chunk must be loaded. */
    public static void setAsBefore(ServerLevel level, String spot, BlockPos at) {
        put(level, spot, at, 14, 0);
    }

    /** Moves a landmark's people and places to it that this class set somewhere else earlier. Those staff set themselves stay. */
    private static void bringOver(ServerLevel level, Site site, Stand stand) {
        var ours = Data.get(level.getServer()).ours;
        for (String spot : site.spots()) {
            var old = ours.get(spot);
            var from = old == null ? null : level.getServer().getLevel(old.dim);
            if (from == null || from == level && stand.contains(old.pos)) continue;
            boolean person = spot.startsWith(QuestPlaces.NPC);
            int[] p = person ? site.people().get(spot.substring(QuestPlaces.NPC.length())) : site.places().get(spot);
            QUEUE.addFirst(new Loose(level, spot, stand.at.offset(p[0], p[1], p[2]), person ? 3 : p[3], person ? p[3] : 0, false));
            QUEUE.addFirst(new Take(from, spot, old.pos));
        }
    }

    private static final java.util.Set<String> LOOKED = new java.util.HashSet<>();

    /**
     * Earlier versions looked for the highest block, so people and places they had to find ground for can be on a roof.
     * Once somebody is near, each comes down to the ground beside it. Spots on a landmark's own plan and those staff set stay.
     */
    public static void down(MinecraftServer server) {
        if (busy()) return;
        for (var e : List.copyOf(Data.get(server).ours.entrySet())) {
            String spot = e.getKey();
            var pos = e.getValue().pos;
            var level = server.getLevel(e.getValue().dim);
            if (LOOKED.contains(spot) || level == null || level.dimension() == SpiritWorld.LEVEL || !level.isPositionEntityTicking(pos)
                    || !level.hasChunksAt(pos.offset(-24, 0, -24), pos.offset(24, 0, 24))) continue;
            LOOKED.add(spot);
            var place = QuestPlaces.of(server).get(spot);
            if (place == null || place.dimension() != e.getValue().dim || !place.pos().closerThan(pos, 3) || planned(server, level, spot)
                    || !com.arcaneguilds.world.Ground.building(level, pos)) continue;
            var ground = stand(level, pos, 24, true);
            if (ground == null || com.arcaneguilds.world.Ground.building(level, ground)) continue;
            LOG.info("{} stood on a building at {} and is now at {}", spot, pos.toShortString(), ground.toShortString());
            forget(server, spot);
            put(level, spot, ground, place.radius(), 180);
        }
    }

    /** Whether a spot stands where a landmark's or the hub map's plan has it, not where ground was found for it. */
    private static boolean planned(MinecraftServer server, ServerLevel level, String spot) {
        return level.dimension() == Level.OVERWORLD && (hub || sites(server).values().stream().anyMatch(s -> s.spots().contains(spot)));
    }

    // ---- one spot ----

    private static @Nullable Spot realmSpot(MinecraftServer server, String spot) {
        return switch (spot) {
            case "spirit_gate_plaza" -> new Spot(SpiritWorld.LEVEL, SpiritWorld.spot(server, "arrival").north(4));
            case "spirit_king_hall" -> new Spot(SpiritWorld.LEVEL, SpiritWorld.spot(server, "altar"));
            case "spirit_world_training_ground" -> new Spot(SpiritWorld.LEVEL, SpiritWorld.spot(server, "arrival").offset(5, 0, 3));
            case QuestPlaces.NPC + "spirit_world_herald" -> new Spot(SpiritWorld.LEVEL, SpiritWorld.spot(server, "arrival").offset(-4, 0, -4));
            case "edolas_royal_city" -> {
                var w = FactionWorld.get(server);
                yield new Spot(Edolas.LEVEL, w.cityMin == null || w.cityMax == null ? edolasBiome(server, Edolas.ROYAL_PLAINS)
                        : new BlockPos((w.cityMin.getX() + w.cityMax.getX()) / 2, 0, (w.cityMin.getZ() + w.cityMax.getZ()) / 2));
            }
            case "edolas_forest_hideout" -> {
                var hall = GuildHall.currentSite(server);
                yield new Spot(Edolas.LEVEL, hall == null ? edolasBiome(server, Edolas.HOLLOW_WOODS) : new BlockPos(hall.getX() - 12, 0, hall.getZ() - 12));
            }
            default -> null;
        };
    }

    /** The nearest such country to where the Anima Gate lets people out. */
    private static BlockPos edolasBiome(MinecraftServer server, ResourceKey<net.minecraft.world.level.biome.Biome> biome) {
        var edolas = server.getLevel(Edolas.LEVEL);
        if (edolas == null) return BlockPos.ZERO;
        var from = com.arcaneguilds.world.edolas.EdolasData.get(server).arrival(edolas);
        var found = edolas.findClosestBiome3d(b -> b.is(biome), from, 3000, 64, 64);
        return found == null ? from : found.getFirst();
    }

    /** Sets one place, or stands one person, once its chunks are in. {@code ground}: find the ground there first. */
    private static final class Loose implements Task {
        final ServerLevel level;
        final String spot;
        final int radius, yaw;
        final boolean ground;
        BlockPos want;
        Chunks chunks;
        boolean moved;

        Loose(ServerLevel level, String spot, BlockPos want, int radius, int yaw, boolean ground) {
            this.level = level;
            this.spot = spot;
            this.want = want;
            this.radius = radius;
            this.yaw = yaw;
            this.ground = ground;
            chunks = around();
        }

        private Chunks around() {
            int r = ground ? 24 : 2;
            return new Chunks(level, want.getX() - r, want.getZ() - r, want.getX() + r, want.getZ() + r);
        }

        @Override
        public boolean step(long deadline) {
            var server = level.getServer();
            if (isSet(server, spot)) {
                close();
                return true;
            }
            if (level.dimension() == SpiritWorld.LEVEL) SpiritWorld.ensurePlaza(level);
            if (!chunks.ready()) return false;
            BlockPos at = stand(level, want, ground ? 24 : 2, ground && level.dimension() != SpiritWorld.LEVEL);
            var shore = at == null && ground && !moved && level.dimension() == Level.OVERWORLD ? shore(level, want) : null;
            if (shore != null) {                                                    // the world spawn can be out at sea
                chunks.release();
                want = shore;
                chunks = around();
                moved = true;
                return false;
            }
            if (at == null) note("No room to stand for " + spot + " near " + want.toShortString() + ", so it isn't set.");
            else put(level, spot, at, radius, yaw);
            close();
            return true;
        }

        @Override
        public void close() {
            chunks.release();
        }

        @Override
        public void finishLoading() {
            chunks.finish();
        }
    }

    /** The nearest block to stand on round a spot: solid below, two free blocks, not water. Null when there is none. */
    static @Nullable BlockPos stand(ServerLevel level, BlockPos want, int radius, boolean surface) {
        BlockPos best = null;
        double least = Double.MAX_VALUE, leastRoof = Double.MAX_VALUE;
        boolean roof = true;
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) {
                double flat = dx * dx + dz * dz;
                if (flat > radius * radius || flat >= least) continue;
                if (surface) {
                    var p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, want.offset(dx, 0, dz));
                    if (level.dimension() == Edolas.LEVEL) {                          // the ground, not a sky island over it
                        p = p.atY(Math.min(p.getY(), Edolas.ISLAND_BAND_BOTTOM - 1));
                        while (p.getY() > level.getSeaLevel() && !standable(level, p)) p = p.below();
                    }
                    // on top of a building only when there is no ground anywhere near
                    if (p.getY() > level.getMinBuildHeight() + 1 && standable(level, p)) {
                        boolean top = com.arcaneguilds.world.Ground.building(level, p);
                        if (top && (best != null && !roof || flat >= leastRoof)) continue;
                        if (top) leastRoof = flat;
                        else {
                            least = flat;
                            roof = false;
                        }
                        best = p;
                    }
                    continue;
                }
                for (int dy : new int[]{0, 1, -1, 2, -2}) {
                    var p = want.offset(dx, dy, dz);
                    if (flat + dy * dy < least && standable(level, p)) {
                        best = p;
                        least = flat + dy * dy;
                    }
                }
            }
        return best;
    }

    public static boolean standable(ServerLevel level, BlockPos p) {
        var under = level.getBlockState(p.below());
        return !under.getCollisionShape(level, p.below()).isEmpty() && under.getFluidState().isEmpty() && free(level, p) && free(level, p.above());
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        var s = level.getBlockState(p);
        return s.getCollisionShape(level, p).isEmpty() && s.getFluidState().isEmpty();
    }

    private static void put(ServerLevel level, String spot, BlockPos at, int radius, int yaw) {
        var server = level.getServer();
        if (spot.startsWith(QuestPlaces.NPC)) {
            var npc = QuestCatalog.active().npcs().get(QuestPlaces.person(spot.substring(QuestPlaces.NPC.length())));
            var e = npc == null ? null : ModRegistry.QUEST_NPC.get().create(level);
            if (e == null) {
                note("The quest data has no " + spot);
                return;
            }
            e.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, yaw, 0);
            e.setYHeadRot(yaw);
            e.setYBodyRot(yaw);
            e.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.COMMAND, null);
            e.setPerson(npc);
            if (spot.contains(QuestPlaces.COPY)) e.setSpot(spot.substring(QuestPlaces.NPC.length()));
            level.addFreshEntity(e);
            QuestPlaces.of(server).noteNpc(e.spot(), level, at);
        } else QuestPlaces.of(server).set(spot, level.dimension(), at, radius);
        var data = Data.get(server);
        data.ours.put(spot, new Spot(level.dimension(), at));
        data.setDirty();
        set++;
    }

    /** Takes back one spot this class set, if it is still where it was put. Its chunk must be loaded for a person. */
    private static void forget(MinecraftServer server, String spot) {
        var data = Data.get(server);
        var ours = data.ours.remove(spot);
        data.setDirty();
        var now = QuestPlaces.of(server).get(spot);
        if (ours == null) return;
        var level = server.getLevel(ours.dim);
        if (level != null && spot.startsWith(QuestPlaces.NPC)) {
            String person = spot.substring(QuestPlaces.NPC.length());
            for (var e : level.getEntitiesOfClass(QuestNpc.class, new AABB(ours.pos).inflate(3), n -> n.spot().equals(person))) e.discard();
        }
        if (now != null && now.dimension() == ours.dim && now.pos().closerThan(ours.pos, 3)) QuestPlaces.of(server).remove(spot);
    }

    // ---- chunks ----

    private static final TicketType<ChunkPos> TICKET = TicketType.create("arcaneguilds_quest_world", Comparator.comparingLong(ChunkPos::toLong));

    /** Holds the chunks of an area loaded. They load in the background (forcing a chunk would stop the server for each). */
    static final class Chunks {
        final ServerLevel level;
        final List<ChunkPos> all = new ArrayList<>();
        int asked;

        Chunks(ServerLevel level, int x0, int z0, int x1, int z1) {
            this.level = level;
            for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
                for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) all.add(new ChunkPos(cx, cz));
        }

        boolean ready() {
            // a few at a time, so new land is made at a pace the server keeps up with
            int waiting = 0;
            for (int n = 0; n < asked; n++) if (!loaded(all.get(n))) waiting++;
            for (; asked < all.size() && waiting < 8; asked++, waiting++) {
                var c = all.get(asked);
                level.getChunkSource().addRegionTicket(TICKET, c, 1, c);
            }
            if (asked < all.size()) return false;
            for (var c : all)
                if (level.getChunkSource().getChunkNow(c.x, c.z) == null || !level.areEntitiesLoaded(c.toLong())) return false;
            return true;
        }

        private boolean loaded(ChunkPos c) {
            return level.getChunkSource().getChunkNow(c.x, c.z) != null;
        }

        /** Waits for the chunks being made right now. A server that stops with new land half made never finishes stopping. */
        void finish() {
            for (int n = 0; n < asked; n++) {
                var c = all.get(n);
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.getChunk(c.x + x, c.z + z);
            }
        }

        /** Has the light worked out afresh when these load next: so many blocks at once can outrun the light, and then it would be saved unfinished. */
        void relight() {
            for (var c : all) {
                var chunk = level.getChunkSource().getChunkNow(c.x, c.z);
                if (chunk == null) continue;
                chunk.setLightCorrect(false);
                chunk.setUnsaved(true);
            }
        }

        void release() {
            while (asked > 0) {
                var c = all.get(--asked);
                level.getChunkSource().removeRegionTicket(TICKET, c, 1, c);
            }
        }
    }

    /** The nearest dry land by what the world generator says, up to 1,000 blocks away. */
    private static @Nullable BlockPos shore(ServerLevel level, BlockPos from) {
        for (int r = 1; r <= 32; r++)
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z += Math.abs(x) == r ? 1 : 2 * r) {
                    int bx = (from.getX() >> 5) + x << 1, bz = (from.getZ() >> 5) + z << 1;
                    int[] y = GROUND.computeIfAbsent(ChunkPos.asLong(bx, bz), k -> look(level, bx << 4, bz << 4));
                    if (y[0] == y[1] && y[0] > level.getSeaLevel()) return new BlockPos(bx << 4, y[0], bz << 4);
                }
        return null;
    }

    /** Raises the mainland one row of chunks after another, and plants each row once the next one is up. */
    private static final class Raise implements Task {
        final ServerLevel level;
        final Mainland.Shape shape;
        final ArrayDeque<Chunks> held = new ArrayDeque<>();
        int i;
        boolean planting;

        Raise(ServerLevel level, Mainland.Shape shape) {
            this.level = level;
            this.shape = shape;
        }

        /** Holds a row of chunks. The first is row 1. */
        private Chunks row(int n) {
            int z = -shape.half() + (n - 1) * 16;
            return new Chunks(level, -shape.half(), z, shape.half() - 1, z);
        }

        @Override
        public boolean step(long deadline) {
            var data = Data.get(level.getServer());
            if (data.mainland == 0) {
                data.mainland = 1;
                data.setDirty();
                tell("Raising the mainland round the city.");
            }
            int n = data.mainland;
            if (held.isEmpty()) for (int back = Math.max(1, n - 2); back <= n && back <= shape.rows(); back++) held.add(row(back));      // after a restart too
            for (var c : held) if (!c.ready()) return false;
            var land = LandData.get(level.getServer());
            while (true) {
                List<ChunkPos> row = planting ? row(n - 1).all : n <= shape.rows() ? held.getLast().all : List.<ChunkPos>of();
                for (; i < row.size(); i++) {
                    if (System.nanoTime() > deadline) return false;
                    var c = row.get(i);
                    var chunk = level.getChunkSource().getChunkNow(c.x, c.z);
                    if (chunk == null) return false;
                    if (land.owner(com.arcaneguilds.land.LandRules.key(c.x, c.z)) != null) continue;
                    if (!planting) Mainland.fill(level, chunk, shape);
                    else {
                        if (i > 0 && i < row.size() - 1) Mainland.plant(level, chunk, shape);
                        Mainland.show(level, chunk);
                    }
                }
                i = 0;
                planting = !planting && n > 1;
                if (planting) continue;
                if (held.size() > 2 || n > shape.rows()) held.removeFirst().release();
                data.mainland = n + 1;
                data.setDirty();
                if (n > shape.rows()) {
                    close();
                    tell("The mainland is up. Next: its landmarks.");
                    return true;
                }
                if (n % 40 == 0) tell("The mainland is " + n * 100 / shape.rows() + "% up.");
                if (n < shape.rows()) held.add(row(n + 1));
                return false;
            }
        }

        @Override
        public String now() {
            return "raising the mainland, " + Data.get(level.getServer()).mainland * 100 / (shape.rows() + 1) + "% done";
        }

        @Override
        public void close() {
            held.forEach(Chunks::release);
            held.clear();
        }

        @Override
        public void finishLoading() {
            held.forEach(Chunks::finish);
        }
    }

    // ---- building a landmark ----

    /** The generated surface and sea bed by chunk corner, kept while a setup runs: asking needs no chunks but takes time. */
    private static final Map<Long, int[]> GROUND = new ConcurrentHashMap<>();

    static int[] look(ServerLevel level, int x, int z) {
        if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, 0, z))) return new int[]{level.getMinBuildHeight(), Integer.MAX_VALUE};
        var source = level.getChunkSource();
        return new int[]{source.getGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, source.randomState()),
                source.getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, source.randomState())};
    }

    /** Finds its spot, keeps a copy of the ground, builds, joins up fences and walls, then sets its people and places. */
    static final class Build implements Task {
        final ServerLevel level;
        final Site site;
        final boolean fiore, dry;
        final @Nullable BlockPos resume, first;
        @Nullable Groundwork work;
        @Nullable States blocks;
        @Nullable Chunks chunks;
        @Nullable BlockPos at;
        int tries, ring, turn, i, phase;
        int[] before;
        final List<BlockState> beforePalette = new ArrayList<>();
        final Map<BlockState, Integer> beforeIds = new HashMap<>();
        int built;
        boolean searched;
        @Nullable CompletableFuture<Boolean> saving;
        @Nullable CompletableFuture<List<BlockPos>> looking;
        final List<BlockPos> batch = new ArrayList<>(), likely = new ArrayList<>();
        @Nullable Layout hub;
        Map<String, Site> every = Map.of();

        Build(ServerLevel level, Site site, @Nullable BlockPos resume, @Nullable BlockPos first, boolean fiore, boolean dry) {
            this.level = level;
            this.site = site;
            this.resume = resume;
            this.first = first;
            this.fiore = fiore;
            this.dry = dry;
        }

        /** Has the blocks worked out from the ground that is really there, once its chunks are in. */
        Build shaped(Groundwork work) {
            this.work = work;
            return this;
        }

        /** Its box round the middle, with the ground worked on round it. */
        private int[] box() {
            if (work == null) return site.box();
            if (phase > 1 && blocks != null) return blocks.box();
            int[] b = site.box().clone();
            for (int k : new int[]{0, 2}) b[k] -= work.margin();
            for (int k : new int[]{3, 5}) b[k] += work.margin();
            return b;
        }

        @Override
        public boolean step(long deadline) {
            if (phase == 0 && resume == null && Data.get(level.getServer()).stands.containsKey(site.name())) return true;      // the old one couldn't be taken away
            if (work != null && resume != null && blocks == null) {
                blocks = Groundwork.reload(level, site.name());
                if (blocks == null) throw new Stuck("The plan of " + site.title() + " is lost, so it stays half built. Take it back with /fc quest setup undo " + site.name());
            }
            if (work == null && blocks == null) {
                blocks = States.read(level, dry ? "wild/" + site.name() : site.name());
                if (blocks == null) throw new Stuck("The blocks of " + site.title() + " are missing or broken, so it isn't built.");
            }
            while (System.nanoTime() < deadline) {
                switch (phase) {
                    case 0 -> {                                                     // the next spot to try
                        if (work != null && work.once() && tries >= 1 && resume == null) {
                            close();
                            return true;                                            // it lies there or nowhere
                        }
                        at = resume != null ? resume : next(deadline);
                        if (at == null && tries <= TRIES && !searched) return false;      // goes on next tick
                        if (at == null) throw new Stuck("No open sea or flat ground found for " + site.title() + ". Stand where it should go and use /fc quest setup site " + site.name());
                        if (chunks != null) chunks.release();
                        int[] b = resume != null && blocks != null ? work == null ? site.box() : blocks.box() : box();
                        chunks = new Chunks(level, at.getX() + b[0], at.getZ() + b[2], at.getX() + b[3], at.getZ() + b[5]);
                        phase = 1;
                    }
                    case 1 -> {
                        if (!chunks.ready()) return false;
                        i = built = 0;
                        if (resume != null) {
                            phase = 4;
                            break;
                        }
                        at = work != null ? work.settle(at) : level(at, first != null && tries == 1);
                        phase = at == null || taken(at) ? 0 : 2;
                        if (work != null && phase == 2) blocks = work.shape(at);
                        if (phase == 0) continue;
                        before = new int[blocks.cells.length];
                        beforePalette.clear();
                        beforeIds.clear();
                    }
                    case 2 -> {                                                     // is it plain terrain? copy it on the way
                        boolean wild = work != null && hub();                       // nobody has been there, so whatever stands there grew
                        var p = new BlockPos.MutableBlockPos();
                        for (int stop = Math.min(i + 4096, before.length); i < stop; i++) {
                            if (blocks.state(i) == null) continue;
                            var s = level.getBlockState(blocks.pos(p, at, i));
                            if (sunken(level, p, s)) continue;                       // stays, untouched
                            if (!wild && !natural(s) && !(fiore && (Mainland.earth(level, p, s) || Mainland.grown(level, p, s))) && !yard(site.name(), p) && ++built > BUILT) {
                                if (first != null && tries == 1 && (work == null || !work.once())) tell("Something is built where " + site.title() + " should go (" + BuiltInRegistries.BLOCK.getKey(s.getBlock()) + " at " + p.toShortString() + "), so it moves a little.");
                                LOG.debug("{}, try {}: something is built there, {} at {}", site.name(), tries, s, p);
                                phase = 0;
                                break;
                            }
                            before[i] = beforeIds.computeIfAbsent(s, k -> {
                                beforePalette.add(k);
                                return beforePalette.size();
                            });
                        }
                        if (phase == 2 && i >= before.length) phase = 3;
                    }
                    case 3 -> {
                        if (saving == null) {                                       // writing it takes a moment, so not on the server's own thread
                            var server = level.getServer();
                            var spot = at;
                            var cells = before;
                            var palette = List.copyOf(beforePalette);
                            var shape = blocks;
                            boolean plan = work != null;
                            saving = CompletableFuture.supplyAsync(() -> saveCopy(server, site.name(), spot, shape, cells, palette)
                                    && (!plan || Groundwork.save(server, site.name(), shape)), Util.ioPool());
                        }
                        if (!saving.isDone()) return false;
                        if (!saving.join())
                            throw new Stuck("The ground under " + site.title() + " couldn't be saved for undo, so it isn't built.");
                        var data = Data.get(level.getServer());
                        data.building = site.name();
                        data.buildingAt = at;
                        data.setDirty();
                        i = 0;
                        phase = 4;
                    }
                    case 4 -> {
                        var p = new BlockPos.MutableBlockPos();
                        for (int stop = Math.min(i + 512, blocks.cells.length); i < stop; i++) {
                            var s = blocks.state(i);
                            if (s == null) continue;
                            var was = level.getBlockState(blocks.pos(p, at, i));
                            if (was != s && !sunken(level, p, was)) level.setBlock(p, s, PLACE_FLAGS);
                        }
                        if (i >= blocks.cells.length) {
                            i = 0;
                            phase = 5;
                        }
                    }
                    case 5 -> {                                                     // fences, panes, walls and stair corners
                        var p = new BlockPos.MutableBlockPos();
                        for (int stop = Math.min(i + 4096, blocks.cells.length); i < stop; i++) {
                            var s = blocks.state(i);
                            if (s == null || !(s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof StairBlock)) continue;
                            if (level.getBlockState(blocks.pos(p, at, i)).getBlock() != s.getBlock()) continue;
                            var joined = Block.updateFromNeighbourShapes(s, level, p);
                            if (joined != s && !joined.isAir()) level.setBlock(p, joined, PLACE_FLAGS);
                        }
                        if (i >= blocks.cells.length) phase = 6;
                    }
                    default -> {
                        var data = Data.get(level.getServer());
                        int[] b = work == null ? site.box() : blocks.box();
                        var stand = new Stand(at, new int[]{at.getX() + b[0], at.getY() + b[1], at.getZ() + b[2],
                                at.getX() + b[3], at.getY() + b[4], at.getZ() + b[5]}, site.revision());
                        data.stands.put(site.name(), stand);
                        if (QuestWorld.hub && site.name().equals(COUNCIL_HALL)) signpost(level, "Training", "Magic Council");
                        data.building = "";
                        data.setDirty();
                        site.places().forEach((id, q) -> {
                            if (!isSet(level.getServer(), id)) put(level, id, at.offset(q[0], q[1], q[2]), q[3], 0);
                        });
                        site.people().forEach((id, q) -> {
                            if (!isSet(level.getServer(), QuestPlaces.NPC + id)) put(level, QuestPlaces.NPC + id, at.offset(q[0], q[1], q[2]), 3, q[3]);
                        });
                        bringOver(level, site, stand);
                        chunks.relight();
                        close();
                        if (work != null) Groundwork.forget(level.getServer(), site.name());
                        if (work == null || !work.once()) tell("Built: " + site.title() + " at " + at.toShortString());
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public String now() {
            return (phase == 0 || phase == 1 && resume == null ? "looking for a spot for " : "building ") + site.title()
                    + (at == null ? "" : " at " + at.getX() + ", " + at.getZ()) + (tries > 1 ? " (try " + tries + ")" : "");
        }

        @Override
        public void close() {
            if (chunks != null) chunks.release();
        }

        @Override
        public void finishLoading() {
            if (chunks != null) chunks.finish();
        }

        /** The next middle to try: the layout's own first, then rings round it (or round the world spawn). */
        private @Nullable BlockPos next(long deadline) {
            if (first != null && tries == 0) {
                tries++;
                return first;
            }
            if (site.name().equals(COUNCIL_HALL))
                throw new Stuck("Something new is built round the old training yard near the city's plaza, so " + site.title() + " isn't built.");
            if (tries >= TRIES) {
                tries++;
                return null;
            }
            var spawn = level.getSharedSpawnPos();
            var middle = first != null ? first : spawn;
            int from = first != null ? 40 : SEARCH_FROM, step = first != null ? 40 : SEARCH_STEP;
            if (fiore) {
                var p = ring(middle, from, step, SEARCH_RINGS, deadline);
                if (p != null) tries++;
                return p;
            }
            // open sea first, out to the last ring, then flat ground; the world generator is asked in the background
            while (true) {
                if (!likely.isEmpty()) {
                    var p = likely.removeFirst();
                    if (taken(p)) continue;
                    tries++;
                    return p;
                }
                if (looking != null) {
                    if (!looking.isDone()) return null;
                    likely.addAll(looking.join());
                    looking = null;
                    continue;
                }
                boolean sea = ring < SEARCH_RINGS;
                while (batch.size() < 48 && (ring < SEARCH_RINGS) == sea) {
                    var p = ring(middle, from, step, SEARCH_RINGS * 2, deadline);
                    if (p == null) break;
                    batch.add(p);
                }
                if (!searched && batch.size() < 48 && (ring < SEARCH_RINGS) == sea) return null;        // goes on next tick
                if (batch.isEmpty()) {
                    if (searched) return null;
                    continue;
                }
                var all = List.copyOf(batch);
                batch.clear();
                searched = false;
                looking = CompletableFuture.supplyAsync(() -> all.parallelStream().filter(p -> likely(p, sea)).toList(), Util.backgroundExecutor());
            }
        }

        /** The next middle on the rings that nothing else has taken. Null: out of time, or (searched) none left. */
        private @Nullable BlockPos ring(BlockPos middle, int from, int step, int rings, long deadline) {
            for (; ring < rings; ring++, turn = 0) {
                int r = from + ring % SEARCH_RINGS * step, n = Math.max(8, (int) (r * 2 * Math.PI / step));
                while (turn < n) {
                    if (System.nanoTime() > deadline) return null;
                    double a = turn++ * 2 * Math.PI / n;
                    var p = new BlockPos(middle.getX() + (int) Math.round(r * Math.cos(a)), 0, middle.getZ() + (int) Math.round(r * Math.sin(a)));
                    if (!taken(p)) return p;
                }
            }
            searched = true;
            return null;
        }

        /** Whether this should be open water ({@code sea}) or fairly flat ground, by what the world generator says. */
        private boolean likely(BlockPos p, boolean sea) {
            int[] b = site.box();
            int wet = 0, n = 0, surface = level.getSeaLevel();
            var heights = new ArrayList<Integer>();
            for (int step : new int[]{4, 1})                                        // a coarse look first rules most spots out
                for (int x = p.getX() + b[0] >> 4; x <= p.getX() + b[3] >> 4; x += step)
                    for (int z = p.getZ() + b[2] >> 4; z <= p.getZ() + b[5] >> 4; z += step) {
                        int[] y = GROUND.computeIfAbsent(ChunkPos.asLong(x, z), k -> look(level, ChunkPos.getX(k) << 4, ChunkPos.getZ(k) << 4));
                        if (sea ? y[1] > surface - 4 || y[0] > surface : y[0] <= level.getMinBuildHeight() + 1) return false;
                        if (step > 1) continue;
                        n++;
                        if (y[0] != y[1]) wet++;
                        heights.add(y[0]);
                    }
            if (sea) return wet > n * .97;
            heights.sort(null);
            return heights.get(n * 19 / 20) - heights.get(n / 20) <= RELIEF - 2;
        }

        /** Another landmark, a guild's land, a zone or the world spawn is there. */
        private boolean taken(BlockPos p) {
            int[] b = box();
            int x0 = p.getX() + b[0], z0 = p.getZ() + b[2], x1 = p.getX() + b[3], z1 = p.getZ() + b[5];
            var server = level.getServer();
            if (work != null) {
                if (hub() && WildLands.OldLand.of(server).any(x0, z0, x1, z1)) return true;      // whoever explored it finds it as it was
                if (work.once()) return claimed(x0, z0, x1, z1);
            }
            if (site.name().equals(COUNCIL_HALL)) return false;                      // staff's own zones cover the city it belongs in
            int gap = first != null && tries == 1 ? -12 : GAP;                      // the hub's railway and bridges meet end to end
            for (var s : Data.get(server).stands.values()) if (s.near(x0, z0, x1, z1, gap)) return true;
            if (fiore) {
                if (tries > 1 && hub == null) {
                    hub = layout(server, "fiore_v15");
                    every = sites(server);
                }
                var layout = hub;
                if (tries > 1 && layout != null) for (var e : layout.sites().entrySet()) {   // leave the others' spots free
                    var other = every.get(e.getKey());
                    if (other == null || other.name().equals(site.name()) || Data.get(server).stands.containsKey(other.name())) continue;
                    int[] o = other.box(), c = e.getValue();
                    if (x0 <= c[0] + o[3] && x1 >= c[0] + o[0] && z0 <= c[1] + o[5] && z1 >= c[1] + o[2]) return true;
                }
            }
            return claimed(x0, z0, x1, z1);
        }

        private boolean claimed(int x0, int z0, int x1, int z1) {
            String dim = level.dimension().location().toString();
            var land = LandData.get(level.getServer());
            for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
                for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                    if (land.owner(com.arcaneguilds.land.LandRules.key(cx, cz)) != null) return true;
                    for (var z : land.zones()) if (z.box().touchesChunk(dim, cx, cz, 0)) return true;
                    if (com.arcaneguilds.world.bank.SkyBank.touchesChunk(level, new ChunkPos(cx, cz))) return true;
                }
            return false;
        }

        /** Sets the middle's y from the ground really there: the sea's surface, or level ground. Null when it is neither. */
        private @Nullable BlockPos level(BlockPos p, boolean picked) {
            if (dry && picked) return p;                                            // the mainland was levelled for it
            int[] b = site.box();
            int wet = 0, n = 0;
            var heights = new ArrayList<Integer>();
            for (int x = p.getX() + b[0]; x <= p.getX() + b[3]; x += 6)
                for (int z = p.getZ() + b[2]; z <= p.getZ() + b[5]; z += 6) {
                    int y = ground(level, x, z);
                    n++;
                    if (y == level.getSeaLevel() - 1 && !level.getFluidState(new BlockPos(x, y, z)).isEmpty()) wet++;
                    heights.add(y);
                }
            if (dry && wet > n * .1) return null;
            if (picked && fiore || wet >= n * (picked ? .5 : .97)) return p.atY(level.getSeaLevel() - 1);
            heights.sort(null);
            // a pond, a beach, a gully or a lone boulder doesn't matter: the landmark brings its own ground
            int low = heights.get(n / 20), high = heights.get(n * 19 / 20);
            if (!picked && high - low > RELIEF) {
                LOG.debug("{}, try {} at {}, {}: ground from {} to {}, {} of {} under water", site.name(), tries, p.getX(), p.getZ(), low, high, wet, n);
                return null;
            }
            return p.atY(wet > n * .1 ? level.getSeaLevel() - 1 : heights.get(n / 2));
        }
    }

    /** The top of the ground or the water: under trees, plants and snow. */
    static int ground(ServerLevel level, int x, int z) {
        var p = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        for (var s = level.getBlockState(p); p.getY() > level.getMinBuildHeight() && s.getFluidState().isEmpty()
                && (s.isAir() || s.canBeReplaced() || s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES)); s = level.getBlockState(p)) p.move(0, -1, 0);
        return p.getY();
    }

    /** Part of a wreck, a ruin or a mine under the sea or the ground. Landmarks leave those as they are and build round them. */
    private static boolean sunken(ServerLevel level, BlockPos p, BlockState s) {
        return p.getY() < level.getSeaLevel() - 5 && !natural(s) && level.structureManager().hasAnyStructureAt(p);
    }

    /** Terrain and what grows on it. Anything else was put there by a player or a structure. */
    public static boolean natural(BlockState s) {
        if (s.isAir() || s.canBeReplaced() || s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) return true;
        if (s.hasBlockEntity()) return false;
        if (s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.TERRACOTTA)
                || s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.ICE) || s.is(BlockTags.SNOW)
                || s.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) || s.is(BlockTags.CORALS) || s.is(BlockTags.CORAL_BLOCKS) || s.is(BlockTags.WALL_CORALS)
                || s.is(BlockTags.SAPLINGS) || s.is(BlockTags.OVERWORLD_NATURAL_LOGS)) return true;
        if (BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().endsWith("_ore")) return true;            // other mods' ores too
        return NATURAL.contains(s.getBlock()) || s.getBlock() instanceof net.minecraft.world.level.block.BushBlock
                || s.getBlock() instanceof net.minecraft.world.level.block.GrowingPlantBlock
                || s.getBlock() instanceof net.minecraft.world.level.block.AmethystBlock;
    }

    private static final java.util.Set<Block> NATURAL = java.util.Set.of(Blocks.CLAY, Blocks.BEDROCK,
            Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.OBSIDIAN,
            Blocks.MAGMA_BLOCK, Blocks.SUGAR_CANE, Blocks.CACTUS,
            Blocks.PUMPKIN, Blocks.MELON, Blocks.BAMBOO,
            Blocks.DRIPSTONE_BLOCK, Blocks.POINTED_DRIPSTONE, Blocks.SMOOTH_BASALT,
            Blocks.SEA_PICKLE, Blocks.BROWN_MUSHROOM_BLOCK, Blocks.RED_MUSHROOM_BLOCK,
            Blocks.MUSHROOM_STEM);

    /** A site's blocks as block states. */
    static final class States {
        final int[] size, origin;
        final BlockState[] palette;
        final byte[] cells;

        States(int[] size, int[] origin, BlockState[] palette, byte[] cells) {
            this.size = size;
            this.origin = origin;
            this.palette = palette;
            this.cells = cells;
        }

        int[] box() {
            return new int[]{origin[0], origin[1], origin[2], origin[0] + size[0] - 1, origin[1] + size[1] - 1, origin[2] + size[2] - 1};
        }

        private States(QuestSite.Blocks raw, BlockState[] palette) {
            size = raw.size();
            origin = raw.origin();
            cells = raw.cells();
            this.palette = palette;
        }

        static @Nullable States read(ServerLevel level, String name) {
            try {
                var raw = QuestSite.blocks(level.getServer().getResourceManager(), name);
                var palette = new BlockState[Math.max(256, raw.palette().size())];
                for (int i = 1; i < raw.palette().size(); i++)
                    palette[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), QuestSite.known(raw.palette().get(i)), false).blockState();
                return new States(raw, palette);
            } catch (IOException | CommandSyntaxException | RuntimeException e) {
                LOG.error("Quest site {} can't be read", name, e);
                return null;
            }
        }

        @Nullable BlockState state(int i) {
            return palette[cells[i] & 255];
        }

        BlockPos pos(BlockPos.MutableBlockPos p, BlockPos at, int i) {
            int x = i % size[0], z = i / size[0] % size[2], y = i / (size[0] * size[2]);
            return p.set(at.getX() + origin[0] + x, at.getY() + origin[1] + y, at.getZ() + origin[2] + z);
        }
    }

    // ---- undo ----

    static Path copyFile(MinecraftServer server, String site) {
        return server.getWorldPath(LevelResource.ROOT).resolve("arcaneguilds_quest_sites").resolve(site + ".nbt");
    }

    private static boolean saveCopy(MinecraftServer server, String site, BlockPos at, States blocks, int[] before, List<BlockState> palette) {
        var tag = new CompoundTag();
        tag.putLong("at", at.asLong());
        tag.putIntArray("size", blocks.size);
        tag.putIntArray("origin", blocks.origin);
        var states = new ListTag();
        for (var s : palette) states.add(NbtUtils.writeBlockState(s));
        tag.put("palette", states);
        tag.putIntArray("blocks", before);
        try {
            var file = copyFile(server, site);
            Files.createDirectories(file.getParent());
            NbtIo.writeCompressed(tag, file);
            return true;
        } catch (IOException e) {
            LOG.error("Can't save the ground under {}", site, e);
            return false;
        }
    }

    /** Puts the ground back where a landmark stood and takes its people and places away. */
    private static final class Undo implements Task {
        final ServerLevel level;
        final String name;
        final List<String> spots;
        @Nullable Chunks chunks;
        CompoundTag copy;
        BlockState[] palette;
        int[] cells, size, origin;
        BlockPos at;
        int i;
        boolean emptied;

        Undo(ServerLevel level, String name, List<String> spots) {
            this.level = level;
            this.name = name;
            this.spots = spots;
        }

        @Override
        public boolean step(long deadline) {
            var data = Data.get(level.getServer());
            if (copy == null) {
                try {
                    copy = NbtIo.readCompressed(copyFile(level.getServer(), name), NbtAccounter.unlimitedHeap());
                } catch (IOException e) {
                    throw new Stuck("The saved ground under " + name + " can't be read, so it stays.");
                }
                at = BlockPos.of(copy.getLong("at"));
                size = copy.getIntArray("size");
                origin = copy.getIntArray("origin");
                cells = copy.getIntArray("blocks");
                var states = copy.getList("palette", Tag.TAG_COMPOUND);
                palette = new BlockState[states.size() + 1];
                for (int k = 0; k < states.size(); k++) palette[k + 1] = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), states.getCompound(k));
                i = cells.length - 1;
                chunks = new Chunks(level, at.getX() + origin[0], at.getZ() + origin[2], at.getX() + origin[0] + size[0] - 1, at.getZ() + origin[2] + size[2] - 1);
            }
            if (!chunks.ready()) return false;
            if (!emptied) {                                                             // people first, or they fall with the ground and are lost
                for (String s : spots) forget(level.getServer(), s);
                emptied = true;
            }
            var p = new BlockPos.MutableBlockPos();
            for (; i >= 0; i--) {                                                       // from the top, so nothing falls
                if ((i & 255) == 0 && System.nanoTime() > deadline) return false;
                if (cells[i] == 0) continue;
                int x = i % size[0], z = i / size[0] % size[2], y = i / (size[0] * size[2]);
                p.set(at.getX() + origin[0] + x, at.getY() + origin[1] + y, at.getZ() + origin[2] + z);
                if (level.getBlockState(p) != palette[cells[i]]) level.setBlock(p, palette[cells[i]], PLACE_FLAGS);
            }
            data.stands.remove(name);
            if (QuestWorld.hub && name.equals(COUNCIL_HALL)) signpost(level, "Magic Council", "Training");
            if (data.building.equals(name)) data.building = "";
            data.setDirty();
            chunks.relight();
            close();
            if (!name.startsWith(Railway.PIECE)) tell("Taken away: " + name);
            return true;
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

    /** Takes back a spot outside the landmarks. */
    private static final class Take implements Task {
        final ServerLevel level;
        final String spot;
        final Chunks chunks;

        Take(ServerLevel level, String spot, BlockPos at) {
            this.level = level;
            this.spot = spot;
            chunks = new Chunks(level, at.getX(), at.getZ(), at.getX(), at.getZ());
        }

        @Override
        public boolean step(long deadline) {
            if (!chunks.ready()) return false;
            forget(level.getServer(), spot);
            close();
            return true;
        }

        @Override
        public void close() {
            chunks.release();
        }

        @Override
        public void finishLoading() {
            chunks.finish();
        }
    }

    /** Undoes one landmark, or everything with {@code all}. Returns how many things will go. */
    static int undo(MinecraftServer server, String name, @Nullable ServerPlayer staff) {
        var data = Data.get(server);
        by = staff;
        var sites = sites(server);
        boolean all = name.equals("all");
        int n = 0;
        var inSites = new java.util.HashSet<String>();
        var standing = new ArrayList<>(data.stands.keySet());
        if (!data.building.isEmpty() && !standing.contains(data.building)) standing.add(data.building);
        // the track lies on the ground round the towns, so it goes first, the piece laid last before the others
        boolean track = all || name.equals("railway") || TOWNS.contains(name) && standing.contains(name);
        standing.sort(Comparator.comparing((String s) -> !s.startsWith(Railway.PIECE)).thenComparing(s -> s.startsWith(Railway.PIECE) ? -Railway.number(s) : 0));
        if (track) Railway.close(server);
        for (String s : standing) {
            if (!all && !s.equals(name) && !(track && s.startsWith(Railway.PIECE))) continue;
            var spots = sites.containsKey(s) ? sites.get(s).spots() : List.<String>of();
            inSites.addAll(spots);
            QUEUE.add(new Undo(server.overworld(), s, spots));
            n++;
        }
        if (all) {
            for (var e : data.ours.entrySet()) {
                var level = server.getLevel(e.getValue().dim);
                if (inSites.contains(e.getKey()) || level == null) continue;
                QUEUE.add(new Take(level, e.getKey(), e.getValue().pos));
                n++;
            }
            data.running = false;
            data.setDirty();
        }
        if (n > 0) QUEUE.add(deadline -> {
            tell("Undo finished.");
            by = null;
            return true;
        });
        return n;
    }

    // ---- protection ----

    /** Quest landmarks keep their blocks: every player needs them. Fighting and mobs are as anywhere else. */
    public static boolean protects(LevelAccessor level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl) || sl.dimension() != Level.OVERWORLD) return false;
        for (var s : Data.get(sl.getServer()).stands.values()) if (s.contains(pos)) return true;
        return WildLands.standing(sl, pos) != null || inFiore(sl, pos) && Land.claimOwner(sl, pos) == null;
    }

    /** True while this server runs the Fiore hub map. */
    private static volatile boolean hub;

    static boolean hub() {
        return hub;
    }

    /** Whether this server runs the Fiore map with its city. */
    public static boolean fiore() {
        return hub;
    }

    /** For tests: has this world count as the hub map until it stops, or not. */
    public static void hub(boolean on) {
        hub = on;
    }

    /** Whether a spot lies in Fiore, the hub map's own country (the city, the mainland, the islands and the outer provinces), and Fiore is locked: players walk, fight and quest there but change nothing. */
    public static boolean inFiore(ServerLevel level, BlockPos pos) {
        return inFiore(level, pos, 0);
    }

    /** Past this many blocks from the middle, east-west or north-south, nothing is Fiore any more. */
    public static final int FIORE_EDGE = Provinces.OUTER + 50;

    /** With a margin of some blocks round it. */
    public static boolean inFiore(ServerLevel level, BlockPos pos, int margin) {
        if (level.dimension() != Level.OVERWORLD || Math.abs(pos.getX()) > FIORE_EDGE || Math.abs(pos.getZ()) > FIORE_EDGE) return false;
        int lock = Data.get(level.getServer()).lock;
        if (lock == 2 || lock == 0 && !hub) return false;
        return Math.hypot(pos.getX(), pos.getZ()) < WildLands.WILDS + margin || Mainland.height(level.getServer(), pos.getX(), pos.getZ()) > 0
                || WildLands.province(level, pos, margin);
    }

    /** How far round the middle of the hub map's city nothing may start a fight. */
    private static final int CALM = 330;

    /**
     * Whether a spot has to stay free of fights that come by themselves: the hub map's city and the land round it, and
     * the Training Grounds and the Quest Village, where new mages go first (Evan, Dec 24 2026).
     */
    public static boolean calm(ServerLevel level, BlockPos pos) {
        if (!hub || level.dimension() != Level.OVERWORLD) return false;
        if (Math.hypot(pos.getX(), pos.getZ()) < CALM) return true;
        return starter(level, pos);
    }

    /** At the Quest Village or the Training Grounds, or within 60 blocks of them: no monsters spawn there by themselves. */
    public static boolean starter(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) return false;
        var stands = Data.get(level.getServer()).stands;
        for (String site : List.of("quest_village", "story_quarters", TrainingGrounds.GROUNDS)) {
            var s = stands.get(site);
            if (s != null && s.near(pos.getX(), pos.getZ(), pos.getX(), pos.getZ(), 60)) return true;
        }
        return false;
    }

    /** Whether a monster that comes by itself (not a quest's foe, an egg or a spawner) is kept out of a spot. */
    public static boolean blocksSpawn(net.minecraft.world.entity.Entity e, LevelAccessor level, double x, double y, double z, MobSpawnType type) {
        boolean byItself = switch (type) {
            case NATURAL, CHUNK_GENERATION, PATROL, JOCKEY, REINFORCEMENT -> true;
            default -> false;
        };
        return byItself && e instanceof net.minecraft.world.entity.monster.Enemy && level instanceof ServerLevel l
                && starter(l, BlockPos.containing(x, y, z));
    }

    /** Where a landmark stands (its middle; y is its waterline), or null while it doesn't, or is being built. */
    public static @Nullable BlockPos standing(MinecraftServer server, String site) {
        var data = Data.get(server);
        var s = data.building.equals(site) ? null : data.stands.get(site);
        return s == null ? null : s.at;
    }

    /** What the quest landmark or the wild quest biome at a spot is called, or null. */
    public static @Nullable Component areaName(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) return null;
        for (var e : Data.get(level.getServer()).stands.entrySet()) if (e.getValue().contains(pos)) {
            String title = TITLES.computeIfAbsent(e.getKey(), k -> {
                var site = sites(level.getServer()).get(k);
                return site != null ? site.title() : k.startsWith(Railway.PIECE) ? "The Brightmarch Railway" : "";
            });
            return title.isEmpty() ? null : Component.literal(title);
        }
        var wild = WildLands.standing(level, pos);
        if (wild != null) return Component.literal(wild.site().title());
        var biome = level.getBiome(pos).unwrapKey().orElse(null);
        return biome != null && biome.location().getNamespace().equals("arcaneguilds") ? Component.translatable(biome.location().toLanguageKey("biome")) : null;
    }

    /** The id of the quest landmark or town at a spot, by the hub or in the wild, or null. */
    static @Nullable String siteAt(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) return null;
        for (var e : Data.get(level.getServer()).stands.entrySet())
            if (e.getValue().contains(pos)) return e.getKey();
        var wild = WildLands.standing(level, pos);
        return wild == null ? null : wild.site().name();
    }

    /** Every quest landmark and town by its id, with what it is called. Reads the file: keep what it says. */
    static Map<String, String> titles(MinecraftServer server) {
        var out = new java.util.LinkedHashMap<String, String>();
        for (var e : sites(server).entrySet()) out.put(e.getKey(), e.getValue().title());
        return out;
    }

    /** The walled training yard near the city's plaza, empty since the Training Grounds opened. The Council's hall takes its place (Evan, Dec 25 2026). */
    private static boolean yard(String site, BlockPos p) {
        return hub && site.equals(COUNCIL_HALL) && p.getX() >= 31 && p.getX() <= 81 && p.getZ() >= (Math.abs(p.getX() - 57) < 12 ? 26 : 32) && p.getZ() <= 79;
    }

    /** The welcome board on the plaza pointed to the yard. */
    private static void signpost(ServerLevel level, String from, String to) {
        for (var p : BlockPos.betweenClosed(-3, 64, -24, 3, 69, -18)) {
            if (!(level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign)) continue;
            var text = sign.getFrontText();
            for (int i = 0; i < 4; i++)
                if (text.getMessage(i, false).getString().equals(from)) {
                    sign.setText(text.setMessage(i, Component.literal(to).withStyle(text.getMessage(i, false).getStyle())), true);
                    level.sendBlockUpdated(p, sign.getBlockState(), sign.getBlockState(), 3);
                }
        }
    }

    /** Whether a spot is in the hall of the Magic Council. */
    static boolean atCouncil(ServerLevel level, BlockPos pos) {
        var s = level.dimension() != Level.OVERWORLD ? null : Data.get(level.getServer()).stands.get(COUNCIL_HALL);
        return s != null && s.near(pos.getX(), pos.getZ(), pos.getX(), pos.getZ(), 0);
    }

    /** The only landmark inside the city: near its plaza or nowhere. */
    static final String COUNCIL_HALL = "council_hall";
    private static final Map<String, String> TITLES = new HashMap<>();

    // ---- staff commands ----

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("setup")
                .executes(c -> {
                    var src = c.getSource();
                    if (busy()) return fail(src, "Already at work. /fc quest setup status shows how far it is.");
                    boolean hub = fiore(src.getServer()) != null;
                    int n = start(src.getServer(), src.getPlayer());
                    src.sendSuccess(() -> Component.literal(n == 0 ? "Every quest person and place is already set. Checking the landmarks."
                            : (hub ? "This is the hub map. The sea round the city becomes the mainland first, which takes a while; anything built stays. " : "This isn't the hub map, so spots are searched for. ")
                            + "Setting " + n + (hub ? " quest people and places after that. You" : " quest people and places over the next few minutes. You") + " can keep playing."), true);
                    return Math.max(1, n);
                })
                .then(Commands.literal("status").executes(c -> {
                    var src = c.getSource();
                    var server = src.getServer();
                    var left = missing(server);
                    src.sendSuccess(() -> Component.literal((busy() ? "At work, " + QUEUE.peek().now() + ". " + QUEUE.size() + " steps left. " : "Not at work. ")
                            + landmarks(server) + " of " + sites(server).size() + " landmarks stand. "
                            + (left.isEmpty() ? "Every quest person and place is set." : left.size() + " not set: " + String.join(", ", left))), false);
                    for (String n : NOTES) src.sendSuccess(() -> Component.literal("! " + n), false);
                    return (int) Math.max(1, landmarks(server));
                }))
                .then(Commands.literal("lock")
                        .executes(c -> lock(c.getSource(), -1))
                        .then(Commands.literal("auto").executes(c -> lock(c.getSource(), 0)))
                        .then(Commands.literal("on").executes(c -> lock(c.getSource(), 1)))
                        .then(Commands.literal("off").executes(c -> lock(c.getSource(), 2))))
                .then(Commands.literal("banners")
                        .executes(c -> banners(c.getSource(), false))
                        .then(Commands.literal("undo").executes(c -> banners(c.getSource(), true))))
                .then(Commands.literal("site").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(sites(c.getSource().getServer()).keySet(), b))
                        .executes(c -> {
                            var src = c.getSource();
                            var p = src.getPlayerOrException();
                            var site = sites(src.getServer()).get(StringArgumentType.getString(c, "name"));
                            if (busy()) return fail(src, "Already at work.");
                            if (site == null) return fail(src, "No such landmark.");
                            if (p.level().dimension() != Level.OVERWORLD) return fail(src, "Landmarks stand in the Overworld.");
                            if (Data.get(src.getServer()).stands.containsKey(site.name())) return fail(src, site.title() + " already stands. Undo it first: /fc quest setup undo " + site.name());
                            by = p;
                            var build = new Build(src.getServer().overworld(), site, null, p.blockPosition(), false, false);
                            QUEUE.add(TOWNS.contains(site.name()) ? build.shaped(new Groundwork.Town(src.getServer().overworld(), site)) : build);
                            src.sendSuccess(() -> Component.literal("Building " + site.title() + " round you. Step back: it is " + site.size()[0] + " by " + site.size()[2] + " blocks."), true);
                            return 1;
                        })))
                .then(Commands.literal("undo").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((c, b) -> {
                            var names = new ArrayList<>(Data.get(c.getSource().getServer()).stands.keySet());
                            names.removeIf(n -> n.startsWith(Railway.PIECE));
                            names.add("railway");
                            names.add("all");
                            return SharedSuggestionProvider.suggest(names, b);
                        })
                        .executes(c -> {
                            var src = c.getSource();
                            if (busy()) return fail(src, "Already at work.");
                            int n = undo(src.getServer(), StringArgumentType.getString(c, "name"), src.getPlayer());
                            if (n == 0) return fail(src, "Nothing of that name was set up here.");
                            src.sendSuccess(() -> Component.literal("Taking back " + n + " things. Spots that staff set stay."), true);
                            return n;
                        })));
    }

    private static long landmarks(MinecraftServer server) {
        return Data.get(server).stands.keySet().stream().filter(s -> !s.startsWith(Railway.PIECE)).count();
    }

    private static int lock(CommandSourceStack src, int to) {
        var data = Data.get(src.getServer());
        if (to >= 0) {
            data.lock = to;
            data.setDirty();
        }
        boolean on = data.lock == 1 || data.lock == 0 && hub;
        src.sendSuccess(() -> Component.literal(on ? "Brightmarch is locked: within " + (hub ? Provinces.OUTER : WildLands.WILDS) + " blocks of the middle of the world only players in creative can change anything. Guilds keep the land they already hold"
                + (hub ? ", and land beyond " + WildLands.WILDS + " blocks that was explored before the provinces came stays open." : ".")
                : "Brightmarch isn't locked" + (data.lock == 0 ? ", because this isn't the hub map. /fc quest setup lock on locks it anyway." : ". /fc quest setup lock auto locks it again.")), to >= 0);
        return on ? 1 : 0;
    }

    /** Our crests on the hub map's guild halls, or the map's own banners back. */
    private static int banners(CommandSourceStack src, boolean undo) {
        if (fiore(src.getServer()) == null) return fail(src, "This isn't the hub map, so there are no guild halls to hang banners on.");
        var r = HallBanners.hang(src.getServer().overworld(), BlockPos.ZERO, undo);
        src.sendSuccess(() -> Component.literal((r.changed() == 0 ? "Nothing to change on the guild halls."
                : undo ? "The guild halls have the map's old banners again (" + r.changed() + " blocks)."
                : "The new banners hang on all seven guild halls (" + r.changed() + " blocks). /fc quest setup banners undo takes them back.")
                + (r.kept() == 0 ? "" : " " + r.kept() + " spots were left alone, because something else has been built there.")), true);
        return r.changed();
    }

    private static int fail(CommandSourceStack src, String why) {
        src.sendFailure(Component.literal(why));
        return 0;
    }
}
