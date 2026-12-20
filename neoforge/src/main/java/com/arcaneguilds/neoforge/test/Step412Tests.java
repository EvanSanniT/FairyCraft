package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.item.SpellScrollItem;
import com.arcaneguilds.magic.progress.XpCurve;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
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

    private static void level(MagicData state, int level, int prestige) {
        state.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
    }
}
