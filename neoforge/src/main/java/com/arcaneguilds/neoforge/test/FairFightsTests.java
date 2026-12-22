package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.SlowBreak;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Phase 4 Part 4 GameTests: Fair fights v3 (hold floors, 1.5 s free window, 3-hit break, cast gap, boss scaling). */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class FairFightsTests {
    private FairFightsTests() {}

    @GameTest(template = "empty", batch = "fair-fights")
    public static void holdCooldownFollowsThreeXAndSixSecondFloor(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var d = Casting.state(p);
        d.rebind(School.WATER);
        var lock = MagicKits.def("arcaneguilds:water_lock");
        h.assertTrue(lock != null, "water_lock exists");
        int enforced = Casting.displayCooldown(d, lock);
        int expectedMin = Math.max(FairFights.HOLD_FLOOR_TICKS, FairFights.holdTicks(lock) * 3);
        h.assertTrue(enforced >= expectedMin,
                "Hold cooldown must meet 6 s floor and 3x hold duration: " + enforced + " < " + expectedMin);

        var finisher = MagicKits.active().moves().values().stream()
                .filter(FairFights::isFinisher).findFirst().orElse(null);
        h.assertTrue(finisher != null, "At least one finisher exists");
        int finCd = Casting.displayCooldown(d, finisher);
        h.assertTrue(finCd >= FairFights.FINISHER_FLOOR_TICKS,
                "Finisher cooldown floor is 10 s (200 ticks): " + finCd);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "fair-fights", timeoutTicks = 120)
    public static void freeWindowBlocksChainedHoldsAndSpiritHolds(GameTestHelper h) {
        var target = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 2));
        var firstHold = MagicKits.def("arcaneguilds:water_lock");
        var secondHold = MagicKits.def("arcaneguilds:rune_trap");
        var spiritHold = MagicKits.def("arcaneguilds:virgo_chain_bind");

        Casting.applyHoldForTest(target, 10, firstHold);
        h.assertTrue(Casting.isPinned(target), "First hold pins target");

        h.runAfterDelay(12, () -> {
            h.assertFalse(Casting.isPinned(target), "First hold expires cleanly");
            h.assertTrue(Casting.holdFree(target), "Target enters 1.5 s free window after hold ends");

            Casting.applyHoldForTest(target, 30, secondHold);
            h.assertFalse(Casting.isPinned(target), "Second distinct hold cannot chain during free window");

            Casting.applyHoldForTest(target, 30, spiritHold);
            h.assertFalse(Casting.isPinned(target), "Spirit hold cannot chain during free window");

            h.runAfterDelay(FairFights.FREE_WINDOW_TICKS + 4, () -> {
                h.assertFalse(Casting.holdFree(target), "Free window ends after 1.5 s");
                Casting.applyHoldForTest(target, 20, secondHold);
                h.assertTrue(Casting.isPinned(target), "Target can be held again after free window expires");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "fair-fights", timeoutTicks = 60)
    public static void aSecondHoldNeverExtendsTheFirst(GameTestHelper h) {
        var target = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 2));
        Casting.applyHoldForTest(target, 10, MagicKits.def("arcaneguilds:water_lock"));
        h.runAfterDelay(5, () -> {
            Casting.applyHoldForTest(target, 40, MagicKits.def("arcaneguilds:rune_trap"));
            h.assertTrue(Casting.isPinned(target), "First hold is still running");
        });
        h.runAfterDelay(13, () -> {
            h.assertFalse(Casting.isPinned(target), "The second hold did not replace or extend the first");
            h.assertTrue(Casting.holdFree(target), "The free window still comes after the first hold");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "fair-fights", timeoutTicks = 100)
    public static void slowsLeavePlayersABreakButNotMonsters(GameTestHelper h) {
        var victim = MagicTrainingTests.survivalPlayer(h);
        var husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 2));
        var slowness = net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN;

        h.assertTrue(SlowBreak.slow(victim, 10, 0, null), "A half-second drag lands");
        h.assertTrue(SlowBreak.slow(victim, 20, 1, null), "and doesn't shield from a real slow");
        h.assertTrue(SlowBreak.slow(husk, 20, 1, null) && SlowBreak.slow(husk, 40, 1, null), "Monsters get no break");
        h.runAfterDelay(10, () -> {
            h.assertFalse(SlowBreak.slow(victim, 60, 1, null), "A second slow can't extend the first");
            h.assertTrue(victim.getEffect(slowness).getDuration() <= 20, "The first slow keeps its own length");
        });
        h.runAfterDelay(30, () -> {
            Casting.applyEffects(victim, "slowness:60:1");
            h.assertFalse(SlowBreak.slow(victim, 10, 0, null), "No slow of any length during the break");
        });
        h.runAfterDelay(20 + FairFights.FREE_WINDOW_TICKS + 2, () -> {
            victim.removeEffect(slowness); // a test player doesn't tick, so its effects never run out by themselves
            h.assertTrue(SlowBreak.slow(victim, 20, 1, null), "Slows work again after the 1.5 s break");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "fair-fights")
    public static void longHoldInPvpBreaksAfterThreeHits(GameTestHelper h) {
        var victim = MagicTrainingTests.survivalPlayer(h);
        var attacker = MagicTrainingTests.survivalPlayer(h);
        victim.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 1, 2))));
        attacker.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3, 1, 2))));
        var hold = MagicKits.def("arcaneguilds:water_lock");

        Casting.applyHoldForTest(victim, 60, hold);
        h.assertTrue(Casting.isPinned(victim), "Long hold (> 2 s) pins player");

        Casting.onHeldHit(victim, attacker.damageSources().playerAttack(attacker));
        h.assertTrue(Casting.isPinned(victim), "Still held after 1 hit");
        Casting.onHeldHit(victim, attacker.damageSources().playerAttack(attacker));
        h.assertTrue(Casting.isPinned(victim), "Still held after 2 hits");
        h.assertTrue(Casting.onHeldHit(victim, attacker.damageSources().playerAttack(attacker)),
                "3rd hit shatters long hold");
        h.assertFalse(Casting.isPinned(victim), "Victim released after 3 hits");
        h.assertTrue(Casting.holdFree(victim), "Broken long hold grants 1.5 s free window");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "fair-fights", timeoutTicks = 100)
    public static void questBossScalesWithPartySizeAndGetsFreeWindow(GameTestHelper h) {
        double[] base = new double[4];
        for (int size = 1; size <= 4; size++) {
            var mob = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1 + size, 1, 2));
            Quests.scale(mob, 1, QuestCatalog.Role.BOSS, size);
            base[size - 1] = mob.getAttribute(Attributes.MAX_HEALTH).getBaseValue();
        }
        double[] mults = FairFights.BOSS_PARTY_HEALTH;
        for (int size = 2; size <= 4; size++) {
            double ratio = base[size - 1] / base[0];
            h.assertTrue(Math.abs(ratio - mults[size - 1]) < 0.01,
                    "Party size " + size + " boss HP ratio=" + ratio + " expected=" + mults[size - 1]);
        }

        var boss = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 4));
        Quests.scale(boss, 1, QuestCatalog.Role.BOSS, 2);
        Casting.applyHoldForTest(boss, 10, MagicKits.def("arcaneguilds:water_lock"));
        h.assertTrue(Casting.isPinned(boss), "Boss initially held");
        h.runAfterDelay(12, () -> {
            h.assertFalse(Casting.isPinned(boss), "Boss hold ends");
            h.assertTrue(Casting.holdFree(boss), "Boss gets 1.5 s free window");
            Casting.applyHoldForTest(boss, 20, MagicKits.def("arcaneguilds:rune_trap"));
            h.assertFalse(Casting.isPinned(boss), "Boss cannot be chain-locked during free window");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "fair-fights")
    public static void sharedCastGapIsEightTicks(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var d = Casting.state(p);
        d.rebind(School.FIRE);
        ModNetwork.claim(p);
        long now = p.server.overworld().getGameTime();
        var m1 = MagicKits.def("arcaneguilds:fire_blast");
        var m2 = MagicKits.def("arcaneguilds:purple_net");
        d.commit(m1.id(), 0, 20, now);
        h.assertFalse(d.canCast(m2, now + FairFights.CAST_GAP_TICKS - 1), "Blocked before 0.4 s shared gap");
        h.assertTrue(d.canCast(m2, now + FairFights.CAST_GAP_TICKS), "Allowed once 0.4 s shared gap passes");
        h.assertTrue(MagicData.CAST_GAP == 8, "MagicData.CAST_GAP matches FairFights (8 ticks)");
        h.succeed();
    }
}
