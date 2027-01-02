package com.arcaneguilds.magic;

import com.arcaneguilds.core.registry.ModRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Step 3.2: the rare natural spawn of Lost Magic teachers (loader-neutral: a server tick task, not biome
 * spawns), one awake per source per world, and the "away" time after teaching, kept in a {@link SavedData}.
 * Teachers only appear in air pockets that already exist (deep caves, or on peaks for the sky), never within
 * 48 blocks of a bed or a player's respawn point. Also plays the rumour sound.
 */
public final class TeacherSpawns {
    private TeacherSpawns() {}

    public static final int EVERY = 6000;
    public static final int RUMOUR_EVERY = 2400;
    /** Chunks a roll stands for: the plan's per-chunk chance times an 8x8 chunk search area. */
    public static final int AREA_CHUNKS = 64;
    public static final int SAFE_RADIUS = 48;
    /**
     * Evan (Dec 18): once a teacher has taught someone, the place it was found never offers it again. Its source
     * never comes back within this many blocks of a spot where it has already taught.
     */
    public static final int SPENT_RADIUS = 1000;
    public static boolean enabled = true;

    public static void tick(MinecraftServer server) {
        int t = server.getTickCount();
        if (t % RUMOUR_EVERY == 0) rumours();
        if (!enabled || t % EVERY != 0) return;
        var level = server.overworld();
        var players = level.players();
        if (players.isEmpty()) return;
        var world = World.get(server);
        long now = level.getGameTime();
        var rng = level.getRandom();
        for (var s : LostSources.all().values()) {
            if (!s.teacher() || s.spawn() == null || !world.free(s.id(), now)) continue;
            ServerPlayer p = s.kind().equals("mirror") ? mirrorStudent(players, s, rng)
                    : players.get(rng.nextInt(players.size()));
            if (p == null || !LostSources.hasFlag(p, s.locked()) || p.isSpectator()) continue;
            if (rng.nextDouble() >= s.spawn().chunkChance() * AREA_CHUNKS) continue;
            var pos = place(level, p.blockPosition(), s.spawn(), s.kind().equals("dragon"));
            if (pos != null && world.spentNear(s.id(), pos)) continue;
            if (pos == null) continue;
            spawn(level, pos, s);
            return; // at most one a cycle
        }
    }

