package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SpellPlaytest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Part8Tests {
    @GameTest(template = "empty", batch = "part8-mice")
    public static void miceSeekSeparateFoesAndRespectAim(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 24, 1))));
        p.setNoGravity(true);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.ICE_MAKE, 0), "Bind Ice-Make");
        var left = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 24, 6));
        var right = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(3, 24, 6));
        var behind = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 24, -2));
        for (var foe : java.util.List.of(left, right, behind)) {
            foe.setNoGravity(true);
            // Spells hit monsters far harder than their listed damage; a normal creeper dies before it can glow.
            foe.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            foe.setHealth(1000);
        }
        p.lookAt(EntityAnchorArgument.Anchor.EYES, left.getBoundingBox().getCenter().lerp(right.getBoundingBox().getCenter(), .5));
        var move = MagicKits.def("arcaneguilds:pool_p8_ice_make_mouse");
        data.regen(data.maxMana());
        data.clearCooldownsForTest();
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, move);
        h.runAfterDelay(25, () -> {
            h.assertTrue(data.readyAt(move) >= start + move.cooldownTicks(),
                    "The mouse spell went off (ready at " + data.readyAt(move) + ", cast at " + start + ")");
            h.assertTrue(left.hasEffect(MobEffects.GLOWING) && right.hasEffect(MobEffects.GLOWING),
                    "Each mouse marks a separate target (left hp " + left.getHealth() + " glow " + left.hasEffect(MobEffects.GLOWING)
                            + ", right hp " + right.getHealth() + " glow " + right.hasEffect(MobEffects.GLOWING) + ")");
            h.assertTrue(!behind.hasEffect(MobEffects.GLOWING), "No shot behind the caster");
            h.assertTrue(data.readyAt(move) >= start + move.cooldownTicks(), "Mouse pays cooldown");
            Casting.clear(p);
            h.succeed();
        });
    }

    /** Evening Wish waits: nothing at full health, then one heal once the wearer drops below half. */
    @GameTest(template = "empty", batch = "part8-wish")
    public static void eveningWishWaitsForHalfHealth(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.CELESTIAL_SPIRIT, 0), "Bind Celestial Spirit");
        var wish = MagicKits.def("arcaneguilds:pool_p8_celestial_magic_evening_wish");
        com.arcaneguilds.core.network.ModNetwork.claim(p);
        SpellPlaytest.equipFocus(p, wish);
        data.regen(data.maxMana());
        data.clearCooldownsForTest();
        p.getFoodData().setFoodLevel(10);  // no natural healing during the test
        p.setHealth(p.getMaxHealth());
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, wish);
        float low = p.getMaxHealth() * .4f;
        h.runAfterDelay(20, () -> {
            h.assertTrue(data.readyAt(wish) >= start + wish.cooldownTicks(), "The wish was cast");
            p.setHealth(low);
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(p.getHealth() > low + 5, "The wish healed at low health: " + p.getHealth() + " from " + low);
            p.setHealth(low);
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(p.getHealth() < low + 1, "It heals only once: " + p.getHealth());
            Casting.clear(p);
            h.succeed();
        });
    }
}
