package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step33Tests {
    // The shared empty template is only 5×4×8. Set the combat lane above adjacent test structures.
    private static final int COMBAT_Y = 12;
    private static ServerPlayer mage(GameTestHelper h, School school) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, COMBAT_Y, 1))));
        p.setNoGravity(true);
        var data = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(data.bind(School.FIRE, 0), "The mage can pick its initial school");
        LostMagic.switchSchool(data, school);
        Power.syncAttributes(p);
        p.getFoodData().setFoodLevel(17);
        return p;
    }

    private static Creeper foe(GameTestHelper h, int x, int z) {
        var foe = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(x, COMBAT_Y, z));
        // Non-boss monsters take ten times base spell damage. Keep the witness alive for effects.
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        foe.setHealth(foe.getMaxHealth());
        foe.setNoGravity(true);
        return foe;
    }

    private static MoveDef move(GameTestHelper h, String id) {
        var m = MagicKits.catalog().move("arcaneguilds:" + id);
        h.assertTrue(m != null, "The server has " + id);
        return m;
    }

    private static void attack(GameTestHelper h, School school, String id, boolean area,
                               int waitAfterRelease, Consumer<Creeper> extra) {
        var p = mage(h, school);
        var m = move(h, id);
        var first = foe(h, 1, 4);
        var second = foe(h, area ? 2 : 3, area ? (m.range() == 0 ? 3 : 5) : 4);
        var outside = foe(h, 7, 1);
        int[] burnAtImpact = {0};
        if (m.behavior().integer("burn_ticks", 0) > 0) {
            // Keep the timer independent of weather and aim assist's adjusted windup.
            var roof = first.blockPosition().above(4);
            h.getLevel().setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
            h.onEachTick(() -> burnAtImpact[0] = Math.max(burnAtImpact[0], first.getRemainingFireTicks()));
        }
        p.lookAt(EntityAnchorArgument.Anchor.EYES, first.getBoundingBox().getCenter());
        float hp = p.getHealth();
        float targetHp = first.getHealth(), secondHp = second.getHealth(), outsideHp = outside.getHealth();
        long start = p.server.overworld().getGameTime();
        Casting.castPoolForTest(p, m);
        // Dec 15: fireclaw and ironsword failed now and then on CI because a busy server ran the dash a tick or
        // two late; check at the usual time, or as soon after it as the aimed target is hit (up to 20 ticks).
        afterHit(h, () -> first.getHealth() < targetHp, m.windupTicks() + waitAfterRelease, 20, () -> {
            h.assertTrue(first.getHealth() < targetHp, id + " hits the aimed target, HP " + first.getHealth() + ", ready " + PlayerStore.INSTANCE.magic(p).readyAt(m)
                    + ", second HP " + second.getHealth() + ", mage at " + p.position() + " yaw " + p.getYRot() + " pitch " + p.getXRot()
                    + ", target at " + first.position());
            h.assertTrue((second.getHealth() < secondHp) == area, id + " hits only its intended target set");
            h.assertTrue(outside.getHealth() == outsideHp, id + " misses targets outside the cast, HP " + outside.getHealth());
            h.assertTrue(p.getHealth() == hp, id + " does not hurt its caster");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).readyAt(m) >= start + m.cooldownTicks(),
                    id + " applies its cooldown");
            int burn = m.behavior().integer("burn_ticks", 0);
            if (burn > 0) h.assertTrue(burnAtImpact[0] >= burn - 1,
                    id + " ignites for " + burn + " ticks (observed " + burnAtImpact[0] + ")");
            extra.accept(first);
            Casting.clear(p);
            h.succeed();
        });
    }

    /** Runs {@code check} {@code delay} ticks from now, or later once {@code hit} is true, at most {@code grace} later. */
    private static void afterHit(GameTestHelper h, java.util.function.BooleanSupplier hit, int delay, int grace,
                                 Runnable check) {
        h.runAfterDelay(delay, () -> waitHit(h, hit, grace, check));
    }

    private static void waitHit(GameTestHelper h, java.util.function.BooleanSupplier hit, int left, Runnable check) {
        if (hit.getAsBoolean() || left <= 0) check.run();
        else h.runAfterDelay(1, () -> waitHit(h, hit, left - 1, check));
    }

    // Phase 4 Part 6: Iron Fist is a lunging punch now, so it runs with the dashes.
    @GameTest(template = "empty", batch = "step33_dash")
    public static void fireIronFist(GameTestHelper h) {
        attack(h, School.FIRE_DRAGON_SLAYER, "fire_dragons_iron_fist", false, 3, target -> {});
    }

    @GameTest(template = "empty", batch = "step33")
    public static void fireRoar(GameTestHelper h) {
        attack(h, School.FIRE_DRAGON_SLAYER, "fire_dragons_roar", true, 4, target -> {});
    }

    @GameTest(template = "empty", batch = "step33")
    public static void fireWingAttack(GameTestHelper h) {
        attack(h, School.FIRE_DRAGON_SLAYER, "fire_dragons_wing_attack", true, 8, target -> {});
    }

    // Dashes run in their own batch: a neighbouring test's knockback could nudge the mage off its lane.
    @GameTest(template = "empty", batch = "step33_dash")
    public static void fireClaw(GameTestHelper h) {
        attack(h, School.FIRE_DRAGON_SLAYER, "fire_dragons_claw", false, 4, target -> {});
    }

    @GameTest(template = "empty", batch = "step33")
    public static void ironClub(GameTestHelper h) {
        attack(h, School.IRON_DRAGON_SLAYER, "iron_dragons_club", false, 8, target -> {});
    }

    @GameTest(template = "empty", batch = "step33")
    public static void ironScales(GameTestHelper h) {
        var p = mage(h, School.IRON_DRAGON_SLAYER);
        var m = move(h, "iron_dragons_scales");
        var target = foe(h, 1, 4);
        var source = p.damageSources().mobAttack(target);
        float hp = p.getHealth(), targetHp = target.getHealth();
        float baseline = Casting.punch(p, source, 8);
        long start = p.server.overworld().getGameTime();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + 4, () -> {
            float guarded = Casting.punch(p, source, 8);
            h.assertTrue(Math.abs(guarded - baseline * .75) < .001, "Scales reduce damage taken by 25%");
            h.assertTrue(p.getHealth() == hp && target.getHealth() == targetHp, "Scales deal no damage");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).readyAt(m) >= start + m.cooldownTicks(), "Scales apply cooldown");
        });
        h.runAfterDelay(m.windupTicks() + 62, () -> {
            h.assertTrue(Math.abs(Casting.punch(p, source, 8) - baseline) < .001, "Scales expire after 3 s");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step33")
    public static void ironRoar(GameTestHelper h) {
        attack(h, School.IRON_DRAGON_SLAYER, "iron_dragons_roar", true, 4, target -> {});
    }

    // Dashes run in their own batch: a neighbouring test's knockback could nudge the mage off its lane.
    @GameTest(template = "empty", batch = "step33_dash")
    public static void ironSword(GameTestHelper h) {
        attack(h, School.IRON_DRAGON_SLAYER, "iron_dragons_sword", false, 3, target -> {});
    }

    @GameTest(template = "empty", batch = "step33")
    public static void skyClaw(GameTestHelper h) {
        attack(h, School.SKY_DRAGON_SLAYER, "sky_dragons_claw", false, 3,
                target -> h.assertTrue(target.getZ() > h.absolutePos(new BlockPos(1, COMBAT_Y, 4)).getZ() + .5
                        || target.getDeltaMovement().z > 0, "Claw knocks the target away"));
    }

    @GameTest(template = "empty", batch = "step33")
    public static void skyWingAttack(GameTestHelper h) {
        attack(h, School.SKY_DRAGON_SLAYER, "sky_dragons_wing_attack", true, 3,
                target -> h.assertTrue(target.getZ() > h.absolutePos(new BlockPos(1, COMBAT_Y, 4)).getZ() + .5
                        || target.getDeltaMovement().z > 0, "Wing Attack pushes outward"));
    }

    @GameTest(template = "empty", batch = "step33", timeoutTicks = 200)
    public static void troia(GameTestHelper h) {
        var p = mage(h, School.SKY_DRAGON_SLAYER);
        var m = move(h, "troia");
        var target = foe(h, 1, 4);
        var boat = h.spawn(EntityType.BOAT, new BlockPos(1, COMBAT_Y, 1));
        boat.setNoGravity(true);
        p.startRiding(boat, true);
        h.onEachTick(p::doTick);
        float targetHp = target.getHealth();
        h.runAfterDelay(77, () -> {
            h.assertTrue(p.hasEffect(MobEffects.CONFUSION), "Riding triggers motion sickness before Troia");
            p.setHealth(p.getMaxHealth() - 6);
            Casting.castPoolForTest(p, m);
        });
        h.runAfterDelay(77 + m.windupTicks() + 3, () -> {
            h.assertFalse(p.hasEffect(MobEffects.CONFUSION), "Troia clears motion sickness");
            h.assertTrue(Math.abs(p.getHealth() - (p.getMaxHealth() - 2)) < .001, "Troia heals 4 HP");
            h.assertTrue(target.getHealth() == targetHp, "Troia leaves enemies unhurt");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).readyAt(m) > p.server.overworld().getGameTime(),
                    "Troia applies cooldown");
            p.stopRiding();
            boat.discard();
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step33")
    public static void vernier(GameTestHelper h) {
        var p = mage(h, School.SKY_DRAGON_SLAYER);
        var ally = mage(h, School.IRON_DRAGON_SLAYER);
        ally.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3, COMBAT_Y, 4))));
        var enemy = foe(h, 1, 4);
        var score = p.getScoreboard();
        var group = score.addPlayerTeam("vernier_test");
        score.addPlayerToTeam(p.getScoreboardName(), group);
        score.addPlayerToTeam(ally.getScoreboardName(), group);
        var m = move(h, "vernier");
        float hp = p.getHealth(), enemyHp = enemy.getHealth();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + 3, () -> {
            for (var who : java.util.List.of(p, ally)) {
                var speed = who.getEffect(MobEffects.MOVEMENT_SPEED);
                h.assertTrue(speed != null && speed.getAmplifier() == 0 && speed.getDuration() >= 115,
                        "Vernier gives nearby allies and its caster Speed I for 6 s");
            }
            h.assertTrue(p.getHealth() == hp && enemy.getHealth() == enemyHp
                    && !enemy.hasEffect(MobEffects.MOVEMENT_SPEED), "Vernier does not affect enemies or hurt its caster");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).readyAt(m) > p.server.overworld().getGameTime(),
                    "Vernier applies cooldown");
            score.removePlayerTeam(group);
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step33")
    public static void ragingBolt(GameTestHelper h) {
        attack(h, School.LIGHTNING_DRAGON_SLAYER, "raging_bolt", false, 3, target -> {});
    }

    @GameTest(template = "empty", batch = "step33")
    public static void lightningRoar(GameTestHelper h) {
        attack(h, School.LIGHTNING_DRAGON_SLAYER, "lightning_dragons_roar", true, 4,
                target -> h.assertTrue(Casting.isPinned(target), "Lightning Roar stuns a target for 10 ticks"));
    }

    @GameTest(template = "empty", batch = "step33")
    public static void lightningJaw(GameTestHelper h) {
        attack(h, School.LIGHTNING_DRAGON_SLAYER, "lightning_dragons_jaw", false, 3, target -> {});
    }

    // A melee strike like the dashes: its own batch, so a neighbouring test can't knock the mage off its aim.
    @GameTest(template = "empty", batch = "step33_dash")
    public static void breakdownFist(GameTestHelper h) {
        var p = mage(h, School.LIGHTNING_DRAGON_SLAYER);
        var m = move(h, "lightning_dragons_breakdown_fist");
        var armored = foe(h, 1, 4);
        armored.getAttribute(Attributes.ARMOR).setBaseValue(30);
        var outside = foe(h, 6, 2);
        float hp = p.getHealth(), targetHp = armored.getHealth(), outsideHp = outside.getHealth();
        p.lookAt(EntityAnchorArgument.Anchor.EYES, armored.getBoundingBox().getCenter());
        Casting.castPoolForTest(p, m);
        TestWait.until(h, m.windupTicks() + 3, 20, () -> targetHp - armored.getHealth() >= m.damage(), () -> {
            h.assertTrue(targetHp - armored.getHealth() >= m.damage(), "Breakdown Fist pierces 30 armor: took "
                    + (targetHp - armored.getHealth()) + " of " + m.damage() + ", mage at " + p.position() + " yaw " + p.getYRot());
            h.assertTrue(outside.getHealth() == outsideHp && p.getHealth() == hp, "Only the aimed target takes damage");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).readyAt(m) > p.server.overworld().getGameTime(),
                    "Breakdown Fist applies cooldown");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step33")
    public static void opposingRoarsReuseTheStruggle(GameTestHelper h) {
        h.getLevel().getServer().setPvpAllowed(true);
        var a = mage(h, School.FIRE_DRAGON_SLAYER);
        var b = mage(h, School.FIRE_DRAGON_SLAYER);
        b.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, COMBAT_Y, 8))));
        var m = move(h, "fire_dragons_roar");
        var witness = foe(h, 1, 4);
        float hp = witness.getHealth();
        a.lookAt(EntityAnchorArgument.Anchor.EYES, b.getEyePosition());
        b.lookAt(EntityAnchorArgument.Anchor.EYES, a.getEyePosition());
        Casting.castPoolForTest(a, m);
        h.runAfterDelay(5, () -> Casting.castPoolForTest(b, m));
        h.runAfterDelay(m.windupTicks() + 7, () -> {
            h.assertTrue(Casting.inStruggle(a) && Casting.inStruggle(b), "Opposed same-element Roars enter the existing struggle");
            h.assertTrue(witness.getHealth() == hp, "Neither Roar lands before the struggle");
        });
        h.runAfterDelay(m.windupTicks() + 18, () -> {
            h.assertFalse(Casting.inStruggle(a) || Casting.inStruggle(b), "The clash resolves");
            h.assertTrue(witness.getHealth() == hp, "Equal Roars cancel one another");
            Casting.clear(a);
            Casting.clear(b);
            h.succeed();
        });
    }
}
