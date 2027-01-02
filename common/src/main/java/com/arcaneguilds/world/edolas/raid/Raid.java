package com.arcaneguilds.world.edolas.raid;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.boss.BossRules.Boss;
import com.arcaneguilds.world.edolas.boss.Bosses;
import com.arcaneguilds.world.edolas.vehicle.EngineTier;
import com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;
import com.arcaneguilds.world.edolas.vehicle.VehicleRegistry;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.scores.PlayerTeam;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * E4.2: runs the Dorma Anim raid. Staff start it at the palace hangar ({@code /edolas raid start}); it needs
 * {@link RaidRules#MIN_PLAYERS} raiders in the arena unless forced. Starting sets out the boss, the hangar's
 * {@link RaidRules#TURRETS} turrets and four Sky Skiffs with Tier III engines (raid property: their engines and fuel
 * are lost if one breaks). Everyone who enters the arena while it runs is a raider; on the kill, each raider not yet
 * rewarded this week gets the Kingslayer armour, an Epic armour cache and the title {@value RaidRules#TITLE}.
 */
public final class Raid {
    private static final Logger LOG = LoggerFactory.getLogger("ArcaneGuilds");
    public static final String TITLES = "arcaneguilds.titles";
    static final String TEAM = "arcaneguilds_kingslayer";
    static final String PROP_TAG = "arcaneguilds.raid_prop";
    /** Seconds with nobody in the arena before the raid disbands. */
    static final int DISBAND_SECONDS = 120;
    /** The clock the weekly lockout reads; tests can turn it. */
    public static LongSupplier clock = System::currentTimeMillis;

    private static @Nullable UUID boss;
    private static final List<UUID> props = new ArrayList<>();
    private static final Set<UUID> raiders = new LinkedHashSet<>();
    private static int empty;

    private Raid() {}

    public static boolean active() {
        return boss != null;
    }

    public static @Nullable DormaAnim boss(ServerLevel level) {
        return boss != null && level.getEntity(boss) instanceof DormaAnim d && d.isAlive() ? d : null;
    }

    public static Set<UUID> raiders() {
        return Set.copyOf(raiders);
    }

    /** The hangar staff set, else the built Royal City's hangar, else a spot south of the palace (the city's north quarter). */
    public static @Nullable BlockPos hangar(ServerLevel level) {
        var set = RaidData.get(level.getServer()).hangar;
        if (set != null) return set;
        BlockPos built = com.arcaneguilds.world.edolas.city.RoyalCity.spot(level.getServer(), "hangar");  // E2.1 Phase C
        if (built != null) return built;
        BlockPos palace = Bosses.anchor(level.getServer(), Boss.CHIEF_OF_STAFF);
        if (palace == null) return null;
        BlockPos at = palace.offset(0, 0, 24);
        return new BlockPos(at.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ());
    }

    // ---- start and stop ----

    /** Starts the raid at {@code hangar}; null and a reason in {@code why} if it can't. */
    public static @Nullable DormaAnim start(ServerLevel level, BlockPos hangar, boolean force, List<String> why) {
        if (boss(level) != null) {
            why.add("a raid is already under way");
            return null;
        }
        stop(level);
        int players = countIn(level, hangar);
        if (players < RaidRules.MIN_PLAYERS && !force) {
            why.add(players + " raider(s) in the hangar; the Dread Engine needs " + RaidRules.MIN_PLAYERS + " (or force it)");
            return null;
        }
        var d = RaidRegistry.DORMA_ANIM.get().create(level);
        if (d == null) return null;
        d.moveTo(hangar.getX() + 0.5, hangar.getY(), hangar.getZ() + 0.5, 180, 0);
        d.finalizeSpawn(level, level.getCurrentDifficultyAt(hangar), MobSpawnType.EVENT, null);
        d.start(hangar, players);
        level.addFreshEntity(d);
        boss = d.getUUID();
        raiders.clear();
        empty = 0;
        for (int i = 0; i < RaidRules.TURRETS; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            var t = RaidRegistry.TURRET.get().create(level);
            if (t == null) continue;
            place(level, t, hangar, a, 16);
            props.add(t.getUUID());
        }
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            var s = VehicleRegistry.type(VehicleFrame.SKY_SKIFF).get().create(level);
            if (s == null) continue;
            s.setEngine(new ItemStack(VehicleRegistry.engine(EngineTier.SKY).get()));
            s.setFuel(8);
            s.addTag(LacrimaVehicle.EVENT_TAG);  // raid property: break it and the engine is lost
            place(level, s, hangar, a, 24);
            props.add(s.getUUID());
        }
        level.playSound(null, hangar, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 4f, 0.5f);
        d.tell(level, "The hangar doors grind open. The Dread Engine wakes! Only a Dragon mage's blows will crack it.", ChatFormatting.RED);
        LOG.info("[Raid] Dread Engine started at {} for {} raider(s){}", hangar.toShortString(), players, force ? " (forced)" : "");
        return d;
    }

    private static void place(ServerLevel level, Entity e, BlockPos hangar, double angle, double r) {
        int x = (int) Math.floor(hangar.getX() + 0.5 + Math.cos(angle) * r), z = (int) Math.floor(hangar.getZ() + 0.5 + Math.sin(angle) * r);
        var at = com.arcaneguilds.world.Ground.settle(level, new BlockPos(x, hangar.getY(), z));       // on the hangar's own floor, not on its roof
        e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, (float) Math.toDegrees(angle) + 90, 0);
        e.addTag(PROP_TAG);
        level.addFreshEntity(e);
    }

    /** Ends the raid with no rewards: the boss and every raid prop go. */
    public static void stop(ServerLevel level) {
        if (boss != null && level.getEntity(boss) instanceof Entity e) e.discard();
        for (var id : props) if (level.getEntity(id) instanceof Entity e) {
            e.ejectPassengers();
            e.discard();
        }
        props.clear();
        boss = null;
    }

    public static void reset() {
        boss = null;
        props.clear();
        raiders.clear();
        empty = 0;
    }

    static int countIn(ServerLevel level, BlockPos hangar) {
        double r2 = (double) RaidRules.ARENA * RaidRules.ARENA;
        return level.getPlayers(p -> !p.isSpectator() && !p.isCreative()
                && p.distanceToSqr(hangar.getX() + 0.5, p.getY(), hangar.getZ() + 0.5) <= r2).size();
    }

    // ---- while it runs ----

    public static void tick(MinecraftServer server) {
        if (boss == null || server.getTickCount() % 20 != 0) return;
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        if (level == null) return;
        DormaAnim d = boss(level);
        if (d == null) {
            // Gone without a kill (it is never saved, so a restart or /kill ends the raid).
            if (level.getEntity(boss) == null) stop(level);
            return;
        }
        var here = d.raidersIn(level);
        here.forEach(p -> raiders.add(p.getUUID()));
        empty = here.isEmpty() ? empty + 1 : 0;
        if (empty > DISBAND_SECONDS) {
            LOG.info("[Raid] disbanded: nobody in the arena for {} s", DISBAND_SECONDS);
            stop(level);
        }
    }

    static void blackSky(ServerLevel level, DormaAnim d) {
        LOG.info("[Raid] Black Sky begins");
    }

    /** Called once when the Dorma Anim dies: rewards every raider who hasn't claimed this week. */
    static void defeated(ServerLevel level, DormaAnim d) {
        var server = level.getServer();
        var data = RaidData.get(server);
        d.raidersIn(level).forEach(p -> raiders.add(p.getUUID()));
        long week = RaidRules.week(clock.getAsLong());
        int rewarded = 0;
        for (UUID id : raiders) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) continue;
            p.sendSystemMessage(Component.literal("The Dread Engine falls! The King's war-machine is broken.").withStyle(ChatFormatting.GOLD));
            if (claim(p, data, week)) rewarded++;
        }
        var winners = new java.util.ArrayList<ServerPlayer>();
        for (UUID id : raiders) if (server.getPlayerList().getPlayer(id) instanceof ServerPlayer w) winners.add(w);
        com.arcaneguilds.core.launch.Firsts.claimGroup(winners, "dorma_anim", "to bring down the Dread Engine");
        data.clears++;
        data.setDirty();
        LOG.info("[Raid] Dread Engine defeated; {} of {} raider(s) rewarded", rewarded, raiders.size());
        boss = null;
        for (var id : props) if (level.getEntity(id) instanceof Entity e) {
            e.ejectPassengers();
            e.discard();
        }
        props.clear();
        raiders.clear();
    }

    /** Rewards {@code p} for a kill in {@code week} unless they already claimed that week. Public for tests. */
    public static boolean claim(ServerPlayer p, RaidData data, long week) {
        if (RaidRules.lockedOut(data.claimedWeek(p.getUUID()), week)) {
            p.sendSystemMessage(Component.literal("You've already claimed this week's spoils. Come back after Monday.")
                    .withStyle(ChatFormatting.GRAY));
            return false;
        }
        reward(p);
        data.claimed.put(p.getUUID(), week);
        data.setDirty();
        return true;
    }

    static void reward(ServerPlayer p) {
        for (var item : RaidRegistry.set()) {
            var s = new ItemStack(item.get());
            if (!p.getInventory().add(s)) p.drop(s, false);
        }
        Armour.grantReward(p, Rarity.EPIC);
        grantTitle(p);
        p.sendSystemMessage(Component.literal("You claim the Kingslayer armour and the title \"" + RaidRules.TITLE + "\".")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** Records the title on the player and shows it before their name (a scoreboard team, if they aren't in one). */
    public static void grantTitle(ServerPlayer p) {
        var tag = PlayerStore.INSTANCE.extra(p);
        ListTag titles = tag.getList(TITLES, 8);
        boolean has = titles.stream().anyMatch(t -> RaidRules.TITLE.equals(t.getAsString()));
        if (!has) titles.add(StringTag.valueOf(RaidRules.TITLE));
        tag.put(TITLES, titles);
        var board = p.server.getScoreboard();
        PlayerTeam team = board.getPlayerTeam(TEAM);
        if (team == null) {
            team = board.addPlayerTeam(TEAM);
            team.setPlayerPrefix(Component.literal(RaidRules.TITLE + " ").withStyle(ChatFormatting.GOLD));
        }
        String name = p.getScoreboardName();
        if (board.getPlayersTeam(name) == null) board.addPlayerToTeam(name, team);
    }

    public static boolean hasTitle(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getList(TITLES, 8).stream().anyMatch(t -> RaidRules.TITLE.equals(t.getAsString()));
    }

    // ---- staff ----

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("raid")
                .then(Commands.literal("status").executes(c -> {
                    var level = c.getSource().getServer().getLevel(Edolas.LEVEL);
                    if (level == null) return 0;
                    var data = RaidData.get(c.getSource().getServer());
                    var h = hangar(level);
                    var d = boss(level);
                    String line = "Hangar " + (h == null ? "unknown (set one with /edolas raid anchor)" : h.toShortString())
                            + (d == null ? ", no raid" : ", raid under way: " + (int) d.getHealth() + "/" + (int) d.getMaxHealth()
                            + " HP, " + d.phase() + (d.shielded() ? ", shielded" : "") + ", " + raiders.size() + " raider(s)")
                            + ", cleared " + data.clears + "x";
                    c.getSource().sendSuccess(() -> Component.literal(line), false);
                    return 1;
                }))
                .then(Commands.literal("anchor").executes(c -> {
                    var pos = c.getSource().getPlayerOrException().blockPosition();
                    var data = RaidData.get(c.getSource().getServer());
                    data.hangar = pos;
                    data.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("The palace hangar is now at " + pos.toShortString()), true);
                    return 1;
                }).then(Commands.literal("clear").executes(c -> {
                    var data = RaidData.get(c.getSource().getServer());
                    data.hangar = null;
                    data.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("The hangar is back at its default spot by the palace"), true);
                    return 1;
                })))
                .then(Commands.literal("start").executes(c -> startCommand(c.getSource(), false))
                        .then(Commands.literal("force").executes(c -> startCommand(c.getSource(), true))))
                .then(Commands.literal("stop").executes(c -> {
                    var level = c.getSource().getServer().getLevel(Edolas.LEVEL);
                    if (level == null) return 0;
                    stop(level);
                    c.getSource().sendSuccess(() -> Component.literal("Raid stopped; no rewards given."), true);
                    return 1;
                }));
    }

    private static int startCommand(CommandSourceStack src, boolean force) {
        var level = src.getServer().getLevel(Edolas.LEVEL);
        if (level == null) return 0;
        var h = hangar(level);
        if (h == null) {
            src.sendFailure(Component.literal("No hangar yet: stand in it and run /edolas raid anchor"));
            return 0;
        }
        var why = new ArrayList<String>();
        var d = start(level, h, force, why);
        if (d == null) {
            src.sendFailure(Component.literal("Can't start: " + String.join("; ", why)));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("The Dread Engine raid has begun at " + h.toShortString()), true);
        return 1;
    }
}
