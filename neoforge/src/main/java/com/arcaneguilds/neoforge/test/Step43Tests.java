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
        h.assertTrue(Quests.progress(p, q.id())[0] == 6, "Carrying the bread fills the task");
        Quests.talk(p, "guild_master");
        h.assertTrue(Quests.done(p, q.id()), "The Guild Master takes it in");
        h.assertTrue(p.getInventory().countItem(Items.BREAD) == 2, "and takes six of the eight loaves");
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
        // The ridge isn't placed in a test world: the reach task passes and the Vulcans gather round the player.
        Quests.check(p, q);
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
    public static void aBossIsTenPercentOverItsQuest(GameTestHelper h) {
        var p = mage(h);
        var q = quest("hakobe/the_ape_king");
        var task = q.tasks().get(1);
        var boss = Quests.spawnFoe(h.getLevel(), task, q, p.getUUID(), h.absolutePos(new BlockPos(3, 2, 3)));
        h.assertTrue(boss != null, "The Ape King rises");
        double expect = 100 * QuestRating.health(q.rating(), QuestCatalog.Role.BOSS);
        h.assertTrue(Math.abs(boss.getMaxHealth() - expect) < .01, "Boss health " + boss.getMaxHealth() + " vs " + expect);
        h.assertTrue(Math.abs(QuestRating.health(q.rating(), QuestCatalog.Role.BOSS)
                / QuestRating.health(q.rating(), QuestCatalog.Role.MINION) - 1.10) < 1e-6, "10% over a minion");
        boss.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void spellHitsCountForHitTasks(GameTestHelper h) {
        var p = mage(h);
        var q = quest("how_it_works/first_spells");
        Quests.start(p, q);
        for (int i = 0; i < 5; i++) Quests.onSpellHit(p);
        h.assertTrue(Quests.progress(p, q.id())[0] == 5, "Five hits count");
        Quests.talk(p, "guild_trainer");
        h.assertTrue(Quests.done(p, q.id()), "The trainer takes it in");
        h.assertTrue(PlayerStore.INSTANCE.magic(p).jewel() >= 50, "and pays Jewel");
        h.succeed();
    }
}
