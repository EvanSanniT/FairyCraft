package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.world.spirit.SpiritRules;
import com.arcaneguilds.world.spirit.SpiritWorld;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step S1.1: the Celestial Spirit World dimension, travel and its place-of-peace rules. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class SpiritWorldTests {
    private static void run(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), cmd);
    }

    private static ServerPlayer celestial(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        // Stand on this test's own floor, not the shared world spawn, where stray hits and shoves cancel warm-ups.
        var floor = net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new net.minecraft.core.BlockPos(2, 0, 2)));
        p.teleportTo(h.getLevel(), floor.x, floor.y, floor.z, 0, 0);
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        PlayerStore.INSTANCE.magic(p).school = School.CELESTIAL_SPIRIT;
        return p;
    }

    @GameTest(template = "empty", batch = "spirit_world", timeoutTicks = 300)
    public static void celestialMageVisitsAndReturns(GameTestHelper h) {
        var p = celestial(h);
        var from = p.position();
        h.assertTrue(p.server.getLevel(SpiritWorld.LEVEL) != null, "the Spirit World level must load; levels: " + p.server.levelKeys());
        h.assertTrue(SpiritWorld.refusal(p) == null, "refusal: " + SpiritWorld.refusal(p));
        GateRitualTests.giveGoldKey(p);
        run(p, "spiritworld enter");
        h.assertFalse(SpiritWorld.contains(p), "S1.7: entering is a ritual now, not instant");
        h.runAfterDelay(com.arcaneguilds.world.spirit.GateRitualRules.CHANNEL_TICKS + 6, () -> visit(h, p, from));
    }

    private static void visit(GameTestHelper h, ServerPlayer p, net.minecraft.world.phys.Vec3 from) {
        h.assertTrue(SpiritWorld.contains(p), "the gate ritual must take a Celestial mage in");
        var level = p.serverLevel();
        h.assertFalse(level.getBlockState(SpiritWorld.ARRIVAL.below()).isAir(), "the Gate Plaza must be laid under the arrival point");
        h.assertTrue(Math.abs(p.getY() - SpiritWorld.ARRIVAL.getY()) < 1, "arrive on top of the plaza");

        float hp = p.getHealth();
        p.hurt(p.damageSources().generic(), 10);
        h.assertTrue(p.getHealth() == hp, "nothing is hurt in the Spirit World");

        h.runAfterDelay(5, () -> {
            run(p, "spiritworld leave");
            h.assertFalse(SpiritWorld.contains(p), "/spiritworld leave must take the player home");
            h.assertTrue(p.position().distanceTo(from) < 1, "home is where the player came from");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "spirit_world", timeoutTicks = 100)
    public static void othersNeedACelestialMage(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(SpiritRules.NOT_CELESTIAL.equals(SpiritWorld.refusal(p)), "a non-Celestial mage is refused");
        run(p, "spiritworld enter");
        h.assertFalse(SpiritWorld.contains(p), "the refusal must stop the trip");
        // Staff can still send anyone (the test source has full permission).
        h.getLevel().getServer().getCommands().performPrefixedCommand(
                h.getLevel().getServer().createCommandSourceStack(), "spiritworld send " + p.getGameProfile().getName());
        h.assertTrue(SpiritWorld.contains(p), "staff can send any player");
        SpiritWorld.leave(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "spirit_world", timeoutTicks = 100)
    public static void closedGatesStopPlayers(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var p = celestial(h);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "spiritworld close");
        try {
            h.assertTrue(SpiritRules.CLOSED.equals(SpiritWorld.refusal(p)), "closed gates refuse players");
        } finally {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "spiritworld open");
        }
        h.assertTrue(SpiritWorld.refusal(p) == null, "open again");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "spirit_world", timeoutTicks = 200)
    public static void fallingPlayersAreCaught(GameTestHelper h) {
        var p = celestial(h);
        SpiritWorld.enter(p);
        p.teleportTo(p.serverLevel(), 300.5, 20, 300.5, 0, 0);
        h.runAfterDelay(25, () -> {
            h.assertTrue(SpiritWorld.contains(p), "still in the Spirit World");
            h.assertTrue(p.getY() > 90 && Math.abs(p.getX()) < 2, "a falling player is set back on the plaza");
            h.assertTrue(p.isAlive(), "and alive");
            SpiritWorld.leave(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "spirit_world", timeoutTicks = 200)
    public static void plazaAndHallArePlaced(GameTestHelper h) {
        var p = celestial(h);
        SpiritWorld.enter(p);
        var level = p.serverLevel();
        var server = p.server;
        h.assertTrue(level.getBlockState(SpiritWorld.ARRIVAL.below()).is(net.minecraft.world.level.block.Blocks.CHISELED_QUARTZ_BLOCK),
                "the arrival point is the plaza's centre stone");
        var altar = SpiritWorld.spot(server, "altar");
        h.assertTrue(level.getBlockState(altar.offset(0, 1, -3)).is(net.minecraft.world.level.block.Blocks.LECTERN),
                "the pact altar's lectern stands in the Hall of the King");
        var door = SpiritWorld.spot(server, "door");
        h.assertTrue(level.getBlockState(door.below()).isSolid(), "the hall door has floor in front of it");
        h.assertTrue(level.getBlockState(new net.minecraft.core.BlockPos(0, 100, -40)).isSolid(), "the bridge spans the gap");
        SpiritWorld.leave(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "spirit_world", timeoutTicks = 100)
    public static void buildsAreProtected(GameTestHelper h) {
        var p = celestial(h);
        SpiritWorld.enter(p);
        var floor = SpiritWorld.ARRIVAL.below().east(3);
        var before = p.serverLevel().getBlockState(floor);
        boolean broke = p.gameMode.destroyBlock(floor);
        h.assertFalse(broke, "a survival player can't break the plaza");
        h.assertTrue(p.serverLevel().getBlockState(floor) == before, "the block is still there");
        SpiritWorld.leave(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "spirit_world", timeoutTicks = 200)
    public static void aSpiritDayPaysTrainingOncePerWeek(GameTestHelper h) {
        var p = celestial(h);
        com.arcaneguilds.magic.progress.Progression.setLevel(p, 5);
        var extra = PlayerStore.INSTANCE.extra(p);
        long week = SpiritRules.week(com.arcaneguilds.world.spirit.SpiritTraining.clock.getAsLong());
        extra.putLong("arcaneguilds.spirit_week", week);
        extra.putLong("arcaneguilds.spirit_ticks", SpiritRules.SPIRIT_DAY_TICKS - 15);
        extra.remove("arcaneguilds.spirit_claimed");
        long xp0 = PlayerStore.INSTANCE.magic(p).xp();
        SpiritWorld.enter(p);
        h.runAfterDelay(30, () -> {
            long xp1 = PlayerStore.INSTANCE.magic(p).xp();
            h.assertTrue(xp1 > xp0, "a finished Spirit Day pays training XP (" + xp0 + " -> " + xp1 + ")");
            h.assertTrue(extra.getLong("arcaneguilds.spirit_claimed") == week, "and marks this week as done");
            extra.putLong("arcaneguilds.spirit_ticks", SpiritRules.SPIRIT_DAY_TICKS * 2);
            h.runAfterDelay(30, () -> {
                h.assertTrue(PlayerStore.INSTANCE.magic(p).xp() == xp1, "only once a week");
                SpiritWorld.leave(p);
                h.succeed();
            });
        });
    }
}
