package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.LandData;
import com.arcaneguilds.law.Hunters;
import com.arcaneguilds.law.Law;
import com.arcaneguilds.law.LawRules;
import com.arcaneguilds.law.LawRules.Crime;
import com.arcaneguilds.magic.cosmetic.Wardrobe;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.UUID;

/** Crimes, fines and debts, the Rune Knights, and what a guild's name is worth. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class LawTests {
    private static ServerPlayer at(GameTestHelper h, double dx) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var pos = h.absolutePos(new BlockPos(1, 1, 1));
        p.teleportTo(h.getLevel(), pos.getX() + dx, pos.getY(), pos.getZ() + .5, 0, 0);
        p.hasChangedDimension();
        h.getLevel().getChunkSource().move(p);                               // or a chunk's edge between two mages leaves one of them in land that stands still
        return p;
    }

    private static void hit(ServerPlayer by, ServerPlayer on) {
        on.invulnerableTime = 0;
        on.setHealth(on.getMaxHealth());
        on.hurt(on.damageSources().playerAttack(by), 1);
    }

    @GameTest(template = "empty", batch = "law_1", timeoutTicks = 300)
    public static void hittingSomebodyWhoDoesNothingIsACrimeAndHittingBackIsNot(GameTestHelper h) {
        var land = LandData.get(h.getLevel().getServer());
        var server = h.getLevel().getServer();
        boolean pvp = land.pvpOutsideZones(), allowed = server.isPvpAllowed();
        land.setPvpOutsideZones(true);
        server.setPvpAllowed(true);
        var a = at(h, .5);
        var v = at(h, 2.5);
        var b = at(h, 4.5);
        h.runAfterDelay(65, () -> {                                          // nobody can be hurt right after they join
            hit(a, v);
            h.assertTrue(Law.file(a).bounty == 0, "one stray blow is only a warning");
            hit(a, v);
            h.assertTrue(Law.file(a).bounty == LawRules.price(Crime.ASSAULT, 0), "the second is a crime: " + Law.file(a).bounty);
            hit(a, v);
            h.assertTrue(Law.file(a).bounty == LawRules.price(Crime.ASSAULT, 0), "but not every blow of one attack");
            hit(v, a);
            hit(v, a);
            h.assertTrue(Law.file(v).bounty == 0, "whoever was attacked may hit back");
            h.runAfterDelay(LawRules.BLOW + 5, () -> {
                hit(a, v);
                h.assertTrue(Law.file(a).bounty == LawRules.price(Crime.ASSAULT, 0), "now it is a fight, not a crime");
                v.die(v.damageSources().playerAttack(a));
                h.assertTrue(Law.file(a).crimesOf(Crime.NEWCOMER) == 0, "nor is winning that fight a murder");
                hit(a, b);
                b.die(b.damageSources().playerAttack(a));
                h.assertTrue(Law.file(a).crimesOf(Crime.NEWCOMER) == 1 && Law.stars(a) >= 3, "killing a new mage who did nothing is: " + Law.file(a).bounty + ", killings " + Law.file(a).crimesOf(Crime.KILLING) + ", mage " + b.isAlive() + " " + b.isRemoved() + " " + a.isAlive());
                h.assertTrue(Law.file(a).reputation < 0, "and people hear of it");
                hit(v, a);
                h.assertTrue(Law.file(v).bounty == 0, "anybody may fight the wanted");
                land.setPvpOutsideZones(pvp);
                server.setPvpAllowed(allowed);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "law_2", timeoutTicks = 200)
    public static void whoeverCannotPayGoesIntoDebtAndPaysWithWhatTheyEarn(GameTestHelper h) {
        var bank = new HashMap<UUID, Long>();
        Jewels.useTestBank(bank);
        try {
            var a = at(h, .5);
            var hunter = at(h, 2.5);
            bank.put(a.getUUID(), 200_000L);
            Law.crime(a, Crime.KILLING, "");
            Law.crime(a, Crime.KILLING, "");
            h.assertTrue(Law.file(a).bounty == 300_000, "the second time costs half as much again: " + Law.file(a).bounty);
            a.die(a.damageSources().playerAttack(hunter));
            h.assertTrue(bank.get(a.getUUID()) == 0 && Law.file(a).debt == 100_000, "what the bank didn't hold is owed: " + Law.file(a).debt);
            h.assertTrue(bank.get(hunter.getUUID()) == 200_000, "the hunter gets what was there: " + bank.get(hunter.getUUID()));
            h.assertTrue(Law.stars(a) == 0 && Law.file(a).crimesOf(Crime.KILLING) == 2, "the bounty is gone, the record isn't");
            bank.put(a.getUUID(), 160_000L);
            Law.settle(a);
            h.assertTrue(Law.file(a).debt == 0 && bank.get(a.getUUID()) == 60_000 && bank.get(hunter.getUUID()) == 300_000, "and the rest as soon as it is earned: " + bank);
        } finally {
            Jewels.useTestBank(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "law_3", timeoutTicks = 200)
    public static void runeKnightsComeForTheWantedAndOnlyForThem(GameTestHelper h) {
        var level = h.getLevel();
        var a = at(h, .5);
        var other = at(h, 2.5);
        var middle = a.chunkPosition();
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.getChunk(middle.x + x, middle.z + z);
        h.assertFalse(Hunters.hurry(a), "nobody comes for somebody without stars");
        Law.crime(a, Crime.KILLING, "");
        h.assertTrue(Hunters.hurry(a), "two stars bring them");
        var knights = Hunters.after(a.getUUID());
        h.assertTrue(knights.size() == LawRules.squad(2), "two of them: " + knights.size());
        for (var k : knights) h.assertTrue(k.distanceTo(a) > 15 && k.distanceTo(a) < 60, "nearby, not on top of the mage: " + k.distanceTo(a));
        var k = knights.getFirst();
        float health = k.getHealth();
        k.hurt(k.damageSources().playerAttack(other), 5);
        h.assertTrue(k.getHealth() == health, "a stranger can't fight them");
        k.hurt(k.damageSources().playerAttack(a), 5);
        h.assertTrue(k.getHealth() < health, "the wanted mage can");
        long bounty = Law.file(a).bounty;
        for (var x : knights) x.die(x.damageSources().playerAttack(a));
        h.assertTrue(Hunters.after(a.getUUID()).isEmpty() && Law.file(a).bounty > bounty, "beating them all raises the bounty");
        h.assertTrue(Hunters.hurry(a), "and more will come");
        a.die(a.damageSources().mobAttack(Hunters.after(a.getUUID()).getFirst()));
        h.assertTrue(Law.stars(a) > 0 && Hunters.after(a.getUUID()).isEmpty(), "losing to them costs a fine; the bounty waits for another player");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "law_4", timeoutTicks = 100)
    public static void goodDeedsMakeANameForAMageAndTheirGuild(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var a = at(h, .5);
        var b = at(h, 2.5);
        var guilds = GuildData.get(server);
        var g = guilds.create("law" + a.getUUID().toString().substring(0, 6), a.getUUID());
        guilds.addMember(g, b.getUUID());
        try {
            h.assertTrue(Law.master(a) && !Law.master(b), "whoever makes the guild is its Guild Master");
            com.arcaneguilds.core.platform.PlayerStore.INSTANCE.refreshName(a);
            h.assertTrue(a.getDisplayName().getString().contains("Guild Master "), "and everybody can see it: " + a.getDisplayName().getString());
            Law.good(b, "Saved a town", 200);
            h.assertTrue(LawRules.name(Law.file(b).reputation) == LawRules.Name.KNOWN && g.reputation == 200, "a member's deed counts for both");
            h.assertTrue(LawRules.guildRank(g.reputation) == LawRules.GuildRank.LOCAL, "the guild rose");
            var again = GuildData.load(guilds.save(new net.minecraft.nbt.CompoundTag(), h.getLevel().registryAccess()), h.getLevel().registryAccess());
            h.assertTrue(again.byName(g.name).reputation == 200, "and it is saved");
            Law.crime(b, Crime.TOWNSFOLK, "");
            h.assertTrue(g.reputation < 200, "a member's crime hurts the guild");
            h.assertTrue(b.getDisplayName().getString().contains("★"), "the wanted wear their stars: " + b.getDisplayName().getString());
        } finally {
            guilds.disband(g);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "law_5", timeoutTicks = 100)
    public static void theCoatTheCrownAndTheStrongerMagicBelongToWhoeverLeads(GameTestHelper h) {
        var leader = at(h, 1);
        var mate = at(h, 3);
        var guilds = GuildData.get(leader.server);
        var g = guilds.create("Lead" + leader.getStringUUID().substring(0, 8), leader.getUUID());
        guilds.addMember(g, mate.getUUID());
        for (String id : Wardrobe.MASTER_ONLY) {
            h.assertTrue(Wardrobe.hasUnlocked(leader, id) && !Wardrobe.hasUnlocked(mate, id), id + " is not the leader's alone");
            h.assertFalse(Wardrobe.grantFromCommand(mate, id), id + " can be given away");
        }
        h.assertTrue(Wardrobe.equip(leader, "cape_guild_master") && Wardrobe.look(leader).cape().equals("cape_guild_master"), "the coat stays off");
        h.assertTrue(Law.masterBoost(leader) > 1 && Law.masterBoost(mate) > 1, "no stronger magic near the Guild Master");
        mate.setPos(leader.getX() + LawRules.MASTER_REACH + 1, leader.getY(), leader.getZ());
        h.assertTrue(Law.masterBoost(mate) == 1, "stronger magic far away from the Guild Master");
        g.leader = mate.getUUID();
        h.assertTrue(Wardrobe.look(leader).cape().isEmpty() && !Wardrobe.hasUnlocked(leader, "cape_guild_master"), "the old leader keeps the coat");
        h.assertTrue(Wardrobe.equip(mate, "acc_guild_crown"), "the new leader has no crown");
        guilds.disband(g);
        h.succeed();
    }

    /** Two friends taking turns at crime and arrest would make themselves a name, and a seat in the Council, for nothing. */
    @GameTest(template = "empty", batch = "law_6", timeoutTicks = 100)
    public static void theSameArrestMakesANameOnceADay(GameTestHelper h) {
        var bank = new HashMap<UUID, Long>();
        Jewels.useTestBank(bank);
        try {
            var a = at(h, .5);
            var hunter = at(h, 2.5);
            bank.put(a.getUUID(), 5_000_000L);
            int before = Law.file(hunter).reputation;
            Law.crime(a, Crime.KILLING, "");
            Law.died(a, a.damageSources().playerAttack(hunter));
            int once = Law.file(hunter).reputation;
            long paid = bank.get(hunter.getUUID());
            h.assertTrue(once > before && paid > 0, "an arrest is a good deed");
            Law.crime(a, Crime.KILLING, "");
            Law.died(a, a.damageSources().playerAttack(hunter));
            h.assertTrue(Law.file(a).bounty == 0 && bank.get(hunter.getUUID()) > paid, "the second still pays");
            h.assertTrue(Law.file(hunter).reputation == once, "but makes no name: " + once + " to " + Law.file(hunter).reputation);
        } finally {
            Jewels.useTestBank(null);
        }
        h.succeed();
    }
}
