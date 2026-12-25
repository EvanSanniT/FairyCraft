package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step22Tests {
    private static final int SPAWN_SAFE = 62;

    private static ServerPlayer mage(GameTestHelper h, School s, int x, int z) {
        h.getLevel().getServer().setPvpAllowed(true);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, 2, z))));
        p.setNoGravity(true);
        PlayerStore.INSTANCE.magic(p).bind(s, 0);
        ModNetwork.claim(p);
        return p;
    }

    private static void clear(ServerPlayer... players) {
        for (var p : players) Casting.clear(p);
    }

    @GameTest(template = "empty", batch = "step22")
    public static void mageHas100HealthAndResetRevertsTo20(GameTestHelper h) {
        var unbound = MagicTrainingTests.survivalPlayer(h);
        unbound.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
        Power.syncAttributes(unbound);
        h.assertTrue(unbound.getMaxHealth() == 20f, "Unbound player stays at 20 max HP");

        var mage = mage(h, School.FIRE, 3, 1);
        h.assertTrue(mage.getMaxHealth() == 100f && mage.getHealth() == 100f,
                "Bound mage scales to 100 max HP and heals to full on first bind");

        mage.setHealth(72f);
        Power.syncAttributes(mage);
        h.assertTrue(mage.getMaxHealth() == 100f && Math.abs(mage.getHealth() - 72f) < 0.01f,
                "Re-sync (relog/respawn/dim) keeps 100 max HP without free heal");

        PlayerStore.INSTANCE.magic(mage).unbind();
        Power.syncAttributes(mage);
        h.assertTrue(mage.getMaxHealth() == 20f && mage.getHealth() <= 20f,
                "Resetting magic removes mage health modifier and clamps HP <= 20");
        clear(unbound, mage);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step22")
    public static void starterSpellOneShotsZombieAndIronGolem(GameTestHelper h) {
        var caster = mage(h, School.ICE_MAKE, 1, 1);
        LivingEntity zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 5));
        LivingEntity golem = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 2, 5));
        zombie.setNoGravity(true);
        golem.setNoGravity(true);
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, zombie.getBoundingBox().getCenter());
        Casting.input(caster, "start1"); // ice_make_eagle: 12 * 10 = 120 vs non-boss mobs
        h.runAfterDelay(32, () -> {
            h.assertTrue(zombie.isDeadOrDying(), "Ice-Make: Eagle one-shots 20 HP Zombie");
            PlayerStore.INSTANCE.magic(caster).clearCooldownsForTest();
            caster.lookAt(EntityAnchorArgument.Anchor.EYES, golem.getBoundingBox().getCenter());
            Casting.input(caster, "start1");
            h.runAfterDelay(25, () -> {
                h.assertTrue(golem.isDeadOrDying(), "Ice-Make: Eagle one-shots 100 HP Iron Golem");
                clear(caster);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step22", timeoutTicks = 120)
    public static void starterSpellDeals10To14AgainstMagePlayer(GameTestHelper h) {
        var caster = mage(h, School.ICE_MAKE, 1, 1);
        var victim = mage(h, School.FIRE, 1, 5);
        h.runAfterDelay(SPAWN_SAFE, () -> {
            caster.lookAt(EntityAnchorArgument.Anchor.EYES, victim.getBoundingBox().getCenter());
            float hpBefore = victim.getHealth();
            Casting.input(caster, "start1");
            h.runAfterDelay(16, () -> {
                float lost = hpBefore - victim.getHealth();
                h.assertTrue(lost >= 10f && lost <= 14f,
                        "Starter bolt deals 10..14 against mage player; lost=" + lost);
                clear(caster, victim);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step22")
    public static void bossTagReceivesNoMonsterBonus(GameTestHelper h) {
        var caster = mage(h, School.ICE_MAKE, 1, 1);
        var warden = h.spawnWithNoFreeWill(EntityType.WARDEN, new BlockPos(1, 2, 5));
        warden.setNoGravity(true);
        warden.setNoAi(true);
        float hpBefore = warden.getHealth();
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, warden.getBoundingBox().getCenter());
        Casting.input(caster, "start1");
        h.runAfterDelay(16, () -> {
            float lost = hpBefore - warden.getHealth();
            h.assertTrue(lost >= 10f && lost <= 14f,
                    "Boss entity in arcaneguilds:bosses skips 10x monster bonus; lost=" + lost);
            clear(caster);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step22", timeoutTicks = 100)
    public static void mobDamageHalvedForMageOnlyAndFallUnchanged(GameTestHelper h) {
        var mage = mage(h, School.FIRE, 1, 1);
        var unbound = MagicTrainingTests.survivalPlayer(h);
        unbound.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3, 2, 1))));
        Power.syncAttributes(unbound);
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        zombie.setNoGravity(true);
        zombie.setNoAi(true);
        h.runAfterDelay(SPAWN_SAFE, () -> {
            float mobToMage = Casting.punch(mage, mage.damageSources().mobAttack(zombie), 10f);
            float mobToUnbound = Casting.punch(unbound, unbound.damageSources().mobAttack(zombie), 10f);
            float fallToMage = Casting.punch(mage, mage.damageSources().fall(), 10f);
            h.assertTrue(Math.abs(mobToMage - 5f) < 0.05f, "Mob hit on mage halved: " + mobToMage);
            h.assertTrue(Math.abs(mobToUnbound - 10f) < 0.05f, "Mob hit on unbound full: " + mobToUnbound);
            h.assertTrue(Math.abs(fallToMage - 10f) < 0.05f, "Fall damage on mage unhalved: " + fallToMage);
            clear(mage, unbound);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step22", timeoutTicks = 100)
    public static void fistPowerBonusVsPlayersAndMobsButWeaponsStayVanilla(GameTestHelper h) {
        var mage = mage(h, School.FIRE, 1, 1);
        var targetPlayer = mage(h, School.WATER, 2, 1);
        var unbound = MagicTrainingTests.survivalPlayer(h);
        unbound.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3, 2, 1))));
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        zombie.setNoGravity(true);
        zombie.setNoAi(true);
        h.runAfterDelay(SPAWN_SAFE, () -> {
            mage.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            float hpBefore = targetPlayer.getHealth();
            targetPlayer.invulnerableTime = 0;
            targetPlayer.hurt(targetPlayer.damageSources().playerAttack(mage), 1f);
            float hurtVsPlayer = hpBefore - targetPlayer.getHealth();
            float fistVsMob = Casting.punch(zombie, zombie.damageSources().playerAttack(mage), 1f);
            mage.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            float swordVsPlayer = Casting.punch(targetPlayer, targetPlayer.damageSources().playerAttack(mage), 6f);
            unbound.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            float unboundFist = Casting.punch(targetPlayer, targetPlayer.damageSources().playerAttack(unbound), 1f);
            h.assertTrue(Math.abs(hurtVsPlayer - 5f) < 0.05f, "Mage empty-hand hurt deals 5 vs player: " + hurtVsPlayer);
            h.assertTrue(Math.abs(fistVsMob - 20f) < 0.05f, "Mage empty-hand punch deals 20 vs mob: " + fistVsMob);
            h.assertTrue(Math.abs(swordVsPlayer - 6f) < 0.05f, "Weapon keeps vanilla base damage: " + swordVsPlayer);
            h.assertTrue(Math.abs(unboundFist - 1f) < 0.05f, "Unbound player punch stays vanilla: " + unboundFist);
            clear(mage, targetPlayer, unbound);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step22", timeoutTicks = 160)
    public static void twoJumpPressesDoNotFreeAndWindowResetsAfter20Ticks(GameTestHelper h) {
        var waterMage = mage(h, School.WATER, 1, 1);
        var victim = mage(h, School.FIRE, 1, 5);
        h.runAfterDelay(SPAWN_SAFE, () -> {
            waterMage.lookAt(EntityAnchorArgument.Anchor.EYES, victim.getBoundingBox().getCenter());
            Casting.input(waterMage, "start1"); // Water Lock
            h.runAfterDelay(11, () -> {
                h.assertTrue(Casting.isPinned(victim), "Victim is pinned by Water Lock");
                h.assertFalse(Casting.breakFreePress(victim), "1st press does not free");
                h.assertFalse(Casting.breakFreePress(victim), "2nd press does not free");
                h.assertTrue(Casting.isPinned(victim), "Still pinned after 2 presses");
                // Exceed the 20-tick mash window: count resets to 0.
                h.runAfterDelay(22, () -> {
                    h.assertTrue(Casting.isPinned(victim), "Still pinned after mash window expires");
                    h.assertFalse(Casting.breakFreePress(victim), "New window press 1 does not free");
                    h.assertFalse(Casting.breakFreePress(victim), "New window press 2 does not free");
                    h.assertTrue(Casting.breakFreePress(victim), "New window press 3 frees player");
                    h.assertFalse(Casting.isPinned(victim), "Victim freed on 3rd quick mash");
                    clear(waterMage, victim);
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step22", timeoutTicks = 120)
    public static void clashWinIncrementsWinnerClashesWonCounter(GameTestHelper h) {
        var strong = mage(h, School.CARD_MAGIC, 1, 1); // Explosion Cards: 12 dmg
        com.arcaneguilds.magic.SpellPlaytest.equipFocus(strong, com.arcaneguilds.magic.MagicKits.def("arcaneguilds:explosion_cards"));
        var weak = mage(h, School.LIGHTNING, 1, 6);    // Yuri Lightning Magic: 10 dmg
        h.runAfterDelay(SPAWN_SAFE, () -> {
            strong.lookAt(EntityAnchorArgument.Anchor.EYES, weak.getBoundingBox().getCenter());
            weak.lookAt(EntityAnchorArgument.Anchor.EYES, strong.getBoundingBox().getCenter());
            h.assertTrue(PlayerStore.INSTANCE.magic(strong).clashesWon() == 0, "Winner starts with 0 clashesWon");
            Casting.input(strong, "start1");
            Casting.input(weak, "start1");
            h.runAfterDelay(25, () -> {
                int wins = PlayerStore.INSTANCE.magic(strong).clashesWon();
                int losses = PlayerStore.INSTANCE.magic(weak).clashesWon();
                h.assertTrue(wins == 1, "Clash winner clashesWon incremented to 1, got " + wins);
                h.assertTrue(losses == 0, "Clash loser clashesWon stayed 0, got " + losses);
                clear(strong, weak);
                h.succeed();
            });
        });
    }
}
