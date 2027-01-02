package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.world.spirit.SpiritWorld;
import com.arcaneguilds.world.spirit.StarClimb;
import com.arcaneguilds.world.spirit.StarTaskRules;
import com.arcaneguilds.world.spirit.StarTasks;
import com.arcaneguilds.world.spirit.ZodiacIsles;
import com.arcaneguilds.world.spirit.ZodiacRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step S1.4: the Zodiac Isles: shrine travel, hosts, the keepers' trials, the Star Climbs, star tasks, star marks and the stars' catch. */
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

    /** Speaking twice to the keeper starts its game: the first time it only tells the rules. */
    @GameTest(template = "empty", batch = "zodiac", timeoutTicks = 1200)
    public static void theRamsRushEarnsTheMark(GameTestHelper h) {
        var p = visitor(h);
        var server = p.server;
        long xp = progress(p);
        PlayerStore.INSTANCE.extra(p).putLong("arcaneguilds.zodiac_best_aries", 1);      // from the game that was here before
        h.assertTrue(ZodiacRules.kind(0) == ZodiacRules.Kind.RUSH, "Aries sets a rush");
        ZodiacIsles.toIsle(p, 0);
        h.assertTrue(ZodiacIsles.start(p, 0), "the trial starts");
        // stand on every star in turn, again and again: the lit one is always among them
        for (int i = 0; i < 260; i++) {
            var m = ZodiacIsles.isleSpot(server, 0, "mote" + i % ZodiacRules.MOTES);
            h.runAfterDelay(42 + i * 4, () -> {
                if (ZodiacIsles.inTrial(p)) standAt(p, m);
            });
        }
        h.succeedWhen(() -> {
            h.assertTrue(ZodiacIsles.hasMark(p, 0), "twelve stars set the Aries mark: " + ZodiacIsles.marks(p));
            h.assertTrue(ZodiacIsles.trialSign(p) == -1, "and end the trial");
            h.assertTrue(progress(p) > xp, "a first mark pays XP");
            h.assertTrue(PlayerStore.INSTANCE.extra(p).getLong("arcaneguilds.zodiac_time_aries") > 1, "and a time to beat, whatever the old game's was");
            done(p);
        });
    }

    @GameTest(template = "empty", batch = "zodiac", timeoutTicks = 400)
    public static void theLionsClimbGoesStoneByStoneToTheCrown(GameTestHelper h) {
        var p = visitor(h);
        var server = p.server;
        h.assertTrue(ZodiacRules.kind(4) == ZodiacRules.Kind.CLIMB, "Leo sets a climb");
        ZodiacIsles.toIsle(p, 4);
        h.assertTrue(ZodiacIsles.start(p, 4), "the climb starts");
        var course = StarClimb.course(server, 4);
        int first = course.rests().get(0);
        for (var s : course.stones()) h.assertFalse(p.serverLevel().getBlockState(s.below()).isAir(), "a stone stands at " + s);
        h.assertTrue(StarClimb.sign(p) == 4, "on the gold plate");
        for (int i = 1; i <= first; i++) {
            var s = course.stones().get(i);
            h.runAfterDelay(i * 3, () -> standAt(p, s));
        }
        h.runAfterDelay(first * 3 + 3, () -> {
            h.assertTrue(StarClimb.rest(p) == 1, "the first platform is saved: " + StarClimb.rest(p));
            var below = course.stones().get(first + 1);
            p.teleportTo(p.serverLevel(), below.getX() + 3.5, below.getY() - 4, below.getZ() + .5, 0, 0);
        });
        h.runAfterDelay(first * 3 + 8, () -> {
            h.assertTrue(p.position().distanceTo(course.stones().get(first).getBottomCenter()) < 1.5, "a miss sets you back on the platform, at " + p.position());
            h.assertTrue(StarClimb.sign(p) == 4, "and the climb goes on");
            for (int i = first + 1; i < course.stones().size(); i++) {
                var s = course.stones().get(i);
                h.runAfterDelay((i - first) * 3, () -> standAt(p, s));
            }
        });
        h.runAfterDelay(first * 3 + 8 + (course.stones().size() - first) * 3 + 6, () -> {
            h.assertFalse(StarClimb.running(p), "the crown ends the climb");
            h.assertTrue(ZodiacIsles.hasMark(p, 4), "and earns the Lion's mark");
            done(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "zodiac", timeoutTicks = 300)
    public static void theTwinsStonesTakeTurnsAndComeBack(GameTestHelper h) {
        var p = visitor(h);
        var server = p.server;
        var level = p.serverLevel();
        ZodiacIsles.toIsle(p, 2);
        var course = StarClimb.course(server, 2);
        int one = course.rests().get(0) + 1;
        var a = course.stones().get(one).below();
        var b = course.stones().get(one + 1).below();
        StarClimb.begin(p, 2);
        boolean[] gone = new boolean[2];
        for (int i = 4; i < 130; i += 2) h.runAfterDelay(i, () -> {
            boolean ga = level.getBlockState(a).isAir(), gb = level.getBlockState(b).isAir();
            h.assertFalse(ga && gb, "never both gone");
            gone[0] |= ga;
            gone[1] |= gb;
        });
        h.runAfterDelay(132, () -> {
            h.assertTrue(gone[0] && gone[1], "the stones take turns");
            ZodiacIsles.toIsle(p, 2);          // off the plate first: standing on it starts the climb again
            StarClimb.stop(p, null);
        });
        h.runAfterDelay(138, () -> {
            for (var s : course.stones()) h.assertFalse(level.getBlockState(s.below()).isAir(), "with nobody climbing, every stone stands: " + s);
            done(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "zodiac", timeoutTicks = 100)
    public static void starTasksPayOnceEach(GameTestHelper h) {
        var p = visitor(h);
        var tasks = StarTasks.today(p);
        h.assertTrue(tasks.size() == StarTaskRules.TASKS, "three tasks a day: " + tasks);
        long xp = progress(p);
        for (int i = 0; i < tasks.size(); i++) {
            var task = tasks.get(i);
            for (int n = 0; n < task.type().goal; n++) StarTasks.did(p, task.type(), task.sign() >= 0 ? task.sign() : n);
            h.assertTrue(StarTasks.done(p, i), "done: " + task.text());
        }
        long after = progress(p);
        h.assertTrue(after > xp, "tasks pay XP");
        for (var task : tasks) StarTasks.did(p, task.type(), Math.max(0, task.sign()));
        h.assertTrue(progress(p) == after, "but only once");
        done(p);
        h.succeed();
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