    /** One world roll even on a busy server. Players outside the story gate cannot consume it. */
    static ServerPlayer mirrorStudent(java.util.List<ServerPlayer> players, LostSources.Source source,
                                      net.minecraft.util.RandomSource random) {
        ServerPlayer chosen = null;
        int count = 0;
        for (var p : players) {
            if (!p.isAlive() || p.isSpectator() || !LostSources.hasFlag(p, source.locked())) continue;
            var d = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p);
            if (!d.hasChosen() || d.school == source.school() || d.lost().declined().contains(source.id())) continue;
            if (random.nextInt(++count) == 0) chosen = p;
        }
        return chosen;
    }

    /** A personal Tartaros clue. No teleport, new spawn, or bypass of the trial. */
    public static Component mirrorHint(ServerPlayer p) {
        var source = LostSources.get("ice_devil_mirror");
        if (source == null || source.spawn() == null) return Component.literal("The Mirror Demon is unavailable.");
        if (!LostSources.hasFlag(p, source.locked()))
            return Component.literal("Finish The Hidden Island in the Tartaros story and report to the Last Council Survivor.");
        var d = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p);
        if (d.school == source.school()) return Component.literal("You already know Ice Devil Slayer magic.");
        if (d.lost().declined().contains(source.id())) return Component.literal("You declined the Mirror Demon's offer.");
        if (d.lost().pending(p.server.overworld().getGameTime()) && d.lost().offer().equals(source.magic()))
            return Component.literal("Your Ice Devil Slayer offer is waiting for your decision.");
        var route = source.routes().get("mirror");
        if (route == null || route.steps().isEmpty()) return Component.literal("The mirror trial is unavailable.");
        String next;
        if (LostSources.progress(p, source.id(), "path") == 0) {
            next = "Talk to the Mirror Demon to begin the Ice Devil Slayer trial.";
        } else if (LostSources.progress(p, source.id(), "step") == 0) {
            next = "Defeat bosses or mini-bosses rated at least 90% of your power. "
                    + LostSources.progress(p, source.id(), "count") + "/" + route.steps().getFirst().count() + " defeated.";
        } else {
            next = "Return to the Mirror Demon. Win both rounds of the solo duel for the Ice Devil Slayer offer.";
        }
        var at = awakeAt(p.server, source.id());
        if (at == null) return Component.literal(next + (canSpawn(p.server, source.id())
                ? " Explore deep Overworld caves at Y " + source.spawn().maxY() + " or lower. The demon is rare."
                : " The demon is away after teaching another mage."));
        if (p.serverLevel() != p.server.overworld()) return Component.literal(next + " The demon is in the Overworld.");
        int dx = at.getX() - p.getBlockX(), dz = at.getZ() - p.getBlockZ();
        String direction = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "east" : "west") : (dz > 0 ? "south" : "north");
        return Component.literal(next + (Math.abs(dx) + Math.abs(dz) < 16 ? " Search nearby" : " Search to the " + direction)
                + " in the deep caves at Y " + at.getY() + ".");
    }

    public static LostTeacher spawn(ServerLevel level, BlockPos pos, LostSources.Source s) {
        var type = switch (s.kind()) {
            case "shrine" -> ModRegistry.SHRINE_KEEPER.get();
            case "mirror" -> ModRegistry.MIRROR_DEMON.get();
            default -> ModRegistry.DRAGON_TEACHER.get();
        };
        var t = type.create(level);
        if (t == null) return null;
        t.setSource(s.id());
        t.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
        level.addFreshEntity(t);
        World.get(level.getServer()).awake(s.id(), pos, t.getUUID());
        return t;
    }

    /** An existing air pocket 32-96 blocks from {@code near}, or null. Never changes a block. */
    public static BlockPos place(ServerLevel level, BlockPos near, LostSources.Spawn spawn, boolean big) {
        var rng = level.getRandom();
        for (int attempt = 0; attempt < 24; attempt++) {
            double a = rng.nextDouble() * Math.PI * 2, r = 32 + rng.nextDouble() * 64;
            int x = near.getX() + (int) (Math.cos(a) * r), z = near.getZ() + (int) (Math.sin(a) * r);
            if (!level.hasChunkAt(new BlockPos(x, 0, z))) continue;
            var found = column(level, x, z, spawn, big);
            if (found != null && !nearHome(level, found)) return found;
        }
        return null;
    }

    /** Where a teacher could stand at one x and z, or null: on a high mountain, or in the topmost deep cave with room. */
    static BlockPos column(ServerLevel level, int x, int z, LostSources.Spawn spawn, boolean big) {
        if (spawn.where().equals("peak")) {
            var pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            // Release playtest (Dec 18): real peaks rarely reach y 180 within 96 blocks of a player, so peak
            // lairs never appeared. Now: any mountain biome at or above min_y (120).
            return pos.getY() >= peak(level.getBiome(pos), spawn) && roomy(level, pos, false, big) && !com.arcaneguilds.world.Ground.building(level, pos) ? pos : null;
        }
        int top = Math.min(spawn.maxY(), level.getMaxBuildHeight() - 4);
        for (int y = top; y > level.getMinBuildHeight() + 6; y--) {
            var pos = new BlockPos(x, y, z);
            if (roomy(level, pos, true, big)) return pos;
        }
        return null;
    }

    /** Fiore's own mountain country is lower than vanilla's peaks: Mt. Hakobe counts from this height. */
    private static final int HAKOBE = 86;

    /** How high a mountain teacher's lair must be in a biome; in flat country no height will do. */
    static int peak(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome, LostSources.Spawn spawn) {
        if (biome.is(com.arcaneguilds.core.ArcaneGuilds.id("hakobe_snowfields"))) return HAKOBE;
        return biome.is(net.minecraft.tags.BiomeTags.IS_MOUNTAIN) ? spawn.minY() : Integer.MAX_VALUE;
    }

    /** Solid floor and a pocket of air (5x7x5 for a dragon, 3x4x3 otherwise); caves must be out of the sky. */
    static boolean roomy(ServerLevel level, BlockPos feet, boolean underground, boolean big) {
        int r = big ? 2 : 1, h = big ? 7 : 4;
        if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)) return false;
        if (underground && level.canSeeSky(feet)) return false;
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++)
                for (int dy = 0; dy < h; dy++) {
                    var p = feet.offset(dx, dy, dz);
                    // Out on a mountain the ground may rise by a block round the edge, and a layer of snow is no obstacle.
                    if (!underground && (dy == 0 && (dx != 0 || dz != 0) || level.getBlockState(p).is(net.minecraft.world.level.block.Blocks.SNOW))) continue;
                    if (!level.getBlockState(p).isAir() || !level.getFluidState(p).isEmpty()) return false;
                }
        return true;
    }

    static boolean nearHome(ServerLevel level, BlockPos pos) {
        if (level.getPoiManager().getInRange(h -> h.is(PoiTypes.HOME), pos, SAFE_RADIUS, PoiManager.Occupancy.ANY)
                .findAny().isPresent()) return true;
        for (var p : level.players()) {
            var home = p.getRespawnPosition();
            if (home != null && p.getRespawnDimension() == level.dimension() && home.closerThan(pos, SAFE_RADIUS)) return true;
        }
        return false;
    }

    /** Teaching done: fly off if loaded, and stay away for the source's {@code leaves_for_ticks}. */
    public static void leave(MinecraftServer server, LostSources.Source s) {
        var world = World.get(server);
        var e = world.entries.get(s.id());
        if (e != null && e.pos != null) world.spend(s.id(), e.pos);
        if (e != null && e.uuid != null) {
            for (var level : server.getAllLevels())
                if (level.getEntity(e.uuid) instanceof LostTeacher t) t.flyOff();
        }
        world.away(s.id(), server.overworld().getGameTime() + s.leavesFor());
    }

    /** The teacher was killed by an op or removed: free the slot so nature can place it again. */
    static void forget(MinecraftServer server, String source, UUID uuid) {
        var world = World.get(server);
        var e = world.entries.get(source);
        if (e != null && e.awayUntil == 0 && uuid.equals(e.uuid)) {
            world.entries.remove(source);
            world.setDirty();
        }
    }

    public static boolean canSpawn(MinecraftServer server, String source) {
        return World.get(server).free(source, server.overworld().getGameTime());
    }

    /** Where a source's teacher is awake, or null. */
    static BlockPos awakeAt(MinecraftServer server, String source) {
        var e = World.get(server).entries.get(source);
        return e == null || e.awayUntil != 0 ? null : e.pos;
    }

    /** {@code /fc teacher where}: the nearest awake teacher's source and position. */
    public static String where(ServerPlayer p) {
        String best = null;
        double bestD = Double.MAX_VALUE;
        for (var e : World.get(p.server).entries.entrySet()) {
            var v = e.getValue();
            if (v.awayUntil != 0 || v.pos == null) continue;
            double d = v.pos.distSqr(p.blockPosition());
            if (d < bestD) {
                bestD = d;
                best = e.getKey() + " @ " + v.pos.toShortString();
            }
        }
        return best;
    }

    /** Rumour (a): a faint, direction-less call on the screen of players 24-200 blocks from a teacher. */
    private static void rumours() {
        for (var t : java.util.List.copyOf(LostTeacher.LIVE)) {
            if (t.isRemoved() || t.kind().equals("mirror")) continue;
            for (var p : ((ServerLevel) t.level()).players()) {
                double d = p.distanceToSqr(t);
                if (d < 24 * 24 || d > 200 * 200) continue;
                p.playNotifySound(t.kind().equals("dragon") ? SoundEvents.ENDER_DRAGON_GROWL : SoundEvents.BEACON_AMBIENT,
                        SoundSource.AMBIENT, 0.25f, 0.5f);
            }
        }
    }

    /** Rumour (c): the nearest awake teacher as a vague line ("…from the deep caves to the east"). */
    static Component rumour(ServerPlayer p) {
        String best = null;
        BlockPos at = null;
        double bestD = Double.MAX_VALUE;
        for (var e : World.get(p.server).entries.entrySet()) {
            var v = e.getValue();
            if (v.awayUntil != 0 || v.pos == null) continue;
            double d = v.pos.distSqr(p.blockPosition());
            if (d < bestD) {
                bestD = d;
                best = e.getKey();
                at = v.pos;
            }
        }
        var s = LostSources.get(best);
        if (s == null || s.kind().equals("mirror")) return null;
        double dx = at.getX() - p.getX(), dz = at.getZ() - p.getZ();
        String dir = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "east" : "west") : (dz > 0 ? "south" : "north");
        return Component.translatable("lost.arcaneguilds.rumour." + s.key(),
                Component.translatable("lost.arcaneguilds.dir." + dir));
    }

    /** One entry per source: awake at a place, or away until a game time. */
    public static final class World extends SavedData {
        private static final String FILE = "arcaneguilds_lost_teachers";
        private static final Factory<World> FACTORY = new Factory<>(World::new, World::load, null);

        static final class Entry {
            BlockPos pos;
            UUID uuid;
            long awayUntil;
        }

        final Map<String, Entry> entries = new LinkedHashMap<>();
        /** Where each source has already taught (one and done, Evan Dec 18). */
        final Map<String, java.util.List<BlockPos>> spent = new LinkedHashMap<>();

        void spend(String source, BlockPos pos) {
            spent.computeIfAbsent(source, k -> new java.util.ArrayList<>()).add(pos.immutable());
            setDirty();
        }

        public boolean spentNear(String source, BlockPos pos) {
            for (var at : spent.getOrDefault(source, java.util.List.of()))
                if (at.distSqr(pos) < (double) SPENT_RADIUS * SPENT_RADIUS) return true;
            return false;
        }

        public static World get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
        }

        boolean free(String source, long now) {
            var e = entries.get(source);
            return e == null || (e.awayUntil != 0 && now >= e.awayUntil);
        }

        void awake(String source, BlockPos pos, UUID uuid) {
            var e = new Entry();
            e.pos = pos;
            e.uuid = uuid;
            entries.put(source, e);
            setDirty();
        }

        void away(String source, long until) {
            var e = new Entry();
            e.awayUntil = until;
            entries.put(source, e);
            setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            var list = new CompoundTag();
            entries.forEach((id, e) -> {
                var c = new CompoundTag();
                if (e.pos != null) c.putLong("pos", e.pos.asLong());
                if (e.uuid != null) c.putUUID("uuid", e.uuid);
                c.putLong("away_until", e.awayUntil);
                list.put(id, c);
            });
            tag.put("teachers", list);
            var used = new CompoundTag();
            spent.forEach((id, spots) -> used.putLongArray(id, spots.stream().mapToLong(BlockPos::asLong).toArray()));
            tag.put("spent", used);
            return tag;
        }

        static World load(CompoundTag tag, HolderLookup.Provider registries) {
            var w = new World();
            var list = tag.getCompound("teachers");
            for (String id : list.getAllKeys()) {
                var c = list.getCompound(id);
                var e = new Entry();
                if (c.contains("pos")) e.pos = BlockPos.of(c.getLong("pos"));
                if (c.hasUUID("uuid")) e.uuid = c.getUUID("uuid");
                e.awayUntil = c.getLong("away_until");
                w.entries.put(id, e);
            }
            var used = tag.getCompound("spent");
            for (String id : used.getAllKeys()) {
                var spots = new java.util.ArrayList<BlockPos>();
                for (long l : used.getLongArray(id)) spots.add(BlockPos.of(l));
                w.spent.put(id, spots);
            }
            return w;
        }
    }
}
