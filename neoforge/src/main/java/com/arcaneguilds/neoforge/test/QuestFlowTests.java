package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.Parties;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestFlow;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.QuestScenes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone A live GameTests for the Greenhollow Hills continuous expedition. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class QuestFlowTests {
    private QuestFlowTests() {}

    private static CompoundTag questLog(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getCompound("arcaneguilds.quests");
    }

    private static void saveQuestLog(ServerPlayer p, CompoundTag log) {
        PlayerStore.INSTANCE.extra(p).put("arcaneguilds.quests", log);
    }

    private static void finishTasks(ServerPlayer p, QuestCatalog.Quest q) {
        var log = questLog(p);
        var active = log.getCompound("active");
        int[] prog = new int[q.tasks().size()];
        for (int i = 0; i < q.tasks().size(); i++) prog[i] = q.tasks().get(i).need();
        active.putIntArray(q.id(), prog);
        log.put("active", active);
        saveQuestLog(p, log);
    }

    private static void setProg(ServerPlayer p, String id, int[] prog) {
        var log = questLog(p);
        var active = log.getCompound("active");
        active.putIntArray(id, prog);
        log.put("active", active);
        saveQuestLog(p, log);
    }

    @GameTest(template = "empty", batch = "quest-flow")
    public static void soloGreenhollowExpeditionUsesThreeFieldReportsAndNpcFinale(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var s1 = Step43Tests.quest(QuestFlow.STAGE_1);
        var s2 = Step43Tests.quest(QuestFlow.STAGE_2);
        var s3 = Step43Tests.quest(QuestFlow.STAGE_3);
        var s4 = Step43Tests.quest(QuestFlow.STAGE_4);

        h.assertTrue(Quests.start(p, s1), "Stage 1 starts");
        finishTasks(p, s1);
        h.assertTrue(Quests.trackedTargetPos(p) == null, "Ready stage 1 clears obsolete NPC arrow");
        var hud = new CompoundTag();
        Quests.writeHud(p, hud);
        h.assertFalse(hud.getCompound("quest").contains("tx"), "HUD clears NPC coords on reportable stage");

        h.assertTrue(Quests.reportField(p, QuestFlow.STAGE_1), "Stage 1 reports in field");
        h.assertTrue(Quests.done(p, QuestFlow.STAGE_1), "Stage 1 is paid and done");
        h.assertFalse(Quests.active(p, QuestFlow.STAGE_2), "Stage 2 waits for explicit Continue");

        h.assertTrue(Quests.continueField(p, QuestFlow.STAGE_2), "Stage 2 continues in field");
        h.assertTrue(Quests.active(p, QuestFlow.STAGE_2), "Stage 2 is active");
        h.assertTrue(questLog(p).getString("track").equals(QuestFlow.STAGE_2), "Stage 2 is tracked");
        finishTasks(p, s2);
        h.assertTrue(Quests.reportField(p, QuestFlow.STAGE_2), "Stage 2 reports in field");
        h.assertFalse(Quests.active(p, QuestFlow.STAGE_3), "Stage 3 waits for explicit Continue");

        h.assertTrue(Quests.continueField(p, QuestFlow.STAGE_3), "Stage 3 continues in field");
        finishTasks(p, s3);
        h.assertTrue(Quests.reportField(p, QuestFlow.STAGE_3), "Stage 3 reports in field");
        h.assertFalse(Quests.active(p, QuestFlow.STAGE_4), "Stage 4 waits for explicit Continue");

        h.assertTrue(Quests.continueField(p, QuestFlow.STAGE_4), "Stage 4 continues in field");
        finishTasks(p, s4);
        h.assertFalse(Quests.reportField(p, QuestFlow.STAGE_4), "Finale must never field-report");
        h.assertTrue(Quests.active(p, QuestFlow.STAGE_4), "Finale remains active for Sweeper");
        h.assertTrue(Quests.complete(p, s4), "Finale completes at NPC path");
        h.assertTrue(Quests.done(p, QuestFlow.STAGE_4), "Finale is done");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-flow")
    public static void invalidFieldActionsAndReplayRejected(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var s1 = Step43Tests.quest(QuestFlow.STAGE_1);
        long j0 = Jewels.balance(p);

        h.assertFalse(Quests.continueField(p, QuestFlow.STAGE_1), "Cannot field-start stage 1");
        h.assertFalse(Quests.continueField(p, QuestFlow.STAGE_2), "Cannot skip to stage 2 before stage 1");
        h.assertFalse(Quests.continueField(p, "hakobe/missing_father"), "Unrelated ID rejected");
        h.assertFalse(Quests.reportField(p, "hakobe/missing_father"), "Unrelated report rejected");

        Quests.start(p, s1);
        setProg(p, QuestFlow.STAGE_1, new int[]{1, 5, 3});
        h.assertFalse(Quests.reportField(p, QuestFlow.STAGE_1), "5/6 goblins must be rejected");
        h.assertTrue(Jewels.balance(p) == j0, "No payout on partial report");

        finishTasks(p, s1);
        h.assertTrue(Quests.reportField(p, QuestFlow.STAGE_1), "Valid report pays once");
        long j1 = Jewels.balance(p);
        h.assertTrue(j1 == j0 + s1.reward().jewel(), "Stage 1 paid exact Jewel");
        h.assertFalse(Quests.reportField(p, QuestFlow.STAGE_1), "Replay report rejected");
        h.assertFalse(Quests.complete(p, s1), "NPC turn-in after field report rejected");
        h.assertTrue(Jewels.balance(p) == j1, "No double payout");
        h.assertFalse(Quests.continueField(p, QuestFlow.STAGE_3), "Cannot skip stage 2 to stage 3");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-flow")
    public static void squadRulesAndNoForcedEnroll(GameTestHelper h) {
        var lead = Step43Tests.mage(h);
        var mate = Step43Tests.mage(h);
        var helper = Step43Tests.mage(h);
        var far = Step43Tests.mage(h);
        mate.moveTo(lead.position().add(1, 0, 0));
        helper.moveTo(lead.position().add(-1, 0, 0));
        far.moveTo(lead.position().add(200, 0, 0));
        try {
            Step43Tests.run(lead, "party invite " + mate.getGameProfile().getName());
            Step43Tests.run(mate, "party join " + lead.getGameProfile().getName());
            Step43Tests.run(lead, "party invite " + helper.getGameProfile().getName());
            Step43Tests.run(helper, "party join " + lead.getGameProfile().getName());
            Step43Tests.run(lead, "party invite " + far.getGameProfile().getName());
            Step43Tests.run(far, "party join " + lead.getGameProfile().getName());
            h.assertTrue(Parties.same(lead, mate) && Parties.same(lead, helper) && Parties.same(lead, far), "All 4 in party");

            var s1 = Step43Tests.quest(QuestFlow.STAGE_1);
            Quests.start(lead, s1);
            Quests.start(mate, s1);
            Quests.start(far, s1);
            // Helper already completed stage 1 earlier.
            var hLog = questLog(helper);
            var hDone = hLog.getCompound("done");
            hDone.putLong(QuestFlow.STAGE_1, 1);
            hLog.put("done", hDone);
            saveQuestLog(helper, hLog);
            long helperXpBefore = PlayerStore.INSTANCE.magic(helper).xp();

            finishTasks(lead, s1);
            h.assertTrue(Quests.reportField(lead, QuestFlow.STAGE_1), "Leader reports stage 1");
            h.assertTrue(Quests.active(mate, s1.id()) && !Quests.done(mate, s1.id()), "Unfinished mate stays active");
            finishTasks(mate, s1);
            h.assertTrue(Quests.reportField(mate, s1.id()), "Mate completes independently when ready");
            h.assertTrue(Quests.active(far, QuestFlow.STAGE_1), "Distant mate is untouched");
            long helperXpAfter = PlayerStore.INSTANCE.magic(helper).xp();
            h.assertTrue(!questLog(helper).getCompound("runs").contains(s1.id()),
                    "Two nearby reports never add a run to a previous clear");
            h.assertTrue(helperXpAfter == helperXpBefore, "No passive XP from other players' reports");

            h.assertTrue(Quests.continueField(lead, QuestFlow.STAGE_2), "Leader explicitly continues stage 2");
            h.assertTrue(Quests.active(lead, QuestFlow.STAGE_2), "Leader started stage 2");
            h.assertFalse(Quests.active(mate, QuestFlow.STAGE_2), "One person's Continue never enrolls the squad");
            var s2 = Step43Tests.quest(QuestFlow.STAGE_2);
            h.assertTrue(Quests.continueField(mate, s2.id()), "Mate opts into stage 2");
            finishTasks(lead, s2);
            finishTasks(mate, s2);
            h.assertTrue(Quests.reportField(lead, s2.id()) && Quests.done(mate, s2.id()),
                    "Two ready teammates still share the clear");
            h.assertFalse(Quests.reportField(mate, s2.id()), "No second payment after a shared clear");
        } finally {
            Step43Tests.run(lead, "party disband");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-flow")
    public static void rewardTotalsMatchOriginalRoute(GameTestHelper h) {
        var npc = Step43Tests.mage(h);
        var flow = Step43Tests.mage(h);
        String[] ids = {QuestFlow.STAGE_1, QuestFlow.STAGE_2, QuestFlow.STAGE_3, QuestFlow.STAGE_4};
        for (int i = 0; i < ids.length; i++) {
            var q = Step43Tests.quest(ids[i]);
            Quests.start(npc, q);
            finishTasks(npc, q);
            Quests.complete(npc, q);

            if (i == 0) Quests.start(flow, q);
            else Quests.continueField(flow, ids[i]);
            finishTasks(flow, q);
            if (i < 3) Quests.reportField(flow, ids[i]);
            else Quests.complete(flow, q);
        }
        h.assertTrue(Jewels.balance(npc) == Jewels.balance(flow), "Jewels match exactly");
        h.assertTrue(PlayerStore.INSTANCE.magic(npc).xp() == PlayerStore.INSTANCE.magic(flow).xp(), "Base XP matches exactly");
        h.assertTrue(Quests.finished(npc) == Quests.finished(flow), "Finished count matches");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-flow")
    public static void hiddenTrackerStaysHiddenAcrossFieldReport(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var s1 = Step43Tests.quest(QuestFlow.STAGE_1);
        Step43Tests.run(p, "quests toggle");
        Quests.start(p, s1);
        finishTasks(p, s1);
        h.assertTrue(Quests.reportField(p, QuestFlow.STAGE_1), "Field report succeeds while hidden");
        var afterReport = new CompoundTag();
        Quests.writeHud(p, afterReport);
        h.assertTrue(afterReport.getBoolean("quest_hidden"), "Hidden setting preserved after report");
        h.assertTrue(Quests.continueField(p, QuestFlow.STAGE_2), "Continue succeeds while hidden");
        var afterCont = new CompoundTag();
        Quests.writeHud(p, afterCont);
        h.assertTrue(afterCont.getBoolean("quest_hidden"), "Hidden setting preserved after continue");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-flow")
    public static void dailyRemoteReportRequiresExactProgressAndCurrentPeriod(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var sweep = Step43Tests.quest(QuestFlow.DAILY_SWEEP);
        var big = Step43Tests.quest(QuestFlow.DAILY_BIG_GAME);
        var hold = Step43Tests.quest("dailies/daily_hold_the_road");
        long period = com.arcaneguilds.quest.Quests.stamp(QuestCatalog.active().chapter("dailies"));
        long j0 = Jewels.balance(p);

        // Non-allowlisted daily never reports remotely.
        Quests.start(p, hold);
        finishTasks(p, hold);
        h.assertFalse(Quests.reportField(p, hold.id() + "@" + period), "Hold the road cannot remote-report");

        // Sweep requires 10/10 AND exact current period.
        Quests.start(p, sweep);
        setProg(p, sweep.id(), new int[]{9});
        h.assertFalse(Quests.reportField(p, sweep.id() + "@" + period), "9/10 sweep rejected");
        finishTasks(p, sweep);
        h.assertFalse(Quests.reportField(p, sweep.id()), "Missing period rejected for daily");
        h.assertFalse(Quests.reportField(p, sweep.id() + "@" + (period - 1)), "Stale period rejected for daily");
        h.assertTrue(Quests.reportField(p, sweep.id() + "@" + period), "Valid sweep remote report succeeds");
        long j1 = Jewels.balance(p);
        h.assertTrue(j1 == j0 + sweep.reward().jewel(), "Sweep paid exact Jewel");
        h.assertFalse(Quests.reportField(p, sweep.id() + "@" + period), "Replay daily report rejected");
        h.assertFalse(Quests.complete(p, sweep), "NPC/board turn-in after field report rejected");
        h.assertTrue(Jewels.balance(p) == j1, "No double payout");

        // Big game requires BOTH 4 wolves AND the Pack Leader miniboss.
        Quests.start(p, big);
        setProg(p, big.id(), new int[]{4, 0});
        h.assertFalse(Quests.reportField(p, big.id() + "@" + period), "4/4 wolves without Pack Leader rejected");
        finishTasks(p, big);
        h.assertTrue(Quests.reportField(p, big.id() + "@" + period), "Big game remote report succeeds once miniboss done");
        h.assertTrue(Quests.done(p, big.id()), "Big game marked done for period");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-flow")
    public static void drumBelowBranchChoicePersistsLocksAndIsolatesParty(GameTestHelper h) {
        var sealMage = Step43Tests.mage(h);
        var hordeMage = Step43Tests.mage(h);
        var s1 = Step43Tests.quest(QuestFlow.STAGE_1);
        var s2 = Step43Tests.quest(QuestFlow.STAGE_2);
        var s3 = Step43Tests.quest(QuestFlow.STAGE_3);
        var beastHide = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("arcaneguilds", "beast_hide"));

        // Finish stages 1 & 2 for both players.
        for (var p : new ServerPlayer[]{sealMage, hordeMage}) {
            Quests.start(p, s1); finishTasks(p, s1); Quests.reportField(p, s1.id());
            Quests.continueField(p, s2.id()); finishTasks(p, s2); Quests.reportField(p, s2.id());
        }
        try {
            Step43Tests.run(sealMage, "party invite " + hordeMage.getGameProfile().getName());
            Step43Tests.run(hordeMage, "party join " + sealMage.getGameProfile().getName());
            h.assertTrue(Parties.same(sealMage, hordeMage), "Both in party");

            // Invalid route rejected.
            h.assertFalse(Quests.continueField(sealMage, s3.id() + "@bogus"), "Unknown route rejected");
            // Choose opposite routes before starting.
            h.assertTrue(Quests.continueField(sealMage, s3.id() + "@seal"), "Seal route starts");
            h.assertTrue(Quests.continueField(hordeMage, s3.id() + "@horde"), "Horde route starts");
            h.assertTrue(QuestFlow.ROUTE_SEAL.equals(Quests.route(sealMage, s3.id())), "Seal route saved");
            h.assertTrue(QuestFlow.ROUTE_HORDE.equals(Quests.route(hordeMage, s3.id())), "Horde route saved");

            // Simulate arrival on a flat, unclaimed part of the test world. Both routes need a live marker.
            var level = h.getLevel();
            var center = new BlockPos(43600, 240, 24008);
            for (int x = -22; x <= 22; x++) for (int z = -22; z <= 22; z++)
                level.setBlock(center.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
            for (var mage : new ServerPlayer[]{sealMage, hordeMage}) {
                mage.teleportTo(level, center.getX() + .5, center.getY(), center.getZ() + .5, 0, 0);
                setProg(mage, s3.id(), new int[]{1, 0});
                Quests.check(mage, s3);
            }
            h.assertTrue(QuestScenes.here(sealMage).stream().anyMatch(e -> e.getName().getString().equals("Drum Site")),
                    "Seal mage has a drum site");
            h.assertTrue(QuestScenes.here(hordeMage).stream().anyMatch(e -> e.getName().getString().equals("Hold this ground")),
                    "Opposite route has its own defense marker");

            // Route locks once scene credit starts.
            setProg(sealMage, s3.id(), new int[]{1, 1});
            h.assertFalse(Quests.chooseRoute(sealMage, s3.id(), QuestFlow.ROUTE_HORDE), "Cannot switch route after progress");

            // Finishing seal route does NOT force-complete conflicting horde teammate.
            finishTasks(hordeMage, s3); // Ready, but on a different route.
            finishTasks(sealMage, s3);
            h.assertTrue(Quests.reportField(sealMage, s3.id()), "Seal route reports cleanly");
            h.assertTrue(Quests.active(hordeMage, s3.id()), "Conflicting horde route stays active");
            h.assertTrue(sealMage.getInventory().countItem(beastHide) == 3, "Seal route grants exact 3 Beast Hides");
            h.assertTrue(QuestFlow.ROUTE_HORDE.equals(Quests.route(sealMage, s3.id())), "Saved route cleared on completion");
            h.assertTrue(Quests.continueField(sealMage, QuestFlow.STAGE_4), "Seal route opens the same finale");
        } finally {
            Step43Tests.run(sealMage, "party disband");
        }
        h.succeed();
    }
}
