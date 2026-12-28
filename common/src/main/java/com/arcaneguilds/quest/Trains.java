package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.progress.Mastery;
import com.arcaneguilds.quest.RailRoute.Stop;
import com.arcaneguilds.quest.RailRoute.Table;
import com.arcaneguilds.quest.RailRoute.Where;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

/**
 * The trains of the {@link Railway}. Where each one is follows from the time ({@link RailRoute.Table}); its engine and
 * carriages are only there near players. Who sits in one is safe, can't fight, and gets off where it stops.
 */
public final class Trains {
    private Trains() {}

    /** How near a player has to be for a train to be seen, and for a station's board to be kept up. */
    private static final double SEEN = 176, BOARD = 64;
    /** How long a rider who lost their seat may take to get it back: the land at the other side of the dark has to load. */
    private static final int LOST = 600;
    private static final String BOARD_TAG = "arcaneguilds_station_board";

    private static final class Seat {
        final int train, car;
        int away;
        /** The leg the rider was last told about. */
        int told = -1;

        Seat(int train, int car) {
            this.train = train;
            this.car = car;
        }
    }

    private static final Map<Integer, RailCar> CARS = new HashMap<>();
    private static final Map<UUID, Seat> SEATS = new HashMap<>();
    /** The leg each train was on a tick ago, to hear it leave and arrive. */
    private static final Map<Integer, Integer> LEGS = new HashMap<>();
    private static @Nullable Table table;
    private static boolean known;

    static void init() {
        TickEvent.SERVER_POST.register(Trains::tick);
        LifecycleEvent.SERVER_STARTED.register(s -> forget());
        LifecycleEvent.SERVER_STOPPING.register(Trains::stop);
        PlayerEvent.PLAYER_QUIT.register(Trains::setDown);
        EntityEvent.LIVING_HURT.register((victim, source, amount) -> !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (aboard(victim) || source.getEntity() != null && aboard(source.getEntity())) ? EventResult.interruptFalse() : EventResult.pass());
    }

    public static boolean aboard(Entity e) {
        return e.getVehicle() instanceof RailCar;
    }

    /** Reads the timetable again when it is next needed. */
    static void forget() {
        known = false;
        table = null;
        LEGS.clear();
    }

    static @Nullable Table table(MinecraftServer server) {
        if (!known) {
            known = true;
            table = Railway.table(server);
        }
        return table;
    }

    /** Runs the trains by a timetable of a test's own. Null: by the track that lies again. */
    public static void tableForTest(MinecraftServer server, @Nullable Table own) {
        stop(server);
        known = own != null;
        table = own;
    }

