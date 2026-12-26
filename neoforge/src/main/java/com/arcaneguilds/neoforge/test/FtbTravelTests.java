package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.EdolasSpawn;

import com.arcaneguilds.world.edolas.warp.OutsideTravel;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The real FTB Essentials, held to our teleport rules. It isn't part of the build, so these pass without checking
 * anything unless its jar and FTB Library's are in {@code neoforge/build/gametest/mods}.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class FtbTravelTests {
    private static ServerPlayer traveller(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setNoGravity(true);
        p.setInvulnerable(true);
        put(h, p, 1);
        EdolasSpawn.clearTimers(p);
        return p;
    }

    private static void put(GameTestHelper h, ServerPlayer p, int x) {
        var at = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, 2, 1)));
        p.teleportTo(h.getLevel(), at.x, at.y, at.z, 0, 0);
        p.setDeltaMovement(Vec3.ZERO);
    }

    private static void run(ServerPlayer p, String command, int level) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(level), command);
    }

    private static boolean missing(GameTestHelper h) {
        if (ModList.get().isLoaded("ftbessentials")) return false;
        h.succeed();
        return true;
    }

    @GameTest(template = "empty", batch = "ftb-travel", timeoutTicks = 300)
    public static void itsWarpsTakeOneSecondThenWaitFive(GameTestHelper h) {
        if (missing(h)) return;
        var p = traveller(h);
        run(p, "setwarp fc_test", 4);
        var warp = p.position();
        put(h, p, 7);
        var start = p.position();
        run(p, "warp fc_test", 0);
        h.assertTrue(EdolasSpawn.warmingUp(p), "the warm-up is ours to see");
        h.assertTrue(OutsideTravel.going(p).equals("Warping to fc_test"), "named by the warp, was: " + OutsideTravel.going(p));
        h.assertTrue(p.position().closerThan(start, 1), "not gone at once");
        // its warm-up runs on the real clock and test ticks don't: wait for it rather than for a tick
        h.startSequence().thenWaitUntil(() -> h.assertTrue(p.position().closerThan(warp, 1.5), "arrives at the warp"))
                .thenExecute(() -> {
                    String no = EdolasSpawn.refusal(p);
                    h.assertTrue(no != null && no.contains("teleport again in"), "/spawn has to wait too, was: " + no);
                    put(h, p, 7);
                    run(p, "warp fc_test", 0);
                    h.assertFalse(EdolasSpawn.warmingUp(p), "and so does the next warp");
                    EdolasSpawn.clearTimers(p);
                    EdolasSpawn.hurt(p, p.damageSources().playerAttack(traveller(h)));
                    run(p, "warp fc_test", 0);
                    h.assertFalse(EdolasSpawn.warmingUp(p), "no warp during a fight");
                    run(p, "delwarp fc_test", 4);
                    EdolasSpawn.clearTimers(p);
                }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "ftb-travel", timeoutTicks = 100)
    public static void itsWarpsCountTowardsTheKick(GameTestHelper h) {
        if (missing(h)) return;
        var p = traveller(h);
        run(p, "sethome fc_kick", 0);
        for (int i = 0; i < 10; i++) run(p, "home fc_kick", 0);
        h.runAfterDelay(5, () -> {
            h.assertTrue(p.hasDisconnected(), "ten tries kick");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "ftb-travel", timeoutTicks = 300)
    public static void tpaNamesWhoYouGoTo(GameTestHelper h) throws ReflectiveOperationException {
        if (missing(h)) return;
        var asks = traveller(h);
        var accepts = traveller(h);
        put(h, accepts, 7);
        for (boolean here : new boolean[] {false, true}) {
            EdolasSpawn.clearTimers(asks);
            EdolasSpawn.clearTimers(accepts);
            var goes = here ? accepts : asks;
            var to = here ? asks : accepts;
            run(asks, (here ? "tpahere " : "tpa ") + accepts.getGameProfile().getName(), 0);
            var requests = (java.util.Map<?, ?>) Class.forName("dev.ftb.mods.ftbessentials.commands.impl.teleporting.TPACommand")
                    .getMethod("requests").invoke(null);
            h.assertTrue(requests.size() == 1, "one request is waiting, was " + requests.size());
            run(accepts, "tpaccept " + requests.keySet().iterator().next(), 0);
            h.assertTrue(OutsideTravel.going(goes).equals("Teleporting to " + to.getGameProfile().getName()),
                    (here ? "/tpahere: " : "/tpa: ") + OutsideTravel.going(goes));
        }
        h.startSequence().thenWaitUntil(() -> h.assertTrue(accepts.position().closerThan(asks.position(), 1.5) || EdolasSpawn.refusal(asks) != null
                && !EdolasSpawn.warmingUp(asks), "someone arrives")).thenSucceed();
    }
}
