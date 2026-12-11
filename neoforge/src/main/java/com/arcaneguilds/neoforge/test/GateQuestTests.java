package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.world.edolas.AnimaGate;
import com.arcaneguilds.world.edolas.EdolasData;
import com.arcaneguilds.world.edolas.GateQuest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E1.6: the Gate questline. One batch per test where rifts (shared server data) are used. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class GateQuestTests {
    @GameTest(template = "empty", batch = "gate-quest-talk", timeoutTicks = 40)
    public static void wandererStartsTheQuest(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var wanderer = GateQuest.spawnWanderer(h.getLevel(), h.absoluteVec(new Vec3(2.5, 2, 2.5)), 0);
        h.assertTrue(wanderer != null && wanderer.isInvulnerable(), "the Wanderer stands and can't be hurt");
        h.assertFalse(PlayerStore.INSTANCE.extra(p).getBoolean(GateQuest.STARTED), "not started yet");
        h.assertTrue(GateQuest.talk(p, wanderer), "talking to the Wanderer is handled");
        h.assertTrue(PlayerStore.INSTANCE.extra(p).getBoolean(GateQuest.STARTED), "talking starts the questline");
        h.assertFalse(GateQuest.talk(p, p), "other entities are not the Wanderer");
        wanderer.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "gate-quest-guardian", timeoutTicks = 120)
    public static void guardianAppearsAndDropsItsFragment(GameTestHelper h) {
        var site = h.absolutePos(new BlockPos(2, 1, 4));
        var data = EdolasData.get(h.getLevel().getServer());
        data.setRift(1, site);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setNoGravity(true);
        p.teleportTo(h.getLevel(), site.getX() + .5, site.getY() + 1, site.getZ() - 3.5, 0, 0);
        PlayerStore.INSTANCE.extra(p).putBoolean(GateQuest.STARTED, true);
        h.assertTrue(GateQuest.needs(p, 1), "the player needs rift 2's fragment");
        h.runAfterDelay(25, () -> {
            var guardian = GateQuest.guardian(h.getLevel(), 1);
            h.assertTrue(guardian != null, "a Rift Guardian appears for a player on the quest");
            h.assertTrue(guardian.getMaxHealth() == (float) GateQuest.GUARDIAN_HEALTH, "with mini-boss health");
            guardian.hurt(guardian.damageSources().playerAttack(p), 1000);
            h.runAfterDelay(2, () -> {
                var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(site).inflate(6),
                        i -> GateQuest.riftOf(i.getItem()) == 1);
                h.assertFalse(drops.isEmpty(), "the guardian drops rift 2's fragment");
                drops.forEach(ItemEntity::discard);
                data.clearRifts();
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "gate-quest-turnin", timeoutTicks = 40)
    public static void threeDifferentFragmentsUnlockTheGate(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.getInventory().add(GateQuest.fragment(0));
        p.getInventory().add(GateQuest.fragment(0));
        p.getInventory().add(GateQuest.fragment(2));
        h.assertFalse(GateQuest.turnIn(p), "two kinds of fragment are not enough");
        h.assertFalse(PlayerStore.INSTANCE.extra(p).getBoolean(AnimaGate.UNLOCKED), "still locked");
        p.getInventory().add(GateQuest.fragment(1));
        h.assertTrue(GateQuest.turnIn(p), "three different fragments are accepted");
        h.assertTrue(PlayerStore.INSTANCE.extra(p).getBoolean(AnimaGate.UNLOCKED), "the Gate is unlocked for good");
        h.assertTrue(GateQuest.held(p).equals(java.util.Set.of(0)), "one of each was used; the spare stays");
        h.assertFalse(GateQuest.needs(p, 1), "an unlocked player no longer needs fragments");
        h.succeed();
    }
}
