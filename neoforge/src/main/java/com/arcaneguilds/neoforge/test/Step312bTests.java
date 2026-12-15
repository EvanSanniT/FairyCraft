package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.FormSlots;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.MovementSpells;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.XpCurve;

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

/** Step 3.12b GameTests: movement spells, Iron Hide plates, Darkness & Astral Body forms, Beast Soul exit fix. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step312bTests {
    private static ServerPlayer mage(GameTestHelper h, School school, BlockPos pos, int level, int prestige) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(pos)));
        p.setNoGravity(true);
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

    @GameTest(template = "empty", batch = "step312b", timeoutTicks = 120)
    public static void dodgeMovesPlayerAndShotPassesThroughDuringWindow(GameTestHelper h) {
        var shooter = mage(h, School.CARD_MAGIC, new BlockPos(2, 2, 1), 20, 0);
        var dodger = mage(h, School.FIRE, new BlockPos(2, 2, 5), 1, 0);
        shooter.lookAt(EntityAnchorArgument.Anchor.EYES, dodger.getEyePosition());
        dodger.setYRot(0f); // faces +Z, away from shooter

        float shooterHp = shooter.getHealth();
        float dodgerHp = dodger.getHealth();
        Vec3 start = dodger.position();

        // Shooter casts Wind Edge (or slot 1 projectile if any) or let's use Ice-Make / Water / Guns projectile in flight!
        // Card Magic slot 1? Use Spark Shot (Guns) or spawn a direct spell shot aimed straight through dodger.
        Casting.castPoolForTest(shooter, "arcaneguilds:spark_shot");
        // As soon as the shot enters flight, dodger presses Dodge: moves forward along +Z and gains 6-tick pass-through.
        h.runAfterDelay(5, () -> {
            Casting.input(dodger, "dodge1");
            h.assertTrue(dodger.position().distanceTo(start) > 1.5,
                    "Dodge moved the mage (dist=" + dodger.position().distanceTo(start) + ")");
            h.assertTrue(Casting.isPhasingShots(dodger), "Pass-through window active right after dodge");
            h.runAfterDelay(12, () -> {
                h.assertFalse(Casting.isPhasingShots(dodger), "Pass-through window expires after ~6 ticks");
                h.assertTrue(dodger.getHealth() >= dodgerHp, "Shot missed/passed through without hurting dodger");
                h.assertTrue(shooter.getHealth() >= shooterHp, "Shooter unhurt");
                Casting.clear(shooter);
                Casting.clear(dodger);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step312b", timeoutTicks = 120)
    public static void rankCDodgeLockedBelowCAndUnlocksAtC(GameTestHelper h) {
        var low = mage(h, School.FIRE, new BlockPos(1, 2, 2), 49, 0);
        var high = mage(h, School.FIRE, new BlockPos(3, 2, 1), 50, 0);
        var lowData = PlayerStore.INSTANCE.magic(low);
        var highData = PlayerStore.INSTANCE.magic(high);
        var fireRankC = MovementSpells.forSchool(MagicKits.active(), School.FIRE.id).get(1);

        h.assertFalse(MovementSpells.unlocked(lowData, fireRankC), "Rank C movement spell locked at Lv 49 (Rank D)");
        float lowManaBefore = lowData.mana();
        Vec3 lowStart = low.position();
        Casting.input(low, "dodge2");
        h.assertTrue(Math.abs(lowData.mana() - lowManaBefore) < 1e-4, "Locked Rank C dodge spends no Mana");
        h.assertTrue(low.position().distanceToSqr(lowStart) < 1e-6, "Locked Rank C dodge does not move player");

        h.assertTrue(MovementSpells.unlocked(highData, fireRankC), "Rank C movement spell unlocks at Lv 50 (Rank C)");
        float highHp = high.getHealth();
        float highManaBefore = highData.mana();
        Vec3 highStart = high.position();
        high.lookAt(EntityAnchorArgument.Anchor.EYES, high.getEyePosition().add(0, 0, -10));
        Casting.input(high, "dodge2");
        h.assertTrue(highData.mana() < highManaBefore, "Unlocked Rank C dodge spends Mana");
        h.assertTrue(high.position().distanceTo(highStart) > 2.0,
                "Unlocked Rank C dodge moves the mage, moved " + high.position().distanceTo(highStart));
        h.assertTrue(high.getHealth() >= highHp, "Caster unhurt");
        Casting.clear(low);
        Casting.clear(high);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step312b", timeoutTicks = 140)
    public static void darknessAndAstralBodyDrainManaAndCastOwnFourSpells(GameTestHelper h) {
        var freed = mage(h, School.SCRIPT_MAGIC, new BlockPos(2, 2, 2), 20, 1);
        var jellal = mage(h, School.HEAVENLY_BODY, new BlockPos(6, 2, 2), 20, 1);
        var dummyF = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 5));
        var dummyJ = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 2, 5));
        float freedHp = freed.getHealth(), jellalHp = jellal.getHealth();

        Casting.input(freed, "exit");
        Casting.input(jellal, "exit");
        int delay = Math.max(MagicKits.def("arcaneguilds:dark_ecriture_darkness_full").windupTicks(),
                MagicKits.def("arcaneguilds:astral_body_full").windupTicks()) + 3;
        h.runAfterDelay(delay, () -> {
            h.assertTrue(Casting.inForm(freed, "arcaneguilds:dark_ecriture_darkness_full"), "Freed entered Darkness");
            h.assertTrue(Casting.inForm(jellal, "arcaneguilds:astral_body_full"), "Jellal entered Astral Body");
            var fd = PlayerStore.INSTANCE.magic(freed);
            var jd = PlayerStore.INSTANCE.magic(jellal);
            h.assertTrue(Casting.slotDef(freed, fd, 1).id().equals("arcaneguilds:dark_ecriture_death"), "Darkness slot 1");
            h.assertTrue(Casting.slotDef(freed, fd, 4).id().equals("arcaneguilds:dark_ecriture_doom"), "Darkness slot 4");
            h.assertTrue(Casting.slotDef(jellal, jd, 1).id().equals("arcaneguilds:heavenly_body_jiu_leixing"), "Astral slot 1");
            h.assertTrue(Casting.slotDef(jellal, jd, 4).id().equals("arcaneguilds:heavenly_body_bind_snake"), "Astral slot 4");
            float mF0 = fd.mana(), mJ0 = jd.mana();
            freed.lookAt(EntityAnchorArgument.Anchor.EYES, dummyF.getEyePosition());
            jellal.lookAt(EntityAnchorArgument.Anchor.EYES, dummyJ.getEyePosition());
            Casting.input(freed, "start1");
            Casting.input(jellal, "start1");
            h.runAfterDelay(22, () -> {
                h.assertTrue(fd.mana() < mF0, "Darkness full form drains Mana");
                h.assertTrue(jd.mana() < mJ0, "Astral Body full form drains Mana");
                h.assertTrue(freed.getHealth() >= freedHp && jellal.getHealth() >= jellalHp, "Both casters unhurt");
                Casting.input(freed, "exit");
                Casting.input(jellal, "exit");
                h.assertFalse(Casting.hasForm(freed), "V leaves Darkness");
                h.assertFalse(Casting.hasForm(jellal), "V leaves Astral Body");
                Casting.clear(freed);
                Casting.clear(jellal);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step312b", timeoutTicks = 120)
    public static void leavingBeastSoulClearsLookScaleRoleAndBar(GameTestHelper h) {
        var beast = mage(h, School.BEAST, new BlockPos(2, 2, 2), 20, 1);
        var d = PlayerStore.INSTANCE.magic(beast);
        Casting.input(beast, "exit"); // enter beast_soul_full
        h.runAfterDelay(MagicKits.def("arcaneguilds:beast_soul_full").windupTicks() + 3, () -> {
            h.assertTrue(Casting.inForm(beast, "arcaneguilds:beast_soul_full"), "Entered Beast Soul");
            h.assertTrue(Math.abs(beast.getAttributeValue(Attributes.SCALE) - 1.2) < 1e-6, "Scale grew to 1.2");
            h.assertTrue(Casting.heldForm(beast) != null && Casting.slotDef(beast, d, 1).id().equals("arcaneguilds:beast_soul_rampage"),
                    "Beast Soul full bar active");
            // Leave via V while also ensuring scale, role, heldForm and slots clear cleanly.
            Casting.input(beast, "exit");
            h.assertFalse(Casting.hasForm(beast), "V exited Beast Soul");
            h.assertTrue(Casting.heldForm(beast) == null, "HUD heldForm cleared");
            h.assertTrue(d.formRole == null, "Role override cleared");
            h.assertTrue(Math.abs(beast.getAttributeValue(Attributes.SCALE) - 1.0) < 1e-6, "Scale reset to 1.0");
            h.assertTrue(Casting.slotDef(beast, d, 1).id().equals("arcaneguilds:beast_arm_iron_bull"),
                    "Normal loadout slot 1 restored");
            h.assertTrue(Casting.slotDef(beast, d, 4) == null, "Form-only slot 4 no longer on bar");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step312b", timeoutTicks = 120)
    public static void ironHidePlatesExpireAfterThreeSecondsWhenUnbroken(GameTestHelper h) {
        var beast = mage(h, School.BEAST, new BlockPos(2, 2, 2), 63, 1);
        Casting.input(beast, "exit");
        h.runAfterDelay(MagicKits.def("arcaneguilds:beast_soul_full").windupTicks() + 3, () -> {
            h.runAfterDelay(com.arcaneguilds.magic.MagicData.CAST_GAP, () -> Casting.input(beast, "start4"));
            h.runAfterDelay(com.arcaneguilds.magic.MagicData.CAST_GAP
                    + MagicKits.def("arcaneguilds:beast_soul_iron_hide").windupTicks() + 4, () -> {
                h.assertTrue(Casting.auraPlates(beast) == 5, "Iron Hide raised 5 plates");
                h.assertTrue(Casting.punch(beast, beast.damageSources().magic(), 8f) == 0f, "First hit blocked");
                h.assertTrue(Casting.auraPlates(beast) == 4, "One plate removed");
                h.runAfterDelay(65, () -> {
                    h.assertTrue(Casting.auraPlates(beast) == 0, "Remaining plates expire after 3 s");
                    Casting.clear(beast);
                    h.succeed();
                });
            });
        });
    }
}
