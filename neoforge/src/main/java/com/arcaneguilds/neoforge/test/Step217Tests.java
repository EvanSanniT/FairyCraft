package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Step 2.17: school base stats at Level 1 are felt in game. Other gametests run with no base points
 * (see {@link MagicTrainingTests#survivalPlayer}); this one turns them on around its own binds, all on
 * the same server tick, and turns them off again before it returns.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step217Tests {

    @GameTest(template = "empty", batch = "step217")
    public static void schoolBaseStatsAreFeltFromLevelOne(GameTestHelper h) {
        var fast = MagicTrainingTests.survivalPlayer(h);
        var tank = MagicTrainingTests.survivalPlayer(h);
        var fastData = PlayerStore.INSTANCE.magic(fast);
        var tankData = PlayerStore.INSTANCE.magic(tank);
        Stats.overrideBasePointsForTests(-1);
        try {
            fastData.bind(School.HIGH_SPEED, 0);
            tankData.bind(School.EARTH, 0);
            Power.syncAttributes(fast);
            Power.syncAttributes(tank);

            int fastSum = 0;
            for (Stat s : Stat.values()) fastSum += fastData.stat(s);
            int expected = Stats.BASE_POINTS + Stats.ROLE_BASE_POINTS;
            h.assertTrue(fastData.level() == 1 && fastSum == expected,
                    "A new mage starts with " + expected + " base points (school + role), got " + fastSum);

            double fastBonus = Stats.speedBonus(fast);
            var mod = fast.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(Power.MAGE_SPEED_ID);
            // The modifier also carries the speed role's own +10% (step 2.8).
            h.assertTrue(fastBonus >= 0.08 && mod != null
                            && Math.abs(mod.amount() - fastBonus - com.arcaneguilds.magic.kit.MagicRole.SPEED_BONUS) < 1e-6,
                    "A Level 1 High Speed mage runs at least 8% faster from stats, got " + fastBonus + " (modifier " + mod + ")");
            h.assertTrue(fastBonus > 2 * Stats.speedBonus(tank),
                    "High Speed is more than twice as fast as Earth at Level 1");

            h.assertTrue(tank.getMaxHealth() > fast.getMaxHealth() + 10f,
                    "Earth (a tank) starts with clearly more HP: " + tank.getMaxHealth() + " vs " + fast.getMaxHealth());
            h.assertTrue(Stats.defenseReduction(tank) >= 0.08 && Stats.defenseReduction(tank) > Stats.defenseReduction(fast),
                    "Earth starts with felt Defense: " + Stats.defenseReduction(tank));
            h.assertTrue(fastData.mana() <= fastData.maxMana() && fastData.maxMana() > 100f,
                    "Base Ethernano raises max Mana above 100: " + fastData.maxMana());
        } finally {
            Stats.overrideBasePointsForTests(0);
        }
        Casting.clear(fast);
        Casting.clear(tank);
        h.succeed();
    }
}
