package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.boss.BossData;
import com.arcaneguilds.world.edolas.boss.BossRules.Boss;
import com.arcaneguilds.world.edolas.boss.Bosses;
import com.arcaneguilds.world.edolas.boss.FairyHunterBoss;
import com.arcaneguilds.world.edolas.boss.HunterRules;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.wanted.Wanted;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E4.1: the Fairy Hunter: its Legion, its spear's forms, the anti-magic field, and answering the Wanted. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class HunterTests {
    static FairyHunterBoss hunter(GameTestHelper h) {
        var e = Bosses.spawn(h.getLevel(), Boss.FAIRY_HUNTER, h.absolutePos(new BlockPos(2, 1, 2)), 1);
        h.assertTrue(e instanceof FairyHunterBoss, "the Fairy Hunter wakes");
        return (FairyHunterBoss) e;
    }

    @GameTest(template = "empty", batch = "hunter-mount")
    public static void ridesALegionThatCantBeTamedAway(GameTestHelper h) {
        var e = hunter(h);
        e.setNoAi(true);
        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            var l = e.mount();
            h.assertTrue(l != null && l.harnessed(), "it comes riding a harnessed Legion");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EdolasRegistry.REFINED_CORE.get(), 64));
            for (int i = 0; i < 12; i++)
                h.assertTrue(l.mobInteract(p, InteractionHand.MAIN_HAND) == InteractionResult.PASS, "its Legion won't take a core");
            h.assertFalse(l.tamed(), "so it can't be tamed out from under him");
            e.discard();
            h.assertTrue(l.isRemoved(), "the Legion leaves with him");
        } finally {
            BossTests.cleanUp(h, Boss.FAIRY_HUNTER, p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "hunter-breath", timeoutTicks = 200)
    public static void fireThenIceBreathInTheFirstPhase(GameTestHelper h) {
        var server = h.getLevel().getServer();
        Difficulty.normal(server);
        var e = hunter(h);
        e.setNoAi(true);
        var front = BossTests.standing(h, e, 0, 5);
        var behind = BossTests.standing(h, e, 0, -9);
        h.runAfterDelay(BossTests.SPAWN_SAFE, () -> {
            try {
                e.setTarget(front);
                float before = front.getHealth();
                e.mechanic(h.getLevel());
                h.assertTrue(front.isOnFire() && front.getHealth() < before, "the fire form burns whoever it faces");
                h.assertFalse(behind.isOnFire(), "and no one behind it");
                front.clearFire();
                e.mechanic(h.getLevel());
                h.assertTrue(front.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && front.getTicksFrozen() > 0, "then the ice form freezes them");
            } finally {
                e.discard();
                BossTests.cleanUp(h, Boss.FAIRY_HUNTER, front, behind);
                Difficulty.release(server);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "hunter-anti-magic", timeoutTicks = 100)
    public static void antiMagicFormSmothersXBallsNearby(GameTestHelper h) {
        var e = hunter(h);
        var near = BossTests.standing(h, e, 6, 0);
        var far = BossTests.standing(h, e, HunterRules.ANTI_MAGIC_RADIUS + 12, 0);
        h.assertFalse(FairyHunterBoss.suppresses(near), "no field in the first phase");
        e.setHealth(e.getMaxHealth() * 0.5f);  // the second third: anti-magic
        h.runAfterDelay(3, () -> {
            try {
                h.assertTrue(e.phase() == 1, "half health is the anti-magic phase");
                h.assertTrue(FairyHunterBoss.suppresses(near), "X-Balls stop working near it");
                h.assertFalse(FairyHunterBoss.suppresses(far), "but not beyond " + (int) HunterRules.ANTI_MAGIC_RADIUS + " blocks");
                e.discard();
                h.assertFalse(FairyHunterBoss.suppresses(near), "and the field goes with it");
            } finally {
                BossTests.cleanUp(h, Boss.FAIRY_HUNTER, near, far);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "hunter-wanted")
    public static void answersAFourStarBounty(GameTestHelper h) {
        var level = h.getLevel();
        var calm = MagicTrainingTests.survivalPlayer(h);
        var wanted = MagicTrainingTests.survivalPlayer(h);
        FairyHunterBoss e = null;
        try {
            Wanted.setStars(calm, HunterRules.ANSWERS_STARS - 1);
            Wanted.setStars(wanted, HunterRules.ANSWERS_STARS);
            h.assertTrue(Bosses.quarry(java.util.List.of(calm)) == null, "three stars don't call it");
            h.assertTrue(Bosses.quarry(java.util.List.of(calm, wanted)) == wanted, "four stars do");
            e = Bosses.callHunter(level, wanted);
            h.assertTrue(e != null && e.getTarget() == wanted, "it comes after the one with the bounty");
            h.assertTrue(e.distanceTo(wanted) > HunterRules.ARRIVE_DISTANCE - 8, "arriving from a distance");
            h.assertTrue(e.mount() != null, "on its Legion");
        } finally {
            if (e != null) e.discard();
            Wanted.setStars(calm, 0);
            Wanted.setStars(wanted, 0);
            BossTests.cleanUp(h, Boss.FAIRY_HUNTER, calm, wanted);
        }
        h.succeed();
    }
}
