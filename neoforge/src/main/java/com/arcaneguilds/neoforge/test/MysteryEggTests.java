package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.pet.EggRules;
import com.arcaneguilds.pet.EggRules.Deed;
import com.arcaneguilds.pet.MysteryEggs;
import com.arcaneguilds.pet.PetKind;
import com.arcaneguilds.pet.Pets;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Mystery Eggs: they are found, warm up by what their carrier does, and hatch once. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class MysteryEggTests {
    private static int eggs(ServerPlayer p) {
        return p.getInventory().countItem(ModRegistry.MYSTERY_EGG.get());
    }

    private static int warmth(ItemStack egg, Deed deed) {
        return egg.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound("warmth").getInt(deed.id());
    }

    private static ItemStack egg(ServerPlayer p) {
        for (var s : p.getInventory().items) if (s.is(ModRegistry.MYSTERY_EGG.get())) return s;
        return ItemStack.EMPTY;
    }

    @GameTest(template = "empty", batch = "mystery_egg_1", timeoutTicks = 200)
    public static void anEggWarmsByWhatYouDoAndHatchesIntoThatPet(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        Step43Tests.run(p, "pet eggs auto");
        MysteryEggs.did(p, Deed.QUEST);
        h.assertTrue(eggs(p) == 0, "nothing happens without an egg");
        MysteryEggs.give(p);
        MysteryEggs.give(p);
        MysteryEggs.did(p, Deed.QUEST);
        MysteryEggs.did(p, Deed.BOSS, .5);
        var egg = egg(p);
        h.assertTrue(warmth(egg, Deed.QUEST) == Deed.QUEST.warmth && warmth(egg, Deed.BOSS) == Deed.BOSS.warmth / 2, "both deeds count, the second by half");
        h.assertTrue(p.getInventory().items.stream().filter(s -> s.is(ModRegistry.MYSTERY_EGG.get()) && warmth(s, Deed.QUEST) > 0).count() == 1, "one egg at a time");
        for (int i = 0; i < 14; i++) MysteryEggs.did(p, Deed.QUEST);
        h.runAfterDelay(45, () -> {
            h.assertTrue(eggs(p) == 1, "the warm egg is gone and the cold one is still there");
            boolean chicken = Pets.owns(p.server, p.getUUID(), PetKind.CHICKEN);
            h.assertTrue(chicken || Pets.owns(p.server, p.getUUID(), PetKind.PENGUIN), "quests hatch the penguin, or rarely a chicken");
            h.assertTrue(Pets.shown(p).getString("pet").equals(chicken ? "chicken" : "penguin"), "and it is out");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "mystery_egg_2", timeoutTicks = 100)
    public static void badLuckEnds(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        Step43Tests.run(p, "pet eggs auto");
        PlayerStore.INSTANCE.extra(p).putDouble("egg_missed", 2);
        MysteryEggs.search(p, 0);
        h.assertTrue(eggs(p) == 0, "no chance, no egg");
        MysteryEggs.search(p, EggRules.FROM_BOSS);
        h.assertTrue(eggs(p) == 1 && PlayerStore.INSTANCE.extra(p).getDouble("egg_missed") == 0, "after many searches the next one is sure, and the count starts again");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mystery_egg_3", timeoutTicks = 100)
    public static void aCollectorGetsJewelInstead(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        for (var k : PetKind.values()) Pets.give(p.server, p.getUUID(), k);
        MysteryEggs.give(p);
        for (int i = 0; i < 5; i++) MysteryEggs.did(p, Deed.DUNGEON);
        h.runAfterDelay(45, () -> {
            h.assertTrue(eggs(p) == 0, "the egg opened");
            h.assertTrue(Pets.shown(p).isEmpty(), "and no pet was called");
            h.succeed();
        });
    }
}
