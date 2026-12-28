package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.relic.Relic;
import com.arcaneguilds.relic.RelicData;
import com.arcaneguilds.relic.RelicItem;
import com.arcaneguilds.relic.Relics;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The numbered relics: ten of each, one a finder, never a number twice, also after a restart. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class RelicTests {
    private static int number(ServerPlayer p, Relic r) {
        for (var s : p.getInventory().items) if (s.is(ModRegistry.RELICS.get(r).get())) return RelicItem.number(s);
        return 0;
    }

    @GameTest(template = "empty", batch = "relic_1", timeoutTicks = 100)
    public static void thereAreTenOfEachAndNoMore(GameTestHelper h) {
        var r = Relic.BELL;
        var server = h.getLevel().getServer();
        int before = RelicData.get(server).of(r).size();
        for (int n = before + 1; n <= Relic.COPIES; n++) {
            var p = MagicTrainingTests.survivalPlayer(h);
            h.assertTrue(Relics.find(p, r), "copy " + n + " is there to find");
            h.assertTrue(number(p, r) == n, "it carries its number");
            h.assertFalse(Relics.find(p, r), "nobody finds two");
        }
        var late = MagicTrainingTests.survivalPlayer(h);
        h.assertFalse(Relics.find(late, r), "the eleventh finder is too late");
        Relics.search(late, r, 1e9);
        h.assertTrue(number(late, r) == 0, "however they search");
        var data = RelicData.get(server);
        var again = RelicData.load(data.save(new CompoundTag(), server.registryAccess()), server.registryAccess());
        h.assertTrue(again.of(r).equals(data.of(r)) && again.of(r).size() == Relic.COPIES, "the list is saved");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "relic_2", timeoutTicks = 100)
    public static void showingAndThePageWorkWithAndWithoutANumber(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        Relics.search(p, null, 1);
        Relics.open(p);
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(0), "relics give " + p.getGameProfile().getName() + " star");
        h.assertTrue(number(p, Relic.STAR) == 0, "players can't give themselves one");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(ModRegistry.RELICS.get(Relic.STAR).get()));
        p.getMainHandItem().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(p.getCooldowns().isOnCooldown(p.getMainHandItem().getItem()), "shown, and it takes a moment before the next time");
        h.assertTrue(p.getMainHandItem().getCount() == 1, "and it isn't used up");
        h.succeed();
    }
}
