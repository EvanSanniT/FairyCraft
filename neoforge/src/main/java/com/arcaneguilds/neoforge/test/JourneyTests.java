package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.world.edolas.EdolasMagic;
import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import com.arcaneguilds.world.edolas.arms.ArmsRegistry;
import com.arcaneguilds.world.edolas.faction.FactionWorld;
import com.arcaneguilds.world.edolas.journey.Journey;
import com.arcaneguilds.world.edolas.journey.JourneyRules.Step;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.mobs.Legion;
import com.arcaneguilds.world.edolas.mobs.MobsRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E3.8: the first-visit journey's steps, rewards and the barkeep's starter weapon. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class JourneyTests {
    static int count(ServerPlayer p, net.minecraft.world.item.Item item) {
        return p.getInventory().countItem(item);
    }

    @GameTest(template = "empty", batch = "journey-steps")
    public static void stateStepsCompleteAndPayOnce(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            Journey.check(p);
            h.assertTrue(Journey.isDone(p, Step.ARRIVE), "arriving counts");
            h.assertFalse(Journey.isDone(p, Step.X_BALL), "no X-Ball yet");
            int shards = count(p, EdolasRegistry.LACRIMA_SHARD.get());
            p.addEffect(new MobEffectInstance(EdolasMagic.xBallEffect(), 200));
            Journey.check(p);
            Journey.check(p);
            h.assertTrue(Journey.isDone(p, Step.X_BALL), "using an X-Ball counts, even out of order");
            h.assertTrue(count(p, EdolasRegistry.LACRIMA_SHARD.get()) == shards + 2, "a step pays its shards once");
        } finally {
            PlayerStore.INSTANCE.extra(p).remove(Journey.KEY);
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "journey-barkeep")
    public static void theBarkeepHandsOneStarterWeapon(GameTestHelper h) {
        var level = h.getLevel();
        var p = MagicTrainingTests.survivalPlayer(h);
        var w = FactionWorld.get(level.getServer());
        var old = w.barkeep;
        var barkeep = h.spawnWithNoFreeWill(EntityType.WANDERING_TRADER, new BlockPos(2, 1, 2));
        var dealer = h.spawnWithNoFreeWill(EntityType.WANDERING_TRADER, new BlockPos(4, 1, 2));
        try {
            w.barkeep = barkeep.getUUID();
            var blade = ArmsRegistry.item(Kind.SEALED_FLAME_BLADE).get();
            Journey.talked(p, dealer, true);
            h.assertTrue(Journey.isDone(p, Step.BLACK_MARKET), "meeting the dealer counts");
            h.assertTrue(count(p, blade) == 0, "the dealer gives no blade");
            Journey.talked(p, barkeep, false);
            h.assertTrue(count(p, blade) == 1, "the barkeep hands over a Sealed Flame Blade");
            var stack = p.getInventory().items.stream().filter(s -> s.is(blade)).findFirst().orElseThrow();
            h.assertTrue(Charges.get(stack) == 8, "part charged (" + Charges.get(stack) + ")");
            h.assertTrue(Journey.isDone(p, Step.STARTER), "the starter step is done");
            Journey.talked(p, barkeep, false);
            h.assertTrue(count(p, blade) == 1, "only once per player");
            Journey.talked(p, dealer, false);
            h.assertTrue(count(p, blade) == 1, "a trader who isn't the barkeep gives nothing");
        } finally {
            w.barkeep = old;
            PlayerStore.INSTANCE.extra(p).remove(Journey.KEY);
            level.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "journey-legion")
    public static void tamingALegionCounts(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            Legion l = h.spawnWithNoFreeWill(MobsRegistry.LEGION.get(), new BlockPos(2, 1, 2));
            l.tameBy(p);
            h.assertTrue(Journey.isDone(p, Step.LEGION), "the tame is reported to the journey");
        } finally {
            PlayerStore.INSTANCE.extra(p).remove(Journey.KEY);
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }
}
