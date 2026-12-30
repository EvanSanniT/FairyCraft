package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestRating;
import com.arcaneguilds.quest.Quests;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 4.3: the quest engine end to end with the bundled Mt. Hakobe chapter. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step43Tests {
    static ServerPlayer mage(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(p).bind(School.FIRE, 0), "Bind a school");
        Quests.reset(p, null);
        return p;
    }

    static QuestCatalog.Quest quest(String id) {
        var q = QuestCatalog.active().quest(id);
        if (q == null) throw new IllegalStateException("Missing bundled quest " + id);
        return q;
    }

    @GameTest(template = "empty", batch = "quests")
    public static void talkingStartsAQuestAndAnotherPersonTakesItIn(GameTestHelper h) {
        var p = mage(h);
        long xp = PlayerStore.INSTANCE.magic(p).xp();
        Quests.talk(p, "worried_boy");
        h.assertTrue(Quests.active(p, "hakobe/a_worried_son"), "The boy gives the first story quest");
        Quests.talk(p, "worried_boy");
        h.assertTrue(Quests.active(p, "hakobe/a_worried_son"), "Talking again doesn't finish it");
        Quests.talk(p, "guild_master");
        h.assertTrue(Quests.done(p, "hakobe/a_worried_son"), "The Guild Master takes it in");
        h.assertTrue(PlayerStore.INSTANCE.magic(p).xp() > xp, "A story quest gives XP");
        Quests.talk(p, "guild_master");
        h.assertTrue(Quests.active(p, "hakobe/pack_for_snow"), "and offers the next one, which needed the first");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void aQuestGiverStartsAQuestOnRightClick(GameTestHelper h) {
        var p = mage(h);
        var npc = ModRegistry.QUEST_NPC.get().create(h.getLevel());
        h.assertTrue(npc != null, "A quest giver can be made");
        npc.setPerson(QuestCatalog.active().npcs().get("worried_boy"));
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2, 2.5));
        npc.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(npc);
        h.assertTrue("Worried Boy".equals(npc.getCustomName().getString()), "Its title is over its head");
        npc.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(Quests.active(p, "hakobe/a_worried_son"), "A right-click talks to it");
        h.assertFalse(npc.hurt(h.getLevel().damageSources().playerAttack(p), 50), "It can't be hurt");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void collectedItemsAreTakenOnTurnIn(GameTestHelper h) {
        var p = mage(h);
        var q = quest("hakobe/pack_for_snow");
        Quests.start(p, q);
        p.getInventory().add(new ItemStack(Items.BREAD, 8));
        Quests.check(p, q);
        h.assertTrue(Quests.progress(p, q.id())[0] == 4, "Carrying the bread fills the task");
        Quests.talk(p, "guild_master");
        h.assertTrue(Quests.done(p, q.id()), "The Guild Master takes it in");
        h.assertTrue(p.getInventory().countItem(Items.BREAD) == 4, "and takes four of the eight loaves");
        h.assertTrue(p.getInventory().countItem(Items.LEATHER_BOOTS) == 1, "The item reward is given");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests", timeoutTicks = 200)
    public static void questFoesRiseScaledAndCountWhenKilled(GameTestHelper h) {
        var p = mage(h);
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        var q = quest("hakobe/tracks_in_the_snow");
        Quests.start(p, q);
        // The ridge isn't placed in a test world: the reach task passes.
        // Since Part 2C gave hakobe_trail a private story arena, Quests.check does not spawn Vulcans in the shared world;
        // spawn them directly here to keep testing scaling, no-duplicate guard, kill credit, and turn-in.
        Quests.check(p, q);
        var task = q.tasks().get(1);
        h.assertTrue(com.arcaneguilds.quest.StoryBattles.isInstanced(q, task),
                "hakobe/tracks_in_the_snow defeat step now uses a private story arena");
        for (int i = 0; i < task.need(); i++) {
            Quests.spawnFoe(h.getLevel(), task, q, p.getUUID(), at.offset(i - 1, 0, 0));
        }
        h.runAfterDelay(2, () -> {
            var foes = h.getLevel().getEntitiesOfClass(Mob.class, new AABB(at).inflate(20),
                    m -> m.isAlive() && m.hasCustomName() && "Snow Vulcan".equals(m.getCustomName().getString()));
            h.assertTrue(foes.size() == 4, "Four Snow Vulcans rise, got " + foes.size());
            double expect = 20 * QuestRating.health(q.rating(), QuestCatalog.Role.MINION);
            h.assertTrue(Math.abs(foes.get(0).getMaxHealth() - expect) < .01, "scaled to the quest's rating: "
                    + foes.get(0).getMaxHealth() + " vs " + expect);
            Quests.check(p, q);
            h.assertTrue(h.getLevel().getEntitiesOfClass(Mob.class, new AABB(at).inflate(20),
                    m -> m.isAlive() && m.hasCustomName()).size() == 4, "No more rise while they live");
            for (var f : foes) f.kill();
            h.runAfterDelay(2, () -> {
                int[] prog = Quests.progress(p, q.id());
                h.assertTrue(prog.length == 2 && prog[1] == 4, "Each one counts: " + java.util.Arrays.toString(prog));
                Quests.talk(p, "hakobe_hut_keeper");
                h.assertTrue(Quests.done(p, q.id()), "The hut keeper takes it in");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "quests")
    public static void aBossIsFifteenPercentOverItsQuest(GameTestHelper h) {
        var p = mage(h);
        var q = quest("hakobe/the_ape_king");
        var task = q.tasks().get(1);
        var boss = Quests.spawnFoe(h.getLevel(), task, q, p.getUUID(), h.absolutePos(new BlockPos(3, 2, 3)));
        h.assertTrue(boss != null, "The Ape King rises");
        double expect = 100 * QuestRating.health(q.rating(), QuestCatalog.Role.BOSS);
        h.assertTrue(Math.abs(boss.getMaxHealth() - expect) < .01, "Boss health " + boss.getMaxHealth() + " vs " + expect);
        h.assertTrue(Math.abs(QuestRating.health(q.rating(), QuestCatalog.Role.BOSS)
                / QuestRating.health(q.rating(), QuestCatalog.Role.MINION) - 1.15) < 1e-6, "15% over a minion");
        boss.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void spellHitsCountForHitTasks(GameTestHelper h) {
        var p = mage(h);
        var q = quest("how_it_works/first_spells");
        Quests.start(p, q);
        Quests.onAction(p, "pick_spell");
        Quests.onAction(p, "cast_spell");
        for (int i = 0; i < 4; i++) Quests.onSpellHit(p);
        h.assertTrue(Quests.progress(p, q.id())[2] == 4, "Four hits count");
        Quests.onSpellHit(p);
        Quests.talk(p, "guild_trainer");
        h.assertTrue(Quests.done(p, q.id()), "The trainer takes it in");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void tutorialTeachesDodgeAndCharge(GameTestHelper h) {
        var p = mage(h);
        var q = quest("how_it_works/mage_basics");
        h.assertTrue(q != null, "The tutorial has Mana and Footwork");
        Quests.start(p, q);
        Quests.onAction(p, "charge_mana");
        h.assertTrue(Quests.progress(p, q.id())[0] == 0, "Only the live task counts: dodging comes first");
        for (int i = 0; i < 3; i++) Quests.onAction(p, "dodge");
        Quests.onAction(p, "charge_mana");
        Quests.talk(p, "guild_trainer");
        h.assertTrue(Quests.done(p, q.id()), "Three dodges and a charge, then the trainer takes it in");
        h.succeed();
    }

    static void run(ServerPlayer p, String command) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(0), command);
    }

    /** Level 60, so a quest's XP never crosses a level and XP can be compared directly. */
    static ServerPlayer veteran(GameTestHelper h) {
        var p = mage(h);
        var data = PlayerStore.INSTANCE.magic(p);
        data.setProgress(60, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, data);
        return p;
    }

    static int boots(ServerPlayer p) {
        return p.getInventory().countItem(Items.LEATHER_BOOTS);
    }

    /** Evan, Dec 19 2026: a party of up to 4 shares quests; each member gets the same full reward. */
    @GameTest(template = "empty", batch = "quests")
    public static void aPartyHandsInIndividuallyAndEachGetsTheFullReward(GameTestHelper h) {
        var a = veteran(h);
        var b = veteran(h);
        try {
            run(a, "party invite " + b.getGameProfile().getName());
            run(b, "party join " + a.getGameProfile().getName());
            h.assertTrue(com.arcaneguilds.land.Parties.same(a, b), "Two mages make a party");
            var q = quest("hakobe/pack_for_snow");
            Quests.start(a, q);
            Quests.start(b, q);
            long xa = PlayerStore.INSTANCE.magic(a).xp(), xb = PlayerStore.INSTANCE.magic(b).xp();
            int la = PlayerStore.INSTANCE.magic(a).level(), lb = PlayerStore.INSTANCE.magic(b).level();
            a.getInventory().add(new ItemStack(Items.BREAD, 4));
            b.getInventory().add(new ItemStack(Items.BREAD, 3));
            h.assertTrue(Quests.complete(a, q), "Leader pays four loaves");
            h.assertTrue(Quests.active(b, q.id()) && boots(b) == 0 && !Quests.complete(b, q),
                    "A short delivery stays active and unpaid");
            h.assertTrue(b.getInventory().countItem(Items.BREAD) == 3, "No partial payment");
            b.getInventory().add(new ItemStack(Items.BREAD));
            h.assertTrue(Quests.complete(b, q) && !Quests.complete(b, q), "Personal delivery pays once");
            h.assertTrue(a.getInventory().countItem(Items.BREAD) == 0 && b.getInventory().countItem(Items.BREAD) == 0,
                    "Each paid exactly four loaves");
            h.assertTrue(boots(a) == 1 && boots(b) == 1, "Each gets the item reward (" + boots(a) + ", " + boots(b) + ")");
            h.assertTrue(la == PlayerStore.INSTANCE.magic(a).level() && lb == PlayerStore.INSTANCE.magic(b).level()
                    && PlayerStore.INSTANCE.magic(a).xp() - xa == PlayerStore.INSTANCE.magic(b).xp() - xb
                    && PlayerStore.INSTANCE.magic(a).xp() > xa, "Each gets the same XP, not a split");
        } finally {
            run(a, "party disband");
        }
        h.succeed();
    }

    /** Evan, Dec 19 2026: a redone quest pays much less XP each time, and its items only the first time. */
    @GameTest(template = "empty", batch = "quests")
    public static void aRedoneQuestPaysLessXpAndNoItems(GameTestHelper h) {
        var p = veteran(h);
        var q = quest("hakobe/pack_for_snow");
        long[] gains = new long[3];
        for (int run = 0; run < 3; run++) {
            Quests.start(p, q);
            long before = PlayerStore.INSTANCE.magic(p).xp();
            int level = PlayerStore.INSTANCE.magic(p).level();
            h.assertTrue(Quests.forceComplete(p, q), "Clear " + (run + 1));
            h.assertTrue(PlayerStore.INSTANCE.magic(p).level() == level, "Stays on one level for the test");
            gains[run] = PlayerStore.INSTANCE.magic(p).xp() - before;
        }
        h.assertTrue(boots(p) == 1, "The boots come only with the first clear (" + boots(p) + ")");
        h.assertTrue(gains[0] > 0 && Math.abs(gains[1] - gains[0] * QuestRating.repeatShare(1)) <= 1
                && Math.abs(gains[2] - gains[0] * QuestRating.repeatShare(2)) <= 1,
                "XP halves each clear: " + java.util.Arrays.toString(gains));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void killedQuestBossLeavesAndDropsEmptyTintTeam(GameTestHelper h) {
        var p = mage(h);
        var q = quest("galuna_island/the_ice_demon");
        var task = q.tasks().get(0);
        var boss = Quests.spawnFoe(h.getLevel(), task, q, p.getUUID(), h.absolutePos(new BlockPos(3, 2, 3)));
        h.assertTrue(boss != null, "Tinted quest boss spawns");
        var board = h.getLevel().getScoreboard();
        var team = boss.getTeam();
        h.assertTrue(team != null && team.getName().startsWith("fc_qtint_"), "Boss joins tint team");
        String teamName = team.getName();
        String uuid = boss.getStringUUID();
        h.assertTrue(team.getPlayers().contains(uuid), "Tint team lists live boss");

        boss.kill();
        h.assertTrue(board.getPlayersTeam(uuid) == null, "Killed boss no longer on any tint team");
        var remaining = board.getPlayerTeam(teamName);
        h.assertTrue(remaining == null || !remaining.getPlayers().contains(uuid),
                "Tint team no longer lists killed boss");
        h.assertTrue(remaining == null, "Empty tint team is dropped");
        h.succeed();
    }
}
