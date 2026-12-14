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
        };
    }

    /** A default anchor brought down (or up) to standing ground. */
    static BlockPos ground(ServerLevel level, BlockPos at) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
        if (y <= level.getMinBuildHeight()) return at;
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
            if (a == null) continue;
            if (slot.alive != null) {
                var e = level.getEntity(slot.alive);
                if (e != null && e.isAlive()) continue;
                // Gone from a loaded arena (killed by /kill, or lost): free the slot. Unloaded: it is still saved there.
                if (e == null && !level.areEntitiesLoaded(ChunkPos.asLong(a))) continue;
                slot.alive = null;
                data.setDirty();
            }
            if (now < slot.readyAt) continue;
            var near = level.getPlayers(p -> !p.isSpectator() && !p.isCreative()
                    && p.distanceToSqr(a.getX() + 0.5, p.getY(), a.getZ() + 0.5) < BossRules.WAKE * BossRules.WAKE);
            if (near.isEmpty()) continue;
            // A staff anchor is where they stood; a default one is brought to the ground.
            spawn(level, b, slot.anchor != null ? a : ground(level, a), near.size());
        }
    }

    /** Wakes {@code b} at {@code at} for {@code players} challengers. Public for staff and tests. */
    public static @Nullable EdolasBoss spawn(ServerLevel level, Boss b, BlockPos at, int players) {
        var e = BossRegistry.type(b).get().create(level);
        if (e == null) return null;
        e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        e.wake(at, players);
        level.addFreshEntity(e);
        var slot = BossData.get(level.getServer()).slot(b);
        slot.alive = e.getUUID();
        BossData.get(level.getServer()).setDirty();
        level.playSound(null, at, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3f, 1f);
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(e) < 64 * 64)
                p.sendSystemMessage(Component.literal(switch (b) {
                    case ROSE_CAPTAIN -> "The Rose Captain steps into the street, sword drawn. Petals drift around her.";
                    case CONDUCTOR -> "The Conductor raises his baton. Every cart in E-Land turns your way.";
                    case CHIEF_OF_STAFF -> "The Chief of Staff blocks the palace hall. \"Your orders are cancelled.\"";
                    case PANTHER_CAPTAIN -> "The Panther Captain lands beside the crystal, greatsword on his shoulder.";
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
            rewarded++;
        }
        for (ServerPlayer p : ((ServerLevel) e.level()).players())
            if (p.distanceToSqr(e) < 96 * 96)
                p.sendSystemMessage(Component.literal(b.title + " is defeated!").withStyle(ChatFormatting.GOLD));
        LOG.info("[Boss] {} defeated; {} player(s) rewarded", b.id, rewarded);
    }

    static void reward(ServerPlayer p, Boss b) {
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
        p.sendSystemMessage(Component.literal("You take the Chief of Staff's Tier III engine blueprint.").withStyle(ChatFormatting.LIGHT_PURPLE));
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
        return Boss.byId(StringArgumentType.getString(c, "boss"));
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
