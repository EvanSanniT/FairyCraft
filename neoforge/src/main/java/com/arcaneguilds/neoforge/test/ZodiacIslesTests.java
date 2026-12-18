package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.world.spirit.SpiritWorld;
import com.arcaneguilds.world.spirit.ZodiacIsles;
import com.arcaneguilds.world.spirit.ZodiacRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step S1.4: the Zodiac Isles: shrine travel, hosts, the three trials, star marks and the stars' catch. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class ZodiacIslesTests {
    private static ServerPlayer visitor(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).school = School.CELESTIAL_SPIRIT;
        SpiritWorld.enter(p);
        return p;
    }

    /** Level and XP in one number, so a level-up still counts as more. */
    private static long progress(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        return d.level() * 1_000_000_000_000L + d.xp();
    }

    private static void standAt(ServerPlayer p, BlockPos at) {
        p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
    }

    private static void done(ServerPlayer p) {
        ZodiacIsles.abandon(p, "test over");
        SpiritWorld.leave(p);
    }

    @GameTest(template = "empty", batch = "zodiac", timeoutTicks = 400)
    public static void shrinesAndRingsCarryYouThereAndBack(GameTestHelper h) {
        var p = visitor(h);
        var server = p.server;
        var shrine = ZodiacIsles.shrine(server, 4);
        h.assertTrue(shrine != null, "the plaza has a shrine for Leo");
        var level = p.serverLevel();
        h.assertFalse(level.getBlockState(shrine.below()).isAir(), "the shrine is built under its spot");
        p.teleportTo(level, shrine.getX() + 1.5, shrine.getY() + .5, shrine.getZ() + .5, 0, 0);
        var arrive = ZodiacIsles.isleSpot(server, 4, "arrive");
        h.runAfterDelay(15, () -> {
            h.assertTrue(p.position().distanceTo(arrive.getBottomCenter()) < 1.5, "the shrine carried the player to the Isle of Leo, at " + p.position());
            h.assertFalse(level.getBlockState(arrive.below()).isAir(), "the isle is built under the arrival point");
        });
        h.runAfterDelay(70, () -> {
            var host = ZodiacIsles.host(4);
            h.assertTrue(host != null, "the Keeper of the Lion appears when someone is near");
            h.assertTrue(host.position().distanceTo(ZodiacIsles.isleSpot(server, 4, "host").getBottomCenter()) < 1.5, "in its pavilion");
            h.assertTrue(host.getCustomName().getString().equals("Keeper of the Lion"), "a descriptive title: " + host.getCustomName().getString());
            h.assertFalse(host.hurt(p.damageSources().playerAttack(p), 50), "hosts can't be hurt");
            standAt(p, ZodiacIsles.isleSpot(server, 4, "return"));
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(Math.hypot(p.getX(), p.getZ()) < 18, "the ring carried the player back to the plaza, at " + p.position());
            h.assertTrue(Math.abs(p.getY() - SpiritWorld.ARRIVAL.getY()) < 1.5, "on the plaza floor");
            done(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "zodiac", timeoutTicks = 300)
    public static void aStarChaseEarnsTheMark(GameTestHelper h) {
        var p = visitor(h);
        var server = p.server;
        long xp = progress(p);
        h.assertTrue(ZodiacRules.kind(0) == ZodiacRules.Kind.CHASE, "Aries sets a chase");
        ZodiacIsles.toIsle(p, 0);
        h.assertTrue(ZodiacIsles.start(p, 0), "the trial starts");
        for (int i = ZodiacRules.MOTES - 1; i >= 0; i--) {          // any order will do
            var m = ZodiacIsles.isleSpot(server, 0, "mote" + i);
            int step = ZodiacRules.MOTES - 1 - i;
            h.runAfterDelay(4 + step * 4, () -> standAt(p, m));
        }
        h.runAfterDelay(4 + ZodiacRules.MOTES * 4 + 4, () -> {
            h.assertTrue(ZodiacIsles.trialSign(p) == -1, "gathering every star ends the trial");
            h.assertTrue(ZodiacIsles.hasMark(p, 0), "and sets the Aries mark: " + ZodiacIsles.marks(p));
            h.assertTrue(progress(p) > xp, "a first mark pays XP");
            for (int i = 0; i < ZodiacRules.MOTES; i++) {
                var m = ZodiacIsles.isleSpot(server, 0, "mote" + i);
                h.assertFalse(p.serverLevel().getBlockState(m.below()).isAir() && i < 4, "ground stars stand on the isle: " + m);
            }
            done(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "zodiac", timeoutTicks = 300)
    public static void aStarPathMustBeFollowedInOrder(GameTestHelper h) {
        var p = visitor(h);
        var server = p.server;
        h.assertTrue(ZodiacRules.kind(2) == ZodiacRules.Kind.PATH, "Gemini sets a path");
        ZodiacIsles.toIsle(p, 2);
        ZodiacIsles.start(p, 2);
        var last = ZodiacIsles.isleSpot(server, 2, "mote" + (ZodiacRules.MOTES - 1));
        h.runAfterDelay(4, () -> standAt(p, last));
        h.runAfterDelay(10, () -> {
            h.assertTrue(ZodiacIsles.trialSign(p) == 2 && !ZodiacIsles.hasMark(p, 2), "the last star doesn't count first");
            for (int i = 0; i < ZodiacRules.MOTES; i++) {
                var m = ZodiacIsles.isleSpot(server, 2, "mote" + i);
                h.runAfterDelay(4 * i + 2, () -> standAt(p, m));
            }
        });
        h.runAfterDelay(10 + 4 * ZodiacRules.MOTES + 8, () -> {
            h.assertTrue(ZodiacIsles.hasMark(p, 2), "followed in order, the path is cleared");
            done(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "zodiac", timeoutTicks = 200)
    public static void leavingTheLawnBreaksTheVigil(GameTestHelper h) {
        var p = visitor(h);
        var server = p.server;
        h.assertTrue(ZodiacRules.kind(1) == ZodiacRules.Kind.VIGIL, "Taurus sets a vigil");
        standAt(p, ZodiacIsles.isleSpot(server, 1, "lawn"));
        ZodiacIsles.start(p, 1);
        h.runAfterDelay(20, () -> {
            h.assertTrue(ZodiacIsles.trialSign(p) == 1, "standing on the lawn keeps the vigil going");
            standAt(p, ZodiacIsles.isleSpot(server, 1, "mote1"));
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(ZodiacIsles.trialSign(p) == -1, "stepping off the lawn ends it");
            h.assertFalse(ZodiacIsles.hasMark(p, 1), "with no mark");
            done(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "zodiac", timeoutTicks = 200)
    public static void theStarsCatchYouBackOntoTheIsle(GameTestHelper h) {
        var p = visitor(h);
        var server = p.server;
        ZodiacIsles.toIsle(p, 6);
        ZodiacIsles.start(p, 6);
        var arrive = ZodiacIsles.isleSpot(server, 6, "arrive");
        h.runAfterDelay(5, () -> p.teleportTo(p.serverLevel(), arrive.getX() + .5, 20, arrive.getZ() + .5, 0, 0));
        h.runAfterDelay(30, () -> {
            h.assertTrue(p.position().distanceTo(arrive.getBottomCenter()) < 1.5, "a fall sets you back on the isle, at " + p.position());
            h.assertTrue(ZodiacIsles.trialSign(p) == -1, "and ends the trial");
            done(p);
            h.succeed();
        });
    }
}
