package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Step 2.16 (playtest, Dec 10): a rookie Homing Shot only follows its target halfway, so a sidestep
 * dodges it; a rookie Direct Line slows its caster for a moment after it lands.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step216Tests {
    private static ServerPlayer mage(GameTestHelper h, School s) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
        p.setNoGravity(true);
        PlayerStore.INSTANCE.magic(p).bind(s, 0);
        ModNetwork.claim(p);
        return p;
    }

    private static Creeper target(GameTestHelper h, int x, int z) {
        var t = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(x, 2, z));
        t.setNoGravity(true);
        h.getLevel().setBlockAndUpdate(t.blockPosition().below(), Blocks.STONE.defaultBlockState());
        return t;
    }

    /** Puts the move's focus item in hand (Guns needs a gun focus to cast). */
    private static void equip(ServerPlayer p, MoveDef m) {
        if (m.focusPaths().isEmpty() || m.inventoryFocus()) return;
        var item = ModRegistry.FOCI.get(m.focusPaths().getFirst()).get();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            var stack = p.getInventory().getItem(i);
            if (stack.is(item)) {
                int slot = p.getInventory().selected;
                var old = p.getInventory().getItem(slot);
                p.getInventory().setItem(slot, stack);
                p.getInventory().setItem(i, old);
                return;
            }
        }
    }

    @GameTest(template = "empty", batch = "step216", timeoutTicks = 100)
    public static void rookieHomingShotCanBeSidestepped(GameTestHelper h) {
        MoveDef m = MagicKits.def("arcaneguilds:homing_shot");
        var p = mage(h, School.GUNS_MAGIC);
        com.arcaneguilds.magic.SpellPlaytest.equipFocus(p, m);
        var foe = target(h, 1, 6);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, foe.getBoundingBox().getCenter());
        float hp = foe.getHealth();
        Casting.input(p, "start1");
        // The shot is in the air; the foe steps three blocks aside.
        h.runAfterDelay(m.windupTicks() + 2, () -> foe.teleportTo(foe.getX() + 3, foe.getY(), foe.getZ()));
        h.runAfterDelay(m.windupTicks() + 16, () -> {
            h.assertTrue(foe.getHealth() == hp, "A rookie Homing Shot misses a foe that sidesteps (hp "
                    + foe.getHealth() + " of " + hp + ")");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step216", timeoutTicks = 100)
    public static void rookieDirectLineSlowsItsCaster(GameTestHelper h) {
        MoveDef m = MagicKits.def("arcaneguilds:direct_line");
        var p = mage(h, School.TELEPORT);
        var foe = target(h, 1, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, foe.getBoundingBox().getCenter());
        float hp = foe.getHealth();
        Casting.input(p, "start1");
        h.runAfterDelay(m.windupTicks() + 4, () -> {
            h.assertTrue(foe.getHealth() < hp, "Direct Line still hits");
            h.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "A rookie Direct Line slows its caster");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).readyAt(m)
                    >= h.getLevel().getGameTime() + 20, "and waits its 2.5 s rookie cooldown");
            Casting.clear(p);
            h.succeed();
        });
    }
}
