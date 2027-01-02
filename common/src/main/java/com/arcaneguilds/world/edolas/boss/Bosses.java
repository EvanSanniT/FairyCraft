package com.arcaneguilds.world.edolas.boss;

import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.arms.Arms;
import com.arcaneguilds.world.edolas.arms.Legendaries;
import com.arcaneguilds.world.edolas.boss.BossRules.Boss;
import com.arcaneguilds.world.edolas.faction.FactionWorld;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.sky.SkyData;
import com.arcaneguilds.world.edolas.vehicle.EngineTier;
import com.arcaneguilds.world.edolas.vehicle.VehicleRegistry;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

/**
 * E3.7: wakes each captain at its arena when a player comes near, and rewards those who beat it.
 * <ul>
 *   <li>Arenas: the Rose Captain in the middle of the Royal City's streets, the Chief of Staff at the palace end
 *   (the city's north quarter), the Panther Captain beside the Lacrima Isle's crystal, and the Conductor wherever
 *   staff anchor E-Land ({@code /edolas boss anchor conductor}). Staff can move any of them the same way.</li>
 *   <li>One of each at a time. After a defeat it waits {@link BossRules#RESPAWN_TICKS}; if everyone just leaves,
 *   it goes back to waiting with no cooldown.</li>
 *   <li>Rewards: the boss's legendary through {@link Legendaries#grant} (one per player; a player who already owns
 *   it gets 16 Lacrima Shards instead). The Chief of Staff gives a Tier III (Sky) engine blueprint.</li>
 * </ul>
 */
public final class Bosses {
    private static final Logger LOG = LoggerFactory.getLogger("ArcaneGuilds");
    static final int CONSOLATION_SHARDS = 16;

    private Bosses() {}

    // ---- arenas ----

    /** Where {@code b} waits (x and z; y is found on the ground when it wakes), or null if it has no arena yet. */
    public static @Nullable BlockPos anchor(MinecraftServer server, Boss b) {
        var slot = BossData.get(server).slot(b);
        if (slot.anchor != null) return slot.anchor;
        // E2.1 Phase C: a built Royal City has real arenas: the plaza and the palace forecourt.
        if (b.arena == BossRules.Arena.CITY_STREETS || b.arena == BossRules.Arena.PALACE) {
            var spot = com.arcaneguilds.world.edolas.city.RoyalCity.spot(server,
                    b.arena == BossRules.Arena.CITY_STREETS ? "plaza" : "palace_forecourt");
            if (spot != null) return spot;
        }
        var w = FactionWorld.get(server);
        boolean city = w.cityMin != null && w.cityMax != null;
        return switch (b.arena) {
            case CITY_STREETS -> city ? new BlockPos((w.cityMin.getX() + w.cityMax.getX()) / 2, w.cityMax.getY(),
                    (w.cityMin.getZ() + w.cityMax.getZ()) / 2) : null;
            case PALACE -> city ? new BlockPos((w.cityMin.getX() + w.cityMax.getX()) / 2, w.cityMax.getY(),
                    w.cityMin.getZ() + (w.cityMax.getZ() - w.cityMin.getZ()) / 4) : null;
            case LACRIMA_ISLE -> {
                var crystal = SkyData.get(server).crystal;
                yield crystal == null ? null : crystal.offset(0, 0, 14);
            }
            case E_LAND -> null;
            case SKY_BAND -> {
                var extalia = SkyData.get(server).extalia;
                yield extalia == null ? null : extalia.above(HunterRules.PATROL_HEIGHT);
            }
        };
    }

