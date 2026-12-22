package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.item.SpellScrollItem;
import com.arcaneguilds.magic.progress.XpCurve;
import com.arcaneguilds.quest.Quests;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step412Tests {
    @GameTest(template = "empty", batch = "step412")
    public static void waveBScrollsWaitForRankAndPrestige(GameTestHelper h) {
        var mage = MagicTrainingTests.survivalPlayer(h);
        var state = Casting.state(mage);
        h.assertTrue(state.bind(School.HEAVENLY_BODY, 0), "Bind Heavenly Body Magic");

        var item = (SpellScrollItem) ModRegistry.SPELL_SCROLL.get();
        var hand = InteractionHand.MAIN_HAND;
        String redGiant = "arcaneguilds:pool_b_heavenly_body_red_giant";
        level(state, 84, 0);
        mage.setItemInHand(hand, SpellScrollItem.of(item, redGiant, 1));
        item.use(h.getLevel(), mage, hand);
        h.assertTrue(!state.loadout().learned().contains(redGiant) && mage.getItemInHand(hand).getCount() == 1,
                "Rank A neither learns nor consumes the Rank S scroll");
        level(state, 85, 0);
        item.use(h.getLevel(), mage, hand);
        h.assertTrue(state.loadout().learned().contains(redGiant) && mage.getItemInHand(hand).isEmpty(),
                "Rank S learns Red Giant and uses the scroll");

        String sema = "arcaneguilds:pool_b_heavenly_body_sema";
        level(state, 100, 4);
        mage.setItemInHand(hand, SpellScrollItem.of(item, sema, 1));
        item.use(h.getLevel(), mage, hand);
        h.assertTrue(!state.loadout().learned().contains(sema) && mage.getItemInHand(hand).getCount() == 1,
                "Prestige IV neither learns nor consumes Sema");
        level(state, 1, 5);
        item.use(h.getLevel(), mage, hand);
        h.assertTrue(state.loadout().learned().contains(sema) && mage.getItemInHand(hand).isEmpty(),
                "Prestige V can read Sema at level 1");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step412")
    public static void waveBScrollsHaveFixedFirstClearAndChestSources(GameTestHelper h) {
        var mage = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(mage).bind(School.HEAVENLY_BODY, 0), "Bind Heavenly Body Magic");
        var quest = Step43Tests.quest("tower_of_heaven/the_towers_holy_mage");
        Quests.start(mage, quest);
        h.assertTrue(Quests.forceComplete(mage, quest), "Clear Tower of Heaven");
        String sema = "arcaneguilds:pool_b_heavenly_body_sema";
        h.assertTrue(scrolls(mage, sema) == 1, "The assigned arc gives Sema on its first clear");
        Quests.start(mage, quest);
        h.assertTrue(Quests.forceComplete(mage, quest), "Repeat Tower of Heaven");
        h.assertTrue(scrolls(mage, sema) == 1, "Repeating the arc grants no new Sema scroll");

        var level = h.getLevel();
        var dungeon = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.withDefaultNamespace("chests/simple_dungeon")));
        var chest = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        boolean waveB = false, part8 = false;
        for (int seed = 412; seed < 476 && !(waveB && part8); seed++) {
            var scrolls = dungeon.getRandomItems(chest, seed).stream()
                    .map(SpellScrollItem::moveId).map(MagicKits::def).filter(move -> move != null)
                    .filter(move -> move.behavior().flag("step412", false)
                            || move.id().startsWith("arcaneguilds:pool_p8_")).toList();
            h.assertTrue(scrolls.size() == 1, "Exactly one pool scroll per dungeon roll");
            var scroll = scrolls.getFirst();
            h.assertTrue(scroll.behavior().text("scroll_chest", "").equals("common_chest"),
                    "Dungeon drops match the assigned chest group");
            if (scroll.behavior().flag("step412", false)) waveB = true;
            else part8 = true;
        }
        h.assertTrue(waveB && part8, "Dungeon loot includes both Wave B and Part 8 scrolls");
        h.succeed();
    }

    private static long scrolls(net.minecraft.server.level.ServerPlayer mage, String id) {
        return mage.getInventory().items.stream().filter(stack -> id.equals(SpellScrollItem.moveId(stack))).count();
    }

    private static void level(MagicData state, int level, int prestige) {
        state.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
    }
}
