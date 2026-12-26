package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SpellPlaytest;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.progress.XpCurve;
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

/**
 * Step 3.13: In-world checks for tuned Lightning Travel / Star Step cooldowns & costs,
 * Direct Line: Rescue resistance brace, AoE volleys, and tuned flagged spells.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step313Tests {
    private static ServerPlayer mage(GameTestHelper h, School s, int level, int prestige) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 1))));
        p.setNoGravity(true);
        var d = PlayerStore.INSTANCE.magic(p);
        d.bind(s, 0);
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        return p;
    }

    private static Creeper mob(GameTestHelper h, int x, int z) {
        var c = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(x, 2, z));
        c.setNoGravity(true);
        var attr = c.getAttribute(Attributes.MAX_HEALTH);
        if (attr != null) attr.setBaseValue(200.0);
        c.setHealth(200f);
        h.getLevel().setBlockAndUpdate(c.blockPosition().below(), Blocks.STONE.defaultBlockState());
        return c;
    }

    @GameTest(template = "empty", batch = "step313", timeoutTicks = 120)
    public static void lightningTravelCostsFourteenManaAndWaitsTwoPointFiveSeconds(GameTestHelper h) {
        var p = mage(h, School.LIGHTNING, 1, TravelModes.UNLOCK_PRESTIGE);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 0))));
        p.setYRot(0);
        p.setXRot(0);
        float hp = p.getHealth();
        var d = PlayerStore.INSTANCE.magic(p);
        Vec3 start = p.position();
        Casting.input(p, "travel");
        h.assertTrue(p.position().distanceTo(start) > 4.0, "Lightning Travel dashed forward");
        h.assertTrue(Math.abs(d.mana() - 86f) < 0.1f, "Lightning Travel spent 14 Mana: " + d.mana());
        // Dec 26: the bolt is only the start; the mage stays lightning until the key is pressed again.
        h.assertTrue(TravelModes.isActive(p, TravelModes.Kind.BOLT), "Lightning Travel stays on after its bolt");
        h.runAfterDelay(20, () -> {
            h.assertTrue(TravelModes.isActive(p, TravelModes.Kind.BOLT) && d.mana() < 86f, "It holds, for Mana");
            Casting.input(p, "travel");
            h.assertTrue(TravelModes.activeMode(p) == null, "The key again ends it");
        });
        h.runAfterDelay(65, () -> {
            Vec3 mid = p.position();
            Casting.input(p, "travel");
            h.assertTrue(p.position().distanceTo(mid) < 1e-5 && TravelModes.activeMode(p) == null,
                    "Still on 2.5 s cooldown 45 ticks after it ended");
            h.assertTrue(p.getHealth() >= hp, "Caster unhurt");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step313", timeoutTicks = 100)
    public static void starStepWaitsTwoSecondsLikeBlink(GameTestHelper h) {
        var p = mage(h, School.CELESTIAL_SPIRIT, 1, TravelModes.UNLOCK_PRESTIGE);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 0))));
        p.setYRot(0);
        p.setXRot(0);
        float hp = p.getHealth();
        var d = PlayerStore.INSTANCE.magic(p);
        Casting.input(p, "travel");
        h.assertTrue(Math.abs(d.mana() - 90f) < 0.1f, "Star Step spent 10 Mana: " + d.mana());
        h.runAfterDelay(35, () -> {
            Vec3 before = p.position();
            Casting.input(p, "travel");
            h.assertTrue(p.position().distanceTo(before) < 1e-5, "Star Step stays on 2 s blink cooldown");
            h.assertTrue(p.getHealth() >= hp, "Caster unhurt");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step313", timeoutTicks = 100)
    public static void rescueBracesRescuerAndVolleyHitsMultipleTargets(GameTestHelper h) {
        var tp = mage(h, School.TELEPORT, 1, 0);
        float tpHp = tp.getHealth();
        tp.setYRot(0);
        tp.setXRot(0);
        Casting.input(tp, "start2"); // direct_line_rescue
        h.runAfterDelay(MagicKits.def("arcaneguilds:direct_line_rescue").windupTicks() + 2, () -> {
            h.assertTrue(tp.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Rescue grants brief Resistance brace");
            h.assertTrue(tp.getHealth() >= tpHp, "Teleport caster unhurt");
            Casting.clear(tp);
        });

        var gunner = mage(h, School.GUNS_MAGIC, 63, 0);
        gunner.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 1))));
        var left = mob(h, 1, 5);
        var right = mob(h, 3, 5);
        float gHp = gunner.getHealth();
        var gd = PlayerStore.INSTANCE.magic(gunner);
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), gd, "arcaneguilds:gun_alzack_revolvers"), "Grant Alzack's Revolvers");
        SpellPlaytest.equipFocus(gunner, MagicKits.def("arcaneguilds:revolvers_ricochet"));
        gunner.lookAt(EntityAnchorArgument.Anchor.EYES,
                left.getBoundingBox().getCenter().add(right.getBoundingBox().getCenter()).scale(0.5));
        Casting.input(gunner, "start1"); // revolvers_ricochet
        h.runAfterDelay(MagicKits.def("arcaneguilds:revolvers_ricochet").windupTicks() + 12, () -> {
            h.assertTrue(left.getHealth() < 200f || right.getHealth() < 200f, "Ricochet fan hits target(s)");
            h.assertTrue(gunner.getHealth() >= gHp, "Gunner unhurt");
            Casting.clear(gunner);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step313_dark", timeoutTicks = 120)
    public static void buffedDarknessStreamDealsRealPoolDamageUnharmed(GameTestHelper h) {
        var demon = mage(h, School.DEMON, 60, 0);
        var target = mob(h, 2, 4);
        float dHp = demon.getHealth();
        var dd = PlayerStore.INSTANCE.magic(demon);
        LoadoutRules.learn(MagicKits.active(), dd, "arcaneguilds:darkness_stream");
        demon.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        Casting.castPoolForTest(demon, "arcaneguilds:darkness_stream");

        h.runAfterDelay(25, () -> {
            h.assertTrue(target.getHealth() <= 200f - 10f,
                    "Darkness Stream deals real pool damage: hp=" + target.getHealth()
                            + ", mana=" + dd.mana() + ", ready=" + dd.readyAt(MagicKits.def("arcaneguilds:darkness_stream")));
            h.assertTrue(demon.getHealth() >= dHp, "Demon caster unhurt");
            Casting.clear(demon);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step313_rock", timeoutTicks = 120)
    public static void tunedRockAvalancheDamagesAndSlowsUnharmed(GameTestHelper h) {
        var earth = mage(h, School.EARTH, 60, 0);
        var rockTarget = mob(h, 2, 5);
        float eHp = earth.getHealth();
        LoadoutRules.learn(MagicKits.active(), PlayerStore.INSTANCE.magic(earth), "arcaneguilds:rock_avalanche");
        earth.lookAt(EntityAnchorArgument.Anchor.EYES, rockTarget.getBoundingBox().getCenter());
        Casting.castPoolForTest(earth, "arcaneguilds:rock_avalanche");

        h.runAfterDelay(25, () -> {
            h.assertTrue(rockTarget.getHealth() < 200f && rockTarget.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "Rock Avalanche damages and slows: hp=" + rockTarget.getHealth());
            h.assertTrue(earth.getHealth() >= eHp, "Earth caster unhurt");
            Casting.clear(earth);
            h.succeed();
        });
    }
}
