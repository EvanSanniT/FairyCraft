package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.ArmourUpgrades;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArmourFamilyTest {
    /** The material a set needs goes by how it looks: furs from beasts, cloth from mages, plate from Phantom Lord. */
    @Test
    void everySetTakesTheMaterialOfItsShape() {
        for (int i = 0; i < ArmourModels.SETS.length; i++) {
            var family = switch (ArmourModels.FAMILIES[ArmourModels.FAMILY_OF[i]]) {
                case "leather" -> ArmourUpgrades.Family.HIDE;
                case "plate" -> ArmourUpgrades.Family.STEEL;
                default -> ArmourUpgrades.Family.THREAD;
            };
            assertEquals(family, ArmourUpgrades.family(ArmourModels.SETS[i]), ArmourModels.SETS[i]);
        }
    }

    @Test
    void theCostClimbsAndNeedsRareMaterialsOnlyFromFiveOn() {
        int basic = 0, core = 0;
        for (int level = 0; level < ArmourUpgrades.MAX; level++) {
            var c = ArmourUpgrades.cost(level, 0);
            assertEquals(level >= ArmourUpgrades.POWER_AT, c.core() > 0);
            assertTrue(c.jewel() > 0 && c.shards() > 0 && ArmourUpgrades.cost(level, 4).jewel() > c.jewel());
            basic += c.basic();
            core += c.core();
        }
        assertEquals(65, basic);
        assertEquals(9, core);
    }
}
