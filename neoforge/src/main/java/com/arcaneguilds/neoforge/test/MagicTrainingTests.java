package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;

import com.arcaneguilds.guild.DefenseRequests;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.Requests;
import com.arcaneguilds.core.registry.ModRegistry;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class MagicTrainingTests {
    /**
     * Removes the mock players earlier tests left in this test's level. Tests that count or target players nearby
     * (the raid's head count, a boss's aim) call it first; only for a test that runs alone in its batch.
     */
    public static void clearStrays(GameTestHelper helper) {
        var level = helper.getLevel();
        for (var p : java.util.List.copyOf(level.players()))
            if (p.getGameProfile().getName().startsWith("Mage")) level.getServer().getPlayerList().remove(p);
    }

    public static ServerPlayer survivalPlayer(GameTestHelper helper) {
        // Step 2.17: gametests measure exact numbers from a bare mage, so no Level 1 base points here
        // (Step217Tests turns them on around its own binds).
        com.arcaneguilds.magic.progress.Stats.overrideBasePointsForTests(0);
        com.arcaneguilds.magic.balance.FairFights.dialsOffForTests(true);
        var level = helper.getLevel();
        var server = level.getServer();
        UUID id = UUID.randomUUID();
        var profile = new GameProfile(id, "Mage" + id.toString().substring(0, 8));
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var player = new ServerPlayer(server, level, profile, cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    @GameTest(template = "empty", batch = "board-defense", timeoutTicks = 400)
    public static void coOpDefense(GameTestHelper helper) {
        var leader = survivalPlayer(helper);
        var ally = survivalPlayer(helper);
        var leaderData = PlayerStore.INSTANCE.magic(leader);
        var allyData = PlayerStore.INSTANCE.magic(ally);
        leaderData.bind(com.arcaneguilds.magic.School.SWORD_MAGIC,0);
        allyData.bind(com.arcaneguilds.magic.School.WATER,0);
        GuildData guilds = GuildData.get(leader.server);
        var guild = guilds.create("Defense-" + leader.getUUID(), leader.getUUID());
        guilds.addMember(guild, ally.getUUID());
        var board = helper.absolutePos(new BlockPos(3, 1, 3));
        var level = helper.getLevel();
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                level.setBlockAndUpdate(board.offset(x, -1, z), Blocks.STONE.defaultBlockState());
            }
        }
        openBoard(leader, board);
        openBoard(ally, board);
        helper.assertTrue(DefenseRequests.join(leader) == null && DefenseRequests.join(ally) == null, "Guildmates could not form a party");
        helper.runAfterDelay(205, () -> {
            var raiders = level.getEntitiesOfClass(Mob.class, new AABB(board).inflate(16),
                mob -> mob.getTags().contains("arcaneguilds.defense_mob"));
            helper.assertTrue(raiders.size() == 3, "A two-mage defense should spawn three raiders");
            raiders.forEach(mob -> mob.setNoAi(true));
            helper.runAfterDelay(45, () -> {
                raiders.forEach(mob -> mob.hurt(leader.damageSources().playerAttack(leader), 100f));
                helper.runAfterDelay(2, () -> {
                    helper.assertTrue(leaderData.hasCompletedDefense() && allyData.hasCompletedDefense()
                        && leaderData.jewel() == 25_000 && allyData.jewel() == 25_000 && guild.fame == 2,
                        "Both participating guildmates should earn credit and Jewel exactly once");
                    helper.assertTrue(DefenseRequests.join(leader) != null, "Defense could be claimed again the same day");
                    helper.succeed();
                });
            });
        });
    }

    private static void openBoard(ServerPlayer player, BlockPos board) {
        player.serverLevel().setBlockAndUpdate(board, ModRegistry.REQUEST_BOARD.get().defaultBlockState());
        player.moveTo(Vec3.atBottomCenterOf(board.north()));
        player.setNoGravity(true);
        Requests.showBoard(player, board);
    }
}
