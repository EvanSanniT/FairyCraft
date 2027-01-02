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

    /** Two challenges at once: the button says which, and neither a new Guild Master nor a new sum is agreed to by accident. */
    @GameTest(template = "empty", batch = "war_5", timeoutTicks = 100)
    public static void anAnswerNamesItsChallenge(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var a = CouncilTests.officer(h);
        var b = CouncilTests.officer(h);
        var c = CouncilTests.officer(h);
        var heir = CouncilTests.officer(h);
        String na = "TwoA" + System.nanoTime() % 1000000, nb = "TwoB" + System.nanoTime() % 1000000, nc = "TwoC" + System.nanoTime() % 1000000;
        run(a, "guild create " + na);
        run(b, "guild create " + nb);
        run(c, "guild create " + nc);
        var guilds = GuildData.get(server);
        guilds.addMember(guilds.of(a.getUUID()), heir.getUUID());
        var bank = new java.util.HashMap<java.util.UUID, Long>();
        com.arcaneguilds.land.Jewels.useTestBank(bank);
        try {
            for (var p : List.of(a, b, c, heir)) bank.put(p.getUUID(), 50_000L);
            h.assertTrue(Wars.declare(a, nc, 20_000) == null && Wars.declare(b, nc, 1_000) == null, "two challenges");
            h.assertTrue(Wars.accept(c, null) != null && Wars.decline(c, null) != null, "which one has to be said");
            h.assertTrue(Wars.accept(c, nb, 20_000L) != null, "the sum has to be the one that was shown");
            h.assertTrue(!Wars.enemies(a, c) && !Wars.enemies(b, c) && bank.get(c.getUUID()) == 50_000, "nothing has happened yet");
            run(a, "guild master " + heir.getGameProfile().getName());
            h.assertTrue(guilds.of(a.getUUID()).leader.equals(heir.getUUID()), "a new Guild Master");
            h.assertTrue(Wars.accept(c, na) != null && bank.get(heir.getUUID()) == 50_000, "who never asked for this war, and doesn't pay for it");
            run(c, "war accept " + nb + " 1000");
            h.assertTrue(Wars.enemies(b, c) && !Wars.enemies(a, c) && bank.get(c.getUUID()) == 49_000 && bank.get(b.getUUID()) == 49_000, "the one that was meant: " + bank);
            Wars.peace(b);
            Wars.peace(c);
            h.assertTrue(Wars.declare(b, nc) == null && Wars.decline(c, nb) == null && Wars.accept(c, nb) != null, "declined is declined");
        } finally {
            com.arcaneguilds.land.Jewels.useTestBank(null);
        }
        for (var p : List.of(a, b, c)) guilds.disband(guilds.of(p.getUUID()));
        h.succeed();
    }

    /** A guild that stays away for days loses; two that do both keep their Jewel. */
    @GameTest(template = "empty", batch = "war_6", timeoutTicks = 100)
    public static void twoGuildsThatStayAwayHaveNoWinner(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var a = CouncilTests.officer(h);
        var b = CouncilTests.officer(h);
        String na = "AwyA" + System.nanoTime() % 1000000, nb = "AwyB" + System.nanoTime() % 1000000;
        run(a, "guild create " + na);
        run(b, "guild create " + nb);
        var guilds = GuildData.get(server);
        var bank = new java.util.HashMap<java.util.UUID, Long>();
        com.arcaneguilds.land.Jewels.useTestBank(bank);
        try {
            bank.put(a.getUUID(), 10_000L);
            bank.put(b.getUUID(), 10_000L);
            h.assertTrue(Wars.declare(a, nb, 5_000) == null && Wars.accept(b, na) == null && bank.get(a.getUUID()) == 5_000, "at war");
            server.getPlayerList().remove(a);
            server.getPlayerList().remove(b);
            long now = System.currentTimeMillis();
            Wars.tick(server, now + WarRules.ABSENT - 1000);
            h.assertTrue(Wars.enemies(a, b), "three days first");
            Wars.tick(server, now + WarRules.ABSENT + 60_000);
            h.assertFalse(Wars.enemies(a, b), "then it is over");
            h.assertTrue(bank.get(a.getUUID()) == 10_000 && bank.get(b.getUUID()) == 10_000, "and nobody has won: " + bank);
        } finally {
            com.arcaneguilds.land.Jewels.useTestBank(null);
        }
        for (var p : List.of(a, b)) guilds.disband(guilds.of(p.getUUID()));
        h.succeed();
    }

    /** Somebody new gets into a guild without knowing anybody. */
    @GameTest(template = "empty", batch = "war_7", timeoutTicks = 100)
    public static void aGuildCanBeAskedOrStandOpen(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var master = CouncilTests.officer(h);
        var a = CouncilTests.officer(h);
        var b = CouncilTests.officer(h);
        String name = "Door" + System.nanoTime() % 1000000;
        run(master, "guild create " + name);
        var guilds = GuildData.get(server);
        var g = guilds.of(master.getUUID());
        run(a, "guild join " + name);
        h.assertTrue(guilds.of(a.getUUID()) == null, "a closed guild takes nobody by itself");
        run(a, "guild ask " + name);
        run(b, "guild accept " + a.getGameProfile().getName());
        run(a, "guild join " + name);
        h.assertTrue(guilds.of(a.getUUID()) == null, "only the Guild Master says yes");
        g = GuildData.load(guilds.save(new net.minecraft.nbt.CompoundTag(), server.registryAccess()), server.registryAccess()).byName(name);
        h.assertFalse(com.arcaneguilds.guild.Joining.may(g, a.getUUID()), "a request is kept, and is no yes");
        run(master, "guild accept " + a.getGameProfile().getName());
        run(a, "guild join " + name);
        h.assertTrue(guilds.of(a.getUUID()) == guilds.of(master.getUUID()), "asked and let in");
        run(b, "guild ask " + name);
        run(master, "guild refuse " + b.getGameProfile().getName());
        run(b, "guild join " + name);
        h.assertTrue(guilds.of(b.getUUID()) == null, "no is no");
        run(master, "guild open");
        run(b, "guild join " + name);
        h.assertTrue(guilds.of(b.getUUID()) != null, "an open guild takes everyone");
        run(master, "guild kick " + b.getGameProfile().getName());
        run(b, "guild join " + name);
        h.assertTrue(guilds.of(b.getUUID()) == null, "but not whoever was sent away");
        guilds.disband(guilds.of(master.getUUID()));
        h.succeed();
    }

    /** Out of a fight everybody is back to full health equally soon, however much they have. */
    @GameTest(template = "empty", batch = "war_8", timeoutTicks = 200)
    public static void restHealsAShareOfOnesOwnHealth(GameTestHelper h) {
        var p = CouncilTests.officer(h);
        p.tickCount = com.arcaneguilds.magic.RestHealing.CALM_TICKS;
        p.setHealth(10);
        float want = 10 + p.getMaxHealth() * com.arcaneguilds.magic.RestHealing.SHARE;
        com.arcaneguilds.magic.RestHealing.tick(p);
        h.assertTrue(Math.abs(p.getHealth() - want) < .01, "rest heals: " + p.getHealth() + " not " + want);
        p.getFoodData().setFoodLevel(3);
        com.arcaneguilds.magic.RestHealing.tick(p);
        h.assertTrue(Math.abs(p.getHealth() - want) < .01, "not on an empty stomach");
        p.getFoodData().setFoodLevel(20);
        h.runAfterDelay(65, () -> {                                         // nobody can be hurt right after they join
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(h.getLevel());
            z.moveTo(p.position());
            p.hurt(p.damageSources().mobAttack(z), 1);
            float now = p.getHealth();
            com.arcaneguilds.magic.RestHealing.tick(p);
            h.assertTrue(p.getHealth() == now, "and not in a fight");
            h.succeed();
        });
    }
}
