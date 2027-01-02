package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.WarRules;
import com.arcaneguilds.guild.Wars;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.land.LandData;
import com.arcaneguilds.land.LandRules;
import com.arcaneguilds.law.Council;
import com.arcaneguilds.law.Law;
import com.arcaneguilds.quest.WorldEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** Guild wars, and the rule that a player is on one side only: a guild or the Magic Council. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class WarTests {
    private static void run(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), cmd);
    }

    private static boolean blown(GameTestHelper h, BlockPos pos, ServerPlayer by) {
        var tnt = new PrimedTnt(h.getLevel(), pos.getX(), pos.getY(), pos.getZ(), by);
        var e = new Explosion(h.getLevel(), tnt, pos.getX(), pos.getY(), pos.getZ(), 1, false, Explosion.BlockInteraction.DESTROY, new ArrayList<>(List.of(pos)));
        Land.explosion(h.getLevel(), e);
        return !e.getToBlow().isEmpty();
    }

    @GameTest(template = "empty", batch = "war_1", timeoutTicks = 200)
    public static void aWarOpensTheLandUntilOneSideSurrenders(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var a = CouncilTests.officer(h);
        var b = CouncilTests.officer(h);
        var c = DarkTests.proven(h);
        String na = "WarA" + System.nanoTime() % 1000000, nb = "WarB" + System.nanoTime() % 1000000, nc = "WarC" + System.nanoTime() % 1000000;
        run(a, "guild create " + na);
        run(b, "guild create " + nb);
        run(c, "guild create " + nc);
        run(c, "guild dark confirm");
        var guilds = GuildData.get(server);
        var gb = guilds.of(b.getUUID());
        h.assertTrue(guilds.of(c.getUUID()).dark, "/guild dark makes a dark guild");

        var land = LandData.get(server);
        boolean pvp = land.pvpOutsideZones();
        land.setPvpOutsideZones(false);
        BlockPos chest = b.blockPosition();
        h.getLevel().setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        var chunk = new ChunkPos(chest);
        com.arcaneguilds.land.Jewels.pay(server, b.getUUID(), 5000, "FairyCraft test");
        run(b, "guild claim");
        run(b, "guild claim confirm");
        h.assertTrue(land.owner(LandRules.key(chunk.x, chunk.z)) != null, "land to fight over");

        h.assertTrue(Wars.declare(a, nb) == null, "a challenge");
        h.assertTrue(Land.blocksBreak(h.getLevel(), chest, a) && !Wars.enemies(a, b), "a challenge alone opens nothing");
        h.assertTrue(Wars.accept(c, null) != null, "only the challenged may accept");
        run(b, "war accept");
        h.assertTrue(Wars.enemies(a, b) && Wars.enemies(b, a) && !Wars.enemies(a, c), "at war");
        h.assertFalse(Land.blocksBreak(h.getLevel(), chest, a), "enemies break");
        h.assertFalse(Land.blocksPlace(h.getLevel(), chest.above(), a), "and build");
        h.assertFalse(Land.blocksUse(a, InteractionHand.MAIN_HAND, chest), "and rob");
        h.assertTrue(blown(h, chest, a), "and blow things up");
        h.assertTrue(Land.blocksBreak(h.getLevel(), chest, c) && Land.blocksUse(c, InteractionHand.MAIN_HAND, chest) && !blown(h, chest, c), "nobody else does");
        h.assertFalse(ArcaneGuilds.blocksDamage(b, b.damageSources().playerAttack(a)), "they fight, even where PvP is off");
        h.assertTrue(ArcaneGuilds.blocksDamage(b, b.damageSources().playerAttack(c)), "others don't");
        h.assertTrue(Wars.declare(c, na) != null, "one war at a time");

        String zone = "test_war_" + chest.getX();
        land.putZone(new LandRules.Zone(zone, LandRules.ZoneType.SAFE, LandRules.Box.of("minecraft:overworld", chest.getX() - 4, chest.getY() - 4, chest.getZ() - 4, chest.getX() + 4, chest.getY() + 4, chest.getZ() + 4)));
        h.assertTrue(ArcaneGuilds.blocksDamage(b, b.damageSources().playerAttack(a)) && Land.blocksBreak(h.getLevel(), chest, a) && !blown(h, chest, a), "a safe zone stays safe");
        land.removeZone(zone);

        b.die(b.damageSources().playerAttack(a));
        h.assertTrue(Law.file(a).bounty == 0, "no crime in a war");
        run(b, "war surrender");
        h.assertTrue(Wars.enemies(a, b), "asked once more first");
        run(b, "war surrender confirm");
        h.assertFalse(Wars.enemies(a, b), "it is over");
        h.assertTrue(Land.blocksBreak(h.getLevel(), chest, a), "and the land is safe again");

        h.assertTrue(Wars.declare(a, nb) == null && Wars.declare(b, na) == null && Wars.enemies(a, b), "challenging back is accepting");
        h.assertTrue(Wars.peace(a) == null && Wars.enemies(a, b), "peace takes two");
        h.assertTrue(Wars.peace(b) == null && !Wars.enemies(a, b), "and both want it");
        land.release(land.owner(LandRules.key(chunk.x, chunk.z)));
        land.setPvpOutsideZones(pvp);
        for (var p : List.of(a, b, c)) guilds.disband(guilds.of(p.getUUID()));
        h.assertTrue(guilds.byName(gb.name) == null, "tidied up");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "war_2", timeoutTicks = 100)
    public static void aPlayerIsOnOneSideOnly(GameTestHelper h) {
        var guilds = GuildData.get(h.getLevel().getServer());
        var a = CouncilTests.officer(h);
        var b = CouncilTests.officer(h);
        String name = "Side" + System.nanoTime() % 1000000;
        run(a, "council join");
        h.assertTrue(Council.member(a), "/council join is the Magic Council");
        run(a, "guild create " + name);
        h.assertTrue(guilds.of(a.getUUID()) == null, "an officer founds no guild");
        run(b, "guild create " + name);
        run(b, "council join");
        h.assertTrue(guilds.of(b.getUUID()) != null && !Council.member(b), "somebody in a guild is no officer");
        run(b, "guild invite " + a.getGameProfile().getName());
        run(a, "guild join " + name);
        h.assertTrue(guilds.of(a.getUUID()) == null, "an officer joins no guild");
        run(a, "council leave");
        h.assertFalse(Council.member(a), "/council leave leaves the Council");
        guilds.of(b.getUUID()).invite(a.getUUID());
        run(a, "guild join " + name);
        h.assertTrue(guilds.of(a.getUUID()) == guilds.of(b.getUUID()), "and then the guild takes them");
        run(a, "guild leave");
        h.assertTrue(guilds.of(a.getUUID()) != null, "it asks first");
        run(a, "guild leave confirm");
        h.assertTrue(guilds.of(a.getUUID()) == null, "/guild leave leaves the guild");
        guilds.disband(guilds.of(b.getUUID()));
        h.succeed();
    }

    /** War, a world event and a duel at the same time (Evan's beta list, Jan 1 2027: "guild wars during a world event"). */
    @GameTest(template = "empty", batch = "war_3", timeoutTicks = 100)
    public static void aWarRestsAtAWorldEventAndADuelIsNoShieldForRaiders(GameTestHelper h) {
        var server = h.getLevel().getServer();
        WorldEvents.stop(server, false);
        var a = CouncilTests.officer(h);
        var b = CouncilTests.officer(h);
        var c = CouncilTests.officer(h);
        String na = "TruA" + System.nanoTime() % 1000000, nb = "TruB" + System.nanoTime() % 1000000;
        run(a, "guild create " + na);
        run(b, "guild create " + nb);
        var guilds = GuildData.get(server);
        h.assertTrue(Wars.declare(a, nb) == null && Wars.accept(b, null) == null && Wars.enemies(a, b), "at war");
        h.assertTrue(Land.pvp(a, b), "they fight");

        h.assertTrue(WorldEvents.start(server, WorldEvents.Kind.DARK_GUILD_RAID, a), "an event beside them");
        h.assertFalse(Land.pvp(a, b), "a truce while it lasts");
        WorldEvents.stop(server, false);
        h.assertTrue(Land.pvp(a, b), "and then the war goes on");

        var land = LandData.get(server);
        var chunk = new ChunkPos(b.blockPosition());
        com.arcaneguilds.land.Jewels.pay(server, b.getUUID(), 5000, "FairyCraft test");
        run(b, "guild claim");
        run(b, "guild claim confirm");
        String owner = land.owner(LandRules.key(chunk.x, chunk.z));
        h.assertTrue(owner != null, "land to fight over");
        h.assertFalse(WorldEvents.start(server, WorldEvents.Kind.DARK_GUILD_RAID, b), "no event on guild land");
        h.assertTrue(Wars.raids(a, owner), "a raid");
        h.assertTrue(Duels.match(a, c, a.position(), w -> {}), "the raider starts a duel with a friend");
        h.assertFalse(Land.pvp(b, a), "nobody else may hit them");
        h.assertFalse(Wars.raids(a, owner), "so they may not rob anybody either");
        Duels.callOff(a);
        h.assertTrue(Wars.raids(a, owner), "until it is over");
        land.release(owner);
        for (var p : List.of(a, b)) guilds.disband(guilds.of(p.getUUID()));
        h.succeed();
    }

    /** Evan, Jan 2 2027: "lets make it surrender and 50 kills". */
    @GameTest(template = "empty", batch = "war_4", timeoutTicks = 100)
    public static void fiftyKillsWinAWar(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var a = CouncilTests.officer(h);
        var b = CouncilTests.officer(h);
        String na = "FifA" + System.nanoTime() % 1000000, nb = "FifB" + System.nanoTime() % 1000000;
        run(a, "guild create " + na);
        run(b, "guild create " + nb);
        var guilds = GuildData.get(server);
        h.assertTrue(Wars.declare(a, nb) == null && Wars.accept(b, null) == null, "at war");
        long[] time = {1_000_000};
        Wars.useTestClock(() -> time[0]);
        for (int i = 1; i < WarRules.WIN; i++) {
            b.die(b.damageSources().playerAttack(a));
            b.die(b.damageSources().playerAttack(a));                        // again at once: doesn't count
            time[0] += WarRules.SAME_FOE;
        }
        h.runAfterDelay(5, () -> {
            h.assertTrue(Wars.enemies(a, b), "49 kills don't end it, whoever falls twice in a row");
            b.die(b.damageSources().playerAttack(a));
        });
        h.runAfterDelay(10, () -> {
            Wars.useTestClock(null);
            h.assertFalse(Wars.enemies(a, b), "the 50th does");
            h.assertTrue(Law.file(a).bounty == 0, "and is no crime");
            for (var p : List.of(a, b)) guilds.disband(guilds.of(p.getUUID()));
            h.succeed();
        });
    }
}
