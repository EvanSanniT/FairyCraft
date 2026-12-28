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
        var extra = PlayerStore.INSTANCE.extra(p);
        var log = extra.getCompound(Quests.SAVE).copy();
        var done = log.getCompound("done");
        var runs = log.getCompound("runs");
        for (var q : cat.quests(chapter)) {
            done.putLong(q.id(), 1L);
            runs.putInt(q.id(), Math.max(1, runs.getInt(q.id())));
        }
        log.put("done", done);
        log.put("runs", runs);
        extra.put(Quests.SAVE, log);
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

    @GameTest(template = "empty", batch = "quests")
    public static void dailyOnTwoDifferentStampsPaysFullXpAndJewelButCacheOnce(GameTestHelper h) {
        var p = mage(h);
        // Keep level 60 so XP gains never cross a level boundary, and finish no story? Wait: at level 60 catch-up is 1.0
        // because player rating (60) >= hakobe rating (1), and falloff is 1.0 because daily rating is 1? Wait: over=59 -> falloff!
        // Instead use a level where we won't level up: level 10 after finishing hakobe & daybreak (rating 15 > 10? Wait catchUp changes!).
        // Better: finish ALL story chapters? No, even easier: set level 15 after finishing hakobe, then daybreak opens at 15 (catchUp=1.0),
        // falloff(15, 1) = ~0.928 for BOTH runs, and daily XP at rating 1 is ~25 XP (never crosses level 15)!
        finishChapter(h, p, "hakobe");
        setLevel(p, 15);
        var cacheItem = com.arcaneguilds.core.registry.ModRegistry.ARMOUR_CACHES
                .get(com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.COMMON).get();
        int cachesBefore = p.getInventory().countItem(cacheItem);
        var daily = Step43Tests.quest("dailies/daily_spell_practice");
        Quests.start(p, daily);
        long xp1 = PlayerStore.INSTANCE.magic(p).xp();
        int jewel1 = PlayerStore.INSTANCE.magic(p).jewel();
        h.assertTrue(Quests.forceComplete(p, daily), "First daily clear");
        long gain1 = PlayerStore.INSTANCE.magic(p).xp() - xp1;
        int jewelGain1 = PlayerStore.INSTANCE.magic(p).jewel() - jewel1;
        int caches1 = p.getInventory().countItem(cacheItem);
        h.assertTrue(gain1 > 0, "First clear pays XP");
        // Content review (Dec 28 2026): a daily pays half its listed Jewel, with the same fall-off as its XP
        int pay = com.arcaneguilds.quest.QuestRating.repeatJewel(daily.reward().jewel(), daily.chapter(), Quests.rating(p), daily.rating());
        h.assertTrue(jewelGain1 == pay, "First clear pays Jewel: " + jewelGain1 + " vs " + pay);
        h.assertTrue(caches1 == cachesBefore + 1, "First clear grants Common Armour Cache: " + caches1);
        // Same UTC stamp: must NOT be offered again.
        h.assertTrue(Quests.done(p, daily.id()), "Daily stays done on the same stamp");
        // Simulate yesterday's stamp on the saved quest log.
        var saved = PlayerStore.INSTANCE.extra(p).getCompound(Quests.SAVE);
        var done = saved.getCompound("done");
        done.putLong(daily.id(), done.getLong(daily.id()) - 1);
        saved.put("done", done);
        PlayerStore.INSTANCE.extra(p).put(Quests.SAVE, saved);
        h.assertFalse(Quests.done(p, daily.id()), "Daily resets on a new stamp");
        Quests.start(p, daily);
        long xp2 = PlayerStore.INSTANCE.magic(p).xp();
        int jewel2 = PlayerStore.INSTANCE.magic(p).jewel();
        h.assertTrue(Quests.forceComplete(p, daily), "Second daily clear on new stamp");
        long gain2 = PlayerStore.INSTANCE.magic(p).xp() - xp2;
        int jewelGain2 = PlayerStore.INSTANCE.magic(p).jewel() - jewel2;
        int caches2 = p.getInventory().countItem(cacheItem);
        h.assertTrue(gain2 == gain1, "Second clear on new stamp pays full XP: " + gain2 + " vs " + gain1);
        h.assertTrue(jewelGain2 == pay, "Second clear pays Jewel again: " + jewelGain2);
        h.assertTrue(caches2 == cachesBefore + 1, "Armour Cache is granted only once: " + caches2);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc4GalunaStartsByTalking(GameTestHelper h) {
        var p = mage(h);
        finishChapter(h, p, "hakobe");
        finishChapter(h, p, "daybreak");
        finishChapter(h, p, "eisenwald");
        setLevel(p, 43);
        Quests.talk(p, "island_boatman");
        h.assertTrue(Quests.active(p, "galuna_island/forbidden_s_class_job"),
                "Arc 4 starts by talking to Island Boatman");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc5PhantomLordStartsByTalking(GameTestHelper h) {
        var p = mage(h);
        finishChapter(h, p, "hakobe");
        finishChapter(h, p, "daybreak");
        finishChapter(h, p, "eisenwald");
        finishChapter(h, p, "galuna_island");
        setLevel(p, 58);
        Quests.talk(p, "guild_scout");
        h.assertTrue(Quests.active(p, "phantom_lord/wounds_in_the_guild"),
                "Arc 5 starts by talking to Guild Scout");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc6LokeStartsByTalking(GameTestHelper h) {
        var p = mage(h);
        finishChapter(h, p, "hakobe");
        finishChapter(h, p, "daybreak");
        finishChapter(h, p, "eisenwald");
        finishChapter(h, p, "galuna_island");
        finishChapter(h, p, "phantom_lord");
        setLevel(p, 67);
        Quests.talk(p, "celestial_mage_ally");
        h.assertTrue(Quests.active(p, "loke/a_fading_spirit"),
                "Arc 6 starts by talking to Key Bearer");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc7TowerOfHeavenStartsByTalking(GameTestHelper h) {
        var p = mage(h);
        finishChapter(h, p, "hakobe");
        finishChapter(h, p, "daybreak");
        finishChapter(h, p, "eisenwald");
        finishChapter(h, p, "galuna_island");
        finishChapter(h, p, "phantom_lord");
        finishChapter(h, p, "loke");
        setLevel(p, 75);
        Quests.talk(p, "resort_captive");
        h.assertTrue(Quests.active(p, "tower_of_heaven/raid_at_the_resort"),
                "Arc 7 starts by talking to Tower Captive");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc8BattleOfFairyTailStartsByTalking(GameTestHelper h) {
        var p = mage(h);
        finishChapter(h, p, "hakobe");
        finishChapter(h, p, "daybreak");
        finishChapter(h, p, "eisenwald");
        finishChapter(h, p, "galuna_island");
        finishChapter(h, p, "phantom_lord");
        finishChapter(h, p, "loke");
        finishChapter(h, p, "tower_of_heaven");
        setLevel(p, 88);
        Quests.talk(p, "town_festival_steward");
        h.assertTrue(Quests.active(p, "battle_of_fairy_tail/the_harvest_festival"),
                "Arc 8 starts by talking to Magnolia Steward");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arcBossesSpawnWithScaleTintAndLightningFx(GameTestHelper h) {
        var p = mage(h);
        var pos = h.absolutePos(new net.minecraft.core.BlockPos(3, 2, 3));
        var seenTypes = new java.util.HashSet<String>();
        for (var c : QuestCatalog.active().story()) {
            for (var q : QuestCatalog.active().quests(c)) {
                for (var t : q.tasks()) {
                    if (t.role() != QuestCatalog.Role.BOSS) continue;
                    var mob = Quests.spawnFoe(h.getLevel(), t, q, p.getUUID(), pos);
                    h.assertTrue(mob != null, "Boss spawns for " + q.id() + " (" + t.target() + ")");
                    String key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType())
                            + ":" + t.look();
                    seenTypes.add(key);
                    if (t.scale() > 0 && t.scale() != 1.0) {
                        var attr = mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
                        h.assertTrue(attr != null && Math.abs(attr.getBaseValue() - t.scale()) < 1e-6,
                                q.id() + " scale mismatch");
                    }
                    if (t.tint() >= 0) {
                        h.assertTrue(mob.isCurrentlyGlowing(), q.id() + " tinted boss glows");
                        h.assertTrue(PlayerStore.INSTANCE.extra(mob).getInt("arcaneguilds.quest_tint") == t.tint(),
                                q.id() + " tint saved");
                    }
                    if ("lightning".equals(t.fx())) {
                        h.assertTrue("lightning".equals(PlayerStore.INSTANCE.extra(mob).getString("arcaneguilds.quest_fx")),
                                "Lightning Heir fx saved");
                    }
                    mob.discard();
                }
            }
        }
        h.assertTrue(seenTypes.size() == 15, "Expected 15 distinct boss looks (arcs 1-14, Edolas has two), got " + seenTypes.size());
        h.succeed();
    }
}
