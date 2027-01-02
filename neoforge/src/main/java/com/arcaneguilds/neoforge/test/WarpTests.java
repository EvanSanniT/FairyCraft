package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.School;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.world.edolas.AnimaGate;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasData;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.arcaneguilds.world.edolas.warp.WarpRules;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E4.5: /warp edolas takes an unlocked mage to Edolas after a warm-up; staff can close it. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class WarpTests {
    private static ServerPlayer mage(GameTestHelper h, boolean unlocked) {
        var p = MagicTrainingTests.survivalPlayer(h);
        // Stand on this test's own floor, not the shared world spawn, where stray hits and shoves cancel warm-ups.
        var floor = net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new net.minecraft.core.BlockPos(2, 0, 2)));
        p.teleportTo(h.getLevel(), floor.x, floor.y, floor.z, 0, 0);
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        PlayerStore.INSTANCE.magic(p).bind(School.ICE_MAKE, 0);
        com.arcaneguilds.magic.progress.Progression.setLevel(p, EdolasData.get(p.server).gateLevel());
        if (unlocked) PlayerStore.INSTANCE.extra(p).putBoolean(AnimaGate.UNLOCKED, true);
        p.setNoGravity(true);
        EdolasSpawn.clearTimers(p);
        return p;
    }

    @GameTest(template = "empty", batch = "edolas-warp", timeoutTicks = 400)
    public static void warpTakesYouToEdolasAndSpawnBringsYouBack(GameTestHelper h) {
        var p = mage(h, true);
        h.assertTrue(EdolasSpawn.warpEdolas(p) == 1, "/warp edolas starts: " + EdolasSpawn.edolasRefusal(p));
        h.assertTrue(EdolasSpawn.warmingUp(p), "with a warm-up");
        // Edolas chunks generate asynchronously while GameTestServer ticks uncapped, so wait past the
        // fixed 45-tick window (up to EdolasSpawn's 300-tick patience) after the midway check passes.
        boolean[] midway = {false};
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS / 2, () -> {
            h.assertTrue(p.level().dimension() == Level.OVERWORLD, "still home halfway through");
            midway[0] = true;
        });
        h.succeedWhen(() -> {
            h.assertTrue(midway[0], "midway check ran");
            h.assertTrue(Edolas.contains(p), "in Edolas after the warm-up");
            h.assertTrue(PlayerStore.INSTANCE.extra(p).contains(AnimaGate.RETURN), "the way back is remembered");
            h.assertTrue(WarpRules.ALREADY_THERE.equals(EdolasSpawn.edolasRefusal(p)), "no warping again from inside");
            EdolasSpawn.sendHome(p);
            EdolasSpawn.clearTimers(p);
        });
    }

    @GameTest(template = "empty", batch = "edolas-warp", timeoutTicks = 60)
    public static void warpNeedsTheGateUnlocked(GameTestHelper h) {
        var p = mage(h, false);
        h.assertTrue(AnimaGate.NOT_UNLOCKED.equals(EdolasSpawn.edolasRefusal(p)), "locked until the Gate questline is done");
        h.assertTrue(EdolasSpawn.warpEdolas(p) == 0, "/warp edolas does nothing");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-warp", timeoutTicks = 60)
    public static void staffCanCloseTheWarp(GameTestHelper h) {
        var p = mage(h, true);
        var data = EdolasData.get(p.server);
        data.setWarpOpen(false);
        try {
            h.assertTrue(WarpRules.CLOSED.equals(EdolasSpawn.edolasRefusal(p)), "closed for players");
        } finally {
            data.setWarpOpen(true);
        }
        h.assertTrue(EdolasSpawn.edolasRefusal(p) == null, "open again");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-warp", timeoutTicks = 200)
    public static void movingCancelsTheWarp(GameTestHelper h) {
        var p = mage(h, true);
        EdolasSpawn.warpEdolas(p);
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS / 2, () -> p.teleportTo(p.getX() + 3, p.getY(), p.getZ()));
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS + 50, () -> {
            h.assertFalse(Edolas.contains(p), "a player who moved stays home");
            h.assertFalse(EdolasSpawn.warmingUp(p), "and the warm-up is over");
            h.succeed();
        });
    }
}
