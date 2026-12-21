package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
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
        for (var foe : java.util.List.of(left, right, behind)) foe.setNoGravity(true);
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
}
