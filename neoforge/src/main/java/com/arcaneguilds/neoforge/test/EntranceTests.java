package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.cosmetic.Entrances;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.arcaneguilds.magic.cosmetic.SpellStyles.Feat;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Grand entrances: earned, worn next to the other parts of a style, and harmless. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class EntranceTests {
    @GameTest(template = "empty", batch = "entrances", timeoutTicks = 60)
    public static void anEntranceIsEarnedWornAndHarmsNobody(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Entrances.of(p) == null, "Nobody starts with one");
        h.assertFalse(Wardrobe.equip(p, "style_entrance_hatchling"), "Locked");
        SpellStyles.did(p, Feat.HATCHED);
        SpellStyles.did(p, Feat.REMATCHES);
        h.assertTrue(Wardrobe.equip(p, "style_entrance_hatchling") && Wardrobe.equip(p, "style_trail_snow"), "Earned");
        h.assertTrue("style_entrance_hatchling".equals(Entrances.of(p)), "Worn next to a trail");
        var told = Wardrobe.Look.fromTag(Wardrobe.look(p).toTag()).style();
        h.assertTrue(told.trail().equals("style_trail_snow") && told.entrance().equals("style_entrance_hatchling"), "Others are told both parts");
        var by = MagicTrainingTests.survivalPlayer(h);
        float health = by.getHealth();
        var at = by.position();
        EdolasSpawn.arrived(p);
        h.runAfterDelay(20, () -> {
            h.assertTrue(by.getHealth() == health && by.position().distanceToSqr(at) < 4, "Only a show");
            p.setInvisible(true);
            h.assertTrue(Entrances.of(p) == null, "Nobody gives away a mage who can't be seen");
            h.succeed();
        });
    }
}
