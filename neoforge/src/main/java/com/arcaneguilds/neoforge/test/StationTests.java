package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.station.StationBlock;
import com.arcaneguilds.world.edolas.station.StationRegistry;
import com.arcaneguilds.world.edolas.station.StationRules.Kind;
import com.arcaneguilds.world.edolas.station.Stations;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Every building's station gives each player something, on its own schedule. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class StationTests {
    @GameTest(template = "empty", batch = "stations")
    public static void stationsGiveOnTheirSchedule(GameTestHelper h) {
        var level = h.getLevel();
        var at = h.absolutePos(new BlockPos(1, 1, 1));
        level.setBlock(at, StationRegistry.STATION.get().defaultBlockState().setValue(StationBlock.KIND, StationBlock.KindProp.MINING_WINCH), 3);
        var p = MagicTrainingTests.survivalPlayer(h);
        long[] day = {20_000};
        var was = Stations.today;
        Stations.today = () -> day[0];
        try {
            var shard = EdolasRegistry.LACRIMA_SHARD.get();
            h.assertTrue(Stations.use(p, Kind.MINING_WINCH, at) && p.getInventory().countItem(shard) == 3, "the winch gives three shards");
            h.assertFalse(Stations.use(p, Kind.MINING_WINCH, at), "only once a day");
            day[0]++;
            h.assertTrue(Stations.use(p, Kind.MINING_WINCH, at), "and again tomorrow");

            p.getInventory().clearContent();
            h.assertFalse(Stations.use(p, Kind.ROYAL_FOUNTAIN, at), "a wish needs a shard");
            h.assertTrue(Stations.last(p, Kind.ROYAL_FOUNTAIN) < 0, "and a refused wish isn't spent");
            p.getInventory().add(new ItemStack(shard));
            h.assertTrue(Stations.use(p, Kind.ROYAL_FOUNTAIN, at), "with one, the fountain answers");

            h.assertTrue(Stations.use(p, Kind.PALACE_ARCHIVE, at) && p.getInventory().countItem(Items.WRITTEN_BOOK) == 1, "the archive gives its chronicle");
            day[0] += 30;
            h.assertFalse(Stations.use(p, Kind.PALACE_ARCHIVE, at), "only ever once");

            h.assertTrue(Stations.use(p, Kind.ROYAL_THRONE, at), "the throne gives");
            day[0] += 1;
            boolean sameWeek = com.arcaneguilds.world.edolas.station.StationRules.week(day[0]) == com.arcaneguilds.world.edolas.station.StationRules.week(day[0] - 1);
            h.assertTrue(Stations.use(p, Kind.ROYAL_THRONE, at) != sameWeek, "weekly: not again in the same week");

            for (Kind k : new Kind[]{Kind.GUILD_TAP, Kind.EXCEED_OVEN, Kind.FARM_STALL, Kind.TOWER_LOOKOUT})
                h.assertTrue(Stations.use(p, k, at), k.title + " gives");
            h.assertTrue(p.getInventory().countItem(Items.SPYGLASS) == 1 && p.getInventory().countItem(Items.BREAD) >= 3, "food and a spyglass");
        } finally {
            Stations.today = was;
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }
}
