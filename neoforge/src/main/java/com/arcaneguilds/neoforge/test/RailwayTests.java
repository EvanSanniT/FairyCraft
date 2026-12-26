package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.land.Land;
import com.arcaneguilds.quest.QuestNpc;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.QuestWorld;
import com.arcaneguilds.quest.RailCar;
import com.arcaneguilds.quest.RailRoute;
import com.arcaneguilds.quest.Trains;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** The Fiore Railway: riders get where the train goes, and a town fits itself to the hills and leaves no trace when undone. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class RailwayTests {
    private static final BlockPos FROM = new BlockPos(-31000, 200, 31000), FAR = new BlockPos(-33000, 200, 31000);

    /** 140 blocks of plain floor to run on, along x, with a platform beside it. */
    private static RailRoute.Run floor(ServerLevel level, BlockPos at) {
        force(level, at, true);                                                 // test players load nothing by themselves
        var points = new double[140][];
        for (int x = 0; x < 140; x++) {
            points[x] = new double[]{at.getX() + x + .5, at.getY(), at.getZ() + .5};
            for (int z = -8; z <= 8; z++) level.setBlock(at.offset(x, Math.abs(z) > 3 ? 1 : 0, z), Blocks.STONE.defaultBlockState(), 2);
        }
        return new RailRoute.Run(points);
    }

    private static void force(ServerLevel level, BlockPos at, boolean on) {
        for (int x = -32; x <= 176; x += 16) for (int z = -16; z <= 16; z += 16) level.setChunkForced(at.getX() + x >> 4, at.getZ() + z >> 4, on);
    }

    private static RailCar carriage(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(RailCar.class, p.getBoundingBox().inflate(12), c -> c.car() > 0).stream().findFirst().orElse(null);
    }

    @GameTest(template = "empty", batch = "railway_1", timeoutTicks = 6000)
    public static void aRiderIsSafeStaysSeatedAndGetsThroughTheDark(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var level = p.server.overworld();
        var stops = List.of(new RailRoute.Stop("onibus", 0, 70), new RailRoute.Stop("acalypha", 1, 70));
        Trains.tableForTest(p.server, new RailRoute.Table(List.of(floor(level, FROM), floor(level, FAR)), stops));
        p.teleportTo(level, FROM.getX() + 70, FROM.getY() + 2, FROM.getZ() + 5, 0, 0);
        float health = p.getHealth();
        int[] part = {0};
        h.onEachTick(() -> {
            boolean far = Math.abs(p.getX() - FAR.getX() - 70) < 200;
            if (part[0] == 0) {                                                 // waits for the train and gets on
                if (carriage(p) instanceof RailCar car) car.interact(p, InteractionHand.MAIN_HAND);
                if (p.getVehicle() instanceof RailCar) part[0] = 1;
            } else if (part[0] == 1) {
                p.hurt(p.damageSources().generic(), 5);
                if (p.getVehicle() instanceof RailCar car) {                    // walks forwards while the train goes
                    p.setYRot(car.getYRot());
                    p.zza = 1;
                    if (p.getX() > FROM.getX() + 85) {
                        var ahead = net.minecraft.world.phys.Vec3.directionFromRotation(0, car.getYRot());
                        double along = p.position().subtract(car.position()).multiply(1, 0, 1).dot(ahead);
                        h.assertTrue(car.standing(p) && along > 3.5, "a rider walks to the front of the carriage, " + along);
                        h.assertFalse(car.hurt(p.damageSources().playerAttack(p), 100) || !car.skipAttackInteraction(p), "nothing hurts a train");
                    }
                }
                if (p.getX() > FROM.getX() + 90) {
                    h.assertTrue(p.getVehicle() instanceof RailCar, "sneaking doesn't throw a rider off a moving train");
                    part[0] = 2;
                }
                if (p.getX() > FROM.getX() + 80) p.setShiftKeyDown(true);
            } else if (part[0] == 2 && far && p.getVehicle() instanceof RailCar && p.getX() > FAR.getX() + 60) part[0] = 3;
            else if (part[0] == 3) p.setShiftKeyDown(true);                      // gets off as soon as it stands
        });
        h.succeedWhen(() -> {
            h.assertTrue(part[0] == 3 && !p.isPassenger(), "at step " + part[0] + ", at " + p.blockPosition().toShortString() + ", riding " + p.getVehicle());
            h.assertTrue(p.blockPosition().getY() == FAR.getY() + 2 && Math.abs(p.getX() - FAR.getX() - 70) < 25, "steps out on the platform, not at " + p.blockPosition().toShortString());
            h.assertTrue(p.getHealth() == health, "nothing hurts a rider");
            Trains.tableForTest(p.server, null);
            force(level, FROM, false);
            force(level, FAR, false);
            p.discard();
        });
    }

    @GameTest(template = "empty", batch = "railway_2", timeoutTicks = 3000)
    public static void whoeverLeavesTheGameOnATrainIsSetDownAtTheNextStation(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var level = p.server.overworld();
        Trains.tableForTest(p.server, new RailRoute.Table(List.of(floor(level, FROM)), List.of(new RailRoute.Stop("onibus", 0, 30), new RailRoute.Stop("acalypha", 0, 110))));
        p.teleportTo(level, FROM.getX() + 30, FROM.getY() + 2, FROM.getZ() + 5, 0, 0);
        h.succeedWhen(() -> {
            if (!(p.getVehicle() instanceof RailCar)) {
                if (carriage(p) instanceof RailCar car) car.interact(p, InteractionHand.MAIN_HAND);
                h.fail("not on the train yet");
            }
            h.assertTrue(p.getX() > FROM.getX() + 60, "still at the first station");
            Trains.tableForTest(p.server, null);                                // the same as logging out or the server stopping
            h.assertTrue(!p.isPassenger() && Math.abs(p.getX() - FROM.getX() - 110) < 3 && p.blockPosition().getY() == FROM.getY() + 2, "set down at " + p.blockPosition().toShortString());
            h.assertTrue(level.getEntitiesOfClass(RailCar.class, new AABB(FROM).inflate(200)).isEmpty(), "and the train is gone");
            force(level, FROM, false);
            p.discard();
        });
    }

    private static long solid(ServerLevel level, BlockPos at, int r) {
        int y = level.getMinBuildHeight();
        return BlockPos.betweenClosedStream(at.offset(-r, 0, -r).atY(y), at.offset(r, 0, r).atY(y + 70)).filter(b -> !level.getBlockState(b).isAir()).count();
    }

    @GameTest(template = "empty", batch = "railway_3", timeoutTicks = 20000)
    public static void aTownStandsOnWildGroundAndUndoLeavesNoTrace(GameTestHelper h) {
        var spot = new BlockPos(-26000, 0, 31000);
        var p = MagicTrainingTests.survivalPlayer(h);
        var level = p.server.overworld();
        level.getChunk(spot);
        p.teleportTo(level, spot.getX() + .5, level.getMaxBuildHeight() - 20, spot.getZ() + .5, 0, 0);
        p.setNoGravity(true);
        p.setInvulnerable(true);
        var places = QuestPlaces.of(p.server);
        long before = solid(level, spot, 84);
        var staff = p.createCommandSourceStack().withPermission(2);
        p.server.getCommands().performPrefixedCommand(staff, "fc quest setup site hosenka");
        h.assertTrue(QuestWorld.busy(), "the build starts");
        boolean[] undone = {false};
        h.succeedWhen(() -> {
            h.assertTrue(!QuestWorld.busy(), "still at work");
            if (!undone[0]) {
                var station = places.get("hosenka_station");
                h.assertTrue(station != null, "it has a station");
                h.assertTrue(level.getEntitiesOfClass(QuestNpc.class, new AABB(spot).inflate(90), n -> n.person().equals("hosenka_bath_keeper")).size() == 1, "and its bath keeper");
                h.assertTrue(Land.blocksBreak(level, station.pos().below(), p), "players can't dig it up");
                h.assertTrue(solid(level, spot, 84) > before + 20000, "it is really built");
                undone[0] = true;
                p.server.getCommands().performPrefixedCommand(staff, "fc quest setup undo hosenka");
                h.fail("now the undo");
            }
            long after = solid(level, spot, 84);
            h.assertTrue(after == before, "undo puts every block back: " + before + " before, " + after + " after");
            h.assertTrue(places.get("hosenka_station") == null, "and takes its spots away");
            p.discard();
        });
    }
}
