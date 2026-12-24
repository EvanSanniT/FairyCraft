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

/** The magic four-wheeler: {@code /drive} from a quest stop to where the tracked quest leads. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class RideTests {
    @GameTest(template = "empty", batch = "rides")
    public static void aRideGoesFromAStopToWhereTheQuestLeads(GameTestHelper h) {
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
            h.assertTrue(Rides.NO_STOP.equals(Rides.refusal(p)), "Out in the open there's no stop: " + Rides.refusal(p));
            places.set("ride_test_stop", p, 3);
            h.assertTrue(Rides.refusal(p) == null, "At a quest spot there is one: " + Rides.refusal(p));
            Rides.arrive(p);
            double left = Math.hypot(p.getX() - there.getX(), p.getZ() - there.getZ());
            h.assertTrue(left < 30, "It stops close to the Guild Master: " + left);
            h.assertTrue(Rides.NEAR.equals(Rides.refusal(p)), "and has nowhere further to go: " + Rides.refusal(p));
        } finally {
            places.remove(QuestPlaces.NPC + "guild_master");
            places.remove("ride_test_stop");
            p.teleportTo(here.getX() + .5, here.getY(), here.getZ() + .5);
            Quests.reset(p, null);
        }
        h.succeed();
    }
}