    static double time(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    /** Sets everybody down and takes the trains off the line. */
    static void stop(MinecraftServer server) {
        for (var p : server.getPlayerList().getPlayers()) setDown(p);
        CARS.values().forEach(Entity::discard);
        CARS.clear();
        SEATS.clear();
        forget();
    }

    // ---- the round ----

    private static void tick(MinecraftServer server) {
        var table = table(server);
        if (table == null) return;
        var level = server.overworld();
        double time = time(server);
        for (int t = 0; t < table.trains(); t++) {
            var at = table.at(t, time);
            Integer before = LEGS.put(t, at.leg());
            for (int c = 0; c < RailRoute.CARS.length; c++) car(level, table, t, c, at);
            if (before != null && before != at.leg()) turned(level, table, t, at);
        }
        riders(server, table, time);
        if (server.getTickCount() % 20 == 0) boards(level, table, time);
    }

    /** In the dark a train already waits at the start of the next stretch. */
    private static double[] spot(Table table, Where at, int car, float[] turn) {
        int r = at.dark() ? (at.run() + 1) % table.runs.size() : at.run();
        var run = table.runs.get(r);
        double s = at.dark() ? RailRoute.CARS[car] - RailRoute.CARS[0] + 4 : at.s() + RailRoute.CARS[car];
        s = Mth.clamp(s, 0, run.end());
        double[] a = run.at(Math.max(0, s - 4)), b = run.at(Math.min(run.end(), s + 4)), p = run.at(s);
        double x = b[0] - a[0], z = b[2] - a[2];
        turn[0] = (float) Math.toDegrees(Math.atan2(-x, z));
        turn[1] = (float) -Math.toDegrees(Math.atan2(b[1] - a[1], Math.hypot(x, z)));
        return new double[]{(a[0] + b[0]) / 4 + p[0] / 2, (a[1] + b[1]) / 4 + p[1] / 2 + 1, (a[2] + b[2]) / 4 + p[2] / 2};
    }

    /** How far past the end of the track a carriage may be seen: it is inside the gate then. */
    private static boolean hidden(Table table, Where at, int car) {
        double s = at.s() + RailRoute.CARS[car];
        return at.dark() || s < -RailCar.HALF - 1 || s > table.runs.get(at.run()).end() + RailCar.HALF + 1;
    }

    private static void car(ServerLevel level, Table table, int t, int c, Where at) {
        int key = t * RailRoute.CARS.length + c;
        var car = CARS.get(key);
        if (car != null && car.isRemoved()) CARS.remove(key);
        var turn = new float[2];
        double[] p = spot(table, at, c, turn);
        // inside a gate it goes on straight, out of sight
        double s = at.s() + RailRoute.CARS[c], end = table.runs.get(at.run()).end(), over = at.dark() ? 0 : s < 0 ? s : Math.max(0, s - end);
        var ahead = Vec3.directionFromRotation(0, turn[0]);
        double x = p[0] + ahead.x * over, z = p[2] + ahead.z * over;
        boolean near = level.isPositionEntityTicking(BlockPos.containing(x, p[1], z)) && level.players().stream().anyMatch(q -> Math.hypot(q.getX() - x, q.getZ() - z) < SEEN);
        if (!near) {
            if (CARS.get(key) instanceof RailCar old && old.getPassengers().isEmpty()) {
                old.discard();
                CARS.remove(key);
            }
            if (!CARS.containsKey(key)) return;
        }
        car = CARS.get(key);
        if (car != null && car.distanceToSqr(x, p[1], z) > 900) {              // through the dark: riders follow by themselves
            car.ejectPassengers();
            car.discard();
            CARS.remove(key);
            car = null;
        }
        if (car == null) {
            if (!near) return;
            car = new RailCar(ModRegistry.RAIL_CAR.get(), level);
            car.number(t, c);
            car.hide(hidden(table, at, c));
            car.place(x, p[1], z, turn[0], turn[1]);
            if (level.addFreshEntity(car)) CARS.put(key, car);
            return;
        }
        car.hide(hidden(table, at, c));
        car.place(x, p[1], z, turn[0], turn[1]);
    }

    /** A train left, arrived, or went into the dark. */
    private static void turned(ServerLevel level, Table table, int t, Where at) {
        var engine = CARS.get(t * RailRoute.CARS.length);
        if (engine == null) return;
        if (at.stop() != null) level.playSound(null, engine, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 1f, .4f);
        else if (!at.dark()) for (float pitch : new float[]{.5946f, .7071f, .8409f, 1.0595f})
            level.playSound(null, engine, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.NEUTRAL, 2.5f, pitch);
    }

    // ---- riders ----

    static void board(RailCar car, ServerPlayer p) {
        var table = table(p.server);
        if (table == null) return;
        var at = table.at(car.train(), time(p.server));
        if (at.stop() == null) {
            p.displayClientMessage(Component.literal("This train is moving. Wait for it at a station."), true);
            return;
        }
        var to = car;
        if (!to.canAddPassenger(p)) for (int c = 1; c < RailRoute.CARS.length; c++)
            if (CARS.get(car.train() * RailRoute.CARS.length + c) instanceof RailCar other && other.canAddPassenger(p)) {
                to = other;
                break;
            }
        if (!to.canAddPassenger(p)) {
            p.displayClientMessage(Component.literal("Every seat is taken. The next train comes soon."), true);
            return;
        }
        if (!p.startRiding(to)) return;
        p.setYRot(to.getYRot());
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), to.getYRot(), 0);
        var seat = new Seat(to.train(), to.car());
        seat.told = at.leg();
        SEATS.put(p.getUUID(), seat);
        var next = table.next(at.leg());
        p.sendSystemMessage(Component.literal("Welcome aboard the Brightmarch Railway. Next stop: ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(next == null ? "?" : name(next)).withStyle(ChatFormatting.GOLD))
                .append(Component.literal(". Walk around as you like, or push towards a seat to sit down. Sneak at a station to get off.")));
    }

