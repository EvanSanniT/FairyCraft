package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.DuelRules;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.magic.FairDuel;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.world.spirit.SpiritWorld;
import com.arcaneguilds.world.tartaros.Tartaros;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Step 4.14: one fight at a time in the town arena, for the Magnolia Magic Cup and the Wizard Saint seats. Staff set the
 * middle of its floor with {@code /fc quest place cup_arena 24}. Both mages are brought in, duel, and go back to exactly
 * where they stood. Where they came from is saved with them, so a log-out or a restart never strands anyone here.
 */
public final class Arena {
    private Arena() {}

    public static final String PLACE = "cup_arena";
    /** Where the two wait in a closed round, if staff set their own spots; else the locker rooms by the arena's east and west gates. */
    static final String ROOM_A = "duel_room_a", ROOM_B = "duel_room_b";
    /** Blocks a locker room's middle lies past the floor's edge, and how near to one counts as inside. */
    private static final int ROOM = 8, ROOM_SIZE = 7;
    private static final String HOME = "arcaneguilds.arena_home";
    /** Blocks each mage starts from the middle, and the pause before they go home. */
    private static final double APART = 7;
    private static final int LEAVE_TICKS = 20 * 4;

    private static boolean busy;
    /** The closed round going on, or null. */
    private static Closed closed;

    private record Closed(ServerLevel level, BlockPos mid, int radius, List<BlockPos> rooms, UUID a, UUID b) {
        boolean holds(ServerPlayer p) {
            if (p.level() != level) return false;
            BlockPos at = p.blockPosition();
            int up = at.getY() - mid.getY();
            if (up < -2 || up > ArenaWalls.ROOF) return false;
            if (flat(at, mid) <= radius * radius) return true;
            return up < ArenaWalls.PARAPET && rooms.stream().anyMatch(r -> flat(at, r) <= ROOM_SIZE * ROOM_SIZE);
        }
    }

    private static int flat(BlockPos a, BlockPos b) {
        int x = a.getX() - b.getX(), z = a.getZ() - b.getZ();
        return x * x + z * z;
    }
    private static final Map<UUID, Long> LEAVING = new HashMap<>();

    static void init() {
        PlayerEvent.PLAYER_JOIN.register(Arena::home);
        LifecycleEvent.SERVER_STARTED.register(ArenaWalls::lower);      // left by a crash
        LifecycleEvent.SERVER_STOPPING.register(ArenaWalls::lower);
        LifecycleEvent.SERVER_STOPPED.register(s -> {
            busy = false;
            closed = null;
            LEAVING.clear();
        });
    }

    public static boolean busy() {
        return busy;
    }

    private static final String IN_SPIRIT_WORLD = "is in the Spirit World";

    /** Why this mage can't be brought to a fight right now, or null. */
    public static String refusal(ServerPlayer p) {
        if (!p.isAlive()) return "is down";
        if (p.isCreative() || p.isSpectator()) return "isn't in survival mode";
        if (Duels.inDuel(p)) return "is in another duel";
        if (PracticeArena.active(p)) return "is in the practice arena";
        if (Tartaros.contains(p)) return "is in the Dark Cube";
        if (SpiritWorld.contains(p)) return IN_SPIRIT_WORLD;
        return null;
    }

    /** As {@link #refusal}, for a private story battle: some of their portals stand in the Spirit World, which isn't in the way there. */
    static String storyRefusal(ServerPlayer p) {
        String no = refusal(p);
        return IN_SPIRIT_WORLD.equals(no) ? null : no;
    }

    /**
     * Brings two mages in and starts their duel; {@code after} gets the winner, or null for a draw. False if the arena
     * is busy or isn't set, or either can't come.
     */
    public static boolean bout(ServerPlayer a, ServerPlayer b, Consumer<UUID> after) {
        return bout(a, b, null, after);
    }

    /**
     * With {@code terms}, a duel event's closed round at that level: each starts in a locker room outside the floor with
     * iron bars behind them, an invisible roof covers the arena, and anyone else inside is put out in the stands.
     */
    public static boolean bout(ServerPlayer a, ServerPlayer b, FairDuel.Terms terms, Consumer<UUID> after) {
        var place = QuestPlaces.of(a.server).get(PLACE);
        if (busy || place == null || a == b || refusal(a) != null || refusal(b) != null) return false;
        var level = a.server.getLevel(place.dimension());
        if (level == null) return false;
        Vec3 mid = place.pos().getBottomCenter();
        remember(a);
        remember(b);
        var rooms = terms == null ? List.<BlockPos>of() : close(level, place, a, b);
        if (rooms.isEmpty()) {
            a.teleportTo(level, mid.x - APART, mid.y, mid.z, -90, 0);
            b.teleportTo(level, mid.x + APART, mid.y, mid.z, 90, 0);
        } else {
            enter(a, level, rooms.get(0), mid);
            enter(b, level, rooms.get(1), mid);
        }
        busy = true;
        UUID ia = a.getUUID(), ib = b.getUUID();
        boolean on = Duels.match(a, b, mid, terms == null ? FairDuel.terms(a, b) : terms, winner -> {
            busy = false;
            long due = level.getServer().getTickCount() + LEAVE_TICKS;
            LEAVING.put(ia, due);
            LEAVING.put(ib, due);
            after.accept(winner);
        });
        if (!on) {
            busy = false;
            home(a);
            home(b);
            open(level.getServer());
        }
        return on;
    }

