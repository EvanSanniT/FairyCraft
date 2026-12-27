package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.world.edolas.AnimaGate;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.arcaneguilds.world.tartaros.CubeRunRules;
import com.arcaneguilds.world.tartaros.CubeRuns;
import com.arcaneguilds.world.tartaros.GateBosses;
import com.arcaneguilds.world.tartaros.Tartaros;
import com.arcaneguilds.world.tartaros.TartarosRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** {@code /party warp}: the leader brings the party to Edolas or Tartaros, and nobody who may not or will not go. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class PartyWarpTests {
    private static ServerPlayer mage(GameTestHelper h, double dx, int prestige, boolean gate) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).bind(School.SWORD_MAGIC, 0);
        Progression.setPrestige(p, prestige);
        if (gate) PlayerStore.INSTANCE.extra(p).putBoolean(AnimaGate.UNLOCKED, true);
        var at = h.absolutePos(new BlockPos(1, 1, 1));
        p.teleportTo(h.getLevel(), at.getX() + dx, at.getY(), at.getZ() + .5, 0, 0);
        EdolasSpawn.clearTimers(p);
        return p;
    }

    private static void run(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), cmd);
    }

    private static void party(ServerPlayer leader, ServerPlayer... mates) {
        for (var m : mates) {
            run(leader, "party invite " + m.getGameProfile().getName());
            run(m, "party join " + leader.getGameProfile().getName());
        }
    }

    @GameTest(template = "empty", batch = "party_warp_edolas", timeoutTicks = 700)
    public static void aLeaderBringsThePartyToEdolas(GameTestHelper h) {
        var a = mage(h, .5, 1, true);
        var b = mage(h, 2.5, 1, true);
        var locked = mage(h, 3.5, 1, false);
        var stays = mage(h, 4.5, 1, true);
        party(a, b, locked, stays);
        run(a, "party warp");
        h.runAfterDelay(130, () -> {
            h.assertFalse(Edolas.contains(b), "nothing happens from Earth Land");
            AnimaGate.enter(a);
            run(a, "party warp");
            h.assertFalse(Edolas.contains(b), "there is a countdown first");
            stays.setShiftKeyDown(true);
            TestWait.until(h, 100, 450, () -> Edolas.contains(b), () -> {
                h.assertTrue(Edolas.contains(b), "the mate is brought along");
                h.assertFalse(Edolas.contains(locked), "nobody skips the Anima Gate's quest");
                h.assertFalse(Edolas.contains(stays), "sneaking stays behind");
                for (var p : List.of(a, b)) EdolasSpawn.sendHome(p);
                for (var p : List.of(a, b, locked, stays)) run(p, "party leave");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "party_warp_tartaros", timeoutTicks = 400)
    public static void aLeaderBringsThePartyToTheirRun(GameTestHelper h) {
        var server = h.getLevel().getServer();
        for (int k = 1; k <= CubeRunRules.MAX_RUNS; k++) CubeRuns.end(server, k);
        GateBosses.reset();
        var a = mage(h, .5, TartarosRules.MIN_PRESTIGE, false);
        var b = mage(h, 60, TartarosRules.MIN_PRESTIGE, false);
        var weak = mage(h, 3.5, TartarosRules.MIN_PRESTIGE - 1, false);
        int k = CubeRuns.start(a);
        h.assertTrue(k >= 1, "the leader's run");
        party(a, b, weak);
        run(b, "party warp");
        h.runAfterDelay(10, () -> {
            run(a, "party warp");
            TestWait.until(h, 100, 150, () -> Tartaros.contains(b), () -> {
                h.assertTrue(Tartaros.contains(b) && Tartaros.instanceOf(b) == k, "into the leader's own copy of the Cube");
                h.assertTrue(Tartaros.contains(a) && Tartaros.instanceOf(a) == k, "the leader stays where they were");
                h.assertFalse(Tartaros.contains(weak), "the Cube still turns weak mages away");
                CubeRuns.end(server, k);
                h.assertFalse(Tartaros.contains(a) || Tartaros.contains(b), "home again");
                for (var p : List.of(a, b, weak)) run(p, "party leave");
                h.succeed();
            });
        });
    }
}
