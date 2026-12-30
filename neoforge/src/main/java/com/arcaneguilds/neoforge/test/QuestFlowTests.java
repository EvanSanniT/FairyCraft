package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.Parties;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestFlow;
import com.arcaneguilds.quest.Quests;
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
            h.assertTrue(Quests.done(mate, QuestFlow.STAGE_1), "Nearby active mate shares completion");
            h.assertTrue(Quests.active(far, QuestFlow.STAGE_1), "Distant mate is untouched");
            long helperXpAfter = PlayerStore.INSTANCE.magic(helper).xp();
            long expectedRepeat = Math.round(com.arcaneguilds.quest.QuestRating.xp(QuestCatalog.active(), s1)
                    * com.arcaneguilds.quest.QuestRating.repeatShare(1));
            h.assertTrue(questLog(helper).getCompound("runs").getInt(QuestFlow.STAGE_1) == 2,
                    "Cleared nearby helper records repeat assist run (runs=" + questLog(helper).getCompound("runs").getInt(QuestFlow.STAGE_1) + ")");
            h.assertTrue(helperXpAfter == helperXpBefore + expectedRepeat,
                    "Cleared helper earns exact repeat XP (before=" + helperXpBefore + ", after=" + helperXpAfter + ", expected=" + expectedRepeat + ")");

            h.assertTrue(Quests.continueField(lead, QuestFlow.STAGE_2), "Leader explicitly continues stage 2");
            h.assertTrue(Quests.active(lead, QuestFlow.STAGE_2), "Leader started stage 2");
            h.assertFalse(Quests.active(mate, QuestFlow.STAGE_2), "One person's Continue never enrolls the squad");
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
}
