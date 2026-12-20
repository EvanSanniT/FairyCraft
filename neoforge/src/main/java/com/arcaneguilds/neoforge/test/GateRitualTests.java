package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.world.spirit.GateRitual;
import com.arcaneguilds.world.spirit.GateRitualRules;
import com.arcaneguilds.world.spirit.SpiritWorld;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step S1.7: the gate ritual: a gold key, five still seconds, guests in the circle, and guests leaving with the host. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class GateRitualTests {
    static void giveGoldKey(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        var keys = new java.util.ArrayList<>(d.collection().arsenal());
        if (!keys.contains("arcaneguilds:key_leo")) keys.add("arcaneguilds:key_leo");
        d.setCollection(d.collection().withArsenal(keys));
        GateRitual.ready(p);
    }

    private static ServerPlayer mage(GameTestHelper h, boolean key) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).school = School.CELESTIAL_SPIRIT;
        if (key) giveGoldKey(p);
        return p;
    }

    @GameTest(template = "empty", batch = "gate_ritual_1", timeoutTicks = 300)
    public static void theRitualBringsAGuestWhoFollowsTheHostHome(GameTestHelper h) {
        var host = mage(h, true);
        // New test players join at the world spawn, where every earlier test's players and any night mobs gather;
        // a stray hit there broke the circle ("you were struck"). Stand all three inside this test's own floor.
        var centre = net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new net.minecraft.core.BlockPos(2, 0, 2)));
        host.teleportTo(h.getLevel(), centre.x, centre.y, centre.z, 0, 0);
        var guest = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(guest).bind(School.SWORD_MAGIC, 0);
        guest.teleportTo(h.getLevel(), centre.x + 2, centre.y, centre.z, 0, 0);
        var far = MagicTrainingTests.survivalPlayer(h);
        far.teleportTo(h.getLevel(), centre.x + 6, centre.y, centre.z, 0, 0);
        h.assertTrue(GateRitual.begin(host) == 1, "a Celestial mage with a gold key begins the ritual");
        h.assertTrue(GateRitual.opening(host) && !SpiritWorld.contains(host), "it takes time");
        h.runAfterDelay(GateRitualRules.CHANNEL_TICKS + 6, () -> {
            h.assertTrue(SpiritWorld.contains(host), "the host goes through");
            h.assertTrue(SpiritWorld.contains(guest), "the player in the circle comes too, though not a Celestial mage");
            h.assertTrue(host.getUUID().equals(GateRitual.hostOf(guest)), "as the host's guest");
            h.assertFalse(SpiritWorld.contains(far), "someone outside the circle stays behind");
            SpiritWorld.leave(host);
            h.assertFalse(SpiritWorld.contains(guest), "the guest goes home with the host");
            h.assertTrue(GateRitual.hostOf(guest) == null, "and is a guest no more");
            h.assertTrue(GateRitual.begin(host) == 0, "the gate needs a while before it opens again");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "gate_ritual_2", timeoutTicks = 300)
    public static void steppingOutBreaksTheCircle(GameTestHelper h) {
        var p = mage(h, true);
        h.assertTrue(GateRitual.begin(p) == 1, "the ritual starts");
        h.runAfterDelay(30, () -> p.teleportTo(p.serverLevel(), p.getX() + 3, p.getY(), p.getZ(), 0, 0));
        h.runAfterDelay(GateRitualRules.CHANNEL_TICKS + 10, () -> {
            h.assertFalse(GateRitual.opening(p), "the circle broke");
            h.assertFalse(SpiritWorld.contains(p), "and nobody went through");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "gate_ritual_3", timeoutTicks = 100)
    public static void noGoldKeyNoGate(GameTestHelper h) {
        var p = mage(h, false);
        var d = PlayerStore.INSTANCE.magic(p);
        d.setCollection(d.collection().withArsenal(java.util.List.of("arcaneguilds:key_lyra")));
        h.assertTrue(GateRitual.begin(p) == 0, "a silver key doesn't open the Celestial gate");
        h.assertFalse(GateRitual.opening(p), "no ritual starts");
        h.succeed();
    }
}
