package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.TrialRules.Rank;
import com.arcaneguilds.quest.TrialRules.Trial;
import com.arcaneguilds.quest.Trials;
import com.arcaneguilds.world.edolas.vehicle.EngineTier;
import com.arcaneguilds.world.edolas.vehicle.EngineeringBench;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;
import com.arcaneguilds.world.edolas.vehicle.VehiclePart;
import com.arcaneguilds.world.edolas.vehicle.VehicleRegistry;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Step 4.14: story arcs 12-14, side/crafting chapters, craft task counting, and Mastery Trials. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step414Tests {
    private static void completeBefore(GameTestHelper h, ServerPlayer p, int order) {
        var catalog = QuestCatalog.active();
        for (var c : catalog.story()) {
            if (c.order() < order) Step44Tests.finishChapter(h, p, c.id());
        }
    }

    private static List<Entity> ownedTrialEntities(GameTestHelper h, ServerPlayer owner) {
        var box = new AABB(owner.blockPosition()).inflate(128.0);
        return h.getLevel().getEntitiesOfClass(Entity.class, box,
                e -> Trials.isTrialEntity(e)
                        && PlayerStore.INSTANCE.extra(e).hasUUID(Trials.OWNER_KEY)
                        && owner.getUUID().equals(PlayerStore.INSTANCE.extra(e).getUUID(Trials.OWNER_KEY)));
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc12StartsByTalking(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(54, 0, 3);
        PlayerStore.INSTANCE.setMagic(p, magic);
        completeBefore(h, p, 12);
        Quests.talk(p, "seven_years_caretaker");
        h.assertTrue(Quests.active(p, "x791/seven_years_gone"),
                "Talking to the Seven-Years Caretaker starts x791/seven_years_gone");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc13StartsByTalking(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(94, 0, 3);
        PlayerStore.INSTANCE.setMagic(p, magic);
        completeBefore(h, p, 13);
        Quests.talk(p, "games_herald");
        h.assertTrue(Quests.active(p, "grand_magic_games/the_flower_capital"),
                "Talking to the Games Herald starts grand_magic_games/the_flower_capital");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc14StartsByTalking(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(73, 0, 4);
        PlayerStore.INSTANCE.setMagic(p, magic);
        completeBefore(h, p, 14);
        Quests.talk(p, "forest_saint");
        h.assertTrue(Quests.active(p, "sun_village/the_saints_request"),
                "Talking to the Forest Saint starts sun_village/the_saints_request");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void sideChaptersStartByTalking(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(50, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, magic);
        Quests.talk(p, "magnolia_town_planner");
        h.assertTrue(Quests.active(p, "town_growth/raise_the_rafters"),
                "Town Planner starts town_growth/raise_the_rafters");
        Quests.talk(p, "guild_quartermaster");
        h.assertTrue(Quests.active(p, "guild_growth/banners_on_the_wall"),
                "Guild Quartermaster starts guild_growth/banners_on_the_wall");
        Quests.talk(p, "lacrima_smith");
        h.assertTrue(Quests.active(p, "lacrima_craft/first_spark"),
                "Lacrima Smith starts lacrima_craft/first_spark");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void craftTaskCountsStackAndCompletesOnce(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(20, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, magic);
        h.assertTrue(QuestCatalog.active().errors().isEmpty(),
                "Live quest catalog validates with zero errors (including craft item ids): " + QuestCatalog.active().errors());
        Quests.talk(p, "magnolia_town_planner");
        h.assertTrue(Quests.active(p, "town_growth/raise_the_rafters"), "raise_the_rafters active");
        p.getInventory().add(new ItemStack(Items.OAK_PLANKS, 16));
        Quests.check(p, QuestCatalog.active().quest("town_growth/raise_the_rafters"));
        // Single stack of 4 oak fences completes the craft task (count: 4) in one shot
        Quests.onCraft(p, new ItemStack(Items.OAK_FENCE, 4));
        // Now the talk task is live — talking once finishes the quest
        Quests.talk(p, "magnolia_town_planner");
        h.assertTrue(Quests.done(p, "town_growth/raise_the_rafters"),
                "Crafting 4 oak fences completed the craft task and allowed turn-in");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void engineeringBenchAssemblySucceedsAndCounts(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(100, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, magic);
        // Assemble a Magic Bike at the Engineering Bench
        p.getInventory().add(new ItemStack(VehiclePart.CHASSIS.item(), 1));
        p.getInventory().add(new ItemStack(VehiclePart.WHEEL.item(), VehicleFrame.MAGIC_BIKE.runningGearCount()));
        p.getInventory().add(new ItemStack(VehiclePart.SEAT.item(), VehicleFrame.MAGIC_BIKE.seats.length));
        p.getInventory().add(new ItemStack(VehiclePart.SE_PLUG.item(), 1));
        p.getInventory().add(new ItemStack(VehicleRegistry.engine(EngineTier.SPARK).get(), 1));
        ItemStack bp = new ItemStack(VehicleRegistry.blueprint(VehicleFrame.MAGIC_BIKE).get());
        h.assertTrue(EngineeringBench.assemble(p, bp), "Engineering Bench assembled a Magic Bike");
        h.assertTrue(p.getInventory().countItem(VehicleRegistry.frameItem(VehicleFrame.MAGIC_BIKE).get()) >= 1,
                "Player received the assembled Magic Bike");
        h.succeed();
    }

    /** A mage with no hostile mobs left over from earlier tests near them: a hit from outside ends a trial. */
    private static ServerPlayer trialMage(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        for (var m : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(80),
                m -> m instanceof net.minecraft.world.entity.monster.Enemy && !Trials.isTrialEntity(m))) m.discard();
        return p;
    }

    @GameTest(template = "empty", batch = "trials", timeoutTicks = 120)
    public static void secondTrialBlockedAndLeaveCleansUp(GameTestHelper h) {
        var p = trialMage(h);
        h.assertTrue(Trials.start(p, Trial.MOVING_TARGETS), "First trial starts");
        h.assertFalse(Trials.start(p, Trial.LONG_DASH), "Second trial blocked while first is running");
        h.runAfterDelay(65, () -> {
            h.assertTrue(Trials.currentEntities(p).size() == 20, "Moving Targets spawned 20 targets");
            Trials.leave(p);
            h.assertFalse(Trials.isRunning(p), "Trial stopped on leave");
            h.assertTrue(ownedTrialEntities(h, p).isEmpty(), "Zero tagged entities remain after leave");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "trials", timeoutTicks = 120)
    public static void movingTargetsStartsWinsAndCleansUp(GameTestHelper h) {
        var p = trialMage(h);
        h.assertTrue(Trials.start(p, Trial.MOVING_TARGETS), "Moving Targets starts");
        h.runAfterDelay(65, () -> {
            var targets = Trials.currentEntities(p);
            h.assertTrue(targets.size() == 20, "20 targets spawned, got " + targets.size());
            for (Entity t : targets) {
                t.hurt(h.getLevel().damageSources().playerAttack(p), 5.0f);
            }
            h.assertFalse(Trials.isRunning(p), "Trial ended after hitting all 20 targets");
            h.assertTrue(Trials.bestRank(p, Trial.MOVING_TARGETS) == Rank.PLATINUM,
                    "Instant clear earns Platinum, got " + Trials.bestRank(p, Trial.MOVING_TARGETS));
            h.assertTrue(ownedTrialEntities(h, p).isEmpty(), "Zero tagged entities remain after win");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "trials", timeoutTicks = 160)
    public static void longDashStartsWinsAndCleansUp(GameTestHelper h) {
        var p = trialMage(h);
        h.assertTrue(Trials.start(p, Trial.LONG_DASH), "Long Dash starts");
        h.runAfterDelay(65, () -> {
            h.assertTrue(Trials.currentEntities(p).size() == 42, "The next three rings show, got " + Trials.currentEntities(p).size());
            stepThroughRings(h, p, 0);
        });
    }

    private static void stepThroughRings(GameTestHelper h, ServerPlayer p, int step) {
        if (!Trials.isRunning(p)) {
            h.assertTrue(Trials.bestRank(p, Trial.LONG_DASH) == Rank.PLATINUM,
                    "Fast Long Dash earns Platinum, got " + Trials.bestRank(p, Trial.LONG_DASH));
            h.assertTrue(ownedTrialEntities(h, p).isEmpty(), "Zero tagged entities remain after Long Dash win");
            h.succeed();
            return;
        }
        var next = Trials.nextRing(p);
        if (next == null || step > 20) {
            h.fail("Long Dash did not finish cleanly after stepping through rings");
            return;
        }
        p.moveTo(next.x, next.y - p.getBbHeight() * 0.5, next.z, p.getYRot(), 0);
        h.runAfterDelay(2, () -> stepThroughRings(h, p, step + 1));
    }

    @GameTest(template = "empty", batch = "trials", timeoutTicks = 120)
    public static void againstTheClockStartsWinsAndCleansUp(GameTestHelper h) {
        var p = trialMage(h);
        h.assertTrue(Trials.start(p, Trial.AGAINST_THE_CLOCK), "Against the Clock starts");
        h.runAfterDelay(65, () -> {
            var targets = Trials.currentEntities(p);
            h.assertTrue(targets.size() == 1, "1 target spawned, got " + targets.size());
            LivingEntity target = (LivingEntity) targets.get(0);
            target.hurt(h.getLevel().damageSources().playerAttack(p), target.getMaxHealth() + 10.0f);
            h.assertFalse(Trials.isRunning(p), "Trial ended after breaking target");
            h.assertTrue(Trials.bestRank(p, Trial.AGAINST_THE_CLOCK) == Rank.PLATINUM,
                    "Fast break earns Platinum, got " + Trials.bestRank(p, Trial.AGAINST_THE_CLOCK));
            h.assertTrue(ownedTrialEntities(h, p).isEmpty(), "Zero tagged entities remain after win");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "trials", timeoutTicks = 1200)
    public static void comboChainStartsWinsAndCleansUp(GameTestHelper h) {
        var p = trialMage(h);
        p.setInvulnerable(true); // protect from stray mobs left by earlier batches at (0, -60, 0)
        h.assertTrue(Trials.start(p, Trial.COMBO_CHAIN), "Combo Chain starts");
        h.runAfterDelay(65, () -> {
            h.assertTrue(Trials.currentEntities(p).size() == 1, "1 target spawned for Combo Chain");
            Trials.onChainCompleted(p);
            Trials.onChainCompleted(p);
            Trials.onChainCompleted(p);
            h.runAfterDelay(910, () -> {
                p.setInvulnerable(false);
                h.assertFalse(Trials.isRunning(p), "Combo Chain ended after 45 s");
                h.assertTrue(Trials.bestRank(p, Trial.COMBO_CHAIN) == Rank.SILVER,
                        "3 chains earn Silver, got " + Trials.bestRank(p, Trial.COMBO_CHAIN));
                h.assertTrue(ownedTrialEntities(h, p).isEmpty(), "Zero tagged entities remain after Combo Chain");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "trials", timeoutTicks = 1200)
    public static void holdTheLineStartsWinsAndCleansUp(GameTestHelper h) {
        var p = trialMage(h);
        p.setInvulnerable(true); // protect from stray mobs left by earlier batches at (0, -60, 0)
        h.assertTrue(Trials.start(p, Trial.HOLD_THE_LINE), "Hold the Line starts");
        h.runAfterDelay(65, () -> {
            h.assertTrue(!Trials.currentEntities(p).isEmpty(), "Hold the Line spawned wave 1 foes");
            h.runAfterDelay(910, () -> {
                p.setInvulnerable(false);
                h.assertFalse(Trials.isRunning(p), "Hold the Line ended after 45 s");
                h.assertTrue(Trials.bestRank(p, Trial.HOLD_THE_LINE) == Rank.PLATINUM,
                        "Full-HP survival earns Platinum, got " + Trials.bestRank(p, Trial.HOLD_THE_LINE));
                h.assertTrue(ownedTrialEntities(h, p).isEmpty(), "Zero tagged entities remain after Hold the Line");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "trials", timeoutTicks = 120)
    public static void trialDeathInterceptedAndCleansUp(GameTestHelper h) {
        var p = trialMage(h);
        h.assertTrue(Trials.start(p, Trial.HOLD_THE_LINE), "Hold the Line starts");
        h.runAfterDelay(65, () -> {
            var foes = Trials.currentEntities(p);
            h.assertTrue(!foes.isEmpty(), "Foes spawned");
            p.hurt(h.getLevel().damageSources().mobAttack((LivingEntity) foes.get(0)), 1000.0f);
            h.assertTrue(p.isAlive(), "Player survives lethal hit inside trial");
            h.assertTrue(p.getHealth() >= p.getMaxHealth() * 0.5f - 0.1f,
                    "Player left at half health or better, got " + p.getHealth());
            h.assertFalse(Trials.isRunning(p), "Trial ended after lethal hit");
            h.assertTrue(ownedTrialEntities(h, p).isEmpty(), "Zero tagged entities remain after intercepted death");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "trials", timeoutTicks = 120)
    public static void trialLogoutCleansUp(GameTestHelper h) {
        var p = trialMage(h);
        h.assertTrue(Trials.start(p, Trial.MOVING_TARGETS), "Moving Targets starts");
        h.runAfterDelay(65, () -> {
            h.assertTrue(Trials.currentEntities(p).size() == 20, "20 targets spawned");
            PlayerEvent.PLAYER_QUIT.invoker().quit(p);
            h.assertFalse(Trials.isRunning(p), "Trial ended on logout");
            h.assertTrue(ownedTrialEntities(h, p).isEmpty(), "Zero tagged entities remain after logout");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "trials", timeoutTicks = 120)
    public static void trialCrossPlayerHitBlocked(GameTestHelper h) {
        var owner = trialMage(h);
        var other = trialMage(h);
        h.assertTrue(Trials.start(owner, Trial.AGAINST_THE_CLOCK), "Against the Clock starts");
        h.runAfterDelay(65, () -> {
            var targets = Trials.currentEntities(owner);
            h.assertTrue(targets.size() == 1, "1 target spawned");
            LivingEntity target = (LivingEntity) targets.get(0);
            float before = target.getHealth();
            target.hurt(h.getLevel().damageSources().playerAttack(other), 500.0f);
            h.assertTrue(Trials.isRunning(owner), "Other player's hit does not end owner's trial");
            h.assertTrue(target.getHealth() == before, "Other player's hit deals no damage to owner's target");
            Trials.leave(owner);
            h.assertTrue(ownedTrialEntities(h, owner).isEmpty(), "Cleanup succeeded");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "trials", timeoutTicks = 120)
    public static void aTrialIsNoSecondLifeInARealFight(GameTestHelper h) {
        var p = trialMage(h);
        var other = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new net.minecraft.world.phys.Vec3(3, 2, 3));
        h.assertTrue(Trials.start(p, Trial.MOVING_TARGETS), "Moving Targets starts");
        h.runAfterDelay(65, () -> {
            for (Entity t : Trials.currentEntities(p)) {
                h.assertFalse(t.hurt(h.getLevel().damageSources().onFire(), 5), "Fire and sunlight don't use up the targets");
            }
            p.invulnerableTime = 0;
            p.hurt(h.getLevel().damageSources().mobAttack(other), 1);
            h.assertFalse(Trials.isRunning(p), "A hit from outside ends the trial");
            h.assertTrue(ownedTrialEntities(h, p).isEmpty(), "and clears it away");
            h.assertFalse(Trials.start(p, Trial.MOVING_TARGETS), "No new trial in the middle of a fight");
            other.discard();
            h.succeed();
        });
    }
}
