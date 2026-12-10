package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.Wings;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 2.18: High Speed runs its path and builds momentum, Teleport moves at once, and V takes a movement form. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step218Tests {

    private static ServerPlayer mage(GameTestHelper h, School s, int x, int z) {
        h.getLevel().getServer().setPvpAllowed(true);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, 2, z))));
        p.setNoGravity(true);
        PlayerStore.INSTANCE.magic(p).bind(s, 0);
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        lookAlongZ(p);
        return p;
    }

    private static void lookAlongZ(ServerPlayer p) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition().add(0, 0, 10));
    }

    @GameTest(template = "empty", batch = "step218", timeoutTicks = 80)
    public static void highSpeedRunsItsPathOverSeveralTicks(GameTestHelper h) {
        var p = mage(h, School.HIGH_SPEED, 2, 0);
        MoveDef rush = MagicKits.def("arcaneguilds:high_speed_rush");
        Vec3 start = p.position();
        Casting.input(p, "start2");
        h.runAfterDelay(rush.windupTicks() + 1, () -> {
            double early = p.position().distanceTo(start);
            h.assertTrue(early < 8, "High Speed: Rush must not cover its whole path at once, moved " + early);
        });
        h.runAfterDelay(rush.windupTicks() + 14, () -> {
            double moved = p.position().distanceTo(start);
            h.assertTrue(moved > 10, "High Speed: Rush ran the lane, moved " + moved);
            h.assertTrue(!Casting.rushing(p), "The run is over");
            h.assertTrue(p.getHealth() >= p.getMaxHealth() - .01f, "The run never hurts its caster");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step218", timeoutTicks = 80)
    public static void highSpeedHitsBuildMomentum(GameTestHelper h) {
        var p = mage(h, School.HIGH_SPEED, 2, 0);
        var mob = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 2, 4));
        mob.setNoGravity(true);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        float hp = mob.getHealth();
        MoveDef falcon = MagicKits.def("arcaneguilds:falcon_heavenward");
        Casting.input(p, "start1");
        h.runAfterDelay(falcon.windupTicks() + 8, () -> {
            h.assertTrue(mob.getHealth() < hp, "Falcon Heavenward hit");
            var speed = p.getEffect(MobEffects.MOVEMENT_SPEED);
            h.assertTrue(speed != null && speed.getAmplifier() == 0, "One hit gives Speed I momentum: " + speed);
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step218", timeoutTicks = 120)
    public static void highSpeedRunFormDoublesSpeedAndDrainsMana(GameTestHelper h) {
        var p = mage(h, School.HIGH_SPEED, 2, 0);
        var d = PlayerStore.INSTANCE.magic(p);
        double walk = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Casting.input(p, "exit");
        h.assertTrue(TravelModes.isActive(p, TravelModes.Kind.RUN), "V takes High Speed: Run");
        double run = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(run >= walk * 1.95, "Run doubles speed: " + walk + " -> " + run);
        h.runAfterDelay(40, () -> {
            h.assertTrue(d.mana() < 100 - 4 - 4, "Run drains Mana each second: " + d.mana());
            Casting.input(p, "exit");
            h.assertTrue(!TravelModes.isActive(p, TravelModes.Kind.RUN), "V again stops running");
            h.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) - walk) < 1e-6, "Speed back to normal");
            Casting.input(p, "exit");
            h.assertTrue(!TravelModes.isActive(p, TravelModes.Kind.RUN), "A short wait before running again");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step218")
    public static void teleportBlinksAndLightningTravelsAtOnce(GameTestHelper h) {
        var tp = mage(h, School.TELEPORT, 1, 0);
        var bolt = mage(h, School.LIGHTNING, 3, 0);
        Vec3 tpStart = tp.position(), boltStart = bolt.position();
        Casting.input(tp, "exit");
        Casting.input(bolt, "exit");
        double blink = tp.position().distanceTo(tpStart), travel = bolt.position().distanceTo(boltStart);
        h.assertTrue(Math.abs(blink - 8) < 0.3, "Teleport blinks 8 blocks in one go, moved " + blink);
        h.assertTrue(Math.abs(travel - 14) < 0.3, "Lightning travels 14 blocks in one go, moved " + travel);
        h.assertTrue(PlayerStore.INSTANCE.magic(tp).mana() == 96f, "A blink costs 4 Mana");
        h.assertTrue(TravelModes.activeMode(tp) == null, "A blink is a tap, not a held form");
        Vec3 again = tp.position();
        Casting.input(tp, "exit");
        h.assertTrue(tp.position().distanceTo(again) < 1e-6, "Blink has a short cooldown");
        Casting.clear(tp);
        Casting.clear(bolt);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step218")
    public static void windTitanAndAnimalSoulTakeTheirForms(GameTestHelper h) {
        var wind = mage(h, School.WIND, 1, 0);
        var titan = mage(h, School.TITAN, 3, 0);
        var bird = mage(h, School.ANIMAL_SOUL, 5, 0);
        Casting.input(wind, "exit");
        Casting.input(titan, "exit");
        Casting.input(bird, "exit");
        h.assertTrue(wind.hasEffect(MobEffects.SLOW_FALLING) && wind.hasEffect(MobEffects.JUMP), "Wind Ride lifts and floats");
        h.assertTrue(Math.abs(titan.getAttributeValue(Attributes.SCALE) - TravelModes.GIANT_SCALE) < 1e-6,
                "Giant grows the Titan mage: " + titan.getAttributeValue(Attributes.SCALE));
        h.assertTrue(Wings.active(bird), "Animal Soul: Bird gives working wings");
        Casting.input(titan, "exit");
        h.assertTrue(Math.abs(titan.getAttributeValue(Attributes.SCALE) - 1.0) < 1e-6, "V again shrinks back");
        Casting.clear(wind);
        Casting.clear(titan);
        Casting.clear(bird);
        h.assertTrue(!wind.hasEffect(MobEffects.SLOW_FALLING) && !Wings.active(bird), "Clearing ends the forms");
        h.succeed();
    }
}
