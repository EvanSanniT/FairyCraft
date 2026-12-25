package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.XpCurve;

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

/** Step 2.11: full forms arrive with a shockwave, Beast Soul grows the mage, and running dry exhausts. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step211Tests {
    static final String BEAST_FULL = "arcaneguilds:beast_soul_full", RAMPAGE = "arcaneguilds:beast_soul_rampage";

    private static ServerPlayer mage(GameTestHelper h, School s, int level, int prestige) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 2))));
        p.setNoGravity(true);
        var d = PlayerStore.INSTANCE.magic(p);
        d.bind(s, 0);
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        return p;
    }

    @GameTest(template = "empty", batch = "step211", timeoutTicks = 80)
    public static void theEntranceShockwavePushesEnemiesBack(GameTestHelper h) {
        var p = mage(h, School.BEAST, 20, 1);
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 2));
        var far = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 7));
        h.runAfterDelay(2, () -> {
            int pushed = Casting.entrance(p, MagicKits.def(BEAST_FULL));
            h.assertTrue(pushed == 1, "Only the zombie in reach is pushed, got " + pushed);
            Vec3 away = zombie.position().subtract(p.position());
            h.assertTrue(zombie.getDeltaMovement().x * away.x + zombie.getDeltaMovement().z * away.z > 0,
                    "Pushed away from the mage");
            h.assertTrue(far.getDeltaMovement().horizontalDistanceSqr() < 1e-6, "The far zombie stays put");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step211", timeoutTicks = 120)
    public static void beastSoulGrowsTheMageAndRunningDryExhausts(GameTestHelper h) {
        var p = mage(h, School.BEAST, 20, 1);
        var d = PlayerStore.INSTANCE.magic(p);
        Casting.input(p, "exit"); // V
        h.runAfterDelay(MagicKits.def(BEAST_FULL).windupTicks() + 2, () -> {
            h.assertTrue(Casting.inForm(p, BEAST_FULL), "V took Beast Soul");
            h.assertTrue(Math.abs(p.getAttributeValue(Attributes.SCALE) - 1.2) < 1e-6,
                    "Beast Soul makes the mage a fifth bigger, got " + p.getAttributeValue(Attributes.SCALE));
            h.assertTrue(Casting.slotDef(p, d, 1).id().equals(RAMPAGE), "Rampage leads the form's bar");
            d.drain(d.mana() - 0.1f, p.server.overworld().getGameTime());
            h.runAfterDelay(5, () -> {
                h.assertFalse(Casting.hasForm(p), "Out of Mana: the form fades");
                h.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "And the mage is exhausted");
                h.assertTrue(Math.abs(p.getAttributeValue(Attributes.SCALE) - 1.0) < 1e-6, "Back to normal size");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step213", timeoutTicks = 120)
    public static void ironHideHardensBeastSoul(GameTestHelper h) {
        // Step 3.12b: slot 4 in Beast Soul is Iron Hide: 5 iron plates circle for 3 s, each blocking one hit.
        var p = mage(h, School.BEAST, 63, 1);
        var d = PlayerStore.INSTANCE.magic(p);
        Casting.input(p, "exit"); // V
        h.runAfterDelay(MagicKits.def(BEAST_FULL).windupTicks() + 2, () -> {
            h.assertTrue(Casting.slotDef(p, d, 4).id().equals("arcaneguilds:beast_soul_iron_hide"), "Iron Hide in slot 4");
            h.runAfterDelay(com.arcaneguilds.magic.MagicData.CAST_GAP, () -> Casting.input(p, "start4"));
            h.runAfterDelay(com.arcaneguilds.magic.MagicData.CAST_GAP
                    + MagicKits.def("arcaneguilds:beast_soul_iron_hide").windupTicks() + 4, () -> {
                h.assertTrue(Casting.auraPlates(p) == 5, "5 plates raised, got " + Casting.auraPlates(p));
                var src = p.damageSources().magic();
                for (int i = 5; i >= 1; i--) {
                    float blocked = Casting.punch(p, src, 8f);
                    h.assertTrue(blocked == 0f, "Hit " + (6 - i) + " is blocked");
                    h.assertTrue(Casting.auraPlates(p) == i - 1, "Plates drop to " + (i - 1));
                }
                h.assertTrue(Casting.punch(p, src, 8f) > 0f, "6th hit passes through once all 5 plates break");
                Casting.clear(p);
                h.succeed();
            });
        });
    }

    /** Evan (Dec 24): each soul's body can do what the creature could, and lets go of it with the form. */
    @GameTest(template = "empty", batch = "step211", timeoutTicks = 120)
    public static void theBeastSoulsBodyIsHeavyAndItsBlowsPush(GameTestHelper h) {
        var p = mage(h, School.BEAST, 20, 1);
        double steady = p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        Casting.input(p, "exit"); // V
        h.runAfterDelay(MagicKits.def(BEAST_FULL).windupTicks() + 2, () -> {
            h.assertTrue(Casting.inForm(p, BEAST_FULL), "V took Beast Soul");
            h.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) > steady + .3, "The Beast stands firm");
            var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 2));
            Casting.punch(zombie, p.damageSources().playerAttack(p), 1f);
            h.assertTrue(zombie.getDeltaMovement().horizontalDistance() > .2, "A blow sends the zombie back");
            Casting.input(p, "exit");
            h.assertTrue(Math.abs(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) - steady) < 1e-6,
                    "Gone with the form");
            h.succeed();
        });
    }
}
