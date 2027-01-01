package com.arcaneguilds.world.edolas;

import com.arcaneguilds.world.edolas.warp.OutsideTravel;
import com.arcaneguilds.world.edolas.warp.WarpLimiter;
import com.arcaneguilds.world.edolas.warp.WarpRules;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * E1.5: getting home. {@code /spawn} takes you to the Overworld spawn from Earth Land, Edolas, the Sky
 * Bank or the Dark Cube after a 1-second warm-up (cancelled by moving, being hurt or fighting). It's blocked within 15 seconds
 * of a fight. Every teleport shares a 5-second wait and a spam limit ({@link WarpLimiter}). Dying in Edolas brings you
 * back at the Edolas arrival point, not your bed.
 */
public final class EdolasSpawn {
    public static final int WARMUP_TICKS = 20, COMBAT_TICKS = 15 * 20;
    /** How far you may drift during the warm-up (looking around is fine, walking is not). */
    public static final double MOVE_TOLERANCE = 0.5;

    /** Where a warm-up goes: home to spawn (/spawn), Edolas (/warp edolas, E4.5), the Sky Bank (/warp bank), the Training Grounds (/warp training) the Quest Village (/warp quests) or where the tracked quest leads (/drive). */
    private enum To { HOME, EDOLAS, BANK, TRAINING, QUESTS, RIDE, TOWN }

    private record Warmup(Vec3 from, long until, To to) {
        /** Whether the player is already where this warm-up goes (it is then dropped). */
        boolean arrived(ServerPlayer p) {
            return switch (to) {
                case EDOLAS -> Edolas.contains(p);
                case BANK -> com.arcaneguilds.world.bank.SkyBank.at(p);
                case RIDE, TOWN -> false;      // checked again when it leaves
                case QUESTS -> false;    // from anywhere in the village back to its gate
                case TRAINING -> false;  // from one end of the grounds back to its landing
                case HOME -> false;  // /spawn also works from elsewhere in the Overworld
            };
        }

        String what() {
            return to == To.HOME ? "Return" : to == To.RIDE ? "Ride" : "Warp";
        }

        /** Said on arrival, or null where the arrival already says it in chat. */
        String there() {
            return switch (to) {
                case EDOLAS -> "Welcome to Edolas.";
                case TRAINING -> "Welcome to the Training Grounds.";
                case QUESTS -> "Welcome to the Quest Village.";
                case RIDE -> "You've arrived.";
                case TOWN -> "Welcome to town.";
                case HOME, BANK -> null;
            };
        }

        String countdown(long secs) {
            return switch (to) {
                case EDOLAS -> "Warping to Edolas in " + secs + "s. Don't move.";
                case BANK -> "Warping to the Sky Bank in " + secs + "s. Don't move.";
                case QUESTS -> "Warping to the Quest Village in " + secs + "s. Don't move.";
                case RIDE -> "The magic four-wheeler leaves in " + secs + "s. Don't move.";
                case TOWN -> "Off to town in " + secs + "s. Don't move.";
                case TRAINING -> "Warping to the Training Grounds in " + secs + "s. Don't move.";
                case HOME -> "Returning to spawn in " + secs + "s. Don't move.";
            };
        }
    }

    private static final Map<UUID, Warmup> warmups = new HashMap<>();
    private static final Map<UUID, Long> lastCombat = new HashMap<>();
    private static final Map<UUID, WarpLimiter> limiters = new HashMap<>();
    private static final Set<UUID> diedInEdolas = new HashSet<>(), respawning = new HashSet<>();

