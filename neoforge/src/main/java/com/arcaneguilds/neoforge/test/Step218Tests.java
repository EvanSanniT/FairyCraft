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
        var d = PlayerStore.INSTANCE.magic(p);
        d.bind(s, 0);
        // Movement forms open at Prestige II (Evan, Dec 11).
        d.setProgress(1, 0, TravelModes.UNLOCK_PRESTIGE);
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        lookAlongZ(p);
        return p;
    }

    private static void lookAlongZ(ServerPlayer p) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition().add(0, 0, 10));
    }

    // The "empty" test box is 5 x 4 x 8 blocks inside barriers, so runs and taps along z stop at about 7 blocks.
    @GameTest(template = "empty", batch = "step218", timeoutTicks = 80)
    public static void highSpeedRunsItsPathOverSeveralTicks(GameTestHelper h) {
        var p = mage(h, School.HIGH_SPEED, 2, 0);
        MoveDef rush = MagicKits.def("arcaneguilds:high_speed_rush");
        Vec3 start = p.position();
        Vec3[] last = {start};
        double[] biggestStep = {0};
        boolean[] seenRushing = {false};
        Casting.input(p, "start2");
        h.onEachTick(() -> {
            biggestStep[0] = Math.max(biggestStep[0], p.position().distanceTo(last[0]));
            last[0] = p.position();
            seenRushing[0] |= Casting.rushing(p);
        });
        h.runAfterDelay(rush.windupTicks() + 14, () -> {
            double moved = p.position().distanceTo(start);
            h.assertTrue(moved > 5, "High Speed: Rush ran the lane, moved " + moved);
            h.assertTrue(seenRushing[0] && biggestStep[0] < 2.6,
                    "The run takes several ticks (at most 2.5 blocks a tick), biggest step " + biggestStep[0]);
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

    @GameTest(template = "empty", batch = "step218")
    public static void castingEndsTheMovementFormButNotGiant(GameTestHelper h) {
        // Evan (Dec 11): casting a spell takes you out of your movement form; Giant is Titan's fighting size.
        var runner = mage(h, School.HIGH_SPEED, 1, 0);
        var titan = mage(h, School.TITAN, 3, 0);
        Casting.input(runner, "exit");
        Casting.input(titan, "exit");
        h.assertTrue(TravelModes.isActive(runner, TravelModes.Kind.RUN) && TravelModes.isActive(titan, TravelModes.Kind.GIANT),
                "Both forms are up");
        Casting.input(runner, "start1");
        Casting.input(titan, "start1");
        h.assertTrue(TravelModes.activeMode(runner) == null, "Casting ends High Speed: Run");
        h.assertTrue(TravelModes.isActive(titan, TravelModes.Kind.GIANT), "Casting keeps Giant up");
        Casting.input(titan, "exit");
        Casting.clear(runner);
        Casting.clear(titan);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step218")
    public static void giantIsFasterStrongerAndSteadier(GameTestHelper h) {
        // Evan (Dec 11): a Giant should be a bit faster from Level 1 and stronger, being that big.
        var p = mage(h, School.TITAN, 2, 0);
        double walk = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(TravelModes.giantPower(p) == 1f, "No bonus before the form");
        Casting.input(p, "exit");
        h.assertTrue(TravelModes.isActive(p, TravelModes.Kind.GIANT), "V takes Giant");
        double giant = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(Math.abs(giant - walk * (1 + TravelModes.GIANT_SPEED_START)) < 1e-4,
                "Level 1 Giant is +10% speed: " + walk + " -> " + giant);
        h.assertTrue(Math.abs(TravelModes.giantPower(p) - (1 + TravelModes.GIANT_POWER_START)) < 1e-4,
                "Level 1 Giant hits 10% harder: " + TravelModes.giantPower(p));
        // Titan is a tank, so it keeps the tank's own steadiness (Evan, Dec 11) under the Giant's.
        double tank = com.arcaneguilds.magic.kit.MagicRole.TANK_STEADY;
        h.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= tank + TravelModes.GIANT_STEADY_START - 1e-6,
                "Giant shrugs off knockback");
        Casting.input(p, "exit");
        h.assertTrue(TravelModes.giantPower(p) == 1f
                        && Math.abs(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) - tank) < 1e-6,
                "Letting go ends the bonus");
        Casting.clear(p);
        h.succeed();
    }

    // Evan (Dec 11): in PvP the Giant's stride must shove the player you fight too, not only mobs (magic PvP is on
    // by default; players in your own guild are spared).
    @GameTest(template = "empty", batch = "step218")
    public static void giantStrideShovesAPvpFoe(GameTestHelper h) {
        var p = mage(h, School.TITAN, 2, 1);
        var foe = mage(h, School.FIRE, 2, 2);
        Casting.input(p, "exit");
        h.assertTrue(com.arcaneguilds.magic.Casting.enemy(p, foe), "Another guild's mage is a foe in PvP");
        foe.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        TravelModes.stomp(p);
        h.assertTrue(foe.getDeltaMovement().horizontalDistance() > 0.1, "A stride shoves the foe: " + foe.getDeltaMovement());
        Casting.input(p, "exit");
        Casting.clear(p);
        Casting.clear(foe);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step218")
    public static void giantStrideShovesNearbyEnemies(GameTestHelper h) {
        var p = mage(h, School.TITAN, 2, 1);
        var zombie = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        float hp = zombie.getHealth();
        Casting.input(p, "exit");
        h.assertTrue(TravelModes.isActive(p, TravelModes.Kind.GIANT), "V takes Giant");
        TravelModes.stomp(p);
        h.assertTrue(zombie.getDeltaMovement().horizontalDistance() > 0.1, "A stride shoves the zombie away: "
                + zombie.getDeltaMovement());
        h.assertTrue(zombie.getHealth() == hp, "The shove does no damage");
        Casting.input(p, "exit");
        Casting.clear(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step218", timeoutTicks = 120)
    public static void highSpeedRunFormDoublesSpeedAndDrainsMana(GameTestHelper h) {
        var p = mage(h, School.HIGH_SPEED, 2, 0);
        var d = PlayerStore.INSTANCE.magic(p);
        double walk = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Casting.input(p, "exit");
        h.assertTrue(TravelModes.isActive(p, TravelModes.Kind.RUN), "V takes High Speed: Run");
        double run = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        // Movement forms start low and grow with level (Evan, Dec 10): +30% at Level 1, twice as fast at 100.
        h.assertTrue(Math.abs(run - walk * (1 + TravelModes.RUN_START)) < 1e-4, "Level 1 Run is +30%: " + walk + " -> " + run);
        // Mana drains the whole time the form is up (Evan, Dec 11): walk 0.05 blocks a tick for 40 ticks, then stand.
        boolean[] walking = {true};
        h.onEachTick(() -> {
            if (walking[0]) p.teleportTo(p.getX(), p.getY(), p.getZ() + 0.05);
        });
        float[] standing = {0};
        h.runAfterDelay(40, () -> {
            walking[0] = false;
            h.assertTrue(d.mana() < 100 - 4 - 4, "Run drains Mana each second while moving: " + d.mana());
        });
        // Standing still in the form keeps draining.
        h.runAfterDelay(42, () -> standing[0] = d.mana());
        h.runAfterDelay(60, () -> {
            h.assertTrue(d.mana() < standing[0] - 2, "Standing still in Run still drains: " + standing[0] + " -> " + d.mana());
            Casting.input(p, "exit");
            h.assertTrue(!TravelModes.isActive(p, TravelModes.Kind.RUN), "V again stops running");
            h.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) - walk) < 1e-6, "Speed back to normal");
            Casting.input(p, "exit");
            h.assertTrue(!TravelModes.isActive(p, TravelModes.Kind.RUN), "A short wait before running again");
            com.arcaneguilds.magic.progress.Progression.setLevel(p, 100);
            double walk100 = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
            h.runAfterDelay(TravelModes.MODES.get("arcaneguilds:high_speed").cooldownTicks() + 1, () -> {
                Casting.input(p, "exit");
                double run100 = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
                h.assertTrue(Math.abs(run100 - walk100 * (1 + TravelModes.RUN_FULL)) < 1e-4,
                        "Level 100 Run doubles speed: " + walk100 + " -> " + run100);
                Casting.clear(p);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step218")
    public static void everyNewSchoolUsesItsMovementForm(GameTestHelper h) {
        // Evan (Dec 11): every school gets a movement form; these 13 are new. Held forms come up, taps move the mage.
        School[] schools = {School.EARTH, School.SWORD_MAGIC, School.GUNS_MAGIC, School.CARD_MAGIC,
                School.CELESTIAL_SPIRIT, School.EDOLAS_STAVES, School.GRAVITY_SWORD, School.HEAVENLY_BODY,
                School.SCRIPT_MAGIC, School.SEITH_MAGIC, School.SENSORY_LINK, School.SOLID_SCRIPT, School.BEAST, School.DEMON};
        var mages = new java.util.ArrayList<net.minecraft.server.level.ServerPlayer>();
        for (int i = 0; i < schools.length; i++) {
            var p = mage(h, schools[i], i % 5, 0);
            p.teleportTo(p.getX(), p.getY(), h.absolutePos(new BlockPos(0, 2, 4)).getZ() + 0.5);
            Vec3 start = p.position();
            var m = TravelModes.modeFor(schools[i].id);
            h.assertTrue(m != null, schools[i].id + " has a movement form");
            Casting.input(p, "travel");
            boolean moved = p.position().distanceTo(start) > 0.5 || p.getDeltaMovement().horizontalDistance() > 0.3;
            h.assertTrue(m.kind().held() ? TravelModes.activeMode(p) == m : moved,
                    m.title() + (m.kind().held() ? " comes up" : " moves the mage"));
            h.assertTrue(PlayerStore.INSTANCE.magic(p).mana() < 100f, m.title() + " costs Mana");
            mages.add(p);
        }
        mages.forEach(Casting::clear);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step218", timeoutTicks = 60)
    public static void movementFormsHaveTheirOwnEffects(GameTestHelper h) {
        // Evan (Dec 11): each movement form has its own special effect. Earth Slide gives stone skin.
        var earth = mage(h, School.EARTH, 1, 2);
        Casting.input(earth, "travel");
        h.runAfterDelay(22, () -> {
            h.assertTrue(earth.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE), "Earth Slide gives Resistance");
            Casting.clear(earth);
            h.assertFalse(earth.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE), "and takes it away after");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step218")
    public static void movementFormsWaitForPrestigeTwo(GameTestHelper h) {
        var p = mage(h, School.FIRE, 2, 0);
        PlayerStore.INSTANCE.magic(p).setProgress(1, 0, TravelModes.UNLOCK_PRESTIGE - 1);
        Casting.input(p, "exit");
        h.assertTrue(p.getDeltaMovement().lengthSqr() < 1e-6 && PlayerStore.INSTANCE.magic(p).mana() == 100f,
                "No movement form before Prestige II");
        Casting.clear(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step218")
    public static void fireThrustPushesTheMageForward(GameTestHelper h) {
        // Evan (Dec 11): Fire's movement form is a small thrust: a push through the air, not a teleport.
        var fire = mage(h, School.FIRE, 2, 0);
        fire.teleportTo(fire.getX(), fire.getY(), h.absolutePos(new BlockPos(2, 2, 0)).getZ() + 0.5);
        Vec3 start = fire.position();
        Casting.input(fire, "exit");
        Vec3 v = fire.getDeltaMovement();
        h.assertTrue(fire.position().distanceTo(start) < 1e-6, "Fire Thrust pushes; it never teleports");
        h.assertTrue(v.z > 0.4 && Math.abs(v.x) < 0.05 && v.y > 0.2,
                "Fire Thrust throws the mage forward and a little up, got " + v);
        h.assertTrue(PlayerStore.INSTANCE.magic(fire).mana() == 94f, "A thrust costs 6 Mana");
        h.assertTrue(TravelModes.activeMode(fire) == null, "A thrust is a tap, not a held form");
        fire.setDeltaMovement(Vec3.ZERO);
        Casting.input(fire, "exit");
        h.assertTrue(fire.getDeltaMovement().lengthSqr() < 1e-6, "Fire Thrust has a short cooldown");
        Casting.clear(fire);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step218")
    public static void teleportBlinksAndLightningTravelsAtOnce(GameTestHelper h) {
        // Teleport blinks where you look: straight up from above the test box, so its full 8 blocks fit.
        var tp = mage(h, School.TELEPORT, 1, 0);
        tp.teleportTo(tp.getX(), h.absolutePos(new BlockPos(1, 6, 0)).getY(), tp.getZ());
        tp.lookAt(EntityAnchorArgument.Anchor.EYES, tp.getEyePosition().add(0, 10, 0));
        var tp100 = mage(h, School.TELEPORT, 3, 0);
        com.arcaneguilds.magic.progress.Progression.setLevel(tp100, 100);
        tp100.teleportTo(tp100.getX(), h.absolutePos(new BlockPos(3, 6, 0)).getY(), tp100.getZ());
        tp100.lookAt(EntityAnchorArgument.Anchor.EYES, tp100.getEyePosition().add(0, 10, 0));
        // Lightning travels level along the ground (6 blocks at Level 1 fit inside the 8-long box).
        var bolt = mage(h, School.LIGHTNING, 1, 0);
        bolt.teleportTo(bolt.getX(), bolt.getY(), h.absolutePos(new BlockPos(1, 2, 0)).getZ() + 0.5);
        Vec3 tpStart = tp.position(), tp100Start = tp100.position(), boltStart = bolt.position();
        Casting.input(tp, "exit");
        Casting.input(tp100, "exit");
        Casting.input(bolt, "exit");
        double blink = tp.position().distanceTo(tpStart), blink100 = tp100.position().distanceTo(tp100Start),
                travel = bolt.position().distanceTo(boltStart);
        // Movement forms start low and grow with level (Evan, Dec 10).
        h.assertTrue(Math.abs(blink - 4) < 0.3, "A Level 1 blink goes 4 blocks in one go, moved " + blink);
        h.assertTrue(Math.abs(blink100 - 8) < 0.3, "A Level 100 blink goes 8 blocks, moved " + blink100);
        h.assertTrue(Math.abs(travel - 6) < 0.3 && Math.abs(bolt.getY() - boltStart.y) < 1e-6,
                "Level 1 Lightning travels 6 blocks level and all at once, moved " + travel);
        h.assertTrue(PlayerStore.INSTANCE.magic(tp).mana() == 88f, "A blink costs 12 Mana");
        h.assertTrue(TravelModes.activeMode(tp) == null, "A blink is a tap, not a held form");
        Vec3 again = tp.position();
        Casting.input(tp, "exit");
        h.assertTrue(tp.position().distanceTo(again) < 1e-6, "Blink has a short cooldown");
        Casting.clear(tp);
        Casting.clear(tp100);
        Casting.clear(bolt);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step218")
    public static void iceDevilSlayerSkatesLikeIceMakeFloor(GameTestHelper h) {
        var devil = mage(h, School.ICE_MAKE, 1, 0);
        com.arcaneguilds.magic.LostMagic.switchSchool(PlayerStore.INSTANCE.magic(devil), School.ICE_DEVIL_SLAYER);
        double walk = devil.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Casting.input(devil, "travel");
        double gain = devil.getAttributeValue(Attributes.MOVEMENT_SPEED) / walk - 1;
        h.assertTrue(gain > 0.1 && gain < TravelModes.RUN_START, "Ice Devil Slayer skates like Ice-Make: Floor: " + gain);
        Casting.clear(devil);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step218")
    public static void waterAndIceAreFasterThanRunningButBelowHighSpeed(GameTestHelper h) {
        // Evan (Dec 10): other magics' movement forms beat running but stay well below High Speed and Teleport.
        var ice = mage(h, School.ICE_MAKE, 1, 0);
        var water = mage(h, School.WATER, 3, 0);
        double iceWalk = ice.getAttributeValue(Attributes.MOVEMENT_SPEED), waterWalk = water.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Casting.input(ice, "exit");
        Casting.input(water, "exit");
        double iceGain = ice.getAttributeValue(Attributes.MOVEMENT_SPEED) / iceWalk - 1,
                waterGain = water.getAttributeValue(Attributes.MOVEMENT_SPEED) / waterWalk - 1;
        h.assertTrue(iceGain > 0.1 && iceGain < TravelModes.RUN_START, "Ice-Make: Floor at Level 1: " + iceGain);
        h.assertTrue(waterGain > 0.1 && waterGain < TravelModes.RUN_START && water.hasEffect(MobEffects.DOLPHINS_GRACE),
                "Water Ride at Level 1: " + waterGain);
        for (var m : TravelModes.MODES.values())
            if (m.kind() == TravelModes.Kind.RUN || m.kind() == TravelModes.Kind.SURF)
                h.assertTrue(m.fullDistance() <= TravelModes.RUN_FULL, m.title() + " never beats High Speed: Run");
        Casting.clear(ice);
        Casting.clear(water);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step218")
    public static void windTitanAndAnimalSoulTakeTheirForms(GameTestHelper h) {
        var wind = mage(h, School.WIND, 1, 0);
        var titan = mage(h, School.TITAN, 3, 0);
        var bird = mage(h, School.ANIMAL_SOUL, 5, 0);
        Casting.input(wind, "exit");
        Casting.input(titan, "exit");
        Casting.input(bird, "travel"); // B: V would take the Harpy full form at Prestige II
        h.assertTrue(wind.hasEffect(MobEffects.SLOW_FALLING) && wind.hasEffect(MobEffects.JUMP), "Wind Ride lifts and floats");
        h.assertTrue(wind.getEffect(MobEffects.JUMP).getAmplifier() >= 1,
                "The wind carries you: Jump Boost II from Level 1 (Evan, Dec 11)");
        h.assertTrue(Math.abs(titan.getAttributeValue(Attributes.SCALE) - TravelModes.GIANT_START) < 1e-6,
                "Level 1 Giant grows the Titan mage to 1.5x: " + titan.getAttributeValue(Attributes.SCALE));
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
