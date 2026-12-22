package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.BuildLayout;
import com.arcaneguilds.world.SlowBuild;
import com.arcaneguilds.world.spirit.SpiritBuilds;
import com.arcaneguilds.world.spirit.SpiritWorld;
import com.arcaneguilds.world.tartaros.Tartaros;
import com.arcaneguilds.world.tartaros.TartarosBuilds;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A build raised in small steps must come out block for block like the same build placed in one go. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class SlowBuildTests {
    /** Far from every real copy, a chunk-aligned distance apart. */
    private static final BlockPos ONCE = new BlockPos(20 * 1024, 0, 0), SLOWLY = new BlockPos(21 * 1024, 0, 0);

    @GameTest(template = "empty", batch = "slow_build_cube", timeoutTicks = 200)
    public static void theCubeIsTheSameEitherWay(GameTestHelper h) {
        same(h, h.getLevel().getServer().getLevel(Tartaros.LEVEL), TartarosBuilds.BUILDS);
    }

    @GameTest(template = "empty", batch = "slow_build_spirit", timeoutTicks = 200)
    public static void theSpiritWorldIsTheSameEitherWay(GameTestHelper h) {
        same(h, h.getLevel().getServer().getLevel(SpiritWorld.LEVEL), SpiritBuilds.BUILDS);
    }

    private static void same(GameTestHelper h, ServerLevel level, BuildLayout layout) {
        layout.placeAll(level, ONCE);
        boolean[] done = {false};
        SlowBuild.queue(level, layout, SLOWLY, () -> done[0] = true);
        h.assertTrue(SlowBuild.queued(level, layout, SLOWLY) && !done[0], "the build waits its turn");
        h.assertTrue(SlowBuild.finishNow(level, layout, SLOWLY) && done[0], "someone who needs it now gets it now");
        h.assertFalse(SlowBuild.queued(level, layout, SLOWLY), "and it leaves the queue");
        int differ = 0, solid = 0;
        String first = "";
        for (var piece : layout.layout(level.getServer()).pieces().values()) {
            var size = level.getStructureManager().get(piece.template()).orElseThrow().getSize();
            for (var at : BlockPos.betweenClosed(piece.origin(), piece.origin().offset(size).offset(-1, -1, -1))) {
                var a = level.getBlockState(at.offset(ONCE));
                var b = level.getBlockState(at.offset(SLOWLY));
                if (!a.isAir()) solid++;
                if (!a.equals(b) && differ++ < 3) first += "\n" + piece.name() + " " + at.toShortString() + ": " + a + " / " + b;
            }
        }
        h.assertTrue(solid > 1000, "the build stands: " + solid);
        h.assertTrue(differ == 0, differ + " of " + solid + " blocks differ:" + first);
        h.succeed();
    }
}
