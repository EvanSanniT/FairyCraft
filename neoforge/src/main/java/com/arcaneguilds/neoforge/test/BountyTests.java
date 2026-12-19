package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.bounty.Bounties;
import com.arcaneguilds.bounty.BountyData;
import com.arcaneguilds.bounty.JewelBank;
import com.arcaneguilds.guild.GuildData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Player bounties: paid from the bank, claimed by a killer from another guild, never by the target's guildmates. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class BountyTests {
    private static ServerPlayer at(GameTestHelper h, double dx) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var pos = h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        p.teleportTo(h.getLevel(), pos.getX() + dx, pos.getY(), pos.getZ() + .5, 0, 0);
        p.hasChangedDimension();      // what a real client's arrival does; a mock player otherwise stays unhurtable
        return p;
    }

    @GameTest(template = "empty", batch = "bounties_1", timeoutTicks = 200)
    public static void aBountyIsPaidFromTheBankAndClaimedByAnotherGuild(GameTestHelper h) {
        Map<UUID, Long> bank = new HashMap<>();
        JewelBank.useTestBank(bank);
        var server = h.getLevel().getServer();
        var poster = at(h, .5);
        var target = at(h, 2.5);
        var mate = at(h, 4.5);
        var hunter = at(h, 6.5);
        var guilds = GuildData.get(server);
        var guild = guilds.create("bountytest" + target.getUUID().toString().substring(0, 6), target.getUUID());
        guilds.addMember(guild, mate.getUUID());
        try {
            bank.put(poster.getUUID(), 20_000L);
            h.assertFalse(Bounties.place(poster, poster, 5_000), "no bounty on yourself");
            h.assertFalse(Bounties.place(poster, target, 50_000), "not more than the bank holds");
            h.assertTrue(bank.get(poster.getUUID()) == 20_000L, "and a refused bounty takes nothing");
            h.assertTrue(Bounties.place(poster, target, 12_000), "a bounty is posted");
            h.assertTrue(Bounties.place(poster, target, 3_000), "and can be raised");
            h.assertTrue(bank.get(poster.getUUID()) == 5_000L, "it came out of the poster's bank: " + bank.get(poster.getUUID()));
            h.assertTrue(BountyData.get(server).total(target.getUUID()) == 15_000L, "bounties add up");

            var src = target.serverLevel().damageSources();
            h.assertTrue(com.arcaneguilds.core.ArcaneGuilds.blocksDamage(target, src.playerAttack(mate)),
                    "guildmates can't hurt each other at all");
            h.assertFalse(com.arcaneguilds.core.ArcaneGuilds.blocksDamage(target, src.playerAttack(hunter)),
                    "a player from outside the guild can");
            // and should a kill still be put down to a guildmate, it claims nothing
            Bounties.died(target, target.serverLevel().damageSources().playerAttack(mate));
            h.assertTrue(bank.getOrDefault(mate.getUUID(), 0L) == 0L, "a guildmate can't claim it");
            h.assertTrue(BountyData.get(server).total(target.getUUID()) == 15_000L, "and the bounty stays up");

            target.die(src.playerAttack(hunter));   // the test server has PvP off, so the death itself, as a hit would end
            h.assertTrue(bank.getOrDefault(hunter.getUUID(), 0L) == 15_000L, "a killer from outside the guild is paid the lot: "
                    + bank.get(hunter.getUUID()));
            h.assertTrue(BountyData.get(server).total(target.getUUID()) == 0L, "and the bounty comes down");

            h.assertTrue(Bounties.place(poster, hunter, 1_000), "a bounty on someone else");
            h.assertTrue(Bounties.refund(server, hunter.getUUID()) == 1_000L && bank.get(poster.getUUID()) == 5_000L,
                    "staff clearing it gives the poster their Jewel back");
            h.succeed();
        } finally {
            guilds.disband(guild);
            JewelBank.useTestBank(null);
        }
    }

    /** With Jewel Economy installed (the server's currency), bounties move real bank money. Passes as a no-op without it. */
    @GameTest(template = "empty", batch = "bounties_2", timeoutTicks = 100)
    public static void theRealBankPaysWhenJewelEconomyIsInstalled(GameTestHelper h) {
        if (!dev.architectury.platform.Platform.isModLoaded(JewelBank.MOD_ID)) {
            h.succeed();
            return;
        }
        var server = h.getLevel().getServer();
        var poster = at(h, .5);
        var target = at(h, 2.5);
        var hunter = at(h, 4.5);
        h.assertTrue(JewelBank.available(), "the bridge finds Jewel Economy's bank");
        long start = JewelBank.balance(server, poster.getUUID());
        h.assertTrue(JewelBank.give(server, poster.getUUID(), 8_000, "test"), "the bank takes deposits");
        h.assertTrue(Bounties.place(poster, target, 6_000), "a bounty is posted from the real bank");
        h.assertTrue(JewelBank.balance(server, poster.getUUID()) == start + 2_000, "and it left the bank");
        long before = JewelBank.balance(server, hunter.getUUID());
        target.die(target.serverLevel().damageSources().playerAttack(hunter));
        h.assertTrue(JewelBank.balance(server, hunter.getUUID()) == before + 6_000, "the killer's bank is paid");
        h.succeed();
    }
}
