package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.GuildClaims;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.land.LandData;
import com.arcaneguilds.land.LandRules;
import com.arcaneguilds.land.Parties;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Safe and PvP zones, guild claims paid in Jewels, parties and duels. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class LandTests {
    private static void run(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), cmd);
    }

    private static ServerPlayer at(GameTestHelper h, BlockPos rel) {
        var p = MagicTrainingTests.survivalPlayer(h);
        BlockPos a = h.absolutePos(rel);
        p.teleportTo(h.getLevel(), a.getX() + 0.5, a.getY(), a.getZ() + 0.5, 0, 0);
        return p;
    }

    /** Pays through the same bridge the features use: Jewel Economy's bank if it's installed, else the wallet. */
    private static void money(ServerPlayer p, int jewel) {
        Jewels.pay(p.server, p.getUUID(), jewel, "FairyCraft test");
    }

    private static LandRules.Zone zone(GameTestHelper h, String name, LandRules.ZoneType type, int r) {
        BlockPos c = h.absolutePos(new BlockPos(1, 1, 1));
        var z = new LandRules.Zone(name, type, LandRules.Box.of("minecraft:overworld",
                c.getX() - r, c.getY() - 4, c.getZ() - r, c.getX() + r, c.getY() + 8, c.getZ() + r));
        LandData.get(h.getLevel().getServer()).putZone(z);
        return z;
    }

    @GameTest(template = "empty", batch = "land_zones", timeoutTicks = 100)
    public static void safeZonesStopHarmAndBuildingButNotChests(GameTestHelper h) {
        var data = LandData.get(h.getLevel().getServer());
        String name = "test_safe_" + h.absolutePos(BlockPos.ZERO).getX();
        zone(h, name, LandRules.ZoneType.SAFE, 3);
        var a = at(h, new BlockPos(1, 1, 1));
        var b = at(h, new BlockPos(2, 1, 1));
        BlockPos chest = h.absolutePos(new BlockPos(1, 1, 2));
        h.getLevel().setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());

        h.assertTrue(ArcaneGuilds.blocksDamage(a, a.damageSources().generic()), "no harm in a safe zone");
        h.assertFalse(ArcaneGuilds.blocksDamage(a, a.damageSources().fellOutOfWorld()), "the void still kills");
        h.assertTrue(ArcaneGuilds.blocksDamage(a, a.damageSources().playerAttack(b)), "no fighting");
        h.assertTrue(Land.blocksBreak(h.getLevel(), chest, a), "no breaking");
        h.assertTrue(Land.blocksPlace(h.getLevel(), chest.above(), a), "no placing");
        h.assertFalse(Land.blocksUse(a, InteractionHand.MAIN_HAND, chest), "chests open");
        a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
        a.setShiftKeyDown(true);
        h.assertTrue(Land.blocksUse(a, InteractionHand.MAIN_HAND, chest), "no pouring lava, even at a chest");
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        h.assertTrue(Land.blocksSpawn(zombie, h.getLevel(), chest.getX(), chest.getY(), chest.getZ()), "no monsters spawn");
        a.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        h.assertFalse(Land.blocksBreak(h.getLevel(), chest, a), "staff in creative can build");
        data.removeZone(name);
        h.assertFalse(Land.blocksBreak(h.getLevel(), chest, b), "the zone is gone");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "land_zones2", timeoutTicks = 100)
    public static void pvpZonesWorkWithPvpOffOutside(GameTestHelper h) {
        var data = LandData.get(h.getLevel().getServer());
        boolean was = data.pvpOutsideZones();
        data.setPvpOutsideZones(false);
        var a = at(h, new BlockPos(1, 1, 1));
        var b = at(h, new BlockPos(2, 1, 1));
        h.assertTrue(ArcaneGuilds.blocksDamage(b, b.damageSources().playerAttack(a)), "PvP off outside zones");
        String name = "test_pvp_" + h.absolutePos(BlockPos.ZERO).getX();
        zone(h, name, LandRules.ZoneType.PVP, 3);
        h.assertFalse(ArcaneGuilds.blocksDamage(b, b.damageSources().playerAttack(a)), "fighting in a PvP zone");
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        h.assertTrue(Land.blocksSpawn(zombie, h.getLevel(), a.getX(), a.getY(), a.getZ()), "no monsters in a PvP zone either");
        var g = GuildData.get(h.getLevel().getServer());
        var guild = g.create("PvpMates" + System.nanoTime() % 100000, a.getUUID());
        g.addMember(guild, b.getUUID());
        h.assertTrue(ArcaneGuilds.blocksDamage(b, b.damageSources().playerAttack(a)), "guild mates never");
        g.disband(guild);
        data.removeZone(name);
        data.setPvpOutsideZones(was);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "land_claims", timeoutTicks = 100)
    public static void guildsBuyLandAndKeepStrangersOut(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var data = LandData.get(server);
        var leader = at(h, new BlockPos(1, 1, 1));
        var stranger = at(h, new BlockPos(2, 1, 1));
        money(leader, 5000);
        var gd = GuildData.get(server);
        String gname = "Claimers" + System.nanoTime() % 100000;
        var guild = gd.create(gname, leader.getUUID());
        ChunkPos c = leader.chunkPosition();

        h.assertTrue(GuildClaims.class != null && data.owner(LandRules.key(c.x, c.z)) == null, "the chunk starts free");
        run(leader, "guild claim");
        run(leader, "guild claim confirm");
        h.assertTrue((gname.toLowerCase()).equals(data.owner(LandRules.key(c.x, c.z))), "claimed: " + data.owner(LandRules.key(c.x, c.z)));
        h.assertTrue(Jewels.balance(server, leader.getUUID()) == 4000, "paid 1,000 J, left " + Jewels.balance(server, leader.getUUID()));

        BlockPos lp = leader.blockPosition();             // next to the leader, but always in the claimed chunk
        BlockPos chest = lp.offset(0, 0, (lp.getZ() & 15) == 15 ? -1 : 1);
        h.getLevel().setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        h.assertTrue(Land.blocksBreak(h.getLevel(), chest, stranger), "strangers can't break");
        h.assertTrue(Land.blocksUse(stranger, InteractionHand.MAIN_HAND, chest), "strangers can't open chests");
        h.assertFalse(Land.blocksBreak(h.getLevel(), chest, leader), "members can");
        h.assertFalse(Land.blocksUse(leader, InteractionHand.MAIN_HAND, chest), "members open chests");
        BlockPos small = chest.above(2);
        for (var b : new net.minecraft.world.level.block.Block[] {Blocks.REPEATER, Blocks.POTTED_POPPY, Blocks.NOTE_BLOCK, Blocks.CAKE}) {
            h.getLevel().setBlock(small, b.defaultBlockState(), 2);
            h.assertTrue(Land.blocksUse(stranger, InteractionHand.MAIN_HAND, small), "strangers can't change a guild's " + b);
            h.assertFalse(Land.blocksUse(leader, InteractionHand.MAIN_HAND, small), "members can: " + b);
        }
        h.getLevel().setBlock(small, Blocks.STONE_BUTTON.defaultBlockState(), 2);
        h.assertFalse(Land.blocksUse(stranger, InteractionHand.MAIN_HAND, small), "a visitor still rings the bell");
        h.getLevel().setBlock(small, Blocks.AIR.defaultBlockState(), 2);

        // a rival guild can't settle next door (the buffer), and land under a new zone goes back with a refund
        money(stranger, 5000);
        var rival = gd.create("Rivals" + System.nanoTime() % 100000, stranger.getUUID());
        stranger.teleportTo(h.getLevel(), (c.x + 1) * 16 + 8, leader.getY(), c.z * 16 + 8, 0, 0);
        run(stranger, "guild claim");
        run(stranger, "guild claim confirm");
        h.assertTrue(data.owner(LandRules.key(c.x + 1, c.z)) == null, "no claim beside another guild");

        run(leader, "guild unclaim");
        h.assertTrue(data.owner(LandRules.key(c.x, c.z)) == null, "given up");
        h.assertTrue(Jewels.balance(server, leader.getUUID()) == 4500, "half back: " + Jewels.balance(server, leader.getUUID()));

        // never over protected land
        String zname = "test_claimzone_" + c.x;
        zone(h, zname, LandRules.ZoneType.SAFE, 1);
        run(leader, "guild claim");
        run(leader, "guild claim confirm");
        h.assertTrue(data.owner(LandRules.key(c.x, c.z)) == null, "no claim over a zone");
        data.removeZone(zname);

        // disbanding holds the land for staff instead of freeing it
        run(leader, "guild claim");
        run(leader, "guild claim confirm");
        gd.disband(guild);
        GuildClaims.guildGone(server, gname.toLowerCase());
        String held = data.owner(LandRules.key(c.x, c.z));
        h.assertTrue(held != null && data.isAbandoned(held), "held for review: " + held);
        h.assertTrue(Land.blocksBreak(h.getLevel(), chest, leader), "still protected after the guild is gone");
        data.release(held);
        gd.disband(rival);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "land_duels", timeoutTicks = 260)
    public static void wageredDuelPaysTheWinnerAndNobodyDies(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var a = at(h, new BlockPos(1, 1, 1));
        var b = at(h, new BlockPos(3, 1, 1));
        money(a, 5000);
        money(b, 5000);
        var gd = GuildData.get(server);
        var guild = gd.create("DuelMates" + System.nanoTime() % 100000, a.getUUID());
        gd.addMember(guild, b.getUUID());

        run(a, "duel " + b.getGameProfile().getName() + " 1000");
        run(b, "duel accept");
        h.assertTrue(Duels.inDuel(a) && Duels.inDuel(b), "the duel started");
        h.assertTrue(Jewels.balance(server, a.getUUID()) == 4000 && Jewels.balance(server, b.getUUID()) == 4000, "both stakes held");
        h.assertTrue(Duels.state(a, b) == -1, "no hits during the countdown");
        h.runAfterDelay(DuelRules_COUNTDOWN() * 20 + 15, () -> {
            h.assertTrue(Duels.state(a, b) == 1, "live after the countdown");
            h.assertFalse(ArcaneGuilds.blocksDamage(b, b.damageSources().playerAttack(a)), "duellists hit each other even as guild mates");
            var c = at(h, new BlockPos(2, 1, 2));
            h.assertTrue(ArcaneGuilds.blocksDamage(b, b.damageSources().playerAttack(c)), "nobody else joins in");
            h.assertTrue(Duels.intercept(b, b.damageSources().playerAttack(a)), "the killing blow is called off");
            h.assertTrue(b.isAlive() && b.getHealth() > 0, "nobody dies");
            h.assertFalse(Duels.inDuel(a), "over");
            h.assertTrue(Jewels.balance(server, a.getUUID()) == 6000, "the winner takes the pot: " + Jewels.balance(server, a.getUUID()));
            h.assertTrue(Jewels.balance(server, b.getUUID()) == 4000, "the loser is out their stake");
            h.assertTrue(LandData.get(server).record(a.getUUID())[0] == 1, "a win on the record");
            gd.disband(guild);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "land_duel_bounty", timeoutTicks = 260)
    public static void losingADuelNeverPaysABounty(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var a = at(h, new BlockPos(1, 1, 1));
        var b = at(h, new BlockPos(3, 1, 1));
        var poster = at(h, new BlockPos(5, 1, 1));
        java.util.Map<java.util.UUID, Long> bank = new java.util.HashMap<>();
        com.arcaneguilds.bounty.JewelBank.useTestBank(bank);
        bank.put(poster.getUUID(), 5_000L);
        h.assertTrue(com.arcaneguilds.bounty.Bounties.place(poster, b, 5_000), "a bounty on b");
        run(a, "duel " + b.getGameProfile().getName());
        run(b, "duel accept");
        h.runAfterDelay(DuelRules_COUNTDOWN() * 20 + 15, () -> {
            try {
                h.assertTrue(Duels.state(a, b) == 1, "the duel is live");
                b.die(b.damageSources().playerAttack(a));   // the death event itself: the duel calls it off first
                h.assertTrue(b.isAlive(), "the duel loser lives");
                h.assertFalse(Duels.inDuel(a), "the duel is over");
                h.assertTrue(bank.getOrDefault(a.getUUID(), 0L) == 0L, "winning a duel doesn't claim a bounty");
                h.assertTrue(com.arcaneguilds.bounty.BountyData.get(server).total(b.getUUID()) == 5_000L, "it stays up");
                com.arcaneguilds.bounty.Bounties.refund(server, b.getUUID());
                h.succeed();
            } finally {
                com.arcaneguilds.bounty.JewelBank.useTestBank(null);
            }
        });
    }

    /** Power balance step B5: in a fair duel a Level 100 and a Level 1 Wind mage take the same share of each other's health. */
    @GameTest(template = "empty", batch = "land_fair_duel", timeoutTicks = 260)
    public static void fairDuelsRemoveTheLevelGap(GameTestHelper h) {
        var a = at(h, new BlockPos(1, 1, 1));
        var b = at(h, new BlockPos(3, 1, 1));
        for (var p : new ServerPlayer[]{a, b}) {
            var d = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p);
            d.bind(com.arcaneguilds.magic.School.WIND, 0);
            if (p == a) com.arcaneguilds.magic.progress.Progression.setLevel(p, 100);
            com.arcaneguilds.magic.Power.syncAttributes(p);
        }
        h.assertTrue(share(a, b) > share(b, a) * 1.5, "outside a duel the levels count");
        run(a, "duel fair " + b.getGameProfile().getName());
        run(b, "duel accept");
        h.assertTrue(Duels.fairTerms(a, b) != null, "a fair duel began");
        h.assertTrue(Math.abs(share(a, b) / share(b, a) - 1) < 0.02, "a hit takes the same share: " + share(a, b) + " and " + share(b, a));
        run(a, "duel cancel");
        h.assertTrue(Duels.fairTerms(a, b) == null, "over");
        h.succeed();
    }

    /** The share of {@code to}'s health that a 10 damage spell from {@code from} takes. */
    private static double share(ServerPlayer from, ServerPlayer to) {
        float spell = 10 * com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(from);
        return com.arcaneguilds.magic.Power.scaleIncoming(to, from.damageSources().indirectMagic(from, from), spell, false).amount()
                / to.getMaxHealth();
    }

    private static int DuelRules_COUNTDOWN() {
        return com.arcaneguilds.land.DuelRules.COUNTDOWN_SECONDS;
    }

    @GameTest(template = "empty", batch = "land_party", timeoutTicks = 100)
    public static void partiesGroupUpAndDontHurtEachOther(GameTestHelper h) {
        var a = at(h, new BlockPos(1, 1, 1));
        var b = at(h, new BlockPos(2, 1, 1));
        run(a, "party invite " + b.getGameProfile().getName());
        run(b, "party join " + a.getGameProfile().getName());
        h.assertTrue(Parties.same(a, b), "in one party");
        h.assertTrue(Parties.mates(a).size() == 1, "one mate");
        h.assertTrue(ArcaneGuilds.blocksDamage(b, b.damageSources().playerAttack(a)), "party mates don't hurt each other");
        run(b, "party leave");
        h.assertFalse(Parties.same(a, b), "left");
        run(a, "party disband");
        h.assertTrue(Parties.of(a) == null, "disbanded");
        h.succeed();
    }
}
