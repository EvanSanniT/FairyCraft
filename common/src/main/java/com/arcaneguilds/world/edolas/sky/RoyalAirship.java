package com.arcaneguilds.world.edolas.sky;

import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.faction.Faction;
import com.arcaneguilds.world.edolas.faction.Factions;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.vehicle.EngineTier;
import com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;
import com.arcaneguilds.world.edolas.vehicle.VehicleRegistry;
import com.arcaneguilds.world.edolas.wanted.RoyalSoldier;
import com.arcaneguilds.world.edolas.wanted.WantedRegistry;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * E3.5: the Royal transport airship and its hijack event. Every {@link AirshipRules#INTERVAL} (once Extalia stands)
 * a crewed Royal airship circles Extalia and then sinks back toward the city. Players can catch it in the air and
 * board (six seats; the crew fill the first three). Clear the crew off the ship and the helm is yours: the autopilot
 * lets go, the hold's cargo is yours, and the Royal Army won't forget it.
 */
public final class RoyalAirship {
    public static final String SHIP_TAG = "arcaneguilds_royal_airship";
    public static final String CREW_TAG = "arcaneguilds_airship_crew";

    private static @Nullable List<Vec3> route;
    private static int missing;

    private RoyalAirship() {}

    static @Nullable List<Vec3> route(MinecraftServer server) {
        if (route != null) return route;
        var data = SkyData.get(server);
        var meta = SkyIslands.meta(server);
        if (data.extalia == null || meta == null) return null;
        route = AirshipRules.route(Vec3.atBottomCenterOf(data.extalia), meta.getAsJsonObject("extalia").get("radius").getAsInt());
        return route;
    }

    /** Flies the ship along the route; past the last waypoint it lands (is removed with its crew). */
    static final class Pilot implements LacrimaVehicle.Autopilot {
        @Override
        public void drive(LacrimaVehicle ship) {
            var server = ship.getServer();
            if (server == null) return;
            var r = route(server);
            var data = SkyData.get(server);
            if (r == null || data.leg >= r.size()) {
                ship.simulate(0, 0, 0);
                return;
            }
            Vec3 target = r.get(data.leg);
            if (AirshipRules.reached(ship.position(), target)) {
                data.leg++;
                data.setDirty();
                if (data.leg >= r.size()) {
                    land(server, ship, "The Royal transport sinks back below the clouds toward the city.");
                    return;
                }
                target = r.get(data.leg);
            }
            var c = AirshipRules.steer(ship.getYRot(), ship.speed(), ship.position(), target);
            ship.simulate(c.forward(), c.strafe(), c.pitch());
        }
    }

    /** Lifts a new ship off. Returns it, or null if Extalia isn't built or the level is missing. */
    public static @Nullable LacrimaVehicle launch(MinecraftServer server) {
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        var r = route(server);
        if (level == null || r == null) return null;
        var data = SkyData.get(server);
        var old = current(server);
        if (old != null) land(server, old, null);
        Vec3 at = AirshipRules.launch(r);
        var ship = VehicleRegistry.type(VehicleFrame.ROYAL_AIRSHIP).get().create(level);
        if (ship == null) return null;
        Vec3 first = r.get(0);
        float yaw = (float) Math.toDegrees(Math.atan2(-(first.x - at.x), first.z - at.z));
        ship.moveTo(at.x, at.y, at.z, yaw, 0);
        ship.setEngine(new ItemStack(VehicleRegistry.engine(EngineTier.SKY).get()));
        ship.setFuel(VehicleFrame.ROYAL_AIRSHIP.tank);
        ship.addTag(SHIP_TAG);
        ship.addTag(LacrimaVehicle.EVENT_TAG);
        ship.autopilot = new Pilot();
        level.addFreshEntity(ship);
        crew(level, ship, WantedRegistry.ROYAL_SOLDIER.get());   // the helmsman
        crew(level, ship, WantedRegistry.ROYAL_LANCER.get());
        crew(level, ship, WantedRegistry.ROYAL_RIFLEMAN.get());
        data.ship = ship.getUUID();
        data.leg = 0;
        data.nextFlight = level.getGameTime() + AirshipRules.INTERVAL;
        data.setDirty();
        missing = 0;
        BlockPos p = BlockPos.containing(at);
        tell(level, Component.literal("[Royal Army] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal("A transport airship lifts off to circle Extalia (near " + p.getX() + ", " + p.getY() + ", " + p.getZ()
                        + "). Its hold is full of lacrima.").withStyle(ChatFormatting.WHITE)));
        return ship;
    }

    private static void crew(ServerLevel level, LacrimaVehicle ship, EntityType<? extends RoyalSoldier> type) {
        var s = type.create(level);
        if (s == null) return;
        s.moveTo(ship.getX(), ship.getY(), ship.getZ(), ship.getYRot(), 0);
        s.finalizeSpawn(level, level.getCurrentDifficultyAt(ship.blockPosition()), MobSpawnType.EVENT, null);
        s.setPersistenceRequired();
        s.addTag(CREW_TAG);
        level.addFreshEntity(s);
        s.startRiding(ship, true);
    }

    /** The ship in the air now, if it's loaded. */
    public static @Nullable LacrimaVehicle current(MinecraftServer server) {
        var data = SkyData.get(server);
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        if (data.ship == null || level == null) return null;
        return level.getEntity(data.ship) instanceof LacrimaVehicle v ? v : null;
    }

    /** Ends a flight: the ship and any crew still aboard leave. Riders who aren't crew are set down first. */
    static void land(MinecraftServer server, LacrimaVehicle ship, @Nullable String why) {
        for (var p : List.copyOf(ship.getPassengers())) {
            if (p.getTags().contains(CREW_TAG)) p.discard();
            else p.stopRiding();
        }
        ship.discard();
        var data = SkyData.get(server);
        data.ship = null;
        data.leg = 0;
        data.setDirty();
        if (why != null && ship.level() instanceof ServerLevel level)
            tell(level, Component.literal("[Royal Army] ").withStyle(ChatFormatting.GOLD).append(Component.literal(why).withStyle(ChatFormatting.WHITE)));
    }

    /** {@code p} holds the helm: the ship is theirs. */
    static void hijack(MinecraftServer server, LacrimaVehicle ship, ServerPlayer p) {
        ship.autopilot = null;
        ship.removeTag(SHIP_TAG);
        var data = SkyData.get(server);
        data.ship = null;
        data.leg = 0;
        data.setDirty();
        Factions.change(p, Faction.ROYAL_ARMY, AirshipRules.HIJACK_REP, "seizing a Royal airship");
        give(p, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), AirshipRules.CARGO_SHARDS));
        give(p, new ItemStack(EdolasRegistry.REFINED_CORE.get(), AirshipRules.CARGO_CORES));
        p.level().playSound(null, ship.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 2, 0.6f);
        tell(p.serverLevel(), Component.literal("[Royal Army] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(p.getGameProfile().getName() + " has seized the Royal transport airship!").withStyle(ChatFormatting.RED)));
        p.sendSystemMessage(Component.literal("The helm is yours, and so is the hold: " + AirshipRules.CARGO_SHARDS + " Lacrima Shards and "
                + AirshipRules.CARGO_CORES + " Refined Cores. Keep her fuelled with Shards.").withStyle(ChatFormatting.AQUA));
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    private static void tell(ServerLevel level, Component msg) {
        for (ServerPlayer p : level.players()) p.sendSystemMessage(msg);
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;
        var data = SkyData.get(server);
        if (!data.built) return;
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        if (level == null) return;
        if (com.arcaneguilds.world.edolas.lacrima.Charges.over()) {  // E4.4: no lacrima, no fleet
            var grounded = data.ship == null ? null : current(server);
            if (grounded != null) land(server, grounded, null);
            if (data.ship != null) {
                data.ship = null;
                data.leg = 0;
                data.setDirty();
            }
            return;
        }
        long now = level.getGameTime();
        if (server.getTickCount() % 200 == 0)
            for (var v : level.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(LacrimaVehicle.class),
                    v -> v.getTags().contains(SHIP_TAG)))
                sweep(level, v);
        if (data.nextFlight < 0) {
            data.nextFlight = now + AirshipRules.FIRST;
            data.setDirty();
        }
        if (data.ship == null) {
            // On Peaceful the crew couldn't stay aboard, so the Royal Army keeps its ships home.
            if (now >= data.nextFlight && !level.players().isEmpty() && level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL)
                launch(server);
            return;
        }
        var ship = current(server);
        if (ship == null) {
            // Out of loaded chunks (or gone): give it half a minute, then call the flight over.
            if (++missing > 6) {
                data.ship = null;
                data.leg = 0;
                data.setDirty();
                missing = 0;
            }
            return;
        }
        missing = 0;
        if (ship.autopilot == null) ship.autopilot = new Pilot();  // after a reload
        checkHelm(server, ship);
    }

    /** If a player now holds the helm of the current Royal ship, it's theirs. True if it was seized. */
    public static boolean checkHelm(MinecraftServer server, LacrimaVehicle ship) {
        if (!ship.getTags().contains(SHIP_TAG) || !(ship.getControllingPassenger() instanceof ServerPlayer p)) return false;
        hijack(server, ship, p);
        return true;
    }

    /** A Royal ship that's no longer the current flight (left over from a reload): it goes, crew and all. */
    public static void sweep(ServerLevel level, LacrimaVehicle ship) {
        var data = SkyData.get(level.getServer());
        if (ship.getTags().contains(SHIP_TAG) && !ship.getUUID().equals(data.ship)) land(level.getServer(), ship, null);
    }

    /** Forgets cached state (server stop, tests). */
    public static void reset() {
        route = null;
        missing = 0;
    }

    /** Staff: /edolas sky airship launch|land|status. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("airship")
                .then(Commands.literal("launch").executes(c -> {
                    var ship = launch(c.getSource().getServer());
                    if (ship == null) {
                        c.getSource().sendFailure(Component.literal("Raise Extalia first (/edolas sky build)."));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> Component.literal("The Royal transport is up at " + ship.blockPosition().toShortString() + "."), true);
                    return 1;
                }))
                .then(Commands.literal("land").executes(c -> {
                    var ship = current(c.getSource().getServer());
                    if (ship == null) {
                        c.getSource().sendFailure(Component.literal("No Royal transport is flying (or it isn't loaded)."));
                        return 0;
                    }
                    land(c.getSource().getServer(), ship, "The Royal transport has been recalled.");
                    c.getSource().sendSuccess(() -> Component.literal("Landed."), true);
                    return 1;
                }))
                .then(Commands.literal("status").executes(c -> {
                    var server = c.getSource().getServer();
                    var data = SkyData.get(server);
                    var ship = current(server);
                    var level = server.getLevel(Edolas.LEVEL);
                    long wait = level == null ? 0 : Math.max(0, data.nextFlight - level.getGameTime()) / 20;
                    String s = ship != null ? "Flying at " + ship.blockPosition().toShortString() + ", waypoint " + data.leg
                            + (route != null ? "/" + route.size() : "") + ", " + ship.getPassengers().size() + " aboard."
                            : data.ship != null ? "Flying, out of loaded chunks." : "On the ground; next flight in " + wait + "s.";
                    c.getSource().sendSuccess(() -> Component.literal(s), false);
                    return 1;
                }));
    }
}
