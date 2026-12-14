package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.world.edolas.AnimaGate;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.rift.AnimaRift;
import com.arcaneguilds.world.edolas.rift.RiftData;
import com.arcaneguilds.world.edolas.rift.RiftRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E4.3: the Anima Rift takes everyone inside the guild building through to Edolas, and rewards them once. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class RiftTests {
    @GameTest(template = "empty", batch = "rift", timeoutTicks = 200)
    public static void theRiftTakesEveryoneInsideTheGuildHall(GameTestHelper h) {
        var level = h.getLevel();
        var server = level.getServer();
        var d = RiftData.get(server);
        var was = new Object[]{d.dimension, d.from, d.to, d.opensAt, d.rehearsal, d.runs};
        var inside = MagicTrainingTests.survivalPlayer(h);
        var outside = MagicTrainingTests.survivalPlayer(h);
        var from = h.absolutePos(new BlockPos(0, 1, 0));
        var to = h.absolutePos(new BlockPos(4, 4, 4));
        d.dimension = level.dimension();
        d.from = from;
        d.to = to;
        d.rehearsal = false;
        inside.teleportTo(level, from.getX() + 2.5, from.getY(), from.getZ() + 2.5, 0, 0);
        outside.teleportTo(level, from.getX() + 12.5, from.getY(), from.getZ() + 2.5, 0, 0);
        h.assertTrue(AnimaRift.inRegion(d, inside) && !AnimaRift.inRegion(d, outside), "the region is the building's box");
        int lifted = AnimaRift.open(level, d);
        h.assertTrue(lifted == 1 && inside.hasEffect(MobEffects.LEVITATION), "only the one inside is lifted into the vortex");
        h.runAfterDelay(RiftRules.LIFT_TICKS + 10, () -> {
            try {
                h.assertTrue(inside.level().dimension() == Edolas.LEVEL, "and goes through to Edolas");
                h.assertTrue(outside.level().dimension() == level.dimension(), "the one outside stays");
                var extra = PlayerStore.INSTANCE.extra(inside);
                h.assertTrue(extra.getBoolean(AnimaGate.UNLOCKED), "the Gate questline is completed for them");
                h.assertTrue(inside.getInventory().countItem(ModRegistry.X_BALL.get()) == 1, "with one free X-Ball");
                AnimaRift.through(inside, false);
                h.assertTrue(inside.getInventory().countItem(ModRegistry.X_BALL.get()) == 1, "only once");
                AnimaRift.through(outside, true);
                h.assertTrue(outside.level().dimension() == Edolas.LEVEL
                        && outside.getInventory().countItem(ModRegistry.X_BALL.get()) == 0
                        && !PlayerStore.INSTANCE.extra(outside).getBoolean(AnimaRift.PASSED), "a rehearsal moves them but gives nothing");
            } finally {
                d.dimension = (net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>) was[0];
                d.from = (BlockPos) was[1];
                d.to = (BlockPos) was[2];
                d.opensAt = (long) was[3];
                d.rehearsal = (boolean) was[4];
                d.runs = (int) was[5];
                d.setDirty();
                server.getPlayerList().remove(inside);
                server.getPlayerList().remove(outside);
            }
            h.succeed();
        });
    }
}