    /** Somebody walks from one carriage into the next. False when it isn't there, or full. */
    static boolean change(RailCar from, ServerPlayer p, int car, Aisle in) {
        if (car < 1 || !(CARS.get(from.train() * RailRoute.CARS.length + car) instanceof RailCar to) || to == from) return false;
        if (!to.canAddPassenger(p)) {
            p.displayClientMessage(Component.literal("The next carriage is full."), true);
            return false;
        }
        float yaw = p.getYRot(), pitch = p.getXRot();
        to.enter(p, in.along, in.side);
        RailCar.changing = p;
        boolean over = p.startRiding(to, true);
        RailCar.changing = null;
        if (!over) return false;
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, pitch);
        var old = SEATS.get(p.getUUID());
        var seat = new Seat(to.train(), to.car());
        if (old != null) seat.told = old.told;
        SEATS.put(p.getUUID(), seat);
        return true;
    }

    /** Runs right before the riders' own tick: nobody gets off a moving train. */
    static void hold(RailCar car) {
        if (car.getPassengers().isEmpty() || car.getServer() == null) return;
        var table = table(car.getServer());
        if (table == null) return;
        var at = table.at(car.train(), time(car.getServer()));
        for (var e : car.getPassengers()) {
            e.resetFallDistance();
            if (at.stop() != null || !(e instanceof ServerPlayer p) || !p.isShiftKeyDown()) continue;
            p.setShiftKeyDown(false);
            var next = table.next(at.leg());
            if (next != null) p.displayClientMessage(Component.literal("Next stop: " + name(next) + ". Sneak there to get off."), true);
        }
    }

    private static void riders(MinecraftServer server, Table table, double time) {
        for (var it = SEATS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            var p = server.getPlayerList().getPlayer(e.getKey());
            var seat = e.getValue();
            if (p == null || !p.isAlive() || p.level().dimension() != Level.OVERWORLD) {
                it.remove();
                continue;
            }
            var at = table.at(seat.train, time);
            if (p.getVehicle() instanceof RailCar) {
                seat.away = 0;
                if (seat.told != at.leg()) tell(table, p, seat, at);
                if (at.left() <= 25 && table.legs.get((at.leg() + 1) % table.legs.size()).dark()) blind(p, at.left() + RailRoute.DARK + 30);
                p.serverLevel().getChunkSource().move(p);                       // or the land ahead waits for a slow client's word
                continue;
            }
            // off the train: by choice at a station, by a warp, or because it went through the dark
            var turn = new float[2];
            double[] to = spot(table, at, seat.car, turn);
            boolean dark = at.dark() || at.s() < 40 && table.legs.get(at.leg()).s0() <= -RailRoute.OUT;
            if (p.isPassenger() || at.stop() != null || ++seat.away > LOST || !dark && p.distanceToSqr(to[0], to[1], to[2]) > 60 * 60) {
                it.remove();
                continue;
            }
            if (p.distanceToSqr(to[0], to[1], to[2]) > 48 * 48) {
                blind(p, RailRoute.DARK + 30);
                p.teleportTo(server.overworld(), to[0], to[1], to[2], turn[0], 0);
                p.serverLevel().getChunkSource().move(p);
            } else if (seat.away > 3 && CARS.get(seat.train * RailRoute.CARS.length + seat.car) instanceof RailCar car && car.tickCount > 2) p.startRiding(car, true);
            else if (at.dark()) blind(p, at.left() + 30);
            p.resetFallDistance();
        }
    }

    private static void blind(ServerPlayer p, int ticks) {
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0, true, false, false));
    }

    private static void tell(Table table, ServerPlayer p, Seat seat, Where at) {
        seat.told = at.leg();
        var next = table.next(at.leg());
        if (at.stop() != null) {
            Mastery.banner(p, name(at.stop()));
            p.displayClientMessage(Component.literal("Sneak to get off. The train goes on in " + at.left() / 20 + " seconds" + (next == null ? "." : " to " + name(next) + ".")), true);
        } else if (at.dark()) {
            p.displayClientMessage(Component.literal("The train rushes through the dark..."), true);
        } else if (next != null) p.displayClientMessage(Component.literal("Next stop: " + name(next)), true);
    }

    /** Where a rider steps out: on the platform beside them, or null between stations. */
    static @Nullable Vec3 platform(RailCar car) {
        var table = table(car.getServer());
        if (table == null) return null;
        var stop = table.at(car.train(), time(car.getServer())).stop();
        return stop == null ? null : beside(car.getServer().overworld(), table, stop, car.position().subtract(centre(table, stop)));
    }

    private static Vec3 centre(Table table, Stop stop) {
        double[] p = table.runs.get(stop.run()).at(stop.s());
        return new Vec3(p[0], p[1] + 1, p[2]);
    }

    /** A free place on a station's platform, {@code along} from where the train's middle stops. */
    private static Vec3 beside(ServerLevel level, Table table, Stop stop, Vec3 along) {
        var from = centre(table, stop);
        var place = place(level.getServer(), stop);
        double[] a = table.runs.get(stop.run()).at(stop.s() - 2), b = table.runs.get(stop.run()).at(stop.s() + 2);
        double x = -(b[2] - a[2]) / 4, z = (b[0] - a[0]) / 4;
        double side = place != null && x * (place.getX() - from.x) + z * (place.getZ() - from.z) < 0 ? -1 : 1;
        for (double off = 4.5; off < 9; off++)
            for (double way : new double[]{side, -side})
                for (int up = 3; up >= -2; up--) {
                    var p = BlockPos.containing(from.x + along.x + x * way * off, from.y + up, from.z + along.z + z * way * off);
                    if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                            && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)) return Vec3.atBottomCenterOf(p);
                }
        return place != null ? Vec3.atBottomCenterOf(place) : from.add(along);
    }

    /** Leaves the train for good, for whoever logs out: they come back on the platform of the next station. */
    private static void setDown(ServerPlayer p) {
        var seat = SEATS.remove(p.getUUID());
        if (seat == null) return;
        var table = table(p.server);
        if (table == null) return;
        var at = table.at(seat.train, time(p.server));
        var stop = at.stop() != null ? at.stop() : table.next(at.leg());
        p.stopRiding();
        if (stop == null) return;
        var place = place(p.server, stop);
        var to = place != null ? Vec3.atBottomCenterOf(place) : beside(p.server.overworld(), table, stop, Vec3.ZERO);
        p.setPos(to);
        p.resetFallDistance();
    }

    // ---- stations ----

    static String name(Stop stop) {
        return Character.toUpperCase(stop.town().charAt(0)) + stop.town().substring(1);
    }

    private static @Nullable BlockPos place(MinecraftServer server, Stop stop) {
        var place = QuestPlaces.of(server).get(stop.town() + "_station");
        return place == null || place.dimension() != Level.OVERWORLD ? null : place.pos();
    }

    static MutableComponent text(Table table, Stop stop, double time) {
        int left = table.until(stop, time);
        var out = Component.literal(name(stop) + " Station\n").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(left == 0 ? "The train is here: right-click it\n" : "Next train in " + clock(left) + "\n").withStyle(left == 0 ? ChatFormatting.GREEN : ChatFormatting.WHITE));
        int i = table.stops.indexOf(stop), n = table.stops.size();
        for (int k = 1; k < n; k++) {
            var to = table.stops.get((i + k) % n);
            out.append(Component.literal((k == 1 ? "" : "\n") + name(to) + "  " + clock(table.ride(stop, to))).withStyle(ChatFormatting.GRAY));
        }
        return out;
    }

    private static String clock(int ticks) {
        int s = (ticks + 19) / 20;
        return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    }

    /** Keeps the boards up where players are, and calls the train out to whoever stands by it. */
    private static void boards(ServerLevel level, Table table, double time) {
        var here = new HashSet<ServerPlayer>();
        for (var stop : table.stops) {
            var at = place(level.getServer(), stop);
            if (at == null) continue;
            here.clear();
            for (var p : level.players()) if (p.distanceToSqr(Vec3.atCenterOf(at)) < BOARD * BOARD) here.add(p);
            if (here.isEmpty() || !level.isPositionEntityTicking(at)) continue;
            board(level, at, text(table, stop, time));
            if (table.until(stop, time) > 0) continue;
            var middle = centre(table, stop);
            for (var p : here) if (!p.isPassenger() && p.distanceToSqr(middle) < 22 * 22) {
                var next = table.next(table.at(standing(table, stop, time), time).leg());
                p.displayClientMessage(Component.literal("Right-click the train to ride" + (next == null ? "" : " to " + name(next))), true);
            }
        }
    }

    private static int standing(Table table, Stop stop, double time) {
        for (int t = 0; t < table.trains(); t++) if (table.at(t, time).stop() == stop) return t;
        return 0;
    }

    private static void board(ServerLevel level, BlockPos at, Component text) {
        var there = level.getEntitiesOfClass(Display.TextDisplay.class, new AABB(at).inflate(5), e -> e.getTags().contains(BOARD_TAG));
        for (int i = 1; i < there.size(); i++) there.get(i).discard();
        var tag = there.isEmpty() ? new CompoundTag() : there.getFirst().saveWithoutId(new CompoundTag());
        tag.putString("text", Component.Serializer.toJson(text, level.registryAccess()));
        if (!there.isEmpty()) {
            there.getFirst().load(tag);
            return;
        }
        tag.putString("id", "minecraft:text_display");
        tag.putString("billboard", "center");
        tag.putString("alignment", "center");
        tag.putInt("line_width", 220);
        tag.putInt("background", 0xC0121A24);
        var board = EntityType.create(tag, level).orElse(null);
        if (board == null) return;
        board.moveTo(at.getX() + .5, at.getY() + 2.6, at.getZ() + .5, 0, 0);
        board.addTag(BOARD_TAG);
        level.addFreshEntity(board);
    }
}