    /** A default anchor brought down (or up) to standing ground. */
    static BlockPos ground(ServerLevel level, BlockPos at) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
        if (y <= level.getMinBuildHeight()) return at;
        if (com.arcaneguilds.quest.QuestWorld.standable(level, at)) return at;                  // the Royal City's own squares
        var open = com.arcaneguilds.world.Ground.nearest(level, new BlockPos(at.getX(), y, at.getZ()), 16, 64);
        if (open != null && at.getY() <= y + 40) return open;
        // On a sky isle the column may be empty below the anchor's height: keep the anchor's own y then.
        return new BlockPos(at.getX(), at.getY() > y + 40 ? at.getY() : y, at.getZ());
    }

    // ---- waking ----

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        if (level == null || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        wake(level);
    }

    /** Wakes every captain whose arena has a challenger near and whose cooldown is over. Public for tests. */
    public static void wake(ServerLevel level) {
        var server = level.getServer();
        var data = BossData.get(server);
        long now = server.overworld().getGameTime();
        for (Boss b : Boss.values()) {
            var slot = data.slot(b);
            BlockPos a = anchor(server, b);
            if (a == null && b != Boss.FAIRY_HUNTER) continue;
            if (slot.alive != null) {
                var e = level.getEntity(slot.alive);
                if (e != null && e.isAlive()) continue;
                // Gone from a loaded arena (killed by /kill, or lost): free the slot. Unloaded: it is still saved there.
                if (e == null && a != null && !level.areEntitiesLoaded(ChunkPos.asLong(a))) continue;
                if (e == null && a == null) continue;  // a roaming hunter with no home: wait for it to load
                slot.alive = null;
                data.setDirty();
            }
            if (now < slot.readyAt) continue;
            if (b == Boss.FAIRY_HUNTER) {
                wakeHunter(level, a);
                continue;
            }
            // Someone on a parkour run isn't a challenger: the Spire Climb passes over the Chief of Staff's forecourt.
            var near = level.getPlayers(p -> !p.isSpectator() && !p.isCreative()
                    && !com.arcaneguilds.world.edolas.parkour.Parkour.running(p)
                    && p.distanceToSqr(a.getX() + 0.5, p.getY(), a.getZ() + 0.5) < BossRules.WAKE * BossRules.WAKE);
            if (near.isEmpty()) continue;
            // A staff anchor is where they stood; a default one is brought to the ground.
            spawn(level, b, slot.anchor != null ? a : ground(level, a), near.size());
        }
    }

    /**
     * E4.1: the Fairy Hunter flies out to the most Wanted player (stars of {@link HunterRules#ANSWERS_STARS}+) anywhere
     * in Edolas, arriving {@link HunterRules#ARRIVE_DISTANCE} away and above; otherwise it takes to its patrol once
     * someone is in the sky band near its home.
     */
    static void wakeHunter(ServerLevel level, @Nullable BlockPos home) {
        ServerPlayer quarry = quarry(level.players());
        if (quarry != null) {
            callHunter(level, quarry);
            return;
        }
        if (home == null) return;
        var near = level.getPlayers(p -> !p.isSpectator() && !p.isCreative() && p.getY() > home.getY() - HunterRules.BAND_BELOW
                && p.distanceToSqr(home.getX() + 0.5, p.getY(), home.getZ() + 0.5) < HunterRules.PATROL_WAKE * HunterRules.PATROL_WAKE);
        if (!near.isEmpty()) spawn(level, Boss.FAIRY_HUNTER, home, near.size());
    }

    /** The most Wanted of {@code players} with at least {@link HunterRules#ANSWERS_STARS} stars, or null. */
    public static @Nullable ServerPlayer quarry(java.util.List<ServerPlayer> players) {
        ServerPlayer quarry = null;
        int most = HunterRules.ANSWERS_STARS - 1;
        for (ServerPlayer p : players) {
            if (p.isSpectator() || p.isCreative()) continue;
            int stars = com.arcaneguilds.world.edolas.wanted.Wanted.stars(p);
            if (stars > most) {
                most = stars;
                quarry = p;
            }
        }
        return quarry;
    }

    /** Sends the Fairy Hunter after {@code quarry}: it arrives on its Legion, away and above. Public for tests and staff. */
    public static @Nullable FairyHunterBoss callHunter(ServerLevel level, ServerPlayer quarry) {
        double a = level.random.nextDouble() * Math.PI * 2;
        int x = (int) (quarry.getX() + Math.cos(a) * HunterRules.ARRIVE_DISTANCE);
        int z = (int) (quarry.getZ() + Math.sin(a) * HunterRules.ARRIVE_DISTANCE);
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int y = Math.min(level.getMaxBuildHeight() - 8, Math.max((int) quarry.getY(), ground) + HunterRules.ARRIVE_HEIGHT);
        if (!(spawn(level, Boss.FAIRY_HUNTER, new BlockPos(x, y, z), challengers(level, quarry.blockPosition())) instanceof FairyHunterBoss e))
            return null;
        e.setTarget(quarry);
        quarry.sendSystemMessage(Component.literal("Your bounty has grown too large. The Crimson Huntress is coming for you.")
                .withStyle(ChatFormatting.DARK_RED));
        return e;
    }

    private static int challengers(ServerLevel level, BlockPos at) {
        return Math.max(1, level.getPlayers(p -> !p.isSpectator() && !p.isCreative()
                && p.distanceToSqr(at.getX(), at.getY(), at.getZ()) < 48 * 48).size());
    }

    /** Wakes {@code b} at {@code at} for {@code players} challengers. Public for staff and tests. */
    public static @Nullable EdolasBoss spawn(ServerLevel level, Boss b, BlockPos at, int players) {
        var e = BossRegistry.type(b).get().create(level);
        if (e == null) return null;
        e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        e.wake(at, players);
        level.addFreshEntity(e);
        if (e instanceof FairyHunterBoss h) h.mountUp(level);
        var slot = BossData.get(level.getServer()).slot(b);
        slot.alive = e.getUUID();
        BossData.get(level.getServer()).setDirty();
        level.playSound(null, at, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3f, 1f);
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(e) < 64 * 64)
                p.sendSystemMessage(Component.literal(switch (b) {
                    case ROSE_CAPTAIN -> "The Thorn Captain steps into the street, sword drawn. Petals drift around him.";
                    case CONDUCTOR -> "The Conductor raises his baton. Every cart in E-Land turns your way.";
                    case CHIEF_OF_STAFF -> "The Lord Steward blocks the palace hall. \"Your orders are cancelled.\"";
                    case PANTHER_CAPTAIN -> "The Ironclaw Captain lands beside the crystal, greatsword on his shoulder.";
                    case FAIRY_HUNTER -> "A Legion screams overhead. The Crimson Huntress rides it, spear lowered.";
                }).withStyle(ChatFormatting.RED));
        LOG.info("[Boss] {} woke at {} for {} player(s)", b.id, at.toShortString(), players);
        return e;
    }

    // ---- the end of a fight ----

    static void defeated(EdolasBoss e) {
        var server = e.getServer();
        if (server == null) return;
        Boss b = e.boss();
        var data = BossData.get(server);
        var slot = data.slot(b);
        slot.alive = null;
        slot.readyAt = server.overworld().getGameTime() + BossRules.RESPAWN_TICKS;
        slot.defeats++;
        data.setDirty();
        float max = e.getMaxHealth();
        int rewarded = 0;
        for (var d : e.dealt().entrySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(d.getKey());
            if (p == null || !BossRules.earned(d.getValue(), max)) continue;
            reward(p, b);
            if (b == Boss.FAIRY_HUNTER) com.arcaneguilds.magic.Armour.rewardBoss(p, "fairy_hunter");
            rewarded++;
        }
        for (ServerPlayer p : ((ServerLevel) e.level()).players())
            if (p.distanceToSqr(e) < 96 * 96)
                p.sendSystemMessage(Component.literal(b.title + " is defeated!").withStyle(ChatFormatting.GOLD));
        LOG.info("[Boss] {} defeated; {} player(s) rewarded", b.id, rewarded);
    }

    static void reward(ServerPlayer p, Boss b) {
        if (b == Boss.FAIRY_HUNTER)
            com.arcaneguilds.world.edolas.vehicle.EngineeringBench.grantReward(p, "magic_four_wheel");
        if (b.drop != null) {
            String name = Arms.name(b.drop);
            if (Legendaries.grant(p, b.drop)) {
                p.sendSystemMessage(Component.literal("You claim the " + name + ".").withStyle(ChatFormatting.LIGHT_PURPLE));
            } else {
                give(p, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), CONSOLATION_SHARDS));
                p.sendSystemMessage(Component.literal("You already carry the " + name + "; you take " + CONSOLATION_SHARDS
                        + " Lacrima Shards instead.").withStyle(ChatFormatting.AQUA));
            }
            return;
        }
        give(p, new ItemStack(VehicleRegistry.blueprint(EngineTier.SKY).get()));
        p.sendSystemMessage(Component.literal("You take the Lord Steward's Tier III engine blueprint.").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) p.drop(s, false);
    }

    /** Everyone left: it goes back to waiting, with no cooldown. */
    static void gaveUp(EdolasBoss e) {
        var server = e.getServer();
        if (server == null) return;
        var data = BossData.get(server);
        var slot = data.slot(e.boss());
        if (e.getUUID().equals(slot.alive)) {
            slot.alive = null;
            data.setDirty();
        }
    }

    // ---- staff ----

    private static Boss arg(CommandContext<CommandSourceStack> c) {
        String id = StringArgumentType.getString(c, "boss");
        Boss b = Boss.byId(id);
        if (b == null) c.getSource().sendFailure(Component.literal("There is no boss called " + id + ". Pick one of: "
                + String.join(", ", Arrays.stream(Boss.values()).map(x -> x.id).toList()) + "."));
        return b;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        var ids = Arrays.stream(Boss.values()).map(b -> b.id).toList();
        var boss = Commands.argument("boss", StringArgumentType.word())
                .suggests((c, sb) -> SharedSuggestionProvider.suggest(ids, sb));
        return Commands.literal("boss")
                .then(Commands.literal("status").executes(c -> {
                    var server = c.getSource().getServer();
                    var data = BossData.get(server);
                    long now = server.overworld().getGameTime();
                    for (Boss b : Boss.values()) {
                        var s = data.slot(b);
                        var a = anchor(server, b);
                        String line = b.title + ": " + (a == null ? "no arena" : "arena " + a.toShortString())
                                + (s.alive != null ? ", awake" : now < s.readyAt ? ", back in " + (s.readyAt - now) / 20 + " s" : ", waiting")
                                + ", beaten " + s.defeats + "x";
                        c.getSource().sendSuccess(() -> Component.literal(line), false);
                    }
                    return 1;
                }))
                .then(Commands.literal("summon").then(boss.executes(c -> {
                    Boss b = arg(c);
                    if (b == null) return 0;
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var e = spawn(p.serverLevel(), b, p.blockPosition(), Math.max(1, p.serverLevel().getPlayers(
                            o -> !o.isSpectator() && o.distanceToSqr(p) < BossRules.WAKE * BossRules.WAKE).size()));
                    return e == null ? 0 : 1;
                })))
                .then(Commands.literal("anchor").then(Commands.argument("boss", StringArgumentType.word())
                        .suggests((c, sb) -> SharedSuggestionProvider.suggest(ids, sb))
                        .executes(c -> {
                            Boss b = arg(c);
                            if (b == null) return 0;
                            var pos = c.getSource().getPlayerOrException().blockPosition();
                            var data = BossData.get(c.getSource().getServer());
                            data.slot(b).anchor = pos;
                            data.setDirty();
                            c.getSource().sendSuccess(() -> Component.literal(b.title + " now waits at " + pos.toShortString()), true);
                            return 1;
                        })
                        .then(Commands.literal("clear").executes(c -> {
                            Boss b = arg(c);
                            if (b == null) return 0;
                            var data = BossData.get(c.getSource().getServer());
                            data.slot(b).anchor = null;
                            data.setDirty();
                            c.getSource().sendSuccess(() -> Component.literal(b.title + " is back at " + b.arena.where), true);
                            return 1;
                        }))))
                .then(Commands.literal("hunt").then(Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player())
                        .executes(c -> {
                            ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
                            var e = callHunter(p.serverLevel(), p);
                            if (e == null) return 0;
                            c.getSource().sendSuccess(() -> Component.literal("The Crimson Huntress is after " + p.getGameProfile().getName()), true);
                            return 1;
                        })))
                .then(Commands.literal("ready").then(Commands.argument("boss", StringArgumentType.word())
                        .suggests((c, sb) -> SharedSuggestionProvider.suggest(ids, sb))
                        .executes(c -> {
                            Boss b = arg(c);
                            if (b == null) return 0;
                            var data = BossData.get(c.getSource().getServer());
                            data.slot(b).readyAt = 0;
                            data.setDirty();
                            c.getSource().sendSuccess(() -> Component.literal(b.title + " can wake again now."), true);
                            return 1;
                        })));
    }
}
