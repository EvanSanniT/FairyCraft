package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.Rides;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The magic four-wheeler: {@code /drive} to where the tracked quest leads. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class RideTests {
    @GameTest(template = "empty", batch = "rides")
    public static void aRideGoesToWhereTheQuestLeads(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var places = QuestPlaces.of(p.server);
        var here = p.blockPosition();
        h.assertTrue(Rides.NO_QUEST.equals(Rides.refusal(p)), "Nothing tracked: " + Rides.refusal(p));
        Quests.start(p, QuestCatalog.active().quest("hakobe/a_worried_son"));
        Quests.track(p, "hakobe/a_worried_son");
        try {
            var there = here.offset(900, 0, 0);
            p.teleportTo(there.getX() + .5, there.getY(), there.getZ() + .5);
            places.set(QuestPlaces.NPC + "guild_master", p, 3);
            p.teleportTo(here.getX() + .5, here.getY(), here.getZ() + .5);
            h.assertTrue(Rides.refusal(p) == null, "It comes wherever a mage is: " + Rides.refusal(p));
            Rides.arrive(p);
            double left = Math.hypot(p.getX() - there.getX(), p.getZ() - there.getZ());
            h.assertTrue(left < 30, "It stops close to the Guild Master: " + left);
            h.assertTrue(Rides.NEAR.equals(Rides.refusal(p)), "and has nowhere further to go: " + Rides.refusal(p));
        } finally {
            places.remove(QuestPlaces.NPC + "guild_master");
            p.teleportTo(here.getX() + .5, here.getY(), here.getZ() + .5);
            Quests.reset(p, null);
        }
        h.succeed();
    }

    /** Evan, Dec 26 2026: a click in the Quest Book leads to the giver, and nothing happens where a request is taken. */
    @GameTest(template = "empty", batch = "rides_2", timeoutTicks = 200)
    public static void aQuestLeadsSomewhereElse(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var places = QuestPlaces.of(p.server);
        var here = p.blockPosition();
        var there = here.offset(900, 0, 0);
        var catalog = QuestCatalog.active();
        String story = "hakobe/a_worried_son", hunt = "job_board/band_15_bandit_watch";
        try {
            p.teleportTo(there.getX() + .5, there.getY(), there.getZ() + .5);
            places.set(QuestPlaces.NPC + "worried_boy", p, 3);
            places.set("worth_woodsea", p, 14);
            places.set("quest_village", p, 6);
            p.teleportTo(here.getX() + .5, here.getY(), here.getZ() + .5);
            Quests.take(p, story);
            h.assertFalse(Quests.active(p, story), "it begins with its giver, not in a menu");
            h.assertTrue(there.equals(Rides.goal(p)) && Rides.refusal(p) == null, "and the way there is shown: " + Rides.goal(p) + ", " + Rides.refusal(p));
            Quests.talk(p, "worried_boy");
            h.assertTrue(Quests.active(p, story), "the giver starts it");
            Quests.reset(p, null);

            Quests.take(p, hunt);
            h.assertTrue(Quests.active(p, hunt), "a request is taken off the board");
            h.assertTrue(foes(p) == 0, "with nobody to fight right there: " + foes(p));
            h.assertTrue(there.equals(Rides.goal(p)), "it leads out: " + Rides.goal(p));
            Rides.arrive(p);
            Quests.check(p, catalog.quest(hunt));
            h.assertTrue(foes(p) > 0, "and its foes wait there");
        } finally {
            for (var m : foesOf(p)) m.discard();
            for (String s : new String[]{QuestPlaces.NPC + "worried_boy", "worth_woodsea", "quest_village"}) places.remove(s);
            p.teleportTo(here.getX() + .5, here.getY(), here.getZ() + .5);
            Quests.reset(p, null);
        }
        h.succeed();
    }

    private static java.util.List<net.minecraft.world.entity.Mob> foesOf(net.minecraft.server.level.ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(70), Quests::isQuestFoe);
    }

    private static int foes(net.minecraft.server.level.ServerPlayer p) {
        return foesOf(p).size();
    }

    @GameTest(template = "empty", batch = "rides_3", timeoutTicks = 100)
    public static void nobodyIsLeftInTheDark(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        h.runAfterDelay(25, () -> {
            var sight = p.getEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
            h.assertTrue(sight != null && sight.isInfiniteDuration() && !sight.showIcon(), "night vision, always: " + sight);
            p.removeAllEffects();
            h.runAfterDelay(25, () -> {
                h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "milk doesn't take it away");
                h.succeed();
            });
        });
    }
}