    private EdolasSpawn() {}

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    private static void bar(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    public static void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("spawn").executes(c -> spawn(c.getSource().getPlayerOrException())));
        // Not /ride: Minecraft has a staff command by that name, and players would be refused.
        dispatcher.register(Commands.literal("drive").executes(c -> ride(c.getSource().getPlayerOrException())));
        dispatcher.register(Commands.literal("town").executes(c -> town(c.getSource().getPlayerOrException())));
        dispatcher.register(Commands.literal("warp")
                .executes(c -> listWarps(c.getSource().getPlayerOrException()))
                .then(Commands.literal(WarpRules.EDOLAS)
                        .executes(c -> warpEdolas(c.getSource().getPlayerOrException())))
                .then(Commands.literal(WarpRules.BANK)
                        .executes(c -> warpBank(c.getSource().getPlayerOrException())))
                .then(Commands.literal(WarpRules.TRAINING)
                        .executes(c -> warpTraining(c.getSource().getPlayerOrException())))
                .then(Commands.literal(WarpRules.QUESTS)
                        .executes(c -> warpQuests(c.getSource().getPlayerOrException()))));
        dispatcher.register(Commands.literal("edolas").requires(s -> s.hasPermission(2))
                .then(AnimaGate.command())
                .then(Commands.literal("warp")
                        .executes(c -> {
                            boolean open = EdolasData.get(c.getSource().getServer()).warpOpen();
                            c.getSource().sendSuccess(() -> Component.literal("/warp edolas is " + (open ? "open." : "closed.")), false);
                            return 1;
                        })
                        .then(Commands.literal("open").executes(c -> setWarp(c.getSource(), true)))
                        .then(Commands.literal("close").executes(c -> setWarp(c.getSource(), false))))
                .then(GateQuest.wandererCommand())
                .then(GateQuest.riftCommand())
                .then(com.arcaneguilds.world.edolas.lacrima.BlackMarket.command())
                .then(com.arcaneguilds.world.edolas.hall.GuildHall.command())
                .then(com.arcaneguilds.world.edolas.parkour.Parkour.command())
                .then(com.arcaneguilds.world.edolas.faction.Factions.command())
                .then(com.arcaneguilds.world.edolas.wanted.Wanted.command())
                .then(com.arcaneguilds.world.edolas.arms.Legendaries.command())
                .then(com.arcaneguilds.world.edolas.mobs.EdolasMobs.command())
                .then(com.arcaneguilds.world.edolas.sky.SkyIslands.command())
                .then(com.arcaneguilds.world.edolas.counterpart.CounterpartQuest.command())
                .then(com.arcaneguilds.world.edolas.boss.Bosses.command())
                .then(com.arcaneguilds.world.edolas.raid.Raid.command())
                .then(com.arcaneguilds.world.edolas.city.RoyalCity.command())
                .then(com.arcaneguilds.world.edolas.rift.AnimaRift.command())
                .then(com.arcaneguilds.world.edolas.finale.Finale.command())
                .then(com.arcaneguilds.world.edolas.station.Stations.command())
                .then(com.arcaneguilds.world.edolas.journey.Journey.command())
                .then(Commands.literal("reserves")
                        .executes(c -> {
                            var r = com.arcaneguilds.world.edolas.lacrima.MagicReserves.get(c.getSource().getServer());
                            c.getSource().sendSuccess(() -> Component.literal(r.label()), false);
                            return 1;
                        })
                        .then(Commands.literal("reload").executes(c -> {
                            com.arcaneguilds.world.edolas.lacrima.MagicReserves.loadRates(c.getSource().getServer());
                            var r = com.arcaneguilds.world.edolas.lacrima.MagicReserves.rates();
                            c.getSource().sendSuccess(() -> Component.literal("Reserve rates: " + r), true);
                            return 1;
                        }))
                        .then(Commands.literal("sign").executes(c -> {
                            var p = c.getSource().getPlayerOrException();
                            com.arcaneguilds.world.edolas.lacrima.MagicReserves.get(c.getSource().getServer())
                                    .placeSign(c.getSource().getServer(), p.serverLevel(), p.blockPosition(), p.getYRot());
                            c.getSource().sendSuccess(() -> Component.literal("Reserves sign placed; it updates every 10 seconds."), true);
                            return 1;
                        }))
                        .then(Commands.literal("set").then(Commands.argument("percent",
                                com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(0, 100)).executes(c -> {
                            var server = c.getSource().getServer();
                            var r = com.arcaneguilds.world.edolas.lacrima.MagicReserves.get(server);
                            r.set(server, com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(c, "percent"));
                            c.getSource().sendSuccess(() -> Component.literal(r.label()), true);
                            return 1;
                        }))))
                .then(spawnpointCommand("spawnpoint"))
                .then(spawnpointCommand("arrival")));          // its older name
    }

    /** How far outside the Royal City {@code /edolas spawnpoint city} looks, unless told otherwise. */
    static final int FROM_CITY = 200;

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> spawnpointCommand(String name) {
        return Commands.literal(name)
                .then(Commands.literal("set").executes(c -> setSpawnpoint(c.getSource().getPlayerOrException())))
                .then(Commands.literal("city").executes(c -> spawnpointByCity(c.getSource(), FROM_CITY))
                        .then(Commands.argument("blocks", com.mojang.brigadier.arguments.IntegerArgumentType.integer(16, 2000))
                                .executes(c -> spawnpointByCity(c.getSource(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "blocks")))))
                .executes(c -> {
                    var server = c.getSource().getServer();
                    var edolas = server.getLevel(Edolas.LEVEL);
                    if (edolas == null) return 0;
                    var pos = EdolasData.get(server).arrival(edolas);
                    c.getSource().sendSuccess(() -> Component.literal("Players arrive in Edolas at " + pos.toShortString() + "."), false);
                    return 1;
                });
    }

    /** Players arrive where staff stand, facing the same way. Needs a floor, so nobody is dropped through the air. */
    static int setSpawnpoint(ServerPlayer p) {
        if (!Edolas.contains(p)) {
            p.sendSystemMessage(Component.literal("Stand in Edolas to set its spawnpoint."));
            return 0;
        }
        BlockPos at = p.blockPosition();
        if (!EdolasData.firm(p.serverLevel(), at)) {
            p.sendSystemMessage(Component.literal("There is no solid ground under you. Land first, then set the spawnpoint."));
            return 0;
        }
        EdolasData.get(p.server).setArrival(at, Math.round(p.getYRot() / 45f) * 45f);
        p.sendSystemMessage(Component.literal("Players now arrive in Edolas at " + at.toShortString() + ", facing the way you do."));
        return 1;
    }

    /**
     * Puts the spawnpoint on solid ground {@code blocks} outside the Royal City, facing it. The city is the box that
     * {@code /edolas city build} or {@code /edolas faction city} marked; with none, it is where the staff member stands.
     */
    static int spawnpointByCity(CommandSourceStack src, int blocks) {
        var server = src.getServer();
        var edolas = server.getLevel(Edolas.LEVEL);
        if (edolas == null) return 0;
        var w = com.arcaneguilds.world.edolas.faction.FactionWorld.get(server);
        BlockPos min = w.cityMin, max = w.cityMax;
        if (min == null || max == null) {
            if (src.getPlayer() == null || !Edolas.contains(src.getPlayer())) {
                src.sendFailure(Component.literal("No Royal City is marked. Stand in the middle of it in Edolas and run this again, or mark it with /edolas faction city <from> <to>."));
                return 0;
            }
            min = max = src.getPlayer().blockPosition();
        }
        var data = EdolasData.get(server);
        BlockPos at = EdolasData.outside(edolas, min, max, blocks, data.arrival(edolas));
        if (at == null) {
            src.sendFailure(Component.literal("No solid ground " + blocks + " blocks from the city. Try another distance, or stand on a spot and use /edolas spawnpoint set."));
            return 0;
        }
        double dx = (min.getX() + max.getX()) / 2.0 - at.getX(), dz = (min.getZ() + max.getZ()) / 2.0 - at.getZ();
        data.setArrival(at, (float) Math.toDegrees(Math.atan2(dz, dx)) - 90);
        src.sendSuccess(() -> Component.literal("Players now arrive in Edolas at " + at.toShortString() + ", " + blocks
                + " blocks outside the Royal City and facing it."), true);
        return 1;
    }

    /** Why /spawn can't start right now, or null if it can: the travel rules, and it also gets you out of the Dark Cube. */
    public static String spawnRefusal(ServerPlayer p) {
        return com.arcaneguilds.world.tartaros.Tartaros.contains(p)
                ? WarpRules.spawn(true, false, warmingUp(p), combatLeft(p), waitLeft(p)) : refusal(p);
    }

    /** Why /home and other mods' teleports can't start right now, or null if they can: from the Overworld and Edolas only. */
    public static String refusal(ServerPlayer p) {
        return WarpRules.spawn(p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD || Edolas.contains(p),
                com.arcaneguilds.magic.PracticeArena.active(p), warmingUp(p), combatLeft(p), waitLeft(p));
    }

    /** Ticks until this player's last fight stops blocking travel (0 or less: none). */
    public static long combatLeft(ServerPlayer p) {
        Long fought = lastCombat.get(p.getUUID());
        return fought == null ? 0 : COMBAT_TICKS - (now(p.server) - fought);
    }

    /** Ticks of the wait after this player's last teleport still to go (0: none). */
    private static long waitLeft(ServerPlayer p) {
        var limiter = limiters.get(p.getUUID());
        return limiter == null ? 0 : limiter.waitLeft(now(p.server));
    }

    /**
     * Counts a typed teleport command towards the spam limit, whether or not it then goes ahead. One too many kicks
     * the player and returns true. Tries during a fight are refused but never counted: a kick would be a way out of
     * it. Staff and the owner of a singleplayer world are never kicked.
     */
    private static boolean attempt(ServerPlayer p) {
        if (combatLeft(p) > 0 || p.hasPermissions(2) || p.server.isSingleplayerOwner(p.getGameProfile())) return false;
        int tries = limiter(p).attempt(now(p.server));
        if (tries < WarpLimiter.MAX_ATTEMPTS) {
            if (tries == WarpLimiter.WARN_ATTEMPTS)
                p.sendSystemMessage(Component.literal(WarpRules.WARNING).withStyle(net.minecraft.ChatFormatting.RED));
            return false;
        }
        limiters.remove(p.getUUID());
        warmups.remove(p.getUUID());
        com.mojang.logging.LogUtils.getLogger().info("Kicked {} for {} teleport tries in {} seconds",
                p.getGameProfile().getName(), tries, WarpLimiter.WINDOW_TICKS / 20);
        p.connection.disconnect(Component.literal(WarpRules.KICKED));
        return true;
    }

    private static WarpLimiter limiter(ServerPlayer p) {
        return limiters.computeIfAbsent(p.getUUID(), id -> new WarpLimiter());
    }

    /** A teleport of any kind just took this player somewhere: the wait before the next one starts. */
    public static void arrived(ServerPlayer p) {
        limiter(p).arrived(now(p.server));
        com.arcaneguilds.magic.cosmetic.Entrances.arrived(p);
    }

    /** Counts a teleport that isn't one of the warps here (/port, another mod's). Why it can't start, or null if it can. */
    public static String tryLeaving(ServerPlayer p) {
        return attempt(p) ? WarpRules.KICKED : WarpRules.timers(warmingUp(p), combatLeft(p), waitLeft(p));
    }

    private static long secs(long ticks) {
        return (ticks + 19) / 20;
    }

    public static int spawn(ServerPlayer p) {
        if (attempt(p)) return 0;
        String no = spawnRefusal(p);
        if (no != null) {
            bar(p, no);
            return 0;
        }
        var w = new Warmup(p.position(), now(p.server) + WARMUP_TICKS, To.HOME);
        warmups.put(p.getUUID(), w);
        ready(p, w.to);
        bar(p, w.countdown(secs(WARMUP_TICKS)));
        return 1;
    }

    private static int setWarp(CommandSourceStack source, boolean open) {
        EdolasData.get(source.getServer()).setWarpOpen(open);
        source.sendSuccess(() -> Component.literal("/warp edolas is now " + (open ? "open." : "closed (the Rift Gate still works).")), true);
        return 1;
    }

    private static int listWarps(ServerPlayer p) {
        String edolas = edolasRefusal(p), home = spawnRefusal(p);
        p.sendSystemMessage(Component.literal("Warps:"));
        p.sendSystemMessage(Component.literal(" /warp edolas - " + (edolas == null ? "ready" : edolas)));
        p.sendSystemMessage(Component.literal(" /spawn - " + (home == null ? "ready" : home)));
        String bank = bankRefusal(p);
        p.sendSystemMessage(Component.literal(" /warp bank - " + (bank == null ? "ready" : bank)));
        String training = trainingRefusal(p, waitLeft(p));
        p.sendSystemMessage(Component.literal(" /warp training - " + (training == null ? "ready" : training)));
        String quests = questsRefusal(p, waitLeft(p));
        p.sendSystemMessage(Component.literal(" /warp quests - " + (quests == null ? "ready" : quests)));
        return 1;
    }

    /** E4.5: why /warp edolas can't start right now, or null if it can. */
    public static String edolasRefusal(ServerPlayer p) {
        return edolasRefusal(p, waitLeft(p));
    }

    private static String edolasRefusal(ServerPlayer p, long waitLeft) {
        return WarpRules.edolas(
                Edolas.contains(p), EdolasData.get(p.server).warpOpen(), p.hasPermissions(2),
                AnimaGate.refusal(p, false), warmingUp(p),
                combatLeft(p), waitLeft);
    }

    /** /warp edolas: the Anima Gate from anywhere, after a 1-second warm-up. */
    public static int warpEdolas(ServerPlayer p) {
        if (attempt(p)) return 0;
        String no = edolasRefusal(p);
        if (no != null) {
            bar(p, no);
            return 0;
        }
        var w = new Warmup(p.position(), now(p.server) + WARMUP_TICKS, To.EDOLAS);
        warmups.put(p.getUUID(), w);
        ready(p, w.to);
        bar(p, w.countdown(secs(WARMUP_TICKS)));
        return 1;
    }

    /** Why /warp bank can't start right now, or null if it can. */
    public static String bankRefusal(ServerPlayer p) {
        return bankRefusal(p, waitLeft(p));
    }

    private static String bankRefusal(ServerPlayer p, long waitLeft) {
        return WarpRules.bank(
                com.arcaneguilds.world.bank.SkyBank.built(p.server), p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD,
                com.arcaneguilds.world.bank.SkyBank.at(p), warmingUp(p),
                combatLeft(p), waitLeft);
    }

    /** /warp bank: the Sky Bank's arrival plaza, after a 1-second warm-up. */
    public static int warpBank(ServerPlayer p) {
        if (attempt(p)) return 0;
        String no = bankRefusal(p);
        if (no != null) {
            bar(p, no);
            return 0;
        }
        var w = new Warmup(p.position(), now(p.server) + WARMUP_TICKS, To.BANK);
        warmups.put(p.getUUID(), w);
        ready(p, w.to);
        bar(p, w.countdown(secs(WARMUP_TICKS)));
        return 1;
    }

    private static String trainingRefusal(ServerPlayer p, long waitLeft) {
        return WarpRules.training(com.arcaneguilds.quest.TrainingGrounds.stands(p.server),
                p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD,
                com.arcaneguilds.magic.PracticeArena.active(p), warmingUp(p), combatLeft(p), waitLeft);
    }

    /** /warp training: the landing of the Training Grounds, after a 1-second warm-up. */
    public static int warpTraining(ServerPlayer p) {
        if (attempt(p)) return 0;
        String no = trainingRefusal(p, waitLeft(p));
        if (no != null) {
            bar(p, no);
            return 0;
        }
        var w = new Warmup(p.position(), now(p.server) + WARMUP_TICKS, To.TRAINING);
        warmups.put(p.getUUID(), w);
        ready(p, w.to);
        bar(p, w.countdown(secs(WARMUP_TICKS)));
        return 1;
    }

    private static void trainingNow(ServerPlayer p) {
        String no = trainingRefusal(p, 0);
        if (no != null) {
            bar(p, no);
            return;
        }
        bar(p, "");
        com.arcaneguilds.quest.TrainingGrounds.arrive(p);
    }

    private static String questsRefusal(ServerPlayer p, long waitLeft) {
        return WarpRules.quests(com.arcaneguilds.quest.QuestVillage.stands(p.server),
                p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD,
                com.arcaneguilds.magic.PracticeArena.active(p), warmingUp(p), combatLeft(p), waitLeft);
    }

    /** /warp quests: the gate of the Quest Village, after a 1-second warm-up. */
    public static int warpQuests(ServerPlayer p) {
        if (attempt(p)) return 0;
        String no = questsRefusal(p, waitLeft(p));
        if (no != null) {
            bar(p, no);
            return 0;
        }
        var w = new Warmup(p.position(), now(p.server) + WARMUP_TICKS, To.QUESTS);
        warmups.put(p.getUUID(), w);
        ready(p, w.to);
        bar(p, w.countdown(secs(WARMUP_TICKS)));
        return 1;
    }

    private static String rideRefusal(ServerPlayer p, long waitLeft) {
        return WarpRules.ride(com.arcaneguilds.quest.Rides.refusal(p), warmingUp(p), combatLeft(p), waitLeft);
    }

    /** /drive: from one quest stop to where the tracked quest leads, after a 1-second warm-up. */
    public static int ride(ServerPlayer p) {
        if (attempt(p)) return 0;
        if (com.arcaneguilds.quest.SpiritQuests.returns(p)) return com.arcaneguilds.world.spirit.SpiritWorld.leave(p) ? 1 : 0;
        if (com.arcaneguilds.quest.SpiritQuests.crosses(p)) {
            String wait = WarpRules.ride(null, warmingUp(p), combatLeft(p), 0);
            if (wait == null) return com.arcaneguilds.world.spirit.GateRitual.begin(p);
            bar(p, wait);
            return 0;
        }
        String no = rideRefusal(p, waitLeft(p));
        if (no != null) {
            bar(p, no);
            return 0;
        }
        var w = new Warmup(p.position(), now(p.server) + WARMUP_TICKS, To.RIDE);
        warmups.put(p.getUUID(), w);
        ready(p, w.to);
        bar(p, w.countdown(secs(WARMUP_TICKS)));
        return 1;
    }

    private static void rideNow(ServerPlayer p) {
        String no = rideRefusal(p, 0);
        if (no != null) {
            bar(p, no);
            return;
        }
        bar(p, "");
        com.arcaneguilds.quest.Rides.arrive(p);
    }

    private static String townRefusal(ServerPlayer p, long waitLeft) {
        return WarpRules.ride(com.arcaneguilds.quest.TownLife.refusal(p), warmingUp(p), combatLeft(p), waitLeft);
    }

    /** /town: to the town that has a festival or is under attack, after a 1-second warm-up. */
    public static int town(ServerPlayer p) {
        if (attempt(p)) return 0;
        String no = townRefusal(p, waitLeft(p));
        if (no != null) {
            bar(p, no);
            return 0;
        }
        var w = new Warmup(p.position(), now(p.server) + WARMUP_TICKS, To.TOWN);
        warmups.put(p.getUUID(), w);
        ready(p, w.to);
        bar(p, w.countdown(secs(WARMUP_TICKS)));
        return 1;
    }

    private static void townNow(ServerPlayer p) {
        String no = townRefusal(p, 0);
        if (no != null) {
            bar(p, no);
            return;
        }
        bar(p, "");
        com.arcaneguilds.quest.TownLife.arrive(p);
    }

    private static void questsNow(ServerPlayer p) {
        String no = questsRefusal(p, 0);
        if (no != null) {
            bar(p, no);
            return;
        }
        bar(p, "");
        com.arcaneguilds.quest.QuestVillage.arrive(p);
    }

    public static boolean warmingUp(ServerPlayer p) {
        return warmups.containsKey(p.getUUID()) || OutsideTravel.warmingUp(p);
    }

    public static void tick(MinecraftServer server) {
        if (!respawning.isEmpty()) {
            for (UUID id : respawning) {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p != null && p.isAlive()) toArrival(p);
            }
            respawning.clear();
        }
        if (warmups.isEmpty()) return;
        long time = now(server);
        var it = warmups.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Warmup w = e.getValue();
            if (p == null || !p.isAlive() || w.arrived(p)) {
                it.remove();
            } else if (p.position().distanceToSqr(w.from) > MOVE_TOLERANCE * MOVE_TOLERANCE) {
                it.remove();
                bar(p, w.what() + " cancelled: you moved.");
            } else if (time >= w.until && time < w.until + PATIENCE && !ready(p, w.to)) {
                if ((time - w.until) % 20 == 0) bar(p, "Almost there. Don't move.");
            } else if (time >= w.until) {
                it.remove();
                var from = p.level();
                switch (w.to) {
                    case EDOLAS -> warpNow(p);
                    case BANK -> bankNow(p);
                    case TRAINING -> trainingNow(p);
                    case QUESTS -> questsNow(p);
                    case RIDE -> rideNow(p);
                    case TOWN -> townNow(p);
                    case HOME -> home(p);
                }
                if (p.level() != from || p.position().distanceToSqr(w.from) > MOVE_TOLERANCE * MOVE_TOLERANCE) {
                    arrived(p);
                    if (w.there() != null) bar(p, w.there());
                }
            } else if ((w.until - time) % 20 == 0) {
                ready(p, w.to);                              // the land over there is loaded while they wait
                bar(p, w.countdown(secs(w.until - time)));
            }
        }
    }

    /** Longest wait, after the warm-up, for land that is still being made. */
    private static final int PATIENCE = 20 * 15;

    /** Whether the land where this warm-up goes is there; asks for it if it isn't. */
    private static boolean ready(ServerPlayer p, To to) {
        var level = to == To.EDOLAS ? p.server.getLevel(Edolas.LEVEL) : p.server.overworld();
        if (level == null) return true;
        BlockPos at = switch (to) {
            case EDOLAS -> EdolasData.get(p.server).arrival(level);
            case BANK -> com.arcaneguilds.world.bank.SkyBank.spot(p.server, "arrival");
            case TRAINING -> com.arcaneguilds.quest.TrainingGrounds.landing(p.server);
            case QUESTS -> com.arcaneguilds.quest.QuestVillage.landing(p.server);
            case RIDE -> com.arcaneguilds.quest.Rides.goal(p);
            case TOWN -> null;                               // a town with something on is kept loaded
            case HOME -> level.getSharedSpawnPos();
        };
        if (at == null) return true;
        com.arcaneguilds.world.Ahead.load(level, at, 2);
        return com.arcaneguilds.world.Ahead.ready(level, at, 2);
    }

    /** The Overworld world spawn, standing on the ground. */
    public static BlockPos destination(MinecraftServer server) {
        var overworld = server.overworld();
        var spawn = overworld.getSharedSpawnPos();
        overworld.getChunkAt(spawn);  // the ground height of an unloaded chunk reads as the bottom of the world
        return overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn);
    }

    /** Sends a player home now (the guild hall's return ring): same place as /spawn, no warm-up. */
    public static void sendHome(ServerPlayer p) {
        warmups.remove(p.getUUID());
        home(p);
    }

    private static void warpNow(ServerPlayer p) {
        // Staff may have closed the warp, or the gate may have been locked, during the warm-up.
        // The wait only stops new warps, not one already under way.
        String no = edolasRefusal(p, 0);
        if (no != null) {
            bar(p, no);
            return;
        }
        bar(p, "");
        AnimaGate.enter(p);
    }

    private static void bankNow(ServerPlayer p) {
        // the warm-up only blocked the warp; check the rest again (built, still in the Overworld)
        String no = bankRefusal(p, 0);
        if (no != null) {
            bar(p, no);
            return;
        }
        bar(p, "");
        if (com.arcaneguilds.world.bank.SkyBank.arrive(p)) {
            p.sendSystemMessage(Component.literal("Welcome to the Sky Bank. Tellers are inside; the lodestone on the plaza takes you back."));
        }
    }

    private static void home(ServerPlayer p) {
        var to = destination(p.server);
        com.arcaneguilds.world.tartaros.Tartaros.leavingBySpawn(p);
        p.teleportTo(p.server.overworld(), to.getX() + 0.5, to.getY(), to.getZ() + 0.5, p.getYRot(), 0);
        p.resetFallDistance();
        bar(p, ""); // clear the countdown
        p.sendSystemMessage(Component.literal("You're back at spawn."));
    }

    /** Whether the player has exchanged a hit with a hostile mob or another player recently. */
    public static boolean foughtWithin(ServerPlayer player, int ticks) {
        Long fought = lastCombat.get(player.getUUID());
        return fought != null && now(player.server) - fought < ticks;
    }

    /** Hooked to LIVING_HURT: being hurt or fighting cancels a warm-up, and fights with players or hostiles block warps. */
    public static void hurt(LivingEntity victim, DamageSource source) {
        if (victim.level().isClientSide) return;
        com.arcaneguilds.gem.Wayfarer.hurt(victim, source);
        var attacker = source.getEntity();
        if (victim instanceof ServerPlayer p) {
            var w = warmups.remove(p.getUUID());
            if (w != null) bar(p, w.what() + " cancelled: you were hurt.");
            if (attacker instanceof Player || attacker instanceof Enemy) lastCombat.put(p.getUUID(), now(p.server));
        }
        if (attacker instanceof ServerPlayer p && (victim instanceof Player || victim instanceof Enemy)) {
            var w = warmups.remove(p.getUUID());
            if (w != null) bar(p, w.what() + " cancelled: you're in a fight.");
            lastCombat.put(p.getUUID(), now(p.server));
        }
    }

    /** Hooked to LIVING_DEATH. */
    public static void died(LivingEntity entity) {
        if (entity instanceof ServerPlayer p) {
            warmups.remove(p.getUUID());
            if (Edolas.contains(p)) diedInEdolas.add(p.getUUID());
        }
    }

    /** Hooked to PLAYER_RESPAWN: a death in Edolas comes back at the arrival point, never the Overworld bed. */
    public static void respawned(ServerPlayer p, boolean fromEnd) {
        // Move them on the next server tick, once the respawn has fully finished.
        if (!fromEnd && diedInEdolas.remove(p.getUUID())) respawning.add(p.getUUID());
    }

    private static void toArrival(ServerPlayer p) {
        var edolas = p.server.getLevel(Edolas.LEVEL);
        if (edolas == null) return;
        var hall = com.arcaneguilds.world.edolas.hall.GuildHall.respawn(p);  // E2.2: a hall respawn follows the hall
        var data = EdolasData.get(p.server);
        var at = hall != null ? hall : data.landing(edolas);
        p.teleportTo(edolas, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, hall != null ? p.getYRot() : data.facing(p.getYRot()), 0);
    }

    public static void quit(ServerPlayer p) {
        OutsideTravel.forget(p);
        warmups.remove(p.getUUID());
        AnimaGate.quit(p);
    }

    public static void reset() {
        OutsideTravel.reset();
        warmups.clear();
        lastCombat.clear();
        limiters.clear();
        diedInEdolas.clear();
        respawning.clear();
        AnimaGate.reset();
        com.arcaneguilds.world.edolas.lacrima.MagicReserves.reset();
        com.arcaneguilds.world.edolas.hall.GuildHall.reset();
    }

    /** For GameTests: forget this player's fight timer and warp attempts. */
    public static void clearTimers(ServerPlayer p) {
        lastCombat.remove(p.getUUID());
        limiters.remove(p.getUUID());
        warmups.remove(p.getUUID());
        OutsideTravel.forget(p);
    }
}
