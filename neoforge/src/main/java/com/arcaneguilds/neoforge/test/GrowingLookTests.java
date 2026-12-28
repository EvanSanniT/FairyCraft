package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.cosmetic.GrowingLooks;
import com.arcaneguilds.magic.cosmetic.GrowingLooks.Kind;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Looks that grow: earned by doing, seen by everyone at the right stage, and still one pick on the page. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class GrowingLookTests {
    @GameTest(template = "empty", batch = "growing_looks")
    public static void theCloakGrowsWithEveryBoss(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertFalse(Wardrobe.equip(p, Kind.CLOAK.id), "Nobody starts with it");
        GrowingLooks.beatBoss(p);
        h.assertTrue(Wardrobe.equip(p, Kind.CLOAK.id), "The first boss earns it");
        h.assertTrue(Wardrobe.look(p).cape().equals("cape_battle_cloak_1"), "Others see stage 1, but got " + Wardrobe.look(p).cape());
        for (int i = 1; i < 30; i++) GrowingLooks.beatBoss(p);
        h.assertTrue(Wardrobe.look(p).cape().equals("cape_battle_cloak_3"), "Thirty bosses are stage 3, but got " + Wardrobe.look(p).cape());
        h.assertTrue(Wardrobe.picks(p).cape().equals(Kind.CLOAK.id), "The page still knows the pick");
        var told = new CompoundTag();
        Wardrobe.writeState(p, told);
        h.assertTrue(GrowingLooks.progress(told.getCompound("wardrobe"), Kind.CLOAK) == 30, "The page knows how far");
        Wardrobe.equip(p, Kind.CLOAK.id);
        h.assertTrue(Wardrobe.look(p).cape().isEmpty(), "A second click takes it off");
        h.succeed();
    }
}
