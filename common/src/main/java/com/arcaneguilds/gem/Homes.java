package com.arcaneguilds.gem;

import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.staff.StaffSetups;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * {@code /home}: 2 to 5 places by mage rank, and up to three more from the gem shop. Homes are in Earth Land, on land
 * the player may build on. Going home has the same rules as {@code /spawn}: a warm-up standing still, not in or
 * shortly after a fight, the shared wait between teleports and the kick for too many tries.
 */
public final class Homes {
    private Homes() {}

    static final int WARM_UP = 3 * 20;
    private static final double DRIFT = .6;

    private record Trip(String home, Vec3 from, long at) {}

    private static final Map<UUID, Trip> TRIPS = new HashMap<>();

    static void init() {
        TickEvent.SERVER_POST.register(Homes::tick);
        PlayerEvent.PLAYER_QUIT.register(p -> TRIPS.remove(p.getUUID()));
        LifecycleEvent.SERVER_STOPPED.register(s -> TRIPS.clear());
    }

    /** How many homes this player may have. */
    public static int allowed(ServerPlayer p) {
        int level = com.arcaneguilds.magic.Casting.state(p).level();
        return GemRules.homes(MageRank.forLevel(level).ordinal()) + GemData.get(p.server).of(p.getUUID()).homesBought;
    }

    private static int no(ServerPlayer p, String key, Object... args) {
        p.sendSystemMessage(Gems.text("home." + key, args).withStyle(ChatFormatting.RED));
        return 0;
    }

    static int set(ServerPlayer p, String raw) {
        if (StaffSetups.testing(p)) return no(p, "testing");
        String name = GemRules.homeName(raw);
        if (name.isEmpty()) return no(p, "name");
        if (p.level().dimension() != Level.OVERWORLD) return no(p, "earthland");
        if (Land.closedTo(p, p.blockPosition())) return no(p, "land");
        if (!p.onGround()) return no(p, "ground");
        var homes = GemData.get(p.server).edit(p.getUUID()).homes;
        int most = allowed(p);
        if (!homes.containsKey(name) && homes.size() >= most) return no(p, "full", most);
        homes.put(name, new GemData.Home(p.level().dimension().location().toString(), p.getX(), p.getY(), p.getZ(), p.getYRot()));
        p.sendSystemMessage(Gems.text("home.set", name, homes.size(), most).withColor(Gems.COLOUR));
        return 1;
    }

    /**
     * Copies the homes a player had in FTB Essentials, once: name to {@code dim}, {@code x}, {@code y}, {@code z} and
     * perhaps {@code yRot}. All of them come, even past the most they may have; they can't set another until they are
     * below it. Only those outside Earth Land stay behind, because ours can't be there.
     */
    public static void bring(ServerPlayer p, net.minecraft.nbt.CompoundTag theirs) {
        var data = GemData.get(p.server);
        if (theirs.isEmpty() || data.of(p.getUUID()).homesBrought) return;
        var person = data.edit(p.getUUID());
        person.homesBrought = true;
        var came = new java.util.ArrayList<String>();
        var left = new java.util.ArrayList<String>();
        var level = p.server.overworld();
        for (String name : new java.util.TreeSet<>(theirs.getAllKeys())) {
            var t = theirs.getCompound(name);
            String dim = t.getString("dim");
            if (!dim.equals(Level.OVERWORLD.location().toString())) {
                left.add(name);
                continue;
            }
            // it kept only the block: stand on what is less than a block high there, such as a slab or a carpet
            var at = new BlockPos(t.getInt("x"), t.getInt("y"), t.getInt("z"));
            var shape = level.getBlockState(at).getCollisionShape(level, at);
            double up = shape.isEmpty() ? 0 : shape.max(net.minecraft.core.Direction.Axis.Y);
            String ours = GemRules.freeHomeName(name, person.homes.keySet());
            person.homes.put(ours, new GemData.Home(dim, at.getX() + .5, at.getY() + (up < 1 ? up : 0), at.getZ() + .5, t.getFloat("yRot")));
            came.add(ours);
        }
        com.mojang.logging.LogUtils.getLogger().info("Copied {}'s homes from FTB Essentials: {}; left behind: {}", p.getGameProfile().getName(), came, left);
        if (!came.isEmpty()) p.sendSystemMessage(Gems.text("home.brought", String.join(", ", came)).withColor(Gems.COLOUR));
        if (!left.isEmpty()) no(p, "left", String.join(", ", left));
    }

