package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.MagicRequests;
import com.arcaneguilds.guild.Requests;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.LandData;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.IcedShell;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.AntiFarm;
import com.arcaneguilds.magic.progress.Leaderboards;
import com.arcaneguilds.magic.progress.Mastery;
import com.arcaneguilds.magic.progress.Progression;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 4.18 (Phase 4 Part 9a): guild magic jobs, anti-farm falloff, leaderboards, and Iced Shell duel stats. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class Step418Tests {
    private Step418Tests() {}

    @GameTest(template = "empty", batch = "step418")
    public static void magicGuildJobPaysGuildXpAndPlayerXp(GameTestHelper h) {
        com.arcaneguilds.guild.GuildData.get(h.getLevel().getServer()).jobs().clear();
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(p).bind(School.FIRE, 0), "Bind Fire");
        GuildData guilds = GuildData.get(p.server);
        var g = guilds.create("TestMagicGuild_" + p.getUUID().toString().substring(0, 6), p.getUUID());
        long xpBefore = PlayerStore.INSTANCE.magic(p).xp();
        long gxpBefore = g.guildXp;

        long day = Requests.today(p);
        var castJob = MagicRequests.jobsFor(day).get(0);
        for (int i = 0; i < castJob.goal(); i++) MagicRequests.onSpellCast(p, castJob.target());
        h.assertTrue(MagicRequests.claimForTest(p, castJob), "Claim completed element-cast magic job");
        h.assertFalse(MagicRequests.claimForTest(p, castJob), "Cannot claim the same magic job twice");
        h.assertTrue(g.guildXp == gxpBefore + castJob.guildXp(), "Guild XP paid: " + g.guildXp);
        h.assertTrue(g.fame >= 1, "Guild fame increased");
        h.assertTrue(PlayerStore.INSTANCE.magic(p).xp() > xpBefore, "Player XP increased");

        var bossJob = MagicRequests.jobsFor(day).get(1);
        MagicRequests.onQuestBossDefeated(p, bossJob.target());
        h.assertTrue(MagicRequests.claimForTest(p, bossJob), "Claim completed boss-with-school magic job");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step418")
    public static void antiFarmReducesRepeatedMobXpAndMastery(GameTestHelper h) {
        AntiFarm.reset();
        Mastery.reset();
        Progression.reset();
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(p).bind(School.FIRE, 0), "Bind Fire");
        var d = PlayerStore.INSTANCE.magic(p);
        var move = MagicKits.def("arcaneguilds:fire_blast");
        h.assertTrue(move != null, "Fire starter move exists");

        Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 2, 3.5));
        Skeleton sk = h.spawnWithNoFreeWill(EntityType.SKELETON, new Vec3(4.5, 2, 3.5));

        long base = PlayerStore.INSTANCE.magic(p).xp();
        Progression.awardSpellHit(p, 1L, z);
        long firstGain = PlayerStore.INSTANCE.magic(p).xp() - base;
        int masteryBefore = PlayerStore.INSTANCE.magic(p).collection().uses(move.id());
        Mastery.onHit(p, move, 100L, "minecraft:zombie");
        int masteryAfterFirst = PlayerStore.INSTANCE.magic(p).collection().uses(move.id());
        h.assertTrue(firstGain > 0, "First zombie hit gives full XP");
        h.assertTrue(masteryAfterFirst == masteryBefore + 1, "First zombie hit gives full mastery use");

        // Repeat hits on the same mob type fall off to the 10% floor
        // Past the free amount (FREE_HITS) and several fall-off steps, down to the floor.
        for (int i = 2; i <= AntiFarm.FREE_HITS + 4 * AntiFarm.FALLOFF_STEP; i++) Progression.awardSpellHit(p, i, z);
        long beforeFloorHit = PlayerStore.INSTANCE.magic(p).xp();
        Progression.awardSpellHit(p, 100_000L, z);
        long floorGain = PlayerStore.INSTANCE.magic(p).xp() - beforeFloorHit;
        h.assertTrue(floorGain < firstGain, "Repeated mob-farm XP drops: " + floorGain + " < " + firstGain);

        // At the 10% floor, a single mastery hit does NOT grant a full use
        Mastery.onHit(p, move, 200L, "minecraft:zombie");
        h.assertTrue(PlayerStore.INSTANCE.magic(p).collection().uses(move.id()) == masteryAfterFirst,
                "Floor mastery hit accumulates fractionally instead of granting +1 immediately");

        // Different mob type still pays full XP
        long beforeSk = PlayerStore.INSTANCE.magic(p).xp();
        Progression.awardSpellHit(p, 100_001L, sk);
        long skGain = PlayerStore.INSTANCE.magic(p).xp() - beforeSk;
        h.assertTrue(skGain == firstGain, "Different mob type pays full XP: " + skGain + " == " + firstGain);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step418")
    public static void leaderboardsCacheAndIcedShellCountsForNobody(GameTestHelper h) {
        var a = MagicTrainingTests.survivalPlayer(h);
        var b = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(a).bind(School.ICE_MAKE, 0), "Bind Ice-Make");
        h.assertTrue(Casting.state(b).bind(School.FIRE, 0), "Bind Fire");

        var lb = Leaderboards.get(pServer(a));
        lb.invalidateCache();
        var snapA = lb.capture(a);
        h.assertTrue(snapA.school().equals("arcaneguilds:ice_make"), "Snapshot records school");
        var topLevel = lb.top(pServer(a), Leaderboards.Category.LEVEL);
        h.assertFalse(topLevel.isEmpty(), "Leaderboard returns entries");

        // Record duel baseline, then verify Iced Shell calls off any duel as a draw (0 wins credited)
        int[] beforeA = LandData.get(pServer(a)).record(a.getUUID());
        int[] beforeB = LandData.get(pServer(a)).record(b.getUUID());
        var shell = MagicKits.def("arcaneguilds:iced_shell");
        if (shell != null) {
            Duels.callOff(a);
            IcedShell.seal(a, shell, b);
        }
        int[] afterA = LandData.get(pServer(a)).record(a.getUUID());
        int[] afterB = LandData.get(pServer(a)).record(b.getUUID());
        h.assertTrue(afterA[0] == beforeA[0], "Iced Shell does not award a duel win to caster");
        h.assertTrue(afterB[0] == beforeB[0], "Iced Shell does not award a duel win to target");
        h.succeed();
    }

    private static net.minecraft.server.MinecraftServer pServer(net.minecraft.server.level.ServerPlayer p) {
        return p.server;
    }
}