    private static void enter(ServerPlayer p, ServerLevel level, BlockPos room, Vec3 mid) {
        Vec3 at = room.getBottomCenter();
        float yaw = (float) Math.toDegrees(Math.atan2(-(mid.x - at.x), mid.z - at.z));
        p.teleportTo(level, at.x, at.y, at.z, yaw, 0);
    }

    /** Puts the walls up and everyone else out. The two locker rooms, or nothing if this arena has none. */
    private static List<BlockPos> close(ServerLevel level, QuestPlaces.Place place, ServerPlayer a, ServerPlayer b) {
        BlockPos mid = place.pos();
        var places = QuestPlaces.of(level.getServer());
        var rooms = new ArrayList<BlockPos>();
        var bars = new ArrayList<BlockPos>();
        for (int side = -1; side <= 1; side += 2) {
            var set = places.get(side < 0 ? ROOM_A : ROOM_B);
            boolean own = set != null && set.dimension() == level.dimension() && within(set.pos(), mid);
            BlockPos room = own ? set.pos() : mid.east(side * (place.radius() + ROOM));
            if (!own && !(within(room, mid) && ArenaWalls.clear(level, room))) continue;
            int x = room.getX() - mid.getX(), z = room.getZ() - mid.getZ();
            Direction back = Direction.getNearest(x, 0, z);
            var door = ArenaWalls.doorway(level, room, back);
            if (door.isEmpty() && !own) continue;
            rooms.add(room);
            bars.addAll(door.isEmpty() ? ArenaWalls.gate(room, back) : door);
        }
        if (rooms.size() < 2) {
            rooms.clear();
            bars.clear();
        }
        ArenaWalls.raise(level, mid, place.radius(), !rooms.isEmpty(), bars);
        closed = new Closed(level, mid, place.radius(), List.copyOf(rooms), a.getUUID(), b.getUUID());
        clearOut();
        return closed.rooms();
    }

    /** Close enough to the middle that standing there isn't leaving the duel. */
    private static boolean within(BlockPos room, BlockPos mid) {
        return room.distSqr(mid) < (DuelRules.ARENA_RADIUS - 4) * (DuelRules.ARENA_RADIUS - 4);
    }

    /** Everyone but the two fighters goes to the stands, straight out from the middle; creative staff and spectators may stay. */
    private static void clearOut() {
        for (ServerPlayer p : List.copyOf(closed.level.players())) {
            if (p.getUUID().equals(closed.a) || p.getUUID().equals(closed.b) || p.isCreative() || p.isSpectator() || !closed.holds(p)) continue;
            Vec3 mid = closed.mid.getBottomCenter(), way = new Vec3(p.getX() - mid.x, 0, p.getZ() - mid.z);
            Vec3 to = mid.add((way.lengthSqr() < 1 ? new Vec3(0, 0, -1) : way.normalize()).scale(closed.radius + ROOM + 4));
            int x = Mth.floor(to.x), z = Mth.floor(to.z);
            closed.level.getChunk(x >> 4, z >> 4);
            p.teleportTo(closed.level, x + .5, closed.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + .5, p.getYRot(), p.getXRot());
            p.resetFallDistance();
            p.sendSystemMessage(Component.translatable("duelevent.arcaneguilds.put_out"));
        }
    }

    private static void open(MinecraftServer server) {
        closed = null;
        ArenaWalls.lower(server);
    }

    static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        if (closed != null && now % 10 == 0) {
            if (busy || !LEAVING.isEmpty()) clearOut();
            else open(server);
        }
        if (LEAVING.isEmpty()) return;
        for (var e : Map.copyOf(LEAVING).entrySet()) {
            if (now < e.getValue()) continue;
            LEAVING.remove(e.getKey());
            var p = server.getPlayerList().getPlayer(e.getKey());
            if (p != null) home(p);
        }
    }

    private static void remember(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (extra.contains(HOME)) return;              // called again before going home: the first spot is the real one
        var t = new CompoundTag();
        t.putString("dim", p.level().dimension().location().toString());
        t.putDouble("x", p.getX());
        t.putDouble("y", p.getY());
        t.putDouble("z", p.getZ());
        t.putFloat("yaw", p.getYRot());
        t.putFloat("pitch", p.getXRot());
        extra.put(HOME, t);
    }

    /** Sends a mage back to where they were before their fight, healed; nothing if they weren't brought here. */
    static void home(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (!extra.contains(HOME) || Duels.inDuel(p)) return;
        var t = extra.getCompound(HOME);
        extra.remove(HOME);
        LEAVING.remove(p.getUUID());
        var level = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))));
        if (level == null) level = p.server.overworld();
        p.teleportTo(level, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("yaw"), t.getFloat("pitch"));
        p.resetFallDistance();
        if (p.isAlive()) p.setHealth(p.getMaxHealth());
    }
}
