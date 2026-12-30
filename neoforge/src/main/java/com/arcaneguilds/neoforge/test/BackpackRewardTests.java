package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.crate.CrateData;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.gear.BackpackItem;
import com.arcaneguilds.pet.MysteryEggs;
import com.arcaneguilds.quest.Quests;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class BackpackRewardTests {
    private static ItemStack pack(ItemStack... contents) {
        var stack = new ItemStack(ModRegistry.BACKPACK.get());
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(contents)));
        return stack;
    }

    private static ServerPlayer full(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        for (int i = 0; i < p.getInventory().items.size(); i++)
            p.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        return p;
    }

    private static ServerPlayer reconnect(GameTestHelper h, ServerPlayer p) {
        p.closeContainer();
        var players = p.server.getPlayerList();
        players.remove(p);
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(), false);
        var back = new ServerPlayer(p.server, h.getLevel(), p.getGameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        players.placeNewPlayer(connection, back, cookie);
        return back;
    }

    @GameTest(template = "empty", batch = "backpack-rewards")
    public static void packedTurnInSurvivesReconnect(GameTestHelper h) {
        var p = full(h);
        var q = Step43Tests.quest("hakobe/pack_for_snow");
        p.getInventory().setItem(9, pack(new ItemStack(Items.BREAD, 2)));
        p.setItemInHand(InteractionHand.OFF_HAND, pack(new ItemStack(Items.BREAD, 1)));
        Quests.start(p, q);
        h.assertFalse(Quests.complete(p, q), "Three loaves cannot pay a four-loaf request");
        h.assertTrue(BackpackItem.stored(p, Items.BREAD) == 3, "Failed hand-in takes nothing");
        p.setItemInHand(InteractionHand.OFF_HAND, pack(new ItemStack(Items.BREAD, 3)));
        var back = reconnect(h, p);
        h.assertTrue(back.getInventory().getFreeSlot() < 0, "Bags still full on reconnect");
        Quests.check(back, q);
        h.assertTrue(Quests.progress(back, q.id())[0] == 4, "Packed bread fills the task");
        ModRegistry.BACKPACK.get().use(back.level(), back, InteractionHand.OFF_HAND);
        Quests.talk(back, "guild_master");
        h.assertTrue(Quests.done(back, q.id()) && back.containerMenu.getSlot(0).getItem().getCount() == 1,
                "Two packs paid four and the open menu shows one");
        back.containerMenu.getSlot(1).set(new ItemStack(Items.DIRT));
        long paid = Jewels.balance(back);
        var again = reconnect(h, back);
        h.assertFalse(Quests.complete(again, q), "Stale claim fails");
        h.assertTrue(BackpackItem.stored(again, Items.BREAD) == 1 && Jewels.balance(again) == paid,
                "No rollback or extra payment");
        h.assertTrue(CrateData.get(again.server).waiting(again.getUUID()).stream()
                .filter(s -> s.is(Items.LEATHER_BOOTS)).mapToInt(ItemStack::getCount).sum() == 1, "Overflow saved once");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "backpack-rewards")
    public static void packedEggBlocksOffersAndClaims(GameTestHelper h) {
        var p = full(h);
        var egg = ModRegistry.MYSTERY_EGG.get();
        p.getInventory().setItem(10, pack(new ItemStack(egg)));
        MysteryEggs.search(p, 1);
        h.assertFalse(PlayerStore.INSTANCE.extra(p).getBoolean("egg_offer"), "No offer while packed");
        Step43Tests.run(p, "pet eggs auto");
        var back = reconnect(h, p);
        var saved = PlayerStore.INSTANCE.extra(back);
        h.assertTrue(back.getInventory().getFreeSlot() < 0 && saved.getString("egg_mode").equals("auto"),
                "Full inventory and preference persist");
        MysteryEggs.search(back, 1);
        h.assertFalse(saved.getBoolean("egg_offer"), "No pending auto offer after reconnect");
        back.getInventory().setItem(11, ItemStack.EMPTY);
        MysteryEggs.search(back, 1);
        saved.putBoolean("egg_offer", true);
        Step43Tests.run(back, "pet eggs take");
        h.assertTrue(back.getInventory().countItem(egg) == 0 && BackpackItem.stored(back, egg) == 1
                && saved.getBoolean("egg_offer"), "Neither auto nor an old offer grants a duplicate");
        back.getInventory().setItem(10, ItemStack.EMPTY);
        Step43Tests.run(back, "pet eggs take");
        h.assertTrue(back.getInventory().countItem(egg) == 1 && !saved.getBoolean("egg_offer"), "Claim resumes");
        h.succeed();
    }
}
