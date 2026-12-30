package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.ItemFinds;
import com.arcaneguilds.magic.ItemSatchel;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 4.9: school magic items, satchel drops, anti-farming and duplicates. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step49Tests {
    private static final String RAIN_DOLL = "arcaneguilds:gear_water_rain_charm_doll";
    private static final String RAIN_VIAL = "arcaneguilds:gear_water_rainwater_vial";

    private static int satchelsNear(GameTestHelper h, BlockPos at) {
        var box = new net.minecraft.world.phys.AABB(h.absolutePos(at)).inflate(3);
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, box,
                e -> e.getItem().getItem() instanceof ItemSatchel).size();
    }

    @GameTest(template = "empty", batch = "step49_items")
    public static void aMiniBossKilledByAPlayerDropsASatchel(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        ItemFinds.forget(p);
        var at = new BlockPos(2, 2, 2);
        LivingEntity ravager = h.spawnWithNoFreeWill(EntityType.RAVAGER, at);
        ravager.setLastHurtByMob(p);
        h.assertTrue(ItemFinds.onKill(p, ravager, 0f) != null, "A hunted mini-boss drops a satchel on a winning roll");
        h.assertTrue(satchelsNear(h, at) == 1, "The satchel lands where the mini-boss fell");
        h.assertTrue(ItemFinds.onKill(p, ravager, .5f) == null, "Mini-bosses don't always drop one");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step49_items")
    public static void farmAndSpawnerKillsNeverDrop(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        ItemFinds.forget(p);
        LivingEntity lone = h.spawnWithNoFreeWill(EntityType.RAVAGER, new BlockPos(1, 2, 1));
        h.assertTrue(ItemFinds.onKill(p, lone, 0f) == null, "No player damage (a spawner or trap kill): no drop");
        var packed = new BlockPos(5, 2, 5);
        LivingEntity a = h.spawnWithNoFreeWill(EntityType.ZOMBIE, packed);
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, packed);
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, packed);
        a.setLastHurtByMob(p);
        h.assertFalse(ItemFinds.countsAsHunt(p, a), "Mobs packed into one block are a farm");
        h.assertTrue(ItemFinds.onKill(p, a, 0f) == null, "Farm kills never drop items");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step49_items")
    public static void repeatKillsInOneAreaPayLess(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        ItemFinds.forget(p);
        LivingEntity ravager = h.spawnWithNoFreeWill(EntityType.RAVAGER, new BlockPos(2, 2, 2));
        ravager.setLastHurtByMob(p);
        // The mini-boss chance is 7.5%; a roll of 0.055 wins on the first kill but loses once the share drops below 2/3.
        h.assertTrue(ItemFinds.onKill(p, ravager, .055f) != null, "First kill in the area at full odds");
        h.assertTrue(ItemFinds.onKill(p, ravager, .055f) != null, "Second kill at 4/5 odds");
        h.assertTrue(ItemFinds.onKill(p, ravager, .055f) == null, "Third kill at 2/3 odds (5%): the same roll now misses");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step49_items")
    public static void aSatchelGivesASchoolItemOnceThenJewel(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.WATER, 0), "Bind Water Magic");
        h.assertTrue(ItemFinds.open(p, Rarity.COMMON, p.getRandom()).equals(RAIN_VIAL), "Water's Common item");
        h.assertTrue(PlayerStore.INSTANCE.magic(p).collection().arsenal().contains(RAIN_VIAL), "On the shelf");
        int before = PlayerStore.INSTANCE.magic(p).jewel();
        h.assertTrue(ItemFinds.open(p, Rarity.COMMON, p.getRandom()).equals("jewel"), "A duplicate turns into Jewel");
        h.assertTrue(PlayerStore.INSTANCE.magic(p).jewel() == before + 1000, "1,000 Jewel for a Common duplicate");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step49_items")
    public static void questRewardsHandOutSatchelsAndItemsDrawWithX(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.WATER, 0), "Bind Water Magic");
        h.assertTrue(ItemFinds.grantReward(p, Rarity.LEGENDARY), "A quest hands out a Legendary satchel");
        var stack = p.getInventory().items.stream().filter(s -> s.getItem() instanceof ItemSatchel).findFirst();
        h.assertTrue(stack.isPresent() && ((ItemSatchel) stack.get().getItem()).rarity() == Rarity.LEGENDARY,
                "The satchel is in the player's inventory");
        h.assertTrue(ItemFinds.open(p, Rarity.LEGENDARY, p.getRandom()).equals(RAIN_DOLL), "Rain Charm Doll");
        Casting.swapItem(p, Casting.state(p));
        var def = Casting.slotDef(p, Casting.state(p), 1);
        h.assertTrue(def != null && RAIN_DOLL.equals(def.form()), "Drawing the doll swaps in its spells");
        h.assertTrue(MagicKits.active().move(def.id()).behavior().flag("item", false), "Slot 1 is an item spell");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step49_items")
    public static void drawnVialAppearsForViewersAndClearsOnSheathe(GameTestHelper h) {
        var player = MagicTrainingTests.survivalPlayer(h);
        var viewer = MagicTrainingTests.survivalPlayer(h);
        var data = Casting.state(player);
        h.assertTrue(data.bind(School.WATER, 0), "Bind Water Magic");
        ItemFinds.open(player, Rarity.COMMON, player.getRandom());
        var seen = new java.util.ArrayList<String>();
        ModNetwork.setRankSinkForTest((target, tag) -> {
            if (target == viewer && tag.getInt("owner") == player.getId()) seen.add(tag.getString("held"));
        });
        try {
            Casting.swapItem(player, data);
            ModNetwork.sendRankTo(viewer, player);
            Casting.setDrawnItem(player, "");
            h.assertTrue(seen.equals(java.util.List.of(RAIN_VIAL, RAIN_VIAL, "")),
                    "Draw, late viewer sync and sheathe show the correct accessory " + seen);
        } finally {
            ModNetwork.setRankSinkForTest(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step49_items")
    public static void anArcBossQuestRewardsAMagicItemSatchel(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var quest = Step43Tests.quest("hakobe/the_ape_king");
        h.assertTrue(quest.reward().satchel() == Rarity.UNCOMMON, "The Hakobe boss quest names an Uncommon satchel");
        var satchel = com.arcaneguilds.core.registry.ModRegistry.ITEM_SATCHELS.get(Rarity.UNCOMMON).get();
        int before = p.getInventory().countItem(satchel);
        com.arcaneguilds.quest.Quests.start(p, quest);
        h.assertTrue(com.arcaneguilds.quest.Quests.forceComplete(p, quest), "Finish the boss quest");
        h.assertTrue(p.getInventory().countItem(satchel) == before, "Wait for the player to choose");
        Step43Tests.run(p, "quests rewards satchel " + quest.id());
        h.assertTrue(p.getInventory().countItem(satchel) == before + 1, "The first clear hands out the chosen satchel");
        h.assertTrue(p.getInventory().items.stream().anyMatch(s -> s.is(satchel) && ItemFinds.fromQuest(s)),
                "Chosen story satchel keeps its quest mark");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step49_items")
    public static void questSatchelsAreMarkedAndAFullShelfKeepsThemSealed(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.CELESTIAL_SPIRIT, 0), "Bind Celestial Spirit Magic");
        ItemFinds.grantReward(p, Rarity.LEGENDARY, true);
        ItemFinds.grantReward(p, Rarity.LEGENDARY);
        var satchels = p.getInventory().items.stream().filter(s -> s.getItem() instanceof ItemSatchel).toList();
        h.assertTrue(satchels.size() == 2 && ItemFinds.fromQuest(satchels.get(0)) && !ItemFinds.fromQuest(satchels.get(1)), "Only the quest's satchel is marked");
        String key = ItemFinds.open(p, Rarity.LEGENDARY, p.getRandom(), true);
        h.assertTrue(MagicKits.active().schools().get(data.schoolId()).arsenalEntry(key).rarity() == Rarity.LEGENDARY, "A gold key: " + key);
        for (int i = 0; i < 100; i++) if (ItemFinds.open(p, Rarity.COMMON, p.getRandom()) == null) {
            int held = Casting.state(p).collection().arsenal().size();
            h.assertTrue(ItemFinds.open(p, Rarity.LEGENDARY, p.getRandom(), true) == null, "A full shelf keeps the satchel sealed");
            h.assertTrue(Casting.state(p).collection().arsenal().size() == held, "and nothing is lost or added");
            h.succeed();
            return;
        }
        h.fail("The shelf never filled up");
    }
}
