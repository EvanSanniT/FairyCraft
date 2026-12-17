package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.world.spirit.GateRitual;
import com.arcaneguilds.world.spirit.GateRitualRules;
import com.arcaneguilds.world.spirit.SpiritWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step S1.8: the Celestial Gate block: a short ritual at the gate, guests in its circle, and the way home inside. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class CelestialGateTests {
    private static ServerPlayer mage(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).school = School.CELESTIAL_SPIRIT;
        GateRitualTests.giveGoldKey(p);
        return p;
    }

    private static BlockPos gate(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 1, 1), ModRegistry.CELESTIAL_GATE.get());
        return h.absolutePos(new BlockPos(1, 1, 1));
    }

    @GameTest(template = "empty", batch = "celestial_gate_1", timeoutTicks = 300)
    public static void theGateOpensQuicklyAndLeadsHomeFromInside(GameTestHelper h) {
        BlockPos gate = gate(h);
        var host = mage(h);
        var guest = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(guest).bind(School.SWORD_MAGIC, 0);
        var level = h.getLevel();
        host.teleportTo(level, gate.getX() + 2.5, gate.getY(), gate.getZ() + .5, 0, 0);
        guest.teleportTo(level, gate.getX() - 1.5, gate.getY(), gate.getZ() + .5, 0, 0);
        h.assertTrue(GateRitual.useGate(host, gate) == 1, "a Celestial mage with a gold key opens the gate");
        // the mage may move about the circle at a gate (not at a ritual of their own)
        h.runAfterDelay(20, () -> host.teleportTo(level, gate.getX() + .5, gate.getY(), gate.getZ() - 1.5, 0, 0));
        h.runAfterDelay(GateRitualRules.GATE_CHANNEL_TICKS + 6, () -> {
            h.assertTrue(SpiritWorld.contains(host), "the gate opens in three seconds");
            h.assertTrue(SpiritWorld.contains(guest), "and brings the guest in its circle");
            BlockPos plazaGate = SpiritWorld.gateBlock(host.server);
            h.assertTrue(host.serverLevel().getBlockState(plazaGate).is(ModRegistry.CELESTIAL_GATE.get()),
                    "the plaza has its own gate block");
            h.assertTrue(GateRitual.useGate(host, plazaGate) == 1, "using it inside takes you home");
            h.assertFalse(SpiritWorld.contains(host), "the host is home");
            h.assertFalse(SpiritWorld.contains(guest), "and the guest with them");
            h.assertTrue(GateRitual.useGate(host, gate) == 1, "a gate block has no cooldown");
            GateRitual.cancel(host, null);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "celestial_gate_2", timeoutTicks = 100)
    public static void theGateIsSealedToOthers(GameTestHelper h) {
        BlockPos gate = gate(h);
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).bind(School.SWORD_MAGIC, 0);
        h.assertTrue(GateRitual.useGate(p, gate) == 0, "a sword mage can't open it");
        h.assertFalse(GateRitual.opening(p) || SpiritWorld.contains(p), "nothing happens");
        var noKey = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(noKey).school = School.CELESTIAL_SPIRIT;
        h.assertTrue(GateRitual.useGate(noKey, gate) == 0, "nor a Celestial mage without a gold key");
        h.succeed();
    }
}
