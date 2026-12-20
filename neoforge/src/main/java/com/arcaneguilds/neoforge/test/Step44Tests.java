package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;
import com.arcaneguilds.world.edolas.vehicle.VehicleRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 4.4 (batch 1): arcs 1-3 start by talking, Eisenwald grants the Magic Mobile blueprint, and Other Quests I hooks work. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step44Tests {
    static ServerPlayer mage(GameTestHelper h) {
        return Step43Tests.mage(h);
    }

    static void setLevel(ServerPlayer p, int level) {
        var data = PlayerStore.INSTANCE.magic(p);
        data.setProgress(level, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, data);
    }

    static void discardOwnedFoes(GameTestHelper h, ServerPlayer p) {
        for (var m : h.getLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(64),
                m -> PlayerStore.INSTANCE.extra(m).hasUUID("arcaneguilds.quest_owner")
                        && p.getUUID().equals(PlayerStore.INSTANCE.extra(m).getUUID("arcaneguilds.quest_owner")))) {
            m.discard();
        }
    }

    static void finishChapter(GameTestHelper h, ServerPlayer p, String chapterId) {
        var cat = QuestCatalog.active();
        var chapter = cat.chapter(chapterId);
        for (var q : cat.quests(chapter)) {
            if (!Quests.active(p, q.id())) Quests.start(p, q);
            Quests.forceComplete(p, q);
        }
        discardOwnedFoes(h, p);
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc1HakobeStartsByTalking(GameTestHelper h) {
        var p = mage(h);
        Quests.talk(p, "worried_boy");
        h.assertTrue(Quests.active(p, "hakobe/a_worried_son"), "Arc 1 starts by talking to Worried Boy");
        h.assertTrue(QuestCatalog.active().quest("hakobe/alpha_of_the_ridge") != null, "Arc 1 includes mini-boss quest");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc2DaybreakStartsByTalking(GameTestHelper h) {
        var p = mage(h);
        finishChapter(h, p, "hakobe");
        setLevel(p, 15);
        Quests.talk(p, "author_son");
        h.assertTrue(Quests.active(p, "daybreak/the_authors_book"), "Arc 2 starts by talking to Author's Son");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc3EisenwaldStartsByTalkingAndGrantsMagicMobile(GameTestHelper h) {
        var p = mage(h);
        finishChapter(h, p, "hakobe");
        finishChapter(h, p, "daybreak");
        setLevel(p, 30);
        Quests.talk(p, "guild_master_envoy");
        h.assertTrue(Quests.active(p, "eisenwald/rumors_at_the_station"),
                "Arc 3 starts by talking to Guild Council Envoy");
        var chase = Step43Tests.quest("eisenwald/the_magic_mobile_chase");
        Quests.start(p, chase);
        h.assertTrue(Quests.forceComplete(p, chase), "Eisenwald chase completes");
        discardOwnedFoes(h, p);
        var bp = VehicleRegistry.blueprint(VehicleFrame.MAGIC_MOBILE).get();
        h.assertTrue(p.getInventory().countItem(bp) >= 1,
                "Magic Mobile blueprint is granted by Eisenwald chase");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void jobBoardDailyAndWeeklyBountyHookWork(GameTestHelper h) {
        var p = mage(h);
        Quests.talk(p, "job_board_clerk");
        h.assertTrue(Quests.active(p, "job_board/band_1_snow_cull"), "Job Board Clerk offers the first job");
        var weekly = Step43Tests.quest("weeklies/weekly_bounty_contract");
        Quests.start(p, weekly);
        Quests.onWeeklyBountyDone(p);
        h.assertTrue(Quests.progress(p, weekly.id())[0] == 1, "Weekly bounty completion fills the contract task");
        Quests.talk(p, "guild_bounty_warden");
        h.assertTrue(Quests.done(p, weekly.id()), "Bounty Warden takes in the completed weekly bounty contract");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void catchUpXpBoostsJobsBehindNextStoryArc(GameTestHelper h) {
        var behind = mage(h);
        var atArc = mage(h);
        finishChapter(h, behind, "hakobe");
        finishChapter(h, atArc, "hakobe");
        setLevel(behind, 1);
        setLevel(atArc, 15);
        var job = Step43Tests.quest("job_board/band_1_snow_cull");
        long base = com.arcaneguilds.quest.QuestRating.xp(QuestCatalog.active(), job);
        Quests.start(behind, job);
        long bBefore = PlayerStore.INSTANCE.magic(behind).xp();
        h.assertTrue(Quests.forceComplete(behind, job), "Behind player completes job");
        long bGain = PlayerStore.INSTANCE.magic(behind).xp() - bBefore;
        h.assertTrue(bGain > base, "Catch-up XP boosts job XP when behind next arc: " + bGain + " vs base " + base);
        Quests.start(atArc, job);
        long aBefore = PlayerStore.INSTANCE.magic(atArc).xp();
        h.assertTrue(Quests.forceComplete(atArc, job), "At-arc player completes job");
        long aGain = PlayerStore.INSTANCE.magic(atArc).xp() - aBefore;
        h.assertTrue(aGain <= base, "At-arc player gets no catch-up bonus: " + aGain + " vs base " + base);
        h.succeed();
    }
}
