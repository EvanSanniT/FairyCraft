package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasData;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.arcaneguilds.world.edolas.warp.OutsideTravel;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E1.5: /spawn from Edolas, and respawning in Edolas after a death there. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class EdolasSpawnTests {
    /** New players ignore damage for their first 60 ticks (vanilla spawn protection). */
    private static final int PROTECTED = 65;
    private static ServerPlayer inEdolas(GameTestHelper h, double x) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setNoGravity(true);
        var edolas = p.server.getLevel(Edolas.LEVEL);
        h.assertTrue(edolas != null, "Edolas must be loaded");
        p.teleportTo(edolas, x, 315, 0.5, 0, 0);
        // A real client confirms the move; until then the player is immune to damage.
        p.hasChangedDimension();
        EdolasSpawn.clearTimers(p);
        return p;
    }

    private static boolean in(ServerPlayer p, net.minecraft.resources.ResourceKey<Level> level) {
        return p.level().dimension() == level;
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void spawnTakesYouToTheOverworldSpawn(GameTestHelper h) {
        var p = inEdolas(h, 100.5);
        h.assertTrue(EdolasSpawn.spawn(p) == 1, "/spawn starts in Edolas");
        h.assertTrue(EdolasSpawn.warmingUp(p), "with a warm-up");
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS / 2, () -> h.assertTrue(in(p, Edolas.LEVEL), "still in Edolas halfway through"));
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS + 45, () -> {
            h.assertTrue(in(p, Level.OVERWORLD), "after the warm-up the player is in the Overworld");
            var to = EdolasSpawn.destination(p.server);
            h.assertTrue(p.blockPosition().distManhattan(to) <= 1, "at the world spawn " + to + ", was " + p.blockPosition());
            String wait = EdolasSpawn.refusal(p);
            h.assertTrue(wait != null && wait.contains("teleport again in"), "and has to wait before the next one, was: " + wait);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void movingCancelsTheWarmup(GameTestHelper h) {
        var p = inEdolas(h, 200.5);
        EdolasSpawn.spawn(p);
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS / 2, () -> p.teleportTo(p.serverLevel(), 202.5, 315, 0.5, 0, 0));
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS + 50, () -> {
            h.assertTrue(in(p, Edolas.LEVEL), "a player who moved stays in Edolas");
            h.assertFalse(EdolasSpawn.warmingUp(p), "and the warm-up is over");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void beingHurtCancelsTheWarmup(GameTestHelper h) {
        var p = inEdolas(h, 300.5);
        h.runAfterDelay(PROTECTED, () -> {
            EdolasSpawn.spawn(p);
            h.assertTrue(p.hurt(p.damageSources().fall(), 1), "the player takes the damage");
            h.assertFalse(EdolasSpawn.warmingUp(p), "being hurt cancels the warm-up");
        });
        h.runAfterDelay(PROTECTED + EdolasSpawn.WARMUP_TICKS + 50, () -> {
            h.assertTrue(in(p, Edolas.LEVEL), "a hurt player stays in Edolas");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 120)
    public static void fightingBlocksSpawn(GameTestHelper h) {
        var p = inEdolas(h, 400.5);
        h.runAfterDelay(PROTECTED, () -> fight(h, p));
    }

    private static void fight(GameTestHelper h, ServerPlayer p) {
        var zombie = EntityType.ZOMBIE.create(p.serverLevel());
        zombie.moveTo(p.getX() + 1, p.getY(), p.getZ());
        p.serverLevel().addFreshEntity(zombie);
        p.hurt(p.damageSources().mobAttack(zombie), 1);
        String why = EdolasSpawn.refusal(p);
        h.assertTrue(why != null && why.contains("fight"), "blocked in combat, was: " + why);
        h.assertTrue(EdolasSpawn.spawn(p) == 0, "/spawn does nothing");
        zombie.discard();
        EdolasSpawn.clearTimers(p);
        h.assertTrue(EdolasSpawn.refusal(p) == null, "allowed once the fight is forgotten");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void theTenthTryKicks(GameTestHelper h) {
        var p = inEdolas(h, 500.5);
        for (int i = 0; i < 9; i++) EdolasSpawn.spawn(p);
        h.assertTrue(p.server.getPlayerList().getPlayer(p.getUUID()) == p, "nine tries are allowed");
        h.assertTrue(EdolasSpawn.warmingUp(p), "and the warp already under way carries on");
        EdolasSpawn.spawn(p);
        h.assertFalse(EdolasSpawn.warmingUp(p), "the tenth ends it");
        h.runAfterDelay(5, () -> {
            h.assertTrue(p.hasDisconnected(), "and the player is kicked");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void triesInAFightNeverKick(GameTestHelper h) {
        var p = inEdolas(h, 520.5);
        EdolasSpawn.hurt(p, p.damageSources().playerAttack(inEdolas(h, 522.5)));
        for (int i = 0; i < 30; i++) h.assertTrue(EdolasSpawn.spawn(p) == 0, "no leaving during a fight");
        h.runAfterDelay(5, () -> {
            h.assertFalse(p.hasDisconnected(), "a kick would be a way out of the fight");
            EdolasSpawn.clearTimers(p);
            h.succeed();
        });
    }

    /** What an FTB Essentials teleport goes through, without that mod. */
    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void otherModsTeleportsShareTheRules(GameTestHelper h) {
        var p = inEdolas(h, 540.5);
        OutsideTravel.begin(p, OutsideTravel.Trip.warp("market"));
        h.assertTrue(OutsideTravel.refusal(p) == null, "a first warp may start");
        OutsideTravel.warmUp(p);
        OutsideTravel.end();
        h.assertTrue(EdolasSpawn.spawn(p) == 0, "/spawn waits for the warp under way");
        OutsideTravel.arrived(p);
        h.assertTrue(EdolasSpawn.refusal(p).contains("teleport again in 5s"), "and then shares its wait");
        EdolasSpawn.clearTimers(p);
        EdolasSpawn.hurt(p, p.damageSources().playerAttack(inEdolas(h, 542.5)));
        h.assertTrue(OutsideTravel.refusal(p).contains("fight"), "no other mod's warp during a fight");
        h.assertTrue(OutsideTravel.stopped(p) != null, "not even one under way");
        EdolasSpawn.clearTimers(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void spawnWorksInEarthLand(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setNoGravity(true);
        var to = EdolasSpawn.destination(p.server);
        p.teleportTo(p.server.overworld(), to.getX() + 300.5, 315, to.getZ() + 0.5, 0, 0);
        EdolasSpawn.clearTimers(p);
        h.assertTrue(EdolasSpawn.spawn(p) == 1, "/spawn starts in the Overworld: " + EdolasSpawn.refusal(p));
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS + 45, () -> {
            h.assertTrue(p.blockPosition().distManhattan(to) <= 1, "at the world spawn " + to + ", was " + p.blockPosition());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void hittingAPlayerCancelsAndBlocksWarps(GameTestHelper h) {
        var attacker = inEdolas(h, 700.5);
        var victim = inEdolas(h, 702.5);
        h.runAfterDelay(PROTECTED, () -> {
            h.assertTrue(EdolasSpawn.spawn(attacker) == 1, "the attacker starts to leave");
            h.assertTrue(victim.hurt(attacker.damageSources().playerAttack(attacker), 1), "the hit lands");
            h.assertFalse(EdolasSpawn.warmingUp(attacker), "hitting a player cancels the attacker's warm-up");
            for (var p : java.util.List.of(attacker, victim)) {
                String why = EdolasSpawn.refusal(p);
                h.assertTrue(why != null && why.contains("fight"), "both are in a fight, was: " + why);
                h.assertTrue(EdolasSpawn.spawn(p) == 0, "/spawn does nothing");
                EdolasSpawn.clearTimers(p);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void deathInEdolasRespawnsAtTheArrivalPoint(GameTestHelper h) {
        var p = inEdolas(h, 600.5);
        var edolas = p.server.getLevel(Edolas.LEVEL);
        var arrival = EdolasData.get(p.server).arrival(edolas);
        h.assertTrue(arrival.getY() < Edolas.ISLAND_BAND_BOTTOM, "arrival is on the mainland, was " + arrival);
        p.kill();
        h.assertTrue(p.isDeadOrDying(), "the player died");
        var back = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
        // The packet handler does this itself after a real respawn (player = respawn(...)).
        back.connection.player = back;
        h.runAfterDelay(5, () -> {
            h.assertTrue(in(back, Edolas.LEVEL), "respawned in Edolas, not the Overworld (now in "
                    + back.level().dimension().location() + ", same object: " + (back == p) + ")");
            h.assertTrue(back.blockPosition().distManhattan(arrival) <= 1, "at the arrival point " + arrival + ", was " + back.blockPosition());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 400)
    public static void theSpawnpointNeedsSolidGroundAndIsKept(GameTestHelper h) {
        var p = inEdolas(h, 700.5);
        var edolas = p.serverLevel();
        var data = EdolasData.get(p.server);
        var old = data.arrival(edolas);
        var commands = p.server.getCommands();
        var staff = p.createCommandSourceStack().withPermission(2);
        try {
            commands.performPrefixedCommand(staff, "edolas spawnpoint set");
            h.assertTrue(data.arrival(edolas).equals(old), "no spawnpoint in mid-air");
            var floor = new net.minecraft.core.BlockPos(700, 314, 0);
            edolas.setBlockAndUpdate(floor, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            p.teleportTo(edolas, 700.5, 315, .5, 88, 0);
            commands.performPrefixedCommand(p.createCommandSourceStack().withPermission(2), "edolas spawnpoint set");
            h.assertTrue(data.arrival(edolas).equals(floor.above()), "the spawnpoint is where staff stand: " + data.arrival(edolas));
            h.assertTrue(data.facing(0) == 90, "facing their way, squared up: " + data.facing(0));
            h.assertTrue(data.landing(edolas).equals(floor.above()), "and arrivals land on it");
            edolas.removeBlock(floor, false);
            h.assertFalse(EdolasData.firm(edolas, floor.above()), "with the floor gone it isn't firm any more, and arrivals look for ground beside it");
        } finally {
            data.setArrival(old);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 600)
    public static void solidGroundIsFoundOutsideTheCity(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var edolas = server.getLevel(Edolas.LEVEL);
        var mid = EdolasData.get(server).arrival(edolas);
        var min = mid.offset(-20, 0, -20);
        var max = mid.offset(20, 40, 20);
        var at = EdolasData.outside(edolas, min, max, 60, mid.east(5));
        h.assertTrue(at != null, "there is ground somewhere round the city");
        h.assertTrue(EdolasData.solid(edolas, at), "solid ground: " + at);
        double away = Math.max(Math.max(min.getX() - at.getX(), at.getX() - max.getX()), Math.max(min.getZ() - at.getZ(), at.getZ() - max.getZ()));
        h.assertTrue(away > 25 && away < 75, "about 60 blocks outside (a corner is nearer on each axis): " + away);
        h.succeed();
    }
}
