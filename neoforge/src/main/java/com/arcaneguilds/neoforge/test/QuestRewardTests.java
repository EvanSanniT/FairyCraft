package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestGen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import com.arcaneguilds.crate.CrateData;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.quest.LegendaryHunt;
import com.arcaneguilds.quest.Quests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class QuestRewardTests {
    @GameTest(template = "empty", batch = "quest-rewards")
    public static void oneChoicePerPlayerAndFirstClear(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var other = Step43Tests.mage(h);
        var q = Step43Tests.quest("hakobe/the_ape_king");
        var cache = ModRegistry.ARMOUR_CACHES.get(q.reward().cache()).get();
        var satchel = ModRegistry.ITEM_SATCHELS.get(q.reward().satchel()).get();
        var inv = p.getInventory();
        Quests.start(p, q);
        h.assertTrue(Quests.forceComplete(p, q), "Finish the quest");
        long paid = Jewels.balance(p);
        h.assertTrue(Quests.done(p, q.id()) && paid > 0, "Quest completes before selection");
        Step43Tests.run(other, "quests rewards cache " + q.id());
        h.assertTrue(other.getInventory().countItem(cache) == 0, "No other player's choice");
        Step43Tests.run(p, "quests rewards");
        h.assertTrue(inv.countItem(cache) + inv.countItem(satchel) == 0, "Listing gives nothing");
        Step43Tests.run(p, "quests rewards cache " + q.id());
        Step43Tests.run(p, "quests rewards cache " + q.id());
        Step43Tests.run(p, "quests rewards satchel " + q.id());
        Quests.start(p, q);
        h.assertTrue(Quests.forceComplete(p, q), "Repeat clear");
        Step43Tests.run(p, "quests rewards satchel " + q.id());
        h.assertTrue(inv.countItem(cache) == 1 && inv.countItem(satchel) == 0, "One box even across repeats");
        h.assertTrue(Jewels.balance(p) == paid, "No extra payout");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-rewards")
    public static void overflowOnlyReturnsTheRemainder(GameTestHelper h) {
        for (boolean creative : new boolean[]{false, true}) {
            var p = Step43Tests.mage(h);
            p.getAbilities().instabuild = creative;
            var inv = p.getInventory();
            for (int i = 0; i < inv.items.size(); i++) inv.setItem(i, new ItemStack(Items.STONE, 64));
            inv.setItem(0, new ItemStack(Items.APPLE, 62));
            Quests.give(p, new ItemStack(Items.APPLE, 5));
            var saved = CrateData.get(p.server);
            h.assertTrue(inv.countItem(Items.APPLE) == 64 && saved.waiting(p.getUUID()).stream()
                    .filter(s -> s.is(Items.APPLE)).mapToInt(ItemStack::getCount).sum() == 3, "Save exactly three");
            h.assertTrue(Crates.claim(p) == 0, "Full inventory cannot consume queued rewards");
            inv.setItem(1, ItemStack.EMPTY);
            h.assertTrue(Crates.claim(p) == 3 && inv.countItem(Items.APPLE) == 67, "Recover once");
            h.assertTrue(Crates.claim(p) == 0 && saved.waiting(p.getUUID()).isEmpty(), "No replay");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-rewards")
    public static void openingACacheWithFullBagsSavesThePiece(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) inv.setItem(i, new ItemStack(Items.STONE, 64));
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var box = com.arcaneguilds.magic.ArmourFinds.cache(com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.COMMON);
        p.setItemInHand(hand, box);
        var item = box.getItem();
        item.use(p.level(), p, hand);
        h.assertTrue(p.getItemInHand(hand).isEmpty(), "The opened cache is gone");
        var waiting = CrateData.get(p.server).waiting(p.getUUID());
        h.assertTrue(waiting.size() == 1 && waiting.getFirst().getItem() instanceof com.arcaneguilds.magic.gear.FairyArmourItem,
                "The piece waits even though the cache occupied the last slot");
        h.assertTrue(Crates.claim(p) == 1 && Crates.claim(p) == 0, "Recover the piece exactly once");
        h.succeed();
    }

    /** Seed objective counters only. Check the actual non-forced hand-in, inventory and saved receipt. */
    @GameTest(template = "empty", batch = "quest-reward-catalog", timeoutTicks = 600)
    public static void everyFixedQuestAcceptsExactlyOneTurnIn(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var catalog = QuestCatalog.active();
        var fixed = catalog.ordered().stream().filter(c -> !c.id().equals(QuestGen.CHAPTER))
                .flatMap(c -> catalog.quests(c).stream()).toList();
        h.assertFalse(fixed.isEmpty(), "Missing fixed quests");
        for (int i = 0; i < fixed.size(); i++) {
            var q = fixed.get(i);
            h.runAtTickTime(i + 1L, () -> {
                var inv = p.getInventory();
                inv.clearContent();
                var log = PlayerStore.INSTANCE.extra(p).getCompound(Quests.SAVE);
                var active = new CompoundTag();
                active.putIntArray(q.id(), q.tasks().stream().mapToInt(QuestCatalog.Task::need).toArray());
                log.put("active", active);
                PlayerStore.INSTANCE.extra(p).put(Quests.SAVE, log);
                for (var task : q.tasks()) {
                    if (task.type() != QuestCatalog.TaskType.COLLECT) continue;
                    var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(task.target()));
                    var stack = new ItemStack(item, task.need());
                    inv.add(stack);
                    h.assertTrue(stack.isEmpty(), q.id() + " collection does not fit");
                }
                h.assertTrue(Quests.complete(p, q), q.id() + " turn-in rejected");
                h.assertTrue(Quests.done(p, q.id()) && !Quests.active(p, q.id()), q.id() + " missing receipt");
                for (var flag : q.reward().flags())
                    h.assertTrue(Quests.flag(p, flag), q.id() + " missing " + flag);
                long paid = Jewels.balance(p);
                h.assertFalse(Quests.complete(p, q), q.id() + " accepted twice");
                h.assertTrue(Jewels.balance(p) == paid, q.id() + " replay changed balance");
            });
        }
        h.runAtTickTime(fixed.size() + 2L, h::succeed);
    }

    @GameTest(template = "empty", batch = "quest-rewards")
    public static void bossSetsAndTargetedPiecesMustBeEarned(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var id = "arcaneguilds:royal_army_plate";
        for (Slot slot : Slot.values()) {
            h.assertFalse(Armour.canPurchase(p, slot, id), "Cannot buy an unearned boss piece");
            Armour.rewardBoss(p, "fairy_hunter", false);
            h.assertTrue(Armour.collected(p, slot, id) && Armour.canPurchase(p, slot, id),
                    "One new piece per clear, then replacements allowed");
        }
        String target = "arcaneguilds:galuna_moonstone_mail";
        h.assertFalse(Armour.canPurchase(p, Slot.FEET, target), "No direct purchase of a target");
        Step43Tests.run(p, "quests target galuna_moonstone_mail feet");
        var extra = PlayerStore.INSTANCE.extra(p);
        h.assertFalse(extra.getCompound("quest_legendary_hunt").contains("target"), "Rating check");
        PlayerStore.INSTANCE.magic(p).setProgress(100, 0, 0);
        Step43Tests.run(p, "quests target galuna_moonstone_mail feet");
        for (int i = 0; i < 5; i++) LegendaryHunt.raidWin(p);
        h.assertTrue(Armour.collected(p, Slot.FEET, target), "Selected piece by fifth victory");
        h.assertFalse(Armour.collected(p, Slot.CHEST, target), "Only the chosen piece");
        h.assertFalse(extra.getCompound("quest_legendary_hunt").contains("target"), "No pending duplicate");
        h.succeed();
    }
}
