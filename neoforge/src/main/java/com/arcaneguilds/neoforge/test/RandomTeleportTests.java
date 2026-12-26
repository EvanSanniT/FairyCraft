package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.land.LandData;
import com.arcaneguilds.land.LandRules;
import com.arcaneguilds.quest.QuestWorld;
import com.arcaneguilds.quest.RandomTeleport;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.arcaneguilds.world.edolas.warp.OutsideTravel;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Where /rtp may land and how often, without FTB Essentials. {@link FtbTravelTests} runs the real command. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class RandomTeleportTests {

    @GameTest(template = "empty", batch = "random-teleport")
    public static void itKeepsAwayFromFioreZonesAndGuildLand(GameTestHelper h) {
        var level = h.getLevel().getServer().overworld();
        h.assertTrue(RandomTeleport.nearest(level, 500) == 500, "the other mod's distances stand where there is no Fiore");
        var border = level.getWorldBorder();
        double size = border.getSize();
        var land = LandData.get(level.getServer());
        BlockPos spot = null;
        QuestWorld.hub(true);
        border.setSize(16000);
        try {
            h.assertTrue(RandomTeleport.nearest(level, 500) == 5000, "past Fiore, whatever the config says");
            h.assertTrue(RandomTeleport.nearest(level, 6000) == 6000, "farther is fine");
            int most = RandomTeleport.farthest(level, 500, 25000);
            h.assertTrue(most > 11000 && most < 11400, "to the corners of the border, was " + most);
            h.assertTrue(RandomTeleport.farthest(level, 500, 2000) == 8000, "with room to land in, whatever the config says");
            for (int[] at : new int[][]{{0, 0}, {2350, -300}, {-160, 3352}, {4400, 0}, {3500, 3500}})
                h.assertFalse(RandomTeleport.allows(level, new BlockPos(at[0], 64, at[1])), "not in Fiore, at " + at[0] + ", " + at[1]);
            for (int x = 5500; x < 7800 && spot == null; x += 100) if (RandomTeleport.allows(level, new BlockPos(x, 64, 0))) spot = new BlockPos(x, 64, 0);
            h.assertTrue(spot != null, "there is room in the wilds");
            int x = spot.getX();
            String dim = level.dimension().location().toString();
            for (var type : LandRules.ZoneType.values()) {
                land.putZone(new LandRules.Zone("fc_rtp", type, LandRules.Box.of(dim, x + 100, 0, 0, x + 120, 100, 20)));
                h.assertFalse(RandomTeleport.allows(level, spot), "not beside a " + type + " zone");
                land.removeZone("fc_rtp");
            }
            long chunk = ChunkPos.asLong((x >> 4) + 5, 0);
            land.claim(chunk, "fc_rtp", "fc_rtp");
            boolean beside = RandomTeleport.allows(level, spot);
            land.unclaim(chunk);
            h.assertFalse(beside, "not beside guild land");
            h.assertTrue(RandomTeleport.allows(level, spot), "and fine again without them");
        } finally {
            QuestWorld.hub(false);
            border.setSize(size);
            land.removeZone("fc_rtp");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "random-teleport")
    public static void threeInFiveMinutes(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var trip = OutsideTravel.Trip.wilds();
        h.assertFalse(trip.ownCooldown(), "the other mod's ten-minute wait is off");
        for (int i = 0; i < 4; i++) {
            EdolasSpawn.clearTimers(p);
            OutsideTravel.begin(p, trip);
            String no = OutsideTravel.refusal(p);
            if (i == 3) {
                h.assertTrue(no != null && no.contains("all 3 random teleports"), "the fourth waits, was: " + no);
                OutsideTravel.end();
                break;
            }
            h.assertTrue(no == null, "number " + (i + 1) + " may go, was: " + no);
            OutsideTravel.warmUp(p);
            if (i == 0) {
                OutsideTravel.cancelled(p);                     // costs nothing
                OutsideTravel.warmUp(p);
            }
            OutsideTravel.end();
            OutsideTravel.arrived(p);
        }
        EdolasSpawn.clearTimers(p);
        OutsideTravel.begin(p, OutsideTravel.Trip.warp("market"));
        String warp = OutsideTravel.refusal(p);
        OutsideTravel.end();
        h.assertTrue(warp == null, "other teleports still go, was: " + warp);
        h.succeed();
    }
}
