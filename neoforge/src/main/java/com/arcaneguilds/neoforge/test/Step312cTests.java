package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.Exceeds;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.Wings;
import com.arcaneguilds.magic.cosmetic.ExceedLooks;
import com.arcaneguilds.magic.progress.XpCurve;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Step 3.12c GameTests: Exceed flight, climb, gentle landing, mana depletion, cast block, prestige lock & taps. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step312cTests {
    private static ServerPlayer mage(GameTestHelper h, School school, BlockPos pos, int level, int prestige,
                                     boolean gravity) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(pos)));
        p.setNoGravity(!gravity);
        p.setOnGround(gravity);
        var d = PlayerStore.INSTANCE.magic(p);
        if (school.lostMagic) d.rebind(school);
        else d.bind(school, 0);
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
        d.recomputeAutoStats(MagicKits.stats());
        d.regen(d.maxMana());
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        return p;
    }

    private static <T extends net.minecraft.world.entity.LivingEntity> T tank(T e, float hp) {
        var attr = e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (attr != null) attr.setBaseValue(hp);
        e.setHealth(hp);
        return e;
    }

    @GameTest(template = "empty", batch = "step312c", skyAccess = true, timeoutTicks = 120)
    public static void prestigeTwoFireSlayerSummonsExceedLiftsAndClimbs(GameTestHelper h) {
        var p = mage(h, School.FIRE_DRAGON_SLAYER, new BlockPos(2, 2, 2), 20, TravelModes.UNLOCK_PRESTIGE, true);
        double groundY = p.getY();

        Casting.input(p, "travel");
        h.assertTrue(Exceeds.isCarrying(p), "Prestige II Fire Slayer is carried by Happy after B");
        h.assertTrue(Wings.active(p), "Wings are active while carried by Exceed");
        h.assertTrue(p.isFallFlying(), "Exceed lifts into real Aera fall-flying pose");
        h.assertTrue(p.getY() > groundY + 0.3, "Exceed lifts Slayer off ground (y=" + p.getY() + ")");

        double liftY = p.getY();
        h.assertTrue(Exceeds.climb(p), "Carried Slayer can climb in flight");
        h.assertTrue(p.getY() > liftY, "Climbing moves Slayer higher in flight");
        h.assertTrue(Exceeds.rushing(p) == 0 && Exceeds.cruise(1, 0) > 0.56 && Exceeds.cruise(100, 5) < Exceeds.RUSH_SPEED, "Faster than a High Speed run, and a rush is faster still");
        Casting.input(p, "exceed_rush");
        h.assertTrue(Exceeds.rushing(p) > 0 && Exceeds.rushCooldown(p) > Exceeds.RUSH_TICKS, "The rush key makes the Exceed rush");
        Casting.clear(p);
        h.succeed();
    }

    /** Evan (Dec 25): a Dragon Slayer names and dresses their Exceed; nobody else has one. */
    @GameTest(template = "empty", batch = "step312c")
    public static void aSlayerDressesTheirExceed(GameTestHelper h) {
        var p = mage(h, School.FIRE_DRAGON_SLAYER, new BlockPos(2, 2, 2), 20, 2, true);
        var fire = Exceeds.forSchool(School.FIRE_DRAGON_SLAYER.id);
        h.assertTrue(ExceedLooks.set(p, "name=Momo") && ExceedLooks.set(p, "tint_coat=5") && ExceedLooks.set(p, "hat=straw"), "Picks are kept");
        h.assertFalse(ExceedLooks.set(p, "hat=halo"), "A halo waits for Prestige V");
        h.assertTrue(ExceedLooks.set(p, "tint_marking=4") && ExceedLooks.of(p, fire).pattern().equals("stripes"), "A pattern colour shows at once, on a plain coat too");
        h.assertTrue(ExceedLooks.set(p, "outfit=bunny") && ExceedLooks.of(p, fire).outfit().equals("bunny"), "It has a bunny suit");
        h.assertTrue("Momo".equals(ExceedLooks.name(p, fire)), "It answers to its new name");

        var d = PlayerStore.INSTANCE.magic(p);
        d.rebind(School.SKY_DRAGON_SLAYER);
        d.setProgress(20, XpCurve.xpForLevel(20, 2, MagicKits.progression()), 2);
        h.assertTrue("Carla".equals(ExceedLooks.name(p, Exceeds.forSchool(d.schoolId()))), "Another Exceed has its own look");
        h.assertTrue(ExceedLooks.of(p, fire).hat().equals("straw"), "The first one keeps its hat");

        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), "staff names exceed " + p.getScoreboardName() + " block");
        h.assertTrue("Happy".equals(ExceedLooks.name(p, fire)) && ExceedLooks.of(p, fire).hat().equals("straw"), "Staff take only the name");
        h.assertFalse(ExceedLooks.set(p, "name=Again"), "A blocked player gives no names");

        var ice = mage(h, School.ICE_MAKE, new BlockPos(3, 2, 3), 20, 5, true);
        h.assertFalse(ExceedLooks.set(ice, "hat=straw"), "Only Dragon Slayers have an Exceed");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step312c", skyAccess = true, timeoutTicks = 160)
    public static void pressingBAgainLandsGentlyWithNoFallDamage(GameTestHelper h) {
        var p = mage(h, School.FIRE_DRAGON_SLAYER, new BlockPos(2, 10, 2), 20, TravelModes.UNLOCK_PRESTIGE, true);
        p.setOnGround(false);
        float hpBefore = p.getHealth();

        Casting.input(p, "travel");
        h.assertTrue(Exceeds.isCarrying(p), "Happy starts carrying");
        Casting.input(p, "travel");
        h.assertFalse(Exceeds.isCarrying(p), "Pressing B again ends carry");
        h.assertFalse(p.isFallFlying(), "Stops fall flying cleanly on dismiss");
        h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "Gentle descent slow fall applied in midair");

        h.runAfterDelay(65, () -> {
            h.assertTrue(p.getHealth() >= hpBefore, "Landing after B dismissal deals zero fall damage");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step312c", skyAccess = true, timeoutTicks = 200)
    public static void exceedLandingCoversTheFloatingTimeoutOnlyDuringDescent(GameTestHelper h) {
        var p = mage(h, School.FIRE_DRAGON_SLAYER, new BlockPos(2, 10, 2), 20, TravelModes.UNLOCK_PRESTIGE, false);
        p.setOnGround(false);
        Casting.input(p, "travel");
        Casting.input(p, "travel");
        h.assertTrue(Exceeds.landing(p), "Dismissal starts a server-authorized landing");
        h.assertFalse(p.getAbilities().mayfly, "No flight permission granted");
        h.runAfterDelay(85, () -> {
            h.assertTrue(Exceeds.landing(p), "Descent still protected past vanilla's 80-tick check");
            p.removeEffect(MobEffects.SLOW_FALLING);
            h.assertFalse(Exceeds.landing(p), "Removing Slow Falling ends protection immediately");
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOW_FALLING, 200));
            p.setOnGround(true);
            h.assertFalse(Exceeds.landing(p), "Touching ground ends protection");
            Exceeds.tick(p);
            p.setOnGround(false);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOW_FALLING, 200));
            h.assertFalse(Exceeds.landing(p), "An unrelated potion does not grant protection");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step312c", skyAccess = true, timeoutTicks = 160)
    public static void runningOutOfManaLandsExceedSafely(GameTestHelper h) {
        var p = mage(h, School.FIRE_DRAGON_SLAYER, new BlockPos(2, 10, 2), 20, TravelModes.UNLOCK_PRESTIGE, true);
        p.setOnGround(false);
        float hpBefore = p.getHealth();
        var d = Casting.state(p);

        Casting.input(p, "travel");
        h.assertTrue(Exceeds.isCarrying(p), "Happy starts carrying");
        // Drain remaining mana right down to just above empty so the next ticks exhaust it cleanly.
        d.spend(Math.max(0f, d.mana() - 0.1f), p.server.overworld().getGameTime());

        h.runAfterDelay(5, () -> {
            h.assertFalse(Exceeds.isCarrying(p), "Running out of Mana ends Exceed carry");
            h.assertFalse(p.isFallFlying(), "Stops fall flying cleanly when out of Mana");
            h.runAfterDelay(60, () -> {
                h.assertTrue(p.getHealth() >= hpBefore, "Landing after Mana depletion deals zero fall damage");
                Casting.clear(p);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step312c", skyAccess = true, timeoutTicks = 120)
    public static void spellsCastWhileCarriedAndTheTapIsOnB(GameTestHelper h) {
        // Evan's pick (Dec 16): R still casts spells while carried; the Exceed's tap effect is on B (client sends
        // "exceed_tap"), H ("travel") lands. Dodges stay blocked in the air.
        var p = mage(h, School.FIRE_DRAGON_SLAYER, new BlockPos(2, 3, 2), 20, TravelModes.UNLOCK_PRESTIGE, false);
        var mob = tank(h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 3, 6)), 500f);
        mob.setNoGravity(true);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getEyePosition());
        float hpCaster = p.getHealth();

        Casting.input(p, "travel");
        h.assertTrue(Exceeds.isCarrying(p), "Carried by Happy");
        var d = Casting.state(p);
        // Phase 4 Part 6: Iron Fist now lunges, so a standing spell (Roar) checks casting while carried.
        var ironFist = MagicKits.def("arcaneguilds:fire_dragons_roar");
        long cdBefore = d.readyAt(ironFist);

        Casting.castPoolForTest(p, ironFist);
        h.runAfterDelay(ironFist.windupTicks() + 6, () -> {
            h.assertTrue(d.readyAt(ironFist) != cdBefore, "A spell casts while carried");
            h.assertTrue(Exceeds.isCarrying(p), "Casting doesn't drop you");

            Vec3 velBefore = p.getDeltaMovement();
            Casting.input(p, "exceed_tap");
            h.assertTrue(p.getDeltaMovement().horizontalDistanceSqr() > velBefore.horizontalDistanceSqr() + 0.05,
                    "Happy's Max Speed (B) boosts flight forward");
            h.assertTrue(p.getHealth() >= hpCaster, "Caster unhurt by Exceed tap");

            Casting.input(p, "travel");
            h.assertFalse(Exceeds.isCarrying(p), "H lands");

            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step312c", skyAccess = true, timeoutTicks = 80)
    public static void prestigeOneSlayerCannotSummonAndNonSlayerKeepsTravelMode(GameTestHelper h) {
        var slayer = mage(h, School.FIRE_DRAGON_SLAYER, new BlockPos(1, 2, 2), 20, 1, true);
        Casting.input(slayer, "travel");
        h.assertFalse(Exceeds.isCarrying(slayer), "Prestige I Slayer cannot summon Exceed");
        h.assertFalse(slayer.isFallFlying(), "Prestige I Slayer stays on ground");

        var runner = mage(h, School.HIGH_SPEED, new BlockPos(4, 2, 2), 20, TravelModes.UNLOCK_PRESTIGE, true);
        Casting.input(runner, "travel");
        h.assertFalse(Exceeds.isCarrying(runner), "Non-Slayer does not get an Exceed");
        h.assertTrue(TravelModes.activeMode(runner) != null, "Non-Slayer B still triggers their TravelModes movement form");

        Casting.clear(slayer);
        Casting.clear(runner);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step312c", skyAccess = true, timeoutTicks = 120)
    public static void allSevenExceedTapsLeaveCasterUnhurt(GameTestHelper h) {
        var slayers = List.of(
                School.FIRE_DRAGON_SLAYER,
                School.SKY_DRAGON_SLAYER,
                School.IRON_DRAGON_SLAYER,
                School.WHITE_DRAGON_SLAYER,
                School.SHADOW_DRAGON_SLAYER,
                School.LIGHTNING_DRAGON_SLAYER,
                School.POISON_DRAGON_SLAYER);
        var creeper = tank(h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 4, 5)), 500f);
        creeper.setNoGravity(true);

        for (int i = 0; i < slayers.size(); i++) {
            var p = mage(h, slayers.get(i), new BlockPos(2, 4, 2), 30, TravelModes.UNLOCK_PRESTIGE, false);
            p.lookAt(EntityAnchorArgument.Anchor.EYES, creeper.getEyePosition());
            float hpBefore = p.getHealth();
            Casting.input(p, "travel");
            h.assertTrue(Exceeds.isCarrying(p), slayers.get(i).id + " carries");
            Casting.input(p, "exceed_tap");
            h.assertTrue(p.getHealth() >= hpBefore, slayers.get(i).id + " Exceed tap never hurts caster");
            Casting.clear(p);
        }
        h.succeed();
    }
}
