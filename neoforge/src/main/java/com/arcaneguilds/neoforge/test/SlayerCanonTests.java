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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Phase 4 Part 6 (Evan, Dec 21): Slayer moves behave like the show. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class SlayerCanonTests {
    private static final int Y = 12;

    private static ServerPlayer mage(GameTestHelper h, School school) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, Y, 1))));
        p.setNoGravity(true);
        var data = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(data.bind(School.FIRE, 0), "The mage can pick its initial school");
        LostMagic.switchSchool(data, school);
        Power.syncAttributes(p);
        return p;
    }

    private static Creeper foe(GameTestHelper h, int x, int z) {
        var foe = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(x, Y, z));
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

    private static void waitFor(GameTestHelper h, java.util.function.BooleanSupplier ok, int left, Runnable check) {
        if (ok.getAsBoolean() || left <= 0) check.run();
        else h.runAfterDelay(1, () -> waitFor(h, ok, left - 1, check));
    }

    @GameTest(template = "empty", batch = "slayer_canon_dash")
    public static void ironFistLungesAndPunches(GameTestHelper h) {
        var p = mage(h, School.FIRE_DRAGON_SLAYER);
        var m = move(h, "fire_dragons_iron_fist");
        var target = foe(h, 1, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        Vec3 start = p.position();
        float hp = target.getHealth();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + 2, () -> waitFor(h, () -> target.getHealth() < hp, 20, () -> {
            h.assertTrue(target.getHealth() < hp, "Iron Fist lands on a foe 4 blocks ahead");
            double moved = p.position().subtract(start).horizontalDistance();
            h.assertTrue(moved >= 1.5, "Iron Fist lunges the mage forward, moved " + moved);
            Casting.clear(p);
            h.succeed();
        }));
    }

    @GameTest(template = "empty", batch = "slayer_canon")
    public static void wingAttackSweepsWide(GameTestHelper h) {
        var p = mage(h, School.FIRE_DRAGON_SLAYER);
        var m = move(h, "fire_dragons_wing_attack");
        var ahead = foe(h, 1, 5);
        var side = foe(h, 3, 2); // about 60 degrees off the aim line
        p.lookAt(EntityAnchorArgument.Anchor.EYES, ahead.getBoundingBox().getCenter());
        float aheadHp = ahead.getHealth(), sideHp = side.getHealth();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + 2, () -> waitFor(h, () -> side.getHealth() < sideHp, 20, () -> {
            h.assertTrue(ahead.getHealth() < aheadHp, "Wing Attack hits the foe in front");
            h.assertTrue(side.getHealth() < sideHp, "Wing Attack's wide sweep hits a foe 60 degrees to the side");
            Casting.clear(p);
            h.succeed();
        }));
    }

    @GameTest(template = "empty", batch = "slayer_canon", timeoutTicks = 200)
    public static void brilliantFlameBurstsWide(GameTestHelper h) {
        var p = mage(h, School.FIRE_DRAGON_SLAYER);
        var m = move(h, "pool_b_fire_dragons_brilliant_flame");
        var aimed = foe(h, 1, 6);
        var near = foe(h, 4, 6); // 3 blocks from the impact, more than 5 from the mage
        p.lookAt(EntityAnchorArgument.Anchor.EYES, aimed.getBoundingBox().getCenter());
        float aimedHp = aimed.getHealth(), nearHp = near.getHealth();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + 2, () -> waitFor(h, () -> near.getHealth() < nearHp, 40, () -> {
            h.assertTrue(aimed.getHealth() < aimedHp, "Brilliant Flame hits the aimed foe");
            h.assertTrue(near.getHealth() < nearHp, "Brilliant Flame's big blast hits a foe 3 blocks from the impact");
            Casting.clear(p);
            h.succeed();
        }));
    }

    @GameTest(template = "empty", batch = "slayer_canon")
    public static void everyRoarIsABreathCone(GameTestHelper h) {
        for (String id : new String[] {"fire_dragons_roar", "sky_dragons_roar", "shadow_dragons_hollow_roar",
                "item_lightning_dragon_slayer_thundercoil_roar", "item_shadow_dragon_slayer_lightless_roar",
                "item_white_dragon_slayer_full_spectrum_roar"}) {
            var m = move(h, id);
            h.assertTrue(m.shape() == com.arcaneguilds.magic.kit.MoveShape.CONE && m.maxTargets() >= 3,
                    id + " breathes a cone that can hit a crowd, was " + m.shape() + " x" + m.maxTargets());
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "slayer_canon")
    public static void skyRoarHitsAFoeBehindTheFirst(GameTestHelper h) {
        var p = mage(h, School.SKY_DRAGON_SLAYER);
        var m = move(h, "sky_dragons_roar");
        var near = foe(h, 1, 4);
        var far = foe(h, 2, 9);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, near.getBoundingBox().getCenter());
        Vec3 start = p.position();
        float nearHp = near.getHealth(), farHp = far.getHealth();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + 2, () -> waitFor(h, () -> far.getHealth() < farHp, 24, () -> {
            h.assertTrue(near.getHealth() < nearHp, "Sky Dragon's Roar hits the near foe");
            h.assertTrue(far.getHealth() < farHp, "Sky Dragon's Roar reaches a foe 8 blocks away");
            h.assertTrue(p.position().subtract(start).horizontalDistance() < .5, "A Roar is breathed, not a dash");
            Casting.clear(p);
            h.succeed();
        }));
    }
}