    static int delete(ServerPlayer p, String raw) {
        String name = GemRules.homeName(raw);
        if (GemData.get(p.server).edit(p.getUUID()).homes.remove(name) == null) return no(p, "none", raw);
        p.sendSystemMessage(Gems.text("home.deleted", name).withColor(Gems.COLOUR));
        return 1;
    }

    /** {@code /home} alone: the only home, or a list to click. */
    static int list(ServerPlayer p) {
        var homes = GemData.get(p.server).of(p.getUUID()).homes;
        if (homes.isEmpty()) {
            p.sendSystemMessage(Gems.text("home.empty", allowed(p)).withColor(Gems.COLOUR));
            return 0;
        }
        if (homes.size() == 1) return go(p, homes.keySet().iterator().next());
        var line = Gems.text("home.list", homes.size(), allowed(p)).withColor(Gems.COLOUR);
        for (String name : homes.keySet())
            line.append(" ").append(com.arcaneguilds.core.launch.Welcome.button(Component.literal(name), "/home " + name));
        p.sendSystemMessage(line);
        return homes.size();
    }

    static int go(ServerPlayer p, String raw) {
        String name = GemRules.homeName(raw);
        var home = GemData.get(p.server).of(p.getUUID()).homes.get(name);
        if (home == null) return no(p, "none", raw);
        String stays = EdolasSpawn.tryLeaving(p);    // counts the try, also while already on the way
        if (stays == null && TRIPS.containsKey(p.getUUID())) return no(p, "going");
        if (Duels.inDuel(p)) return no(p, "fight");
        if (stays == null) stays = EdolasSpawn.refusal(p);       // Tartaros and other places /spawn doesn't work from, practice
        if (stays != null) {
            p.sendSystemMessage(Component.literal(stays).withStyle(ChatFormatting.RED));
            return 0;
        }
        TRIPS.put(p.getUUID(), new Trip(name, p.position(), p.server.getTickCount() + WARM_UP));
        p.displayClientMessage(Gems.text("home.wait", name).withColor(Gems.COLOUR), true);
        return 1;
    }

    private static void tick(MinecraftServer server) {
        if (TRIPS.isEmpty()) return;
        for (var it = TRIPS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            var p = server.getPlayerList().getPlayer(e.getKey());
            var trip = e.getValue();
            if (p == null || p.isDeadOrDying()) {
                it.remove();
            } else if (p.position().distanceTo(trip.from) > DRIFT || p.hurtTime > 0 || Duels.inDuel(p) || EdolasSpawn.refusal(p) != null) {
                it.remove();
                p.displayClientMessage(Gems.text("home.stopped").withStyle(ChatFormatting.RED), true);
            } else if (server.getTickCount() >= trip.at) {
                it.remove();
                arrive(p, trip.home);
            }
        }
    }

    private static void arrive(ServerPlayer p, String name) {
        var home = GemData.get(p.server).of(p.getUUID()).homes.get(name);
        if (home == null) return;
        var where = ResourceLocation.tryParse(home.dim());
        var level = where == null ? null : p.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, where));
        if (level == null) {
            no(p, "gone", name);
            return;
        }
        var at = BlockPos.containing(home.x(), home.y() + .01, home.z());
        level.getChunk(at);
        // somebody claimed the land since, or built the place shut
        if (Land.closedTo(p, level, at)) no(p, "land_now", name);
        else if (!level.noCollision(p, p.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(home.x(), home.y() + .01, home.z()))) no(p, "blocked", name);
        else {
            p.stopRiding();
            p.teleportTo(level, home.x(), home.y(), home.z(), home.yaw(), 0);
            p.resetFallDistance();
            EdolasSpawn.arrived(p);
            level.playSound(null, at, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .4f, 1.4f);
            p.displayClientMessage(Gems.text("home.here", name).withColor(Gems.COLOUR), true);
        }
    }
}
