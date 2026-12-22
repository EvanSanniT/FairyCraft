package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.MobWeight;
import com.arcaneguilds.magic.School;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Phase 4 Part 5 GameTests: combat feel (cast input buffer). */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class CombatFeelTests {
    private CombatFeelTests() {}

    /** A cast pressed in the last 4 ticks before its spell is ready goes off on its own; an earlier press does not. */
    @GameTest(template = "empty", batch = "combat-feel", timeoutTicks = 80)
    public static void castPressedJustBeforeReadyStillGoesOff(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var d = Casting.state(p);
        d.rebind(School.FIRE);
        d.regen(d.maxMana());
        d.clearCooldownsForTest();
        var m = Casting.slotDef(p, d, 1);
        h.assertTrue(m != null, "Fire has a slot 1 spell");
        long now = p.server.overworld().getGameTime();
        d.holdReady(m.id(), now + 3);
        Casting.input(p, "start1");
        h.assertTrue(d.lastCast() == 0, "Nothing is cast while the spell is still cooling down");
        h.runAfterDelay(30, () -> {
            h.assertTrue(d.lastCast() >= now + 3, "The buffered press cast the spell once it was ready: " + d.lastCast());
            Casting.clear(p);
            d.regen(d.maxMana());
            d.clearCooldownsForTest();
            long later = p.server.overworld().getGameTime();
            d.holdReady(m.id(), later + 12);
            Casting.input(p, "start1");
            h.runAfterDelay(30, () -> {
                h.assertTrue(d.lastCast() == 0, "A press 12 ticks early is not remembered");
                Casting.clear(p);
                h.succeed();
            });
        });
    }

    /** Small mobs are thrown further, heavy ones barely move, and a big hit staggers a normal mob. */
    @GameTest(template = "empty", batch = "combat-feel", timeoutTicks = 40)
    public static void mobsReactByWeight(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var chicken = h.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(1, 2, 3));
        var husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 2, 3));
        var golem = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(5, 2, 3));
        h.assertTrue(MobWeight.small(chicken) && !MobWeight.small(husk) && !MobWeight.heavy(husk)
                && MobWeight.heavy(golem), "Chicken is small, husk is normal, iron golem is heavy");
        var big = MagicKits.active().moves().values().stream()
                .filter(m -> m.damage() >= MobWeight.STAGGER_DAMAGE).findFirst().orElse(null);
        h.assertTrue(big != null, "Some spell hits hard enough to stagger");
        golem.setDeltaMovement(1, .5, 1);
        MobWeight.react(p, big, golem);
        h.assertTrue(golem.getDeltaMovement().horizontalDistance() < .5 && golem.getDeltaMovement().y <= .05,
                "A heavy mob keeps little of the push: " + golem.getDeltaMovement());
        h.assertFalse(golem.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Heavy mobs don't stagger");
        double before = chicken.getDeltaMovement().length();
        MobWeight.react(p, big, chicken);
        h.assertTrue(chicken.getDeltaMovement().length() > before + .2, "A small mob is thrown back");
        MobWeight.react(p, big, husk);
        h.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "A big hit staggers a normal mob");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "combat-feel", timeoutTicks = 440)
    public static void questBossSlamHasATellThenHits(GameTestHelper h) {
        var server = h.getLevel().getServer();
        Difficulty.normal(server);  // on Peaceful, mobs can't hurt players at all
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 4))));
        var boss = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        com.arcaneguilds.quest.QuestFoeAi.track(boss, com.arcaneguilds.quest.QuestCatalog.Role.BOSS);
        boss.setTarget(p);
        // A new player can't be hurt until it has ticked 60 times (spawn protection), so wait for real ticks first.
        TestWait.until(h, BossTests.SPAWN_SAFE, 300, () -> p.tickCount > BossTests.SPAWN_SAFE, () -> {
            float hp = p.getHealth();
            com.arcaneguilds.quest.QuestFoeAi.startSpecial(h.getLevel(), boss);
            h.assertTrue(com.arcaneguilds.quest.QuestFoeAi.windingUp(boss), "The boss shows its wind-up first");
            h.runAfterDelay(com.arcaneguilds.quest.QuestFoeAi.SPECIAL_WINDUP - 5, () ->
                    h.assertTrue(p.getHealth() >= hp, "Nothing hits during the wind-up, so the mage can get away"));
            h.runAfterDelay(com.arcaneguilds.quest.QuestFoeAi.SPECIAL_WINDUP + 4, () -> {
                h.assertTrue(p.getHealth() < hp, "The slam hits a mage 3 blocks away");
                h.assertFalse(com.arcaneguilds.quest.QuestFoeAi.windingUp(boss), "The special ends after the slam");
                Difficulty.release(server);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "combat-feel", timeoutTicks = 40)
    public static void questFoeSideStepsMovesItSideways(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);  // the husk shouldn't chase or hit
        p.moveTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 6))));
        var foe = h.spawn(EntityType.PIG, new BlockPos(1, 2, 1));
        double x = foe.getX();
        com.arcaneguilds.quest.QuestFoeAi.sideStep(foe, p);
        h.runAfterDelay(8, () -> {
            h.assertTrue(Math.abs(foe.getX() - x) > .6, "A side-step moves the foe off the line, moved "
                    + Math.abs(foe.getX() - x));
            h.succeed();
        });
    }

    /** Part 10: every sound event the element palettes use is a real sound in this game version. */
    @GameTest(template = "empty", batch = "combat-feel", timeoutTicks = 20)
    public static void elementSoundsAreRealSounds(GameTestHelper h) {
        var missing = new java.util.ArrayList<String>();
        for (String id : com.arcaneguilds.magic.kit.ElementSounds.eventIds())
            if (!net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.containsKey(
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace(id))) missing.add(id);
        h.assertTrue(missing.isEmpty(), "Unknown sound events: " + missing);
        h.succeed();
    }
}
