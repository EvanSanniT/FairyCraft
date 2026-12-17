package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.world.edolas.AnimaGate;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E1.4: the Anima Gate. One batch per test: the gate's position is shared server data. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class AnimaGateTests {
    private static BlockPos gate;

    private static BlockPos placeGate(GameTestHelper h) {
        var centre = h.absolutePos(new BlockPos(5, 4, 5));
        gate = centre;
        EdolasData.get(h.getLevel().getServer()).setGate(centre);
        AnimaGate.build(h.getLevel(), centre);
        return centre;
    }

    /** A mage standing in the ring's opening, at the given level, optionally with the questline done. */
    private static ServerPlayer walker(GameTestHelper h, BlockPos centre, int level, boolean unlocked) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).bind(School.ICE_MAKE, 0);
        com.arcaneguilds.magic.progress.Progression.setLevel(p, level);
        if (unlocked) PlayerStore.INSTANCE.extra(p).putBoolean(AnimaGate.UNLOCKED, true);
        p.setNoGravity(true);
        p.teleportTo(h.getLevel(), centre.getX() + .5, centre.getY() - (AnimaGate.RADIUS - 1), centre.getZ() + .5, 0, 0);
        h.assertTrue(AnimaGate.inOpening(centre, p.position()), "the walker stands in the ring's opening");
        return p;
    }

    private static void finish(GameTestHelper h) {
        EdolasData.get(h.getLevel().getServer()).setGate(null);
        // The ring is wider than the test template, so remove it ourselves.
        int r = AnimaGate.RADIUS;
        for (int x = -r; x <= r; x++)
            for (int y = -r; y <= r; y++)
                h.getLevel().setBlockAndUpdate(gate.offset(x, y, 0), Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest(template = "empty", batch = "anima-gate-build", timeoutTicks = 40)
    public static void ringIsBuiltAroundTheCentre(GameTestHelper h) {
        var c = placeGate(h);
        h.assertTrue(h.getLevel().getBlockState(c.above(AnimaGate.RADIUS)).is(Blocks.CHISELED_STONE_BRICKS), "top stone");
        h.assertTrue(h.getLevel().getBlockState(c.east(AnimaGate.RADIUS)).is(Blocks.CHISELED_STONE_BRICKS), "side stone");
        h.assertFalse(AnimaGate.inOpening(c, net.minecraft.world.phys.Vec3.atCenterOf(c.south(2))), "two blocks in front is not inside");
        finish(h);
    }

    @GameTest(template = "empty", batch = "anima-gate-rank", timeoutTicks = 60)
    public static void lowRankStaysInTheOverworld(GameTestHelper h) {
        var c = placeGate(h);
        var p = walker(h, c, 1, true);
        h.assertTrue(AnimaGate.refusal(p) != null && AnimaGate.refusal(p).contains("level"), "refused for rank");
        h.runAfterDelay(20, () -> {
            h.assertTrue(p.level().dimension() == Level.OVERWORLD, "a level-1 mage stays in the Overworld");
            finish(h);
        });
    }

    @GameTest(template = "empty", batch = "anima-gate-quest", timeoutTicks = 60)
    public static void questlineIsNeeded(GameTestHelper h) {
        var c = placeGate(h);
        var p = walker(h, c, EdolasData.DEFAULT_GATE_LEVEL, false);
        h.assertTrue(AnimaGate.NOT_UNLOCKED.equals(AnimaGate.refusal(p)), "refused until the Gate questline is done");
        h.runAfterDelay(20, () -> {
            h.assertTrue(p.level().dimension() == Level.OVERWORLD, "stays in the Overworld");
            finish(h);
        });
    }

    @GameTest(template = "empty", batch = "anima-gate-enter", timeoutTicks = 100)
    public static void unlockedMageGoesToTheArrivalPoint(GameTestHelper h) {
        var c = placeGate(h);
        var p = walker(h, c, EdolasData.DEFAULT_GATE_LEVEL, true);
        var arrival = EdolasData.get(p.server).arrival(p.server.getLevel(Edolas.LEVEL));
        h.assertTrue(AnimaGate.refusal(p) == null, "allowed");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Edolas.contains(p), "walked through into Edolas");
            h.assertTrue(p.blockPosition().distManhattan(arrival) <= 1, "at the arrival point " + arrival + ", was " + p.blockPosition());
            var extra = PlayerStore.INSTANCE.extra(p);
            h.assertTrue(extra.getBoolean(AnimaGate.VISITED), "first visit recorded");
            h.assertTrue(extra.getCompound(AnimaGate.RETURN).getString("dimension").equals("minecraft:overworld"), "return point saved");
            finish(h);
        });
    }

    @GameTest(template = "empty", batch = "anima-gate-staff", timeoutTicks = 60)
    public static void staffBypassRankAndQuest(GameTestHelper h) {
        var c = placeGate(h);
        var p = walker(h, c, 1, false);
        // The GameTest server gives operators permission level 0, so staff is passed in directly here.
        h.assertTrue(AnimaGate.refusal(p, true) == null, "staff pass without rank or questline");
        h.assertTrue(AnimaGate.refusal(p, false) != null, "the same player without staff is refused");
        finish(h);
    }
}
