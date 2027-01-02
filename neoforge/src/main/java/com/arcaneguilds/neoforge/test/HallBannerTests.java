package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.quest.HallBanners;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;

/** Our crests on the hub map's guild halls: hung block for block, and taken back again. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class HallBannerTests {
    @GameTest(template = "empty", batch = "hall_banners", timeoutTicks = 400)
    public static void bannersHangAndComeDownAgain(GameTestHelper h) {
        var level = h.getLevel();
        var by = new BlockPos(52000, 0, 52000);
        var all = HallBanners.changes();
        var halls = new HashSet<String>();
        var spots = new HashSet<BlockPos>();
        for (var c : all) {
            halls.add(c.hall());
            h.assertTrue(spots.add(c.pos()), "each block is listed once: " + c);
            h.assertTrue(c.old() != c.ours(), "and changes: " + c);
            level.setBlock(c.pos().offset(by), c.old().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        h.assertTrue(halls.size() == 7, "all seven halls: " + halls);
        var built = all.get(0).pos().offset(by);
        level.setBlock(built, Blocks.DIAMOND_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);

        var r = HallBanners.hang(level, by, false);
        h.assertTrue(r.changed() == all.size() - 1 && r.already() == 0 && r.kept() == 1, "all but the spot a builder used: " + r);
        h.assertTrue(level.getBlockState(built).is(Blocks.DIAMOND_BLOCK), "which stays");
        for (var c : all) if (!c.pos().offset(by).equals(built)) h.assertTrue(level.getBlockState(c.pos().offset(by)).is(c.ours()), "our crest: " + c);
        h.assertTrue(HallBanners.hang(level, by, false).changed() == 0, "once is enough");

        r = HallBanners.hang(level, by, true);
        h.assertTrue(r.changed() == all.size() - 1, "the undo takes it all back: " + r);
        for (var c : all) {
            if (!c.pos().offset(by).equals(built)) h.assertTrue(level.getBlockState(c.pos().offset(by)).is(c.old()), "as it was: " + c);
            level.setBlock(c.pos().offset(by), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        h.succeed();
    }
}
