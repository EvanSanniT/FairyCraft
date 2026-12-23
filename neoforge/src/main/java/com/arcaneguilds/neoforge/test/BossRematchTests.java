package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.quest.BossRematchRules;
import com.arcaneguilds.quest.BossRematches;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.StoryBattles;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Part 2B GameTests for boss rematches: unlocks, rewards, daily reset, locked refusal, party gate, story isolation. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class BossRematchTests {
    private static void completeBossQuest(ServerPlayer p, String qid) {
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(30, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, magic);
        var q = QuestCatalog.active().quest(qid);
        for (var req : q.requires()) {
            var rq = QuestCatalog.active().quest(req);
            if (rq != null) {
                Quests.start(p, rq);
                Quests.forceComplete(p, rq);
            }
        }
        Quests.start(p, q);
        Quests.forceComplete(p, q);
    }

    @GameTest(template = "empty", batch = "story-battles")
    public static void unlocksRefusalsAndNoStoryProgressChange(GameTestHelper h) {
        ServerPlayer p = Step43Tests.mage(h);
        String qid = "hakobe/the_ape_king";
        var q = QuestCatalog.active().quest(qid);

        // Before completing story quest, all rematch levels are refused
        h.assertTrue(BossRematches.refusal(p, qid, BossRematchRules.NORMAL) != null, "Cannot rematch before story clear");
        h.assertTrue(BossRematches.start(p, qid, BossRematchRules.NORMAL) == -1, "Locked start returns -1");

        completeBossQuest(p, qid);
        var doneBefore = PlayerStore.INSTANCE.extra(p).getCompound("arcaneguilds.quests").getCompound("done").copy();
        var activeBefore = PlayerStore.INSTANCE.extra(p).getCompound("arcaneguilds.quests").getCompound("active").copy();

        // Normal is unlocked; Hard and Nightmare are locked
        h.assertTrue(BossRematches.refusal(p, qid, BossRematchRules.NORMAL) == null, "Normal unlocked after story clear");
        h.assertTrue(BossRematches.refusal(p, qid, BossRematchRules.HARD) != null, "Hard locked before Normal win");
        h.assertTrue(BossRematches.refusal(p, qid, BossRematchRules.NIGHTMARE) != null, "Nightmare locked before Hard win");

        // Trying locked Hard gives no reward and does not advance best
        long xpBefore = PlayerStore.INSTANCE.magic(p).xp();
        BossRematches.onWin(p, q, BossRematchRules.HARD, 20000L);
        h.assertTrue(BossRematches.best(p, qid) == 0, "Locked Hard did not advance best");
        h.assertTrue(PlayerStore.INSTANCE.magic(p).xp() == xpBefore, "Locked Hard gave no XP");

        // Beating Normal unlocks Hard
        BossRematches.onWin(p, q, BossRematchRules.NORMAL, 20000L);
        h.assertTrue(BossRematches.best(p, qid) == 1, "Normal win sets best=1");
        h.assertTrue(BossRematches.refusal(p, qid, BossRematchRules.HARD) == null, "Hard unlocked after Normal win");

        // Story progress is completely untouched
        h.assertTrue(PlayerStore.INSTANCE.extra(p).getCompound("arcaneguilds.quests").getCompound("done").equals(doneBefore),
                "Story done map unchanged");
        h.assertTrue(PlayerStore.INSTANCE.extra(p).getCompound("arcaneguilds.quests").getCompound("active").equals(activeBefore),
                "Story active map unchanged");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "story-battles")
    public static void dailyFullRewardRepeatFalloffAndFirstWinBonuses(GameTestHelper h) {
        ServerPlayer p = Step43Tests.mage(h);
        String qid = "hakobe/the_ape_king";
        var q = QuestCatalog.active().quest(qid);
        completeBossQuest(p, qid);

        long day1 = 21000L;
        long xp0 = PlayerStore.INSTANCE.magic(p).xp();
        long jewel0 = Jewels.balance(p);
        BossRematches.onWin(p, q, BossRematchRules.NORMAL, day1);
        long xpGain1 = PlayerStore.INSTANCE.magic(p).xp() - xp0;
        long jewelGain1 = Jewels.balance(p) - jewel0;
        h.assertTrue(xpGain1 > 0, "Daily first win pays XP");
        h.assertTrue(jewelGain1 >= q.reward().jewel(), "Daily first win pays full Jewel");

        // Second win on same day pays reduced XP and 0 Jewel, and first Hard win grants bonus cache/satchel
        long xp1 = PlayerStore.INSTANCE.magic(p).xp();
        long jewel1 = Jewels.balance(p);
        BossRematches.onWin(p, q, BossRematchRules.HARD, day1);
        long xpGain2 = PlayerStore.INSTANCE.magic(p).xp() - xp1;
        long jewelGain2 = Jewels.balance(p) - jewel1;
        h.assertTrue(xpGain2 > 0 && xpGain2 < xpGain1, "Same-day repeat pays reduced XP: " + xpGain2 + " vs " + xpGain1);
        h.assertTrue(jewelGain2 == 0, "Same-day repeat pays 0 Jewel");
        h.assertTrue(BossRematches.firstRewardClaimed(p, qid, BossRematchRules.HARD), "First Hard reward claimed");

        // Next UTC day resets daily full reward!
        long xp2 = PlayerStore.INSTANCE.magic(p).xp();
        long jewel2 = Jewels.balance(p);
        BossRematches.onWin(p, q, BossRematchRules.NIGHTMARE, day1 + 1);
        long xpGain3 = PlayerStore.INSTANCE.magic(p).xp() - xp2;
        long jewelGain3 = Jewels.balance(p) - jewel2;
        h.assertTrue(xpGain3 >= xpGain1, "Next UTC day pays full XP again: " + xpGain3 + " vs " + xpGain1);
        h.assertTrue(jewelGain3 >= q.reward().jewel(), "Next UTC day pays full Jewel again");
        h.assertTrue(BossRematches.firstRewardClaimed(p, qid, BossRematchRules.NIGHTMARE), "First Nightmare reward claimed");
        h.assertTrue(BossRematches.best(p, qid) == BossRematchRules.NIGHTMARE, "Best is Nightmare (3)");

        // Quest Book includes rematch_best for tooltips
        var book = Quests.book(p);
        var chapters = book.getList("chapters", 10);
        boolean found = false;
        for (int i = 0; i < chapters.size(); i++) {
            var nodes = chapters.getCompound(i).getList("nodes", 10);
            for (int j = 0; j < nodes.size(); j++) {
                var n = nodes.getCompound(j);
                if (qid.equals(n.getString("id"))) {
                    h.assertTrue(n.getInt("rematch_best") == 3, "Quest Book node carries rematch_best=3");
                    found = true;
                }
            }
        }
        h.assertTrue(found, "Found hakobe/the_ape_king node in Quest Book");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "story-battles", timeoutTicks = 200)
    public static void partyRematchRequiresEveryMateToHaveDifficultyUnlocked(GameTestHelper h) {
        ServerPlayer leader = Step43Tests.mage(h);
        ServerPlayer mateLocked = Step43Tests.mage(h);
        var cmd = h.getLevel().getServer().getCommands();
        cmd.performPrefixedCommand(leader.createCommandSourceStack(), "party invite " + mateLocked.getGameProfile().getName());
        cmd.performPrefixedCommand(mateLocked.createCommandSourceStack(), "party join " + leader.getGameProfile().getName());

        String qid = "hakobe/the_ape_king";
        var q = QuestCatalog.active().quest(qid);
        completeBossQuest(leader, qid);
        completeBossQuest(mateLocked, qid);
        BossRematches.onWin(leader, q, BossRematchRules.NORMAL, 22000L); // leader unlocks Hard; mate does NOT

        int slot = BossRematches.start(leader, qid, BossRematchRules.HARD);
        h.assertTrue(slot >= 0, "Leader started Hard rematch");
        h.assertFalse(StoryBattles.join(mateLocked, leader), "Mate without Hard unlocked is refused from Hard rematch");

        // Once mate also beats Normal, mate can join
        BossRematches.onWin(mateLocked, q, BossRematchRules.NORMAL, 22000L);
        h.assertTrue(BossRematches.canJoin(mateLocked, qid, BossRematchRules.HARD), "Mate unlocked Hard after Normal win");
        StoryBattles.end(h.getLevel().getServer(), slot);
        h.succeed();
    }
}
