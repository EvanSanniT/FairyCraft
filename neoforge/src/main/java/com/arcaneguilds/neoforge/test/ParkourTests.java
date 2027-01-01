package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.parkour.Parkour;
import com.arcaneguilds.world.edolas.parkour.ParkourData;
import com.arcaneguilds.world.edolas.parkour.ParkourPadBlock;
import com.arcaneguilds.world.edolas.parkour.ParkourRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E2.5 Capital Parkour: runs through the real pad blocks, falls, the on-foot rules, the board. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class ParkourTests {
    /** Places a pad and steps the player onto it (the block's own entityInside, as when running over it). */
    static BlockPos pad(GameTestHelper h, Block block, int stage, int x, int z) {
        var rel = new BlockPos(x, 1, z);
        var state = block.defaultBlockState();
        if (block == ParkourRegistry.CHECKPOINT.get()) state = state.setValue(ParkourPadBlock.STAGE, stage);
        h.setBlock(rel, state);
        return h.absolutePos(rel);
    }

    static void step(GameTestHelper h, ServerPlayer p, BlockPos abs) {
        p.teleportTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5);
        var level = h.getLevel();
        level.getBlockState(abs).entityInside(level, abs, p);
    }

    /** Keeps the server's parkour data as it was: tests change the stage count and add times. */
    static Runnable keep(GameTestHelper h, ServerPlayer... players) {
        var data = ParkourData.get(h.getLevel().getServer());
        int stages = data.stages;
        GlobalPos board = data.board;
        return () -> {
            data.stages = stages;
            data.board = board;
            for (var p : players) {
                data.allTime.remove(p.getUUID());
                data.weekly.remove(p.getUUID());
                data.cleared.remove(p.getUUID());
            }
            data.setDirty();
        };
    }

    @GameTest(template = "empty", batch = "parkour-run", timeoutTicks = 80)
    public static void aRunGoesStartCheckpointsInOrderFinish(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var restore = keep(h, p);
        var data = ParkourData.get(h.getLevel().getServer());
        data.stages = 2;
        var start = pad(h, ParkourRegistry.START.get(), 1, 0, 0);
        var cp1 = pad(h, ParkourRegistry.CHECKPOINT.get(), 1, 1, 2);
        var cp2 = pad(h, ParkourRegistry.CHECKPOINT.get(), 2, 2, 4);
        var finish = pad(h, ParkourRegistry.FINISH.get(), 1, 3, 6);

        step(h, p, cp1);
        h.assertFalse(Parkour.running(p), "a checkpoint does nothing before the start pad");
        step(h, p, start);
        h.assertTrue(Parkour.running(p), "the start pad starts a run");
        step(h, p, cp2);
        h.assertTrue(Parkour.stage(p) == 0, "checkpoint 2 before 1 doesn't count (stage " + Parkour.stage(p) + ")");
        step(h, p, cp1);
        h.assertTrue(Parkour.stage(p) == 1, "checkpoint 1 counts");
        step(h, p, finish);
        h.assertTrue(Parkour.running(p), "the finish doesn't count with a stage left");
        step(h, p, cp2);
        h.assertTrue(Parkour.stage(p) == 2 && cp2.equals(Parkour.checkpoint(p)), "checkpoint 2 counts and saves the place");
        h.runAfterDelay(20, () -> {
            int shardsBefore = p.getInventory().countItem(EdolasRegistry.LACRIMA_SHARD.get());
            step(h, p, finish);
            h.assertFalse(Parkour.running(p), "the finish ends the run");
            var best = data.allTime.best(p.getUUID());
            h.assertTrue(best != null && best.ticks() >= 20 && best.ticks() <= 24, "the time is on the all-time board ("
                    + (best == null ? "none" : best.ticks()) + " ticks)");
            h.assertTrue(data.weekly.best(p.getUUID()) != null, "and this week's");
            h.assertTrue(data.cleared.contains(p.getUUID()), "a first clear is remembered");
            int shards = p.getInventory().countItem(EdolasRegistry.LACRIMA_SHARD.get()) - shardsBefore;
            h.assertTrue(shards == 32, "a first clear gives 32 Shards (" + shards + ")");
            var adv = h.getLevel().getServer().getAdvancements().get(Parkour.WALL_RUNNER);
            h.assertTrue(adv != null && p.getAdvancements().getOrStartProgress(adv).isDone(), "and Wall Runner");
            // A second clear: no more Shards.
            step(h, p, start);
            step(h, p, cp1);
            step(h, p, cp2);
            step(h, p, finish);
            int after = p.getInventory().countItem(EdolasRegistry.LACRIMA_SHARD.get()) - shardsBefore;
            h.assertTrue(after == 32, "the reward is only for the first clear (" + after + ")");
            restore.run();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "parkour-fall", timeoutTicks = 40)
    public static void aFallGoesBackToTheLastCheckpoint(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var restore = keep(h, p);
        var start = pad(h, ParkourRegistry.START.get(), 1, 0, 0);
        var cp1 = pad(h, ParkourRegistry.CHECKPOINT.get(), 1, 3, 5);
        step(h, p, start);
        step(h, p, cp1);
        p.teleportTo(p.getX() - 2, p.getY() + 1, p.getZ() - 3);
        p.fallDistance = 7;
        h.runAfterDelay(3, () -> {
            h.assertTrue(Parkour.running(p), "a fall doesn't end the run");
            h.assertTrue(p.blockPosition().equals(cp1), "it puts you back on checkpoint 1 (at " + p.blockPosition().toShortString()
                    + ", checkpoint " + cp1.toShortString() + ")");
            h.assertTrue(p.fallDistance == 0, "with the fall forgotten");
            Parkour.cancel(p, null);
            restore.run();
            h.succeed();
        });
    }

    /** Two jumps, along x at height 3 over the floor: a pad, two single blocks, then checkpoint 1. */
    @GameTest(template = "empty", batch = "parkour-miss", timeoutTicks = 60)
    public static void missingTheNextBlockGoesBackWithoutAWordInChat(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var restore = keep(h, p);
        var start = pad(h, ParkourRegistry.START.get(), 1, 0, 0);
        var course = new com.arcaneguilds.world.edolas.parkour.ParkourCourse(com.google.gson.JsonParser.parseString(
                "[{\"stage\":1,\"from\":[0,0,1,1,1],\"to\":[5,0,6,1,3]},{\"stage\":1,\"from\":[5,0,6,1,3],\"to\":[10,0,11,1,3]}]").getAsJsonArray());
        step(h, p, start);
        h.assertTrue(Parkour.notice(p).contains("go!"), "the start is announced above the hotbar: " + Parkour.notice(p));
        Parkour.course(p, course, h.absolutePos(BlockPos.ZERO));
        var o = h.absoluteVec(net.minecraft.world.phys.Vec3.ZERO);
        p.setNoGravity(true);
        stand(p, o.x + 5.5, o.y + 3, o.z + .5);          // the first block
        h.runAfterDelay(3, () -> {
            h.assertTrue(p.getX() > o.x + 5, "landing on the next block is fine");
            stand(p, o.x + 7.5, o.y + 1, o.z + .5);      // down beside it: only two blocks, too little for a long fall
            h.runAfterDelay(3, () -> {
                h.assertTrue(p.blockPosition().equals(start), "missing it takes you back (at " + p.blockPosition().toShortString() + ")");
                h.assertTrue(Parkour.running(p), "and the run goes on");
                h.assertTrue(Parkour.notice(p).startsWith("Back to"), "the new line replaced the old one: " + Parkour.notice(p));
                var fall = h.getLevel().damageSources().fall();
                h.assertTrue(Parkour.spares(p, fall), "a fall doesn't hurt on a run");
                step(h, p, start);
                h.assertTrue(Parkour.notice(p).startsWith("Back to"), "standing on the start pad again isn't announced again");
                // Walking away from the start before the first jump ends it.
                stand(p, o.x + 14, o.y + 1, o.z + .5);
                h.runAfterDelay(3, () -> {
                    h.assertFalse(Parkour.running(p), "someone only passing by isn't held");
                    h.assertFalse(Parkour.spares(p, fall), "and falls hurt again");
                    restore.run();
                    h.succeed();
                });
            });
        });
    }

    private static void stand(ServerPlayer p, double x, double y, double z) {
        p.teleportTo(x, y, z);
        p.setOnGround(true);
        p.fallDistance = 0;
    }

    @GameTest(template = "empty", batch = "parkour-leave", timeoutTicks = 40)
    public static void leavingEndsTheRunBesideTheStart(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var restore = keep(h, p);
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        var start = pad(h, ParkourRegistry.START.get(), 1, 3, 3);
        h.assertFalse(Parkour.leave(p), "nothing to leave before a run");
        step(h, p, start);
        p.teleportTo(p.getX(), p.getY() + 20, p.getZ());
        p.fallDistance = 5;
        h.assertTrue(Parkour.leave(p), "a runner can leave");
        h.assertFalse(Parkour.running(p), "the run is over");
        h.assertTrue(p.fallDistance == 0, "the fall is forgotten");
        double d = Math.sqrt(p.blockPosition().distSqr(start));
        h.assertTrue(d >= 2 && d < 6, "they stand beside the start pad (" + d + " blocks off)");
        h.runAfterDelay(5, () -> {
            h.assertFalse(Parkour.running(p), "and the pad doesn't start another run");
            h.assertTrue(ParkourData.get(h.getLevel().getServer()).allTime.best(p.getUUID()) == null, "no time is recorded");
            restore.run();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "parkour-foot", timeoutTicks = 40)
    public static void theCourseIsRunOnFoot(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var restore = keep(h, p);
        var start = pad(h, ParkourRegistry.START.get(), 1, 0, 0);
        step(h, p, start);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ENDER_PEARL, 4));
        var used = Parkour.useItem(p, InteractionHand.MAIN_HAND);
        h.assertTrue(used.isFalse(), "ender pearls are off on a run");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        h.assertTrue(Parkour.useItem(p, InteractionHand.MAIN_HAND).interruptsFurtherEvaluation() == false, "bread is fine");
        var boat = EntityType.BOAT.create(h.getLevel());
        boat.moveTo(p.position());
        h.getLevel().addFreshEntity(boat);
        p.startRiding(boat, true);
        h.runAfterDelay(2, () -> {
            h.assertFalse(Parkour.running(p), "getting into a boat ends the run");
            p.stopRiding();
            boat.discard();
            // Flying ends a run too.
            step(h, p, start);
            h.assertTrue(Parkour.running(p), "a new run");
            p.getAbilities().flying = true;
            h.runAfterDelay(2, () -> {
                h.assertFalse(Parkour.running(p), "flying ends the run");
                p.getAbilities().flying = false;
                restore.run();
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "parkour-board", timeoutTicks = 20)
    public static void theBoardShowsTheTimes(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var restore = keep(h, p);
        var server = h.getLevel().getServer();
        var data = ParkourData.get(server);
        var at = h.absolutePos(new BlockPos(2, 1, 2));
        data.board = GlobalPos.of(h.getLevel().dimension(), at);
        data.rollWeek(com.arcaneguilds.world.edolas.parkour.ParkourRules.week(Parkour.clock.getAsLong()));
        data.weekly.submit(new com.arcaneguilds.world.edolas.parkour.ParkourRules.Entry(p.getUUID(), p.getGameProfile().getName(), 1669));
        Parkour.refreshBoard(server);
        Parkour.refreshBoard(server);  // a second refresh replaces the first board rather than stacking another
        var boards = h.getLevel().getEntitiesOfClass(Display.TextDisplay.class, new AABB(at).inflate(3),
                e -> e.getTags().contains("arcaneguilds_parkour_board"));
        h.assertTrue(boards.size() == 1, "one board stands there (" + boards.size() + ")");
        var text = boards.get(0).saveWithoutId(new net.minecraft.nbt.CompoundTag()).getString("text");
        h.assertTrue(text.contains(p.getGameProfile().getName()) && text.contains("1:23.45"), "it lists the time: " + text);
        boards.forEach(net.minecraft.world.entity.Entity::discard);
        restore.run();
        h.succeed();
    }
}
